package com.bookclub.app.core.product.badges

import com.bookclub.app.core.product.ProductRepository.Companion.mutationId
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.core.settings.EngagementSettings

interface BadgesApi {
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

}
