package com.bookclub.app.core.product.streak

import kotlinx.serialization.Serializable

@Serializable
data class ReadingCalendarBook(
    val bookId: String,
    val title: String,
    val coverUrl: String? = null,
) {
    val normalizedCoverUrl: String? get() = coverUrl?.replaceFirst("http://", "https://")
}

/** One reading-activity day: up to three books plus the count of further books. */
@Serializable
data class ReadingCalendarDay(
    val date: String,
    val books: List<ReadingCalendarBook> = emptyList(),
    val moreCount: Int = 0,
    /** Pages advanced that day (API `pagesAdvanced`, required, >= 0). */
    val pagesAdvanced: Int,
) {
    /** Every book that advanced that day, including those the API trimmed from `books`; an activity day is never empty (iOS parity). */
    val bookCount: Int get() = maxOf(books.size + moreCount, 1)
}

@Serializable
data class ReadingCalendar(val days: List<ReadingCalendarDay> = emptyList())
