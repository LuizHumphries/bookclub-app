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
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.streak.*
import com.bookclub.app.core.product.userbook.*
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import com.bookclub.app.core.settings.EngagementSettings

internal class BadgesRepository(
    private val client: ApiClient,
) : BadgesApi {
    override suspend fun getBadges(): BadgesResponse = client.executeDecoded(OperationId.GET_BADGES)

    override suspend fun getReadingStats(): ReadingStats = client.executeDecoded(OperationId.GET_READING_STATS)

    /** Days with activity in [from, to] (inclusive, at most 62 days), in the reader's timezone. */
    override suspend fun getReadingCalendar(from: java.time.LocalDate, to: java.time.LocalDate): ReadingCalendar =
        client.executeDecoded(
            OperationId.GET_READING_CALENDAR,
            queryParameters = listOf("from" to from.toString(), "to" to to.toString()),
        )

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

    override suspend fun markBadgeSeen(badgeId: String, mutationId: String): BadgeSeenReceipt =
        client.executeDecoded(
            operation = OperationId.MARK_BADGE_SEEN,
            pathParameters = mapOf("badgeId" to badgeId),
            jsonBody = mutationBody(mutationId),
        )
}
