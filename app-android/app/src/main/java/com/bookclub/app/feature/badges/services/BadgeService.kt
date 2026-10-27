package com.bookclub.app.feature.badges.services

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.executeDecoded
import com.bookclub.app.feature.badges.models.BadgeSeenReceipt
import com.bookclub.app.feature.badges.models.BadgesResponse
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

interface BadgesFetching {
    suspend fun getBadges(): BadgesResponse
    suspend fun markBadgeSeen(id: String, clientMutationID: String): BadgeSeenReceipt =
        throw BadgesServiceError.SeenAcknowledgementUnavailable
}

sealed class BadgesServiceError : Exception() {
    data object SeenAcknowledgementUnavailable : BadgesServiceError()
    data object InvalidSeenReceipt : BadgesServiceError()
}

class BadgeService(private val client: ApiClient) : BadgesFetching {
    override suspend fun getBadges(): BadgesResponse = client.executeDecoded(OperationId.GET_BADGES)

    override suspend fun markBadgeSeen(id: String, clientMutationID: String): BadgeSeenReceipt =
        client.executeDecoded(
            operation = OperationId.MARK_BADGE_SEEN,
            pathParameters = mapOf("badgeId" to id),
            jsonBody = buildJsonObject { put("clientMutationId", clientMutationID) }.toString(),
        )
}
