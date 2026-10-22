package com.bookclub.app.core.product.badges

import com.bookclub.app.core.settings.EngagementSettings
import com.bookclub.app.core.product.ProductRepository.Companion.mutationId
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.streak.*

interface BadgesApi {
    suspend fun getBadges(): BadgesResponse

    suspend fun getReadingStats(): ReadingStats

    /** Days with activity in [from, to] (inclusive, at most 62 days), in the reader's timezone. */
    suspend fun getReadingCalendar(from: java.time.LocalDate, to: java.time.LocalDate): ReadingCalendar

    suspend fun getEngagementSettings(): EngagementSettings

    suspend fun updateEngagementSettings(
        timeZone: String? = null,
        streakReminderEnabled: Boolean? = null,
        streakReminderLocalHour: Int? = null,
        newClubBookNotificationsEnabled: Boolean? = null,
        milestoneNotificationEnabled: Boolean? = null,
        lastPresentedChangelogSequence: Int? = null,
        mutationId: String = mutationId(),
    ): EngagementSettings

    suspend fun markBadgeSeen(badgeId: String, mutationId: String): BadgeSeenReceipt
}
