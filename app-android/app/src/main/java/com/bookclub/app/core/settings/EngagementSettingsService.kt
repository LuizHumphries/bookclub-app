package com.bookclub.app.core.settings

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.executeDecoded
import java.util.UUID
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Account-wide engagement settings transport, independent of notification permission. */
class EngagementSettingsService(private val client: ApiClient) {
    suspend fun get(): EngagementSettings = client.executeDecoded(OperationId.GET_ENGAGEMENT_SETTINGS)

    suspend fun updatePreferences(settings: EngagementSettings, mutationID: String = UUID.randomUUID().toString()): EngagementSettings =
        client.executeDecoded(OperationId.UPDATE_ENGAGEMENT_SETTINGS, jsonBody = buildJsonObject {
            put("streakReminderEnabled", settings.streakReminderEnabled)
            put("streakReminderLocalHour", settings.streakReminderLocalHour)
            put("newClubBookNotificationsEnabled", settings.newClubBookNotificationsEnabled)
            put("milestoneNotificationEnabled", settings.milestoneNotificationEnabled)
            put("lastPresentedChangelogSequence", settings.lastPresentedChangelogSequence)
            put("clientMutationId", mutationID)
        }.toString())

    suspend fun updateTimeZone(timeZone: String, mutationID: String = UUID.randomUUID().toString()): EngagementSettings =
        client.executeDecoded(OperationId.UPDATE_ENGAGEMENT_SETTINGS, jsonBody = buildJsonObject {
            put("timeZone", timeZone); put("clientMutationId", mutationID)
        }.toString())

    suspend fun updateChangelogSequence(sequence: Int, mutationID: String = UUID.randomUUID().toString()): EngagementSettings =
        client.executeDecoded(OperationId.UPDATE_ENGAGEMENT_SETTINGS, jsonBody = buildJsonObject {
            put("lastPresentedChangelogSequence", sequence); put("clientMutationId", mutationID)
        }.toString())
}
