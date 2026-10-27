package com.bookclub.app.feature.library.store

import com.bookclub.app.feature.clubs.detail.models.ClubSummaryFetch
import com.bookclub.app.feature.clubs.models.ClubSummary
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.userbook.models.APIReadingRecord
import com.bookclub.app.feature.userbook.models.APIUserBook
import com.bookclub.app.feature.clubs.services.storeSnapshots
import com.bookclub.app.feature.clubs.services.fetchClubSummaries
import com.bookclub.app.core.auth.pendingmutations.PendingMutationIntentDescriptor
import com.bookclub.app.core.auth.pendingmutations.PendingMutationPhase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.supervisorScope
import com.bookclub.app.feature.userbook.services.listReadingRecords
import com.bookclub.app.feature.userbook.services.listUserBooks

/** Loads once per session; concurrent callers share the same request. */
suspend fun LibraryStore.loadIfNeeded() {
    if (hasLoaded) return
    val inFlight = loadTask
    if (inFlight != null) {
        inFlight.await()
        return
    }
    val task = scope.async { reload() }
    loadTask = task
    try {
        task.await()
    } finally {
        if (loadTask === task) loadTask = null
    }
}

/** Loads books, records, and Clubs together while allowing each successful domain to publish. */
suspend fun LibraryStore.reload(): Boolean {
    val service = service ?: return false
    val generation = beginReload()
    updateState { it.copy(isLoading = true, isInitialLoad = !hasLoaded) }

    try {
        var userBooks: List<APIUserBook>? = null
        var records: List<APIReadingRecord>? = null
        var fetchedClubs: ClubSummaryFetch? = null
        var failed = false
        var cancelled = false

        supervisorScope {
            val userBooksTask = async { service.listUserBooks() }
            val recordsTask = async { service.listReadingRecords() }
            val clubsTask = async { clubService?.fetchClubSummaries() }
            try { userBooks = userBooksTask.await() } catch (_: CancellationException) { cancelled = true } catch (_: Throwable) { failed = true }
            try { records = recordsTask.await() } catch (_: CancellationException) { cancelled = true } catch (_: Throwable) { failed = true }
            try { fetchedClubs = clubsTask.await() } catch (_: CancellationException) { cancelled = true } catch (_: Throwable) { failed = true }
        }
        if (cancelled || generation != reloadGeneration) return false

        if (userBooks != null && records != null) {
            val currentByID = books.associateBy(LibraryBook::id)
            val merged = userBooks.orEmpty().map { fresh ->
                val old = currentByID[fresh.id]?.userBook
                val preserved = if (fresh.annotations == null && old?.annotations != null) {
                    fresh.copy(annotations = old.annotations, notes = old.notes)
                } else fresh
                preserved
            }
            updateState { state -> state.copy(books = LibraryStore.join(merged, records.orEmpty())) }
        }
        fetchedClubs?.let { fetched -> applyClubSnapshot(fetched.summaries, fetched.snapshots, generation) }
        hasLoaded = hasLoaded || !failed
        if (!failed) initialLoadRecoveryPending = false
        updateState { state ->
            state.copy(
                loadFailed = failed,
                isInitialLoad = service != null && !hasLoaded && !failed,
            )
        }
        return !failed
    } finally {
        if (generation == reloadGeneration) updateState { it.copy(isLoading = false) }
    }
}

/** A Club-only refresh deliberately preserves its last known projection on failure. */
suspend fun LibraryStore.reloadClubs(): Boolean {
    val service = clubService ?: return false
    val generation = beginReload()
    updateState { it.copy(isLoading = true) }
    return try {
        val fetched = service.fetchClubSummaries()
        if (generation == reloadGeneration) applyClubSnapshot(fetched.summaries, fetched.snapshots, generation)
        true
    } catch (_: CancellationException) {
        false
    } catch (_: Throwable) {
        false
    } finally {
        if (generation == reloadGeneration) updateState { it.copy(isLoading = false) }
    }
}

/**
 * Reconciles expired mutation attempts against the complete authenticated projection.
 * Journal entries are retired only after books, reading records, and Club summaries all
 * refresh successfully, preserving correction IDs until server state has been observed.
 */
suspend fun LibraryStore.reconcileExpiredMutations(): Boolean {
    val accountID = activeAccountID?.takeIf(String::isNotEmpty) ?: return false
    if (!reload() || accountID != activeAccountID) return false

    val journal = pendingMutationJournal
    val expired = journal?.expiredIntents(accountID).orEmpty()
    val all = journal?.allIntents(accountID).orEmpty()
    val retiredMutationIDs = mutableSetOf<String>()

    // A correction delete that is absent after the authoritative reload has no remaining
    // destructive work to replay. Complete that phase and keep only a replacement that
    // still needs the user's explicit Undo action.
    val latestCorrections = all.asSequence()
        .filter {
            it.operation in setOf("reading.correction.start", "reading.correction.create") &&
                it.payload != null
        }
        .groupBy { it.target }
        .values
        .mapNotNull { attempts -> attempts.lastOrNull() }
    latestCorrections.forEach { replacement ->
        if (replacement.phase !in setOf(
                PendingMutationPhase.Pending,
                PendingMutationPhase.Retryable,
                PendingMutationPhase.Expired,
            )) return@forEach
        val oldRecordID = replacement.payload ?: return@forEach
        val deletion = all.lastOrNull {
            it.operation == "reading.correction.delete" &&
                it.target == oldRecordID &&
                it.payload == replacement.target
        } ?: return@forEach
        val currentBook = book(replacement.target) ?: return@forEach
        if (currentBook.history.any { it.id == oldRecordID } || currentBook.record?.id == oldRecordID) {
            return@forEach
        }

        journal?.mark(
            mutationID = deletion.mutationID,
            intent = correctionDeletionIntent(replacement.target, oldRecordID),
            accountID = accountID,
            phase = PendingMutationPhase.Completed,
        )
        retiredMutationIDs += deletion.mutationID

        val currentRecord = currentBook.record
        if (currentRecord != null && currentRecord.id != oldRecordID && currentRecord.status in setOf(
                com.bookclub.app.feature.userbook.models.ReadingStatus.reading,
                com.bookclub.app.feature.userbook.models.ReadingStatus.paused,
                com.bookclub.app.feature.userbook.models.ReadingStatus.unknown,
            )
        ) {
            journal?.mark(
                mutationID = replacement.mutationID,
                intent = correctionReplacementIntent(replacement.target, oldRecordID),
                accountID = accountID,
                phase = PendingMutationPhase.Completed,
            )
            retiredMutationIDs += replacement.mutationID
            pendingCompletionCorrections.remove(replacement.target)
        }
    }

    expired.forEach { recovery ->
        val absentCorrectionDeletion = recovery.operation == "reading.correction.delete" &&
            recovery.payload?.let { book(it) }?.let { currentBook ->
                currentBook.history.none { it.id == recovery.target } && currentBook.record?.id != recovery.target
            } == true
        if (absentCorrectionDeletion) return@forEach

        journal?.retireExpired(
            intent = PendingMutationIntentDescriptor(
                operation = recovery.operation,
                target = recovery.target,
                payload = recovery.payload,
            ),
            accountID = accountID,
        )
        retiredMutationIDs += recovery.mutationID
    }

    // Keep non-expired IDs whose requests may still complete while reconciliation runs.
    // Dropping them would prevent an accepted response from marking its journal entry done.
    pendingMutationIDs.entries.removeAll { (_, mutationID) -> mutationID in retiredMutationIDs }
    updateState { it.copy(mutationReconciliationRequired = false) }
    return true
}

