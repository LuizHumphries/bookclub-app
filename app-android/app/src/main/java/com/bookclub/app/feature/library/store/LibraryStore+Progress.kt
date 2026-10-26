package com.bookclub.app.feature.library.store

import com.bookclub.app.core.auth.pendingmutations.PendingMutationExpiredError
import com.bookclub.app.core.auth.pendingmutations.PendingMutationPhase
import com.bookclub.app.feature.userbook.models.APIReadingRecord
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.userbook.models.ReadingStatus
import com.bookclub.app.feature.userbook.models.ReadingTransition
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.feature.userbook.services.deleteReadingRecord
import com.bookclub.app.feature.userbook.services.setPage
import com.bookclub.app.feature.userbook.services.startReading
import com.bookclub.app.feature.userbook.services.transition

fun LibraryStore.insert(userBook: com.bookclub.app.feature.userbook.models.APIUserBook): LibraryBook {
    val existing = book(userBook.id)
    val entry = existing?.copy(userBook = userBook) ?: LibraryBook(userBook = userBook, record = null)
    updateState { it.copy(books = listOf(entry) + it.books.filterNot { row -> row.id == entry.id }) }
    return entry
}

suspend fun LibraryStore.setPage(
    page: Long,
    readAt: PartialDate? = null,
    forID: String,
): LibraryBook? {
    val service = service ?: return null
    val entry = book(forID) ?: return null
    val session = sessionGeneration
    val accountID = activeAccountID
    if (page > entry.currentPage || readAt != null) service.prepareForReadingProgress()
    if (!isCurrentSession(session, accountID)) return null
    var record = entry.record
    var acceptedStartGeneration: Long? = null
    if (record == null) {
        val startKey = "reading-start:$forID"
        val started = service.startReading(forID, mutationID(startKey))
        if (!isCurrentSession(session, accountID)) return null
        acceptedStartGeneration = acceptPersonalMutationBoundary()
        apply(started)
        completeMutation(startKey)
        record = started
    }
    val current = requireNotNull(record)
    val progressKey = "reading-progress:${current.id}:$page" +
        readAt?.let { ":${it.wireValue}:${it.precision.wireValue}" }.orEmpty()
    val updated = try {
        service.setPage(
            recordID = current.id,
            page = page,
            readAt = readAt,
            mutationID = mutationID(progressKey),
        )
    } catch (error: Throwable) {
        if (isCurrentSession(session, accountID)) {
            if (acceptedStartGeneration != null) {
                refreshClubProjectionsAfterLibraryMutation(current.book, acceptedStartGeneration)
            }
            settleFailedMutation(progressKey, error)
        }
        throw error
    }
    if (!isCurrentSession(session, accountID)) return null
    completeMutation(progressKey)
    val generation = acceptPersonalMutationBoundary()
    val applied = apply(updated)
    refreshClubProjectionsAfterLibraryMutation(updated.book, generation)
    return applied
}

suspend fun LibraryStore.startReading(forID: String): LibraryBook? {
    val service = service ?: return null
    val entry = book(forID) ?: return null
    val session = sessionGeneration
    val accountID = activeAccountID
    if (hasPendingCompletionCorrection(forID)) return correctMistakenCompletion(forID)
    val record = entry.record
    if (record?.status == ReadingStatus.paused) {
        val key = "reading-transition:${record.id}:${ReadingTransition.resume.rawValue}"
        val updated = service.transition(record.id, ReadingTransition.resume, mutationID(key))
        if (!isCurrentSession(session, accountID)) return null
        completeMutation(key)
        val generation = acceptPersonalMutationBoundary()
        val applied = apply(updated)
        refreshClubProjectionsAfterLibraryMutation(updated.book, generation)
        return applied
    }
    if (record?.status == ReadingStatus.reading) return entry
    val key = "reading-start:$forID:${record?.id ?: "new"}"
    val started = service.startReading(forID, mutationID(key))
    if (!isCurrentSession(session, accountID)) return null
    completeMutation(key)
    val generation = acceptPersonalMutationBoundary()
    val applied = apply(started)
    refreshClubProjectionsAfterLibraryMutation(started.book, generation)
    return applied
}

suspend fun LibraryStore.transition(
    forID: String,
    to: ReadingTransition,
): LibraryBook? {
    val service = service ?: return null
    val record = book(forID)?.record ?: return null
    val session = sessionGeneration
    val accountID = activeAccountID
    if (to == ReadingTransition.complete) service.prepareForReadingProgress()
    if (!isCurrentSession(session, accountID)) return null
    val key = "reading-transition:${record.id}:${to.rawValue}"
    val updated = try {
        service.transition(record.id, to, mutationID(key))
    } catch (error: Throwable) {
        if (isCurrentSession(session, accountID)) settleFailedMutation(key, error)
        throw error
    }
    if (!isCurrentSession(session, accountID)) return null
    completeMutation(key)
    val generation = acceptPersonalMutationBoundary()
    val applied = apply(updated, removingRecordID = record.id.takeIf { to == ReadingTransition.reset })
    refreshClubProjectionsAfterLibraryMutation(updated.book, generation)
    return applied
}

