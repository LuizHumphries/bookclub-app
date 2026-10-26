package com.bookclub.app.feature.badges.state

import com.bookclub.app.core.auth.pendingmutations.PendingMutationIntentDescriptor
import com.bookclub.app.core.auth.pendingmutations.PendingMutationPhase
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.feature.badges.models.BadgeDefinition
import com.bookclub.app.feature.badges.services.BadgesServiceError
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.update

internal val BadgesStore.activeAccountID: String
    get() = boundAccountID

internal fun BadgesStore.seenIntent(id: String) = PendingMutationIntentDescriptor("badge.markSeen", id)

internal fun BadgesStore.startSeenAcknowledgement(item: BadgeDefinition) {
    val id = item.id
    if (item.earnedAt == null || item.seenAt != null || id in seenAcknowledgementTasks) return
    val intent = seenIntent(id)
    val accountID = activeAccountID
    val journal = pendingMutationJournal
    val mutationID = if (journal != null && accountID.isNotEmpty()) {
        if (journal.isExpired(intent, accountID)) {
            UUID.randomUUID().toString().also {
                journal.reconcileExpired(intent, accountID, it, System.currentTimeMillis())
            }
        } else {
            (pendingSeenMutationIDs[id] ?: journal.mutationID(intent, accountID) ?: UUID.randomUUID().toString()).also {
                journal.save(it, intent, accountID, System.currentTimeMillis())
            }
        }
    } else pendingSeenMutationIDs[id] ?: UUID.randomUUID().toString()
    pendingSeenMutationIDs[id] = mutationID
    val requestSessionGeneration = sessionGeneration
    val job = scope.launch(start = CoroutineStart.LAZY) {
        try {
            val receipt = service.markBadgeSeen(id, mutationID)
            if (receipt.id != id) throw BadgesServiceError.InvalidSeenReceipt
            finishSeenAcknowledgement(id, receipt.seenAt, requestSessionGeneration, accountID)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            failSeenAcknowledgement(id, error, requestSessionGeneration, accountID)
        }
    }
    seenAcknowledgementTasks[id] = job
    job.start()
}

internal fun BadgesStore.hydratePendingSeenMutationID(id: String) {
    if (id in pendingSeenMutationIDs || activeAccountID.isEmpty()) return
    pendingMutationJournal?.latest(seenIntent(id), activeAccountID)
        ?.takeIf { it.phase == PendingMutationPhase.Pending || it.phase == PendingMutationPhase.Retryable }
        ?.let { pendingSeenMutationIDs[id] = it.mutationId }
}

internal fun BadgesStore.markSeenIntent(
    id: String,
    phase: PendingMutationPhase,
    mutationID: String? = null,
    accountID: String = activeAccountID,
) {
    if (accountID.isEmpty()) return
    val intent = seenIntent(id)
    val idToMark = mutationID ?: pendingSeenMutationIDs[id] ?: pendingMutationJournal?.mutationID(intent, accountID) ?: return
    pendingMutationJournal?.mark(idToMark, intent, accountID, phase)
}

internal fun BadgesStore.finishSeenAcknowledgement(id: String, seenAt: String, sessionGeneration: Long, accountID: String) {
    if (sessionGeneration != this.sessionGeneration || accountID != activeAccountID) return
    seenAcknowledgementTasks.remove(id)
    if (items.firstOrNull { it.id == id }?.seenAt != null) {
        pendingSeenMutationIDs.remove(id)
        return
    }
    markSeenIntent(id, PendingMutationPhase.Completed, pendingSeenMutationIDs[id], accountID)
    pendingSeenMutationIDs.remove(id)
    confirmedSeenAtByID[id] = seenAt
    mutableSnapshot.update { current ->
        current.copy(
            items = current.items.map { if (it.id == id) it.copy(seenAt = seenAt) else it },
            awardQueue = current.awardQueue.map { if (it.id == id) it.copy(seenAt = seenAt) else it },
        )
    }
}

internal fun BadgesStore.failSeenAcknowledgement(id: String, error: Throwable, sessionGeneration: Long, accountID: String) {
    if (sessionGeneration != this.sessionGeneration || accountID != activeAccountID) return
    seenAcknowledgementTasks.remove(id)
    if (!isAmbiguousSeenAcknowledgementError(error)) {
        markSeenIntent(id, PendingMutationPhase.Abandoned, pendingSeenMutationIDs[id], accountID)
        pendingSeenMutationIDs.remove(id)
        return
    }
    markSeenIntent(id, PendingMutationPhase.Retryable, pendingSeenMutationIDs[id], accountID)
}

internal fun BadgesStore.isAmbiguousSeenAcknowledgementError(error: Throwable): Boolean =
    (error as? ApiCallException)?.failure is ApiFailure.Transport
