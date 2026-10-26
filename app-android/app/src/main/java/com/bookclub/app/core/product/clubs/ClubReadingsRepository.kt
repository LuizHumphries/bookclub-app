package com.bookclub.app.core.product.clubs

import com.bookclub.app.feature.badges.models.*

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.executeDecoded
import com.bookclub.app.core.product.ProductRepository.Companion.mutationId
import com.bookclub.app.core.product.badges.*
import com.bookclub.app.core.product.catalog.*
import com.bookclub.app.core.product.mutationBody
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.userbook.*
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

internal class ClubReadingsRepository(
    private val client: ApiClient,
) : ClubReadingsApi {
    override suspend fun listClubReadings(id: String): List<ClubReading> =
        client.executeDecoded<ClubReadingsResponse>(
            OperationId.LIST_CLUB_READINGS,
            pathParameters = mapOf("clubId" to id),
        ).readings

    override suspend fun createClubReading(
        clubId: String,
        clubBookId: String,
        selection: String,
        readingRecordId: String?,
        mutationId: String,
    ): ClubReading = client.executeDecoded(
        OperationId.CREATE_CLUB_READING,
        pathParameters = mapOf("clubId" to clubId),
        jsonBody = buildJsonObject {
            put("selection", selection)
            put("clubBookId", clubBookId)
            readingRecordId?.let { put("readingRecordId", it) }
            put("clientMutationId", mutationId)
        }.toString(),
    )

    override suspend fun selectPendingClubReading(
        clubId: String,
        readingId: String,
        selection: String,
        readingRecordId: String?,
        mutationId: String,
    ): ClubReading = client.executeDecoded(
        OperationId.SELECT_PENDING_CLUB_READING,
        pathParameters = mapOf("clubId" to clubId, "readingId" to readingId),
        jsonBody = buildJsonObject {
            put("selection", selection)
            readingRecordId?.let { put("readingRecordId", it) }
            put("clientMutationId", mutationId)
        }.toString(),
    )

    override suspend fun activateClubReading(
        clubId: String,
        readingId: String,
        mutationId: String,
    ): ClubReading = client.executeDecoded(
        OperationId.ACTIVATE_CLUB_READING,
        pathParameters = mapOf("clubId" to clubId, "readingId" to readingId),
        jsonBody = mutationBody(mutationId),
    )

    override suspend fun withdrawClubReading(
        clubId: String,
        readingId: String,
        mutationId: String,
    ): ClubReading = client.executeDecoded(
        OperationId.WITHDRAW_CLUB_READING,
        pathParameters = mapOf("clubId" to clubId, "readingId" to readingId),
        jsonBody = mutationBody(mutationId),
    )
}
