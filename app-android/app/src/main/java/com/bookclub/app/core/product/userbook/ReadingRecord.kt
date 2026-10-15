package com.bookclub.app.core.product.userbook

import com.bookclub.app.core.product.catalog.CatalogBook
import com.bookclub.app.core.product.streak.ActivityDayReason
import kotlinx.serialization.Serializable

@Serializable
data class ReadingRecord(
    val id: String,
    val userBookId: String,
    private val status: String = "unknown",
    val currentPage: Int = 0,
    val totalPagesSnapshot: Int = 0,
    val startedAt: String? = null,
    val pausedAt: String? = null,
    val completedAt: String? = null,
    val abandonedAt: String? = null,
    val declaredCompletionDate: String? = null,
    val declaredCompletionDatePrecision: String = "day",
    val entryMode: String? = null,
    val origin: String? = null,
    val confirmationPending: Boolean = false,
    val createdAt: String = "",
    val updatedAt: String = "",
    val book: CatalogBook,
    /** Only the progress response carries the activity-day verdict; other record payloads omit it. */
    val activityDayCounted: Boolean? = null,
    private val activityDayReason: String? = null,
) {
    val readingStatus: ReadingStatus get() = ReadingStatus.fromWire(status)
    val pageCount: Int get() = totalPagesSnapshot.takeIf { it > 0 } ?: book.pageCount
    /** The API's verdict on a claimed past day; null when the response did not carry one. */
    val activityDayVerdict: ActivityDayReason? get() = activityDayReason?.let(ActivityDayReason::fromWire)
}
