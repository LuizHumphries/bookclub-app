package com.bookclub.app.feature.library.store

import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.detail.models.ClubSummaryFetch
import com.bookclub.app.feature.clubs.services.fetchClubSummaries
import com.bookclub.app.feature.clubs.services.loadedSnapshotIDs
import com.bookclub.app.feature.clubs.services.refreshSnapshot
import com.bookclub.app.feature.clubs.services.snapshot
import com.bookclub.app.feature.userbook.models.APIBook
import com.bookclub.app.feature.userbook.models.APIReadingRecord
import com.bookclub.app.feature.userbook.models.APIUserBook
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import com.bookclub.app.feature.userbook.services.listReadingRecords
import com.bookclub.app.feature.userbook.services.listUserBooks

/** Refreshes cached Club summaries and the detail projections containing this book. */
suspend fun LibraryStore.refreshClubProjectionsAfterLibraryMutation(book: APIBook, generation: Long) {
    val clubService = clubService
    if (clubService == null) {
        publishClubDataRefresh(emptySet(), emptySet(), null)
        recoverInitialPersonalCollectionIfNeeded()
        return
    }
    val accountID = activeAccountID
    val session = sessionGeneration
    val loadedIDs = clubService.loadedSnapshotIDs(book)
    val clubGeneration = beginClubDataRefresh(loadedIDs)

    var listResult: ClubSummaryFetch? = null
    var listFailed = false
    var listCancelled = false
    val snapshots = mutableMapOf<String, ClubSnapshot>()
    val failedIDs = mutableSetOf<String>()
    val cancelled = mutableSetOf<String>()
    coroutineScope {
        val listTask = async {
            try {
                clubService.fetchClubSummaries()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Throwable) {
                null
            }
        }
        val details = loadedIDs.associateWith { clubID ->
            async {
                try {
                    clubService.refreshSnapshot(clubID, force = true)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Throwable) {
                    null
                }
            }
        }
        try {
            listResult = listTask.await()
            listFailed = listResult == null
        } catch (_: CancellationException) {
            listCancelled = true
        }
        details.forEach { (clubID, task) ->
            try {
                val snapshot = task.await()
                if (snapshot == null) failedIDs += clubID else snapshots[clubID] = snapshot
            } catch (_: CancellationException) {
                cancelled += clubID
            }
        }
    }
    if (!isCurrentSession(session, accountID) || listCancelled || cancelled.isNotEmpty()) {
        recoverInitialPersonalCollectionIfNeeded()
        return
    }
    if (generation == reloadGeneration && !listFailed) {
        val listSummaries = listResult?.summaries.orEmpty()
        val fetchedSnapshots = listResult?.snapshots.orEmpty()
        applyClubSnapshot(listSummaries, fetchedSnapshots, generation)
        val summaryByID = snapshots.values.associate { it.club.id to it.summary }
        updateState { current ->
            current.copy(clubs = current.clubs.map { summaryByID[it.id] ?: it })
        }
    }
    val signalIDs = loadedIDs.filter { id -> id !in clubRemovalTombstones && clubService.snapshot(id) != null }
    publishClubDataRefresh(signalIDs.toSet(), failedIDs, clubGeneration)
    recoverInitialPersonalCollectionIfNeeded()
}

private suspend fun LibraryStore.recoverInitialPersonalCollectionIfNeeded() {
    if (!initialLoadRecoveryPending || hasLoaded || service == null) return
    initialLoadRecoveryPending = false
    val generation = beginReload()
    updateState { it.copy(isLoading = true) }
    var userBooks: List<APIUserBook>? = null
    var records: List<APIReadingRecord>? = null
    var failed = false
    try {
        coroutineScope {
            val users = async { service.listUserBooks() }
            val reading = async { service.listReadingRecords() }
            try { userBooks = users.await() } catch (_: Throwable) { failed = true }
            try { records = reading.await() } catch (_: Throwable) { failed = true }
        }
    } catch (_: CancellationException) {
        return
    }
    if (generation != reloadGeneration) return
    if (userBooks != null && records != null) {
        val currentByID = books.associateBy { it.id }
        val merged = userBooks.orEmpty().map { fresh ->
            val previous = currentByID[fresh.id]?.userBook
            if (fresh.annotations == null && previous?.annotations != null) {
                fresh.copy(annotations = previous.annotations, notes = previous.notes)
            } else fresh
        }
        updateState { it.copy(books = LibraryStore.join(merged, records.orEmpty())) }
    }
    hasLoaded = hasLoaded || !failed
    updateState { it.copy(isLoading = false, loadFailed = failed, isInitialLoad = !hasLoaded && !failed) }
}
