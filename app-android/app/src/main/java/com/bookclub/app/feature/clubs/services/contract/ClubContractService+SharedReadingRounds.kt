package com.bookclub.app.feature.clubs.services.contract

import com.bookclub.app.core.network.*
import com.bookclub.app.core.product.mutationBody
import kotlinx.serialization.json.*

suspend fun ClubContractService.listSharedReadingRounds(clubID: String): List<APISharedReadingRound> {
    var page = 1; val rounds = mutableListOf<APISharedReadingRound>()
    while (true) {
        val response = decode<APISharedReadingRoundsPage>(OperationId.LIST_SHARED_READING_ROUNDS, mapOf("clubId" to clubID), listOf("page" to page.toString(), "limit" to "100"))
        rounds += response.rounds; if (!response.hasNextPage) return rounds; page++
    }
}
suspend fun ClubContractService.createSharedReadingRound(clubID: String, clubBookID: String, startsAt: String? = null, durationDays: Int? = null, clientMutationID: String): APISharedReadingRound =
    decode(OperationId.CREATE_SHARED_READING_ROUND, mapOf("clubId" to clubID), jsonBody = client.json.encodeToString(SharedReadingRoundRequest.serializer(), SharedReadingRoundRequest(clubBookID, startsAt, durationDays, clientMutationID)))
suspend fun ClubContractService.patchSharedReadingRound(clubID: String, roundID: String, clubBookID: String? = null, startsAt: String? = null, durationDays: Int? = null, clientMutationID: String): APISharedReadingRound =
    decode(OperationId.PATCH_SHARED_READING_ROUND, mapOf("clubId" to clubID, "roundId" to roundID), jsonBody = client.json.encodeToString(SharedReadingRoundPatchRequest.serializer(), SharedReadingRoundPatchRequest(clubBookID, startsAt, durationDays, clientMutationID)))
private suspend fun ClubContractService.mutateSharedReadingRound(clubID: String, roundID: String, action: SharedReadingRoundAction, clientMutationID: String): APISharedReadingRound =
    decode(if (action == SharedReadingRoundAction.Start) OperationId.START_SHARED_READING_ROUND else OperationId.FINALIZE_SHARED_READING_ROUND,
        mapOf("clubId" to clubID, "roundId" to roundID), jsonBody = mutationBody(clientMutationID))
suspend fun ClubContractService.startSharedReadingRound(clubID: String, roundID: String, clientMutationID: String): APISharedReadingRound = mutateSharedReadingRound(clubID, roundID, SharedReadingRoundAction.Start, clientMutationID)
suspend fun ClubContractService.finalizeSharedReadingRound(clubID: String, roundID: String, clientMutationID: String): APISharedReadingRound = mutateSharedReadingRound(clubID, roundID, SharedReadingRoundAction.Finalize, clientMutationID)
suspend fun ClubContractService.extendSharedReadingRound(clubID: String, roundID: String, days: Int, clientMutationID: String): APISharedReadingRound =
    decode(OperationId.EXTEND_SHARED_READING_ROUND, mapOf("clubId" to clubID, "roundId" to roundID), jsonBody = client.json.encodeToString(SharedReadingExtendRequest.serializer(), SharedReadingExtendRequest(days, clientMutationID)))
suspend fun ClubContractService.cancelSharedReadingRound(clubID: String, roundID: String, clientMutationID: String) = client.executeEmpty(OperationId.CANCEL_SHARED_READING_ROUND, mapOf("clubId" to clubID, "roundId" to roundID), jsonBody = mutationBody(clientMutationID))
