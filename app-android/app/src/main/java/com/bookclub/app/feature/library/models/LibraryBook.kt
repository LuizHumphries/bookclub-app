package com.bookclub.app.feature.library.models

import com.bookclub.app.feature.userbook.models.APIBook
import com.bookclub.app.feature.userbook.models.APIReadingRecord
import com.bookclub.app.feature.userbook.models.ReadingStatus
import com.bookclub.app.feature.userbook.models.APIUserBookAnnotation
import com.bookclub.app.feature.userbook.models.APIUserBook
import com.bookclub.app.feature.userbook.models.UserBookAnnotationKind
import java.time.Instant

data class LibraryBook(
    val userBook: APIUserBook,
    val record: APIReadingRecord?,
    val history: List<APIReadingRecord> = emptyList(),
) {
    val noteAnnotations: List<APIUserBookAnnotation> get() = userBook.annotations.orEmpty()
    /** The reader's single Review for this book, if any. */
    val reviewAnnotation: APIUserBookAnnotation? get() = noteAnnotations.firstOrNull { it.kind == UserBookAnnotationKind.REVIEW }
    val notesLoaded: Boolean get() = userBook.annotations != null
    val id: String get() = userBook.id
    val book: APIBook get() = userBook.book
    val title: String get() = book.title
    val author: String get() = book.authorLine
    val coverURL: String? get() = book.coverURL
    val rating: Double? get() = userBook.rating
    val status: ReadingStatus? get() = record?.status
    val currentPage: Long get() = record?.currentPage ?: 0L
    val pageCount: Long get() = record?.pageCount ?: book.pageCount.toLong()
    val fraction: Float
        get() = if (pageCount <= 0L) 0f else (currentPage.toDouble() / pageCount.toDouble()).toFloat().coerceIn(0f, 1f)
    val isWantToRead: Boolean get() = record == null
    val hasStarted: Boolean get() = record != null
    val isFinished: Boolean get() = status == ReadingStatus.completed
    val isOpen: Boolean get() = status == null || status in setOf(ReadingStatus.reading, ReadingStatus.paused, ReadingStatus.unknown)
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
        get() = if (status == ReadingStatus.completed) {
            record?.completedAt?.let(::parseLibraryInstant)
        } else {
            parseLibraryInstant(userBook.createdAt)
        }
    val previousReadings: List<APIReadingRecord>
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
