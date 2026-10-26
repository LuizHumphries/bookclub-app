package com.bookclub.app.feature.userbook.models

import com.bookclub.app.feature.streak.daylog.ActivityDayReason
import kotlinx.serialization.Serializable

@Serializable
data class APIReadingRecord(
    val id: String,
    val userBookId: String,
    val entryMode: String = "direct",
    val origin: String = "direct",
    val status: ReadingStatus,
    val currentPage: Long = 0L,
    val totalPagesSnapshot: Long = 0L,
    val startedAt: String? = null,
    val pausedAt: String? = null,
    val completedAt: String? = null,
    val abandonedAt: String? = null,
    val declaredCompletionDate: String? = null,
    val confirmationPending: Boolean = false,
    val createdAt: String? = null,
    val updatedAt: String = "",
    val book: APIBook,
    /** Only the progress response carries the activity-day verdict; other record payloads omit it. */
    val activityDayCounted: Boolean? = null,
    val activityDayReason: ActivityDayReason? = null,
) {
    val pageCount: Long get() = totalPagesSnapshot.takeIf { it > 0L } ?: book.pageCount.toLong()
}
