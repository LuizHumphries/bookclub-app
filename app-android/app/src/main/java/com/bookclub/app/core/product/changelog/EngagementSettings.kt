package com.bookclub.app.core.product.changelog

import kotlinx.serialization.Serializable

@Serializable
data class EngagementSettings(
    val timeZone: String = "UTC",
    val streakReminderEnabled: Boolean = true,
    val streakReminderLocalHour: Int = 20,
    val newClubBookNotificationsEnabled: Boolean = true,
    val milestoneNotificationEnabled: Boolean = true,
    val lastPresentedChangelogSequence: Int = 0,
)
