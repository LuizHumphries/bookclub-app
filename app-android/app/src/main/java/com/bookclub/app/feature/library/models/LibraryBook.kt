package com.bookclub.app.feature.library.models

import com.bookclub.app.core.product.catalog.CatalogBook
import com.bookclub.app.core.product.library.LibraryCategoryOption
import com.bookclub.app.core.product.userbook.ReadingRecord
import com.bookclub.app.core.product.userbook.ReadingStatus
import com.bookclub.app.core.product.userbook.UserBookAnnotation
import com.bookclub.app.core.product.userbook.noteTexts
import com.bookclub.app.feature.userbook.models.APIUserBook
import java.time.Instant

data class LibraryBook(
    val userBook: APIUserBook,
    val record: ReadingRecord?,
    val history: List<ReadingRecord>,
    val notesLoadFailed: Boolean = false,
) {
    val noteAnnotations: List<UserBookAnnotation> get() = userBook.annotations.orEmpty()
    /** The reader's single review for this book, if any; excluded from [notes]. */
    val reviewAnnotation: UserBookAnnotation? get() = noteAnnotations.firstOrNull { it.isReview }
    val notes: List<String> get() = userBook.annotations?.noteTexts() ?: userBook.notes.orEmpty()
    val notesLoaded: Boolean get() = userBook.annotations != null || userBook.notes != null
    val id: String get() = userBook.id
    val book: CatalogBook get() = userBook.book
    val status: ReadingStatus? get() = record?.readingStatus
    val currentPage: Int get() = record?.currentPage ?: 0
    val pageCount: Int get() = record?.pageCount ?: book.pageCount
    val fraction: Float
        get() = if (pageCount <= 0) 0f else (currentPage.toFloat() / pageCount.toFloat()).coerceIn(0f, 1f)
    val isWantToRead: Boolean get() = record == null
    val isFinished: Boolean get() = status == ReadingStatus.Completed
    val isOpen: Boolean get() = status == null || status in setOf(ReadingStatus.Reading, ReadingStatus.Paused, ReadingStatus.Unknown)
    val categoryKeys: Set<String>
        get() = book.categories.mapNotNull { it.trim().takeIf(String::isNotEmpty)?.let(::normalizeLibraryKey) }.toSet()
    /**
     * The filter's genre list for this book. The key stays the normalized English subject
     * the API sent, because it is what a saved filter and a book's own categories are
     * matched on; only the label is localized.
     */
    fun categoryOptions(localizedLabel: (String) -> String): List<LibraryCategoryOption> =
        book.categories
            .map(String::trim)
            .filter(String::isNotEmpty)
            .groupBy(::normalizeLibraryKey)
            .mapNotNull { (key, values) ->
                values.minOrNull()?.let { LibraryCategoryOption(key, localizedLabel(it)) }
            }
            .sortedWith(compareBy<LibraryCategoryOption> { it.label }.thenBy { it.key })
    val selectedLibraryDate: Instant?
        get() = if (status == ReadingStatus.Completed) {
            record?.completedAt?.let(::parseLibraryInstant)
        } else {
            parseLibraryInstant(userBook.createdAt)
        }
    val previousReadings: List<ReadingRecord>
        get() = history
            .filterNot { it.id == record?.id }
            .sortedByDescending { record ->
                runCatching { Instant.parse(record.updatedAt) }.getOrNull() ?: Instant.MIN
            }
    val lastActivity: Instant?
        get() = (listOf(userBook.updatedAt) + history.map { it.updatedAt } + listOfNotNull(record?.updatedAt))
            .mapNotNull(::parseLibraryInstant)
            .maxOrNull()
}
