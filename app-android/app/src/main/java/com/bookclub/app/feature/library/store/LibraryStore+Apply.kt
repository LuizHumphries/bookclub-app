package com.bookclub.app.feature.library.store

import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.userbook.models.APIReadingRecord
import com.bookclub.app.feature.userbook.models.APIUserBook
import com.bookclub.app.feature.userbook.models.APIUserBookAnnotation

/** Applies authoritative API responses to the one session-owned Library projection. */
fun LibraryStore.apply(record: APIReadingRecord, removingRecordID: String? = null): LibraryBook? {
    var applied: LibraryBook? = null
    updateState { state ->
        val index = state.books.indexOfFirst { it.id == record.userBookId }
        if (index < 0) return@updateState state
        val updated = state.books[index].let { book ->
            val history = (book.history.filterNot { it.id == record.id || it.id == removingRecordID } + record)
            book.copy(record = record, history = history)
        }
        applied = updated
        state.copy(books = listOf(updated) + state.books.filterNot { it.id == record.userBookId })
    }
    return applied
}

fun LibraryStore.apply(userBook: APIUserBook): LibraryBook? {
    var applied: LibraryBook? = null
    updateState { state ->
        val updated = state.books.map { book ->
            if (book.id != userBook.id) return@map book
            val accepted = userBook.copy(
                annotations = userBook.annotations ?: book.userBook.annotations,
                notes = userBook.notes ?: book.userBook.notes,
            )
            book.copy(userBook = accepted).also { applied = it }
        }
        state.copy(books = updated)
    }
    return applied
}

fun LibraryStore.apply(annotations: List<APIUserBookAnnotation>, forID: String): LibraryBook? {
    var applied: LibraryBook? = null
    updateState { state ->
        val books = state.books.map { book ->
            if (book.id != forID) return@map book
            book.copy(userBook = book.userBook.copy(annotations = annotations))
                .also { applied = it }
        }
        state.copy(books = books)
    }
    return applied
}

fun LibraryStore.apply(annotation: APIUserBookAnnotation, forID: String): LibraryBook? {
    val current = book(forID) ?: return null
    val annotations = (current.noteAnnotations.filterNot { it.annotationId == annotation.annotationId } + annotation)
        .sortedByDescending { it.createdAt }
    return apply(annotations, forID)
}

/** A touched book goes to the front without reordering every visible row. */
internal fun LibraryStore.promote(id: String) {
    updateState { state ->
        val index = state.books.indexOfFirst { it.id == id }
        if (index <= 0) state else state.copy(books = listOf(state.books[index]) + state.books.filterNot { it.id == id })
    }
}
