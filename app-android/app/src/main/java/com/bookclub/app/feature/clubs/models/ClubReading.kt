package com.bookclub.app.feature.clubs.models

import com.bookclub.app.feature.library.models.BookSummary
import com.bookclub.app.feature.userbook.models.APIBook

class ClubReading(
    val book: BookSummary,
    val targetPage: Long,
    val readerPage: Long,
    readerCount: Int = 1,
) {
    val readerCount: Int = readerCount.coerceAtLeast(1)
    val fraction: Double get() = if (targetPage > 0) (readerPage.toDouble() / targetPage).coerceIn(0.0, 1.0) else 0.0
    val isOnPace: Boolean get() = readerPage >= targetPage
    override fun equals(other: Any?): Boolean = other is ClubReading && other.book == book && other.targetPage == targetPage && other.readerPage == readerPage && other.readerCount == readerCount
    override fun hashCode(): Int = listOf(book, targetPage, readerPage, readerCount).hashCode()

}

data class ClubBookConnection(val bookID: String, val externalID: String?, val hasViewerReading: Boolean) {
    fun matches(book: APIBook): Boolean = bookID == book.id ||
        (!externalID.isNullOrEmpty() && externalID == book.externalId)
}

data class ClubBookAudienceOption(val clubID: String, val clubName: String, val clubBookID: String, val bookID: String) {
    val id: String get() = clubBookID
}
