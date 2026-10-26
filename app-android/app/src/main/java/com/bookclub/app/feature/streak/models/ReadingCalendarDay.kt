package com.bookclub.app.feature.streak.models

import kotlinx.serialization.Serializable

@Serializable
data class ReadingCalendarDay(val date: String, val books: List<ReadingCalendarBook>, val moreCount: Int, val pagesAdvanced: Long) {
    val bookCount: Int get() = maxOf(books.size + moreCount, 1)
}