/** Corrects an accidental completion with a recoverable DELETE-then-create command pair. */
suspend fun LibraryStore.correctMistakenCompletion(forID: String): LibraryBook? {
    val service = service ?: return null
    val session = sessionGeneration
    val originalAccountID = activeAccountID
    val inMemory = pendingCompletionCorrections[forID]
    if (inMemory?.deletionCompleted == true) {
        val accountID = activeAccountID
        val intent = correctionReplacementIntent(forID, inMemory.oldRecordID)
        if (pendingMutationJournal?.isExpired(intent, accountID.orEmpty()) == true) {
            updateState { it.copy(mutationReconciliationRequired = true) }
            throw PendingMutationExpiredError(intent.operation, intent.target)
        }
        val mutationID = mutationID(intent)
        val started = service.startReading(forID, mutationID)
        if (!isCurrentSession(session, originalAccountID)) return null
        completeMutation(intent)
        pendingCompletionCorrections.remove(forID)
        val generation = acceptPersonalMutationBoundary()
        val applied = apply(started)
        refreshClubProjectionsAfterLibraryMutation(started.book, generation)
        return applied
    }

    val recovered = recoverableCompletionCorrection(forID)
    if (recovered != null) {
        val (correction, accountID) = recovered
        if (!correction.deletionCompleted) {
            val deletionIntent = correctionDeletionIntent(forID, correction.oldRecordID)
            val deletionID = mutationID(deletionIntent)
            try {
                service.deleteReadingRecord(correction.oldRecordID, deletionID)
            } catch (error: Throwable) {
                if (isCurrentSession(session, originalAccountID)) settleFailedMutation(deletionIntent, error)
                throw error
            }
            if (!isCurrentSession(session, originalAccountID)) return null
            val acceptedGeneration = acceptPersonalMutationBoundary()
            completeMutation(deletionIntent)
            removeReadingRecordLocally(forID, correction.oldRecordID)
            pendingCompletionCorrections[forID] = correction.copy(deletionCompleted = true)
            book(forID)?.let { refreshClubProjectionsAfterLibraryMutation(it.book, acceptedGeneration) }
        }
        val replacementIntent = correctionReplacementIntent(forID, correction.oldRecordID)
        val started = try {
            service.startReading(forID, mutationID(replacementIntent))
        } catch (error: Throwable) {
            if (isCurrentSession(session, originalAccountID)) settleFailedMutation(replacementIntent, error)
            throw error
        }
        if (!isCurrentSession(session, originalAccountID)) return null
        completeMutation(replacementIntent)
        pendingCompletionCorrections.remove(forID)
        val generation = acceptPersonalMutationBoundary()
        val applied = apply(started)
        refreshClubProjectionsAfterLibraryMutation(started.book, generation)
        return applied
    }

    val expired = activeAccountID?.let { pendingMutationJournal?.expiredIntents(it) }.orEmpty()
    if (expired.any {
            (it.operation == "reading.correction.start" && it.target == forID) ||
                (it.operation == "reading.correction.delete" && it.payload == forID)
        }) {
        updateState { it.copy(mutationReconciliationRequired = true) }
        throw PendingMutationExpiredError("reading.correction", forID)
    }
    val entry = book(forID) ?: return null
    val current = entry.record ?: return null
    if (current.status != ReadingStatus.completed) return entry

    val accountID = activeAccountID
    val deletionIntent = correctionDeletionIntent(forID, current.id)
    val replacementIntent = correctionReplacementIntent(forID, current.id)
    if (pendingMutationJournal?.isExpired(deletionIntent, accountID.orEmpty()) == true) {
        updateState { it.copy(mutationReconciliationRequired = true) }
        throw PendingMutationExpiredError(deletionIntent.operation, deletionIntent.target)
    }
    if (pendingMutationJournal?.isExpired(replacementIntent, accountID.orEmpty()) == true) {
        updateState { it.copy(mutationReconciliationRequired = true) }
        throw PendingMutationExpiredError(replacementIntent.operation, replacementIntent.target)
    }
    val deletionState = pendingMutationJournal?.latest(deletionIntent, accountID.orEmpty())
    val replacementState = pendingMutationJournal?.latest(replacementIntent, accountID.orEmpty())
    val replacementMutationID = mutationID(replacementIntent)
    val deletionMutationID = if (deletionState?.phase == PendingMutationPhase.Completed) {
        deletionState.mutationID
    } else {
        mutationID(deletionIntent)
    }
    val pending = LibraryStore.PendingCompletionCorrection(
        bookID = forID,
        oldRecordID = current.id,
        deletionMutationID = deletionMutationID,
        replacementMutationID = if (replacementState?.phase in setOf(PendingMutationPhase.Pending, PendingMutationPhase.Retryable)) {
            replacementState?.mutationID ?: replacementMutationID
        } else replacementMutationID,
        deletionCompleted = deletionState?.phase == PendingMutationPhase.Completed,
    )
    pendingCompletionCorrections[forID] = pending
    if (!pending.deletionCompleted) {
        service.deleteReadingRecord(pending.oldRecordID, pending.deletionMutationID)
        if (!isCurrentSession(session, originalAccountID)) return null
        val generation = acceptPersonalMutationBoundary()
        completeMutation(deletionIntent)
        pendingCompletionCorrections[forID] = pending.copy(deletionCompleted = true)
        removeReadingRecordLocally(forID, pending.oldRecordID)
        book(forID)?.let { refreshClubProjectionsAfterLibraryMutation(it.book, generation) }
    }
    val started = try {
        service.startReading(forID, pending.replacementMutationID)
    } catch (error: Throwable) {
        if (isCurrentSession(session, originalAccountID)) settleFailedMutation(replacementIntent, error)
        throw error
    }
    if (!isCurrentSession(session, originalAccountID)) return null
    completeMutation(replacementIntent)
    pendingCompletionCorrections.remove(forID)
    val generation = acceptPersonalMutationBoundary()
    val applied = apply(started)
    refreshClubProjectionsAfterLibraryMutation(started.book, generation)
    return applied
}
