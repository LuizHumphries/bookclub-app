package com.bookclub.app.feature.library.store

import com.bookclub.app.feature.library.models.BookReviewError
import com.bookclub.app.feature.library.models.parseLibraryInstant
import com.bookclub.app.feature.userbook.models.APIProgressHistory
import com.bookclub.app.feature.userbook.models.APIReadingRecord
import com.bookclub.app.core.settings.ProgressHistorySort
import java.time.Instant
import com.bookclub.app.feature.userbook.services.confirmImportedReadingRecord
import com.bookclub.app.feature.userbook.services.deleteReadingRecord
import com.bookclub.app.feature.userbook.services.progressHistory
import com.bookclub.app.feature.userbook.services.removeFromLibrary

suspend fun LibraryStore.progressHistory(
    recordID: String,
    order: ProgressHistorySort,
    page: Int,
): APIProgressHistory {
    val service = service ?: return APIProgressHistory(progressEntries = emptyList(), hasMoreProgress = false)
    val session = sessionGeneration
    val accountID = activeAccountID
    val result = service.progressHistory(recordID, order, page)
    return if (isCurrentSession(session, accountID)) result
    else APIProgressHistory(progressEntries = emptyList(), hasMoreProgress = false)
}

suspend fun LibraryStore.remove(forID: String) {
    val service = service ?: return
    val removedBook = book(forID)?.book
    val session = sessionGeneration
    val accountID = activeAccountID
    val key = "user-book-delete:$forID"
    try {
        service.removeFromLibrary(forID, mutationID(key))
    } catch (error: Throwable) {
        if (isCurrentSession(session, accountID)) settleFailedMutation(key, error)
        throw error
    }
    if (!isCurrentSession(session, accountID)) return
    completeMutation(key)
    val generation = acceptPersonalMutationBoundary()
    updateState { state -> state.copy(books = state.books.filterNot { it.id == forID }) }
    removedBook?.let { refreshClubProjectionsAfterLibraryMutation(it, generation) }
}

suspend fun LibraryStore.deleteReadingRecord(recordID: String) {
    val service = service ?: return
    val entry = books.firstOrNull { it.record?.id == recordID || it.history.any { row -> row.id == recordID } } ?: return
    val session = sessionGeneration
    val accountID = activeAccountID
    val key = "reading-delete:$recordID"
    try {
        service.deleteReadingRecord(recordID, mutationID(key))
    } catch (error: Throwable) {
        if (isCurrentSession(session, accountID)) settleFailedMutation(key, error)
        throw error
    }
    if (!isCurrentSession(session, accountID)) return
    completeMutation(key)
    val generation = acceptPersonalMutationBoundary()
    updateState { state ->
        state.copy(books = state.books.map { current ->
            if (current.id != entry.id) current else {
                val history = current.history.filterNot { it.id == recordID }
                val latest = if (current.record?.id == recordID) {
                    history.maxByOrNull { parseLibraryInstant(it.updatedAt) ?: Instant.MIN }
                } else current.record
                current.copy(record = latest, history = history)
            }
        })
    }
    refreshClubProjectionsAfterLibraryMutation(entry.book, generation)
}

suspend fun LibraryStore.confirmImportedReadingRecord(recordID: String) {
    val service = service ?: return
    val entry = books.firstOrNull { it.record?.id == recordID || it.history.any { row -> row.id == recordID } } ?: return
    val session = sessionGeneration
    val accountID = activeAccountID
    val key = "reading-confirm-import:$recordID"
    val updated = try {
        service.confirmImportedReadingRecord(recordID, mutationID(key))
    } catch (error: Throwable) {
        if (isCurrentSession(session, accountID)) settleFailedMutation(key, error)
        throw error
    }
    if (!isCurrentSession(session, accountID)) return
    completeMutation(key)
    val generation = acceptPersonalMutationBoundary()
    apply(updated)
    refreshClubProjectionsAfterLibraryMutation(entry.book, generation)
}

/** Installs a service response and discards the selected pass without losing older history. */
fun LibraryStore.removeReadingRecordLocally(bookID: String, recordID: String) {
    updateState { state ->
        state.copy(books = state.books.map { current ->
            if (current.id != bookID) return@map current
            val history = current.history.filterNot { it.id == recordID }
            current.copy(
                record = if (current.record?.id == recordID) {
                    history.maxByOrNull { parseLibraryInstant(it.updatedAt) ?: Instant.MIN }
                } else current.record,
                history = history,
            )
        })
    }
}

suspend fun LibraryStore.deleteReview(annotationID: String, forID: String, expectedReviewID: String) {
    if (annotationID != expectedReviewID) throw BookReviewError.NotesChanged
    deleteReview(annotationID, forID)
}
