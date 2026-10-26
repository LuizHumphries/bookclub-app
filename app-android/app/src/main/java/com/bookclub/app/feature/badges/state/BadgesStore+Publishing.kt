package com.bookclub.app.feature.badges.state

import com.bookclub.app.core.auth.pendingmutations.PendingMutationPhase
import com.bookclub.app.feature.badges.models.BadgeDefinition
import com.bookclub.app.feature.badges.models.BadgesResponse
import kotlinx.coroutines.flow.update

internal fun BadgesStore.publish(response: BadgesResponse, generation: Long) {
    if (generation != this.generation) return
    val mergedItems = response.items.distinctBy { it.id }.map { item ->
        when {
            item.seenAt != null -> {
                confirmedSeenAtByID[item.id] = item.seenAt
                markSeenIntent(item.id, PendingMutationPhase.Completed)
                pendingSeenMutationIDs.remove(item.id)
                seenAcknowledgementTasks.remove(item.id)?.cancel()
                item
            }
            else -> confirmedSeenAtByID[item.id]?.let { item.copy(seenAt = it) } ?: item
        }
    }
    enqueueAwards(mergedItems.filter { it.earnedAt != null && it.seenAt == null })
    val latestByID = mergedItems.associateBy { it.id }
    mutableSnapshot.update { current ->
        val queue = current.awardQueue.mapNotNull { queued ->
            val latest = latestByID[queued.id] ?: queued
            latest.takeUnless { it.seenAt != null && it.id !in presentedAwardIDs }
        }
        current.copy(
            items = mergedItems,
            families = response.families,
            error = null,
            state = BadgesLoadState.Loaded,
            selectedID = current.selectedID?.takeIf(latestByID::containsKey),
            awardQueue = queue,
            isAwardPresented = if (queue.isEmpty() && !awardDismissalInFlight) false else current.isAwardPresented,
        )
    }
    mergedItems.filter { it.earnedAt != null && it.seenAt == null }.forEach { item ->
        hydratePendingSeenMutationID(item.id)
        if (item.id in pendingSeenMutationIDs && item.id !in seenAcknowledgementTasks) startSeenAcknowledgement(item)
    }
}

internal fun BadgesStore.enqueueAwards(awards: List<BadgeDefinition>) {
    val queuedIDs = awardQueue.mapTo(mutableSetOf()) { it.id }
    val newAwards = awards.filterNot { it.id in queuedIDs || it.id in presentedAwardIDs }
    if (newAwards.isEmpty()) return
    mutableSnapshot.update {
        it.copy(awardQueue = it.awardQueue + newAwards, isAwardPresented = it.isAwardPresented || !awardDismissalInFlight)
    }
}

internal fun BadgesStore.publish(error: Throwable, generation: Long) {
    if (generation != this.generation) return
    mutableSnapshot.update { it.copy(error = error, state = BadgesLoadState.Failed) }
}
