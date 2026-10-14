package com.bookclub.app.core.product.clubs

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.executeDecoded
import com.bookclub.app.core.network.executeEmpty
import com.bookclub.app.core.product.MembershipMutation
import com.bookclub.app.core.product.ProductRepository.Companion.mutationId
import com.bookclub.app.core.product.badges.*
import com.bookclub.app.core.product.body
import com.bookclub.app.core.product.catalog.*
import com.bookclub.app.core.product.mutationBody
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.userbook.*
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

internal class ClubsRepository(
    private val client: ApiClient,
    private val images: ClubImageHydrator,
) : ClubsApi {
    override suspend fun listClubSummaries(): List<ClubSummary> {
        val summaries = client
            .executeDecoded<List<ClubListItemResponse>>(OperationId.LIST_CLUBS)
            .map(ClubListItemResponse::toSummary)
        // Home renders the summary's Club mark, so hydrate this response shape too.
        return images.hydrateClubSummaries(summaries)
    }

    /** Compatibility projection for callers that only need the Club identity. */
    override suspend fun listClubs(): List<Club> = listClubSummaries().map(ClubSummary::club)

    override suspend fun getClub(id: String): Club = images.hydrateClubImage(
        client.executeDecoded(
            OperationId.GET_CLUB,
            pathParameters = mapOf("clubId" to id),
        )
    )

    override suspend fun getClubImage(clubId: String, revision: String?): ClubImageResponse =
        images.getClubImage(clubId, revision)

    override suspend fun getClubLeaderboard(
        clubId: String,
        metric: String,
    ): ClubLeaderboard = client.executeDecoded(
        OperationId.GET_CLUB_LEADERBOARD,
        pathParameters = mapOf("clubId" to clubId),
        queryParameters = listOf("metric" to metric),
    )

    override suspend fun createClub(
        name: String,
        description: String?,
        image: String?,
        readingMode: String,
        sharedReadingDurationDays: Int,
        lateJoinPolicy: String,
        allowsReadingImport: Boolean,
        mutationId: String,
    ): Club = images.hydrateClubImage(
        client.executeDecoded(
            OperationId.CREATE_CLUB,
            jsonBody = buildJsonObject {
                put("name", name)
                description?.let { put("description", it) }
                image?.let { put("image", it) }
                put("clientMutationId", mutationId)
                put("readingMode", readingMode)
                if (readingMode == "shared_reading") {
                    put("sharedReadingDurationDays", sharedReadingDurationDays)
                    put("lateJoinPolicy", lateJoinPolicy)
                }
                put("allowsReadingImport", allowsReadingImport)
            }.toString(),
        )
    )

    override suspend fun updateClub(
        id: String,
        name: String?,
        description: String?,
        image: String?,
        includeDescription: Boolean,
        includeImage: Boolean,
        allowsReadingImport: Boolean?,
        readingMode: String?,
        sharedReadingDurationDays: Int?,
        lateJoinPolicy: String?,
        mutationId: String,
    ): Club = images.hydrateClubImage(
        client.executeDecoded(
            OperationId.UPDATE_CLUB,
            pathParameters = mapOf("clubId" to id),
            jsonBody = buildJsonObject {
                name?.let { put("name", it) }
                if (includeDescription) put("description", description?.let(::JsonPrimitive) ?: JsonNull)
                if (includeImage) put("image", image?.let(::JsonPrimitive) ?: JsonNull)
                allowsReadingImport?.let { put("allowsReadingImport", it) }
                readingMode?.let { put("readingMode", it) }
                sharedReadingDurationDays?.let { put("sharedReadingDurationDays", it) }
                lateJoinPolicy?.let { put("lateJoinPolicy", it) }
                put("clientMutationId", mutationId)
            }.toString(),
        )
    )

    override suspend fun deleteClub(id: String, mutationId: String): Unit = client.executeEmpty(
        OperationId.DELETE_CLUB,
        pathParameters = mapOf("clubId" to id),
        jsonBody = mutationBody(mutationId),
    )

    override suspend fun closeClub(id: String, mutationId: String): Club = images.hydrateClubImage(
        client.executeDecoded(
            OperationId.CLOSE_CLUB,
            pathParameters = mapOf("clubId" to id),
            jsonBody = mutationBody(mutationId),
        )
    )

    override suspend fun reopenClub(id: String, mutationId: String): Club = images.hydrateClubImage(
        client.executeDecoded(
            OperationId.REOPEN_CLUB,
            pathParameters = mapOf("clubId" to id),
            jsonBody = mutationBody(mutationId),
        )
    )

    override suspend fun leaveClub(id: String, mutationId: String): Unit = client.executeEmpty(
        OperationId.LEAVE_CLUB,
        pathParameters = mapOf("clubId" to id),
        jsonBody = mutationBody(mutationId),
    )

    override suspend fun listClubMemberships(id: String): ClubMembershipsResponse = client.executeDecoded(
        OperationId.LIST_CLUB_MEMBERSHIPS,
        pathParameters = mapOf("clubId" to id),
    )

    override suspend fun changeMembership(
        clubId: String,
        membershipId: String,
        action: MembershipMutation,
        mutationId: String,
    ): ClubMembership = client.executeDecoded(
        action.operation,
        pathParameters = mapOf("clubId" to clubId, "membershipId" to membershipId),
        jsonBody = mutationBody(mutationId),
    )

    override suspend fun removeMembership(
        clubId: String,
        membershipId: String,
        mutationId: String,
    ): Unit = client.executeEmpty(
        OperationId.REMOVE_CLUB_MEMBERSHIP,
        pathParameters = mapOf("clubId" to clubId, "membershipId" to membershipId),
        jsonBody = mutationBody(mutationId),
    )

    override suspend fun previewOwnershipTransfer(clubId: String, candidateId: String): OwnershipTransferPreview =
        client.executeDecoded(
            OperationId.PREVIEW_CLUB_OWNERSHIP_TRANSFER,
            pathParameters = mapOf("clubId" to clubId),
            jsonBody = body("candidateMembershipId" to JsonPrimitive(candidateId)),
        )

    override suspend fun transferOwnership(
        clubId: String,
        candidateId: String,
        mutationId: String,
    ): OwnershipTransferResult = client.executeDecoded<OwnershipTransferResult>(
        OperationId.TRANSFER_CLUB_OWNERSHIP,
        pathParameters = mapOf("clubId" to clubId),
        jsonBody = body(
            "candidateMembershipId" to JsonPrimitive(candidateId),
            "clientMutationId" to JsonPrimitive(mutationId),
        ),
    ).let { result -> result.copy(club = images.hydrateClubImage(result.club)) }
}
