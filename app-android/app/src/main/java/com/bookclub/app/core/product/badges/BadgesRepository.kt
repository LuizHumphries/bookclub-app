package com.bookclub.app.core.product.badges

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.executeDecoded
import com.bookclub.app.core.product.ProductRepository.Companion.mutationId
import com.bookclub.app.core.product.catalog.*
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.mutationBody
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.userbook.*
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import com.bookclub.app.core.settings.EngagementSettings

internal class BadgesRepository(
    private val client: ApiClient,
) : BadgesApi {
    override suspend fun getEngagementSettings(): EngagementSettings =
        client.executeDecoded(OperationId.GET_ENGAGEMENT_SETTINGS)

    override suspend fun updateEngagementSettings(
        timeZone: String?,
        streakReminderEnabled: Boolean?,
        streakReminderLocalHour: Int?,
        newClubBookNotificationsEnabled: Boolean?,
        milestoneNotificationEnabled: Boolean?,
        lastPresentedChangelogSequence: Int?,
        mutationId: String,
    ): EngagementSettings = client.executeDecoded(
        operation = OperationId.UPDATE_ENGAGEMENT_SETTINGS,
        jsonBody = buildJsonObject {
            timeZone?.let { put("timeZone", it) }
            streakReminderEnabled?.let { put("streakReminderEnabled", it) }
            streakReminderLocalHour?.let { put("streakReminderLocalHour", it) }
            newClubBookNotificationsEnabled?.let { put("newClubBookNotificationsEnabled", it) }
            milestoneNotificationEnabled?.let { put("milestoneNotificationEnabled", it) }
            lastPresentedChangelogSequence?.let { put("lastPresentedChangelogSequence", it) }
            put("clientMutationId", mutationId)
        }.toString(),
    )

}
