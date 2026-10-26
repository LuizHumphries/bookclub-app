package com.bookclub.app.feature.clubs.services.contract

import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.product.ProductPaginationException
import com.bookclub.app.core.product.mutationBody
import com.bookclub.app.feature.clubs.models.APIClub
import com.bookclub.app.feature.clubs.models.APIClubSuccessResponse
import com.bookclub.app.feature.clubs.invitations.models.APIClubInvitation
import com.bookclub.app.feature.clubs.invitations.models.APIIssuedClubInvitation
import kotlinx.serialization.encodeToString

suspend fun ClubContractService.clubLeaderboard(clubID: String, metric: String = "tracked_pages"): APIClubLeaderboard =
    decode(OperationId.GET_CLUB_LEADERBOARD, pathParameters = mapOf("clubId" to clubID), queryParameters = listOf("metric" to metric))

suspend fun ClubContractService.submitSafetyReport(target: SafetyReportTarget, reason: SafetyReportReason,
    explanation: String? = null, clientMutationID: String): APISafetyReportReceipt {
    val normalized = explanation?.trim()
    require(normalized == null || normalized.codePointCount(0, normalized.length) <= 1_000)
    return decode(OperationId.CREATE_SAFETY_REPORT, jsonBody = client.json.encodeToString(
        SafetyReportRequest(target, reason, normalized?.ifEmpty { null }, clientMutationID)))
}

suspend fun ClubContractService.safetyReport(reportID: String): APISafetyReportReceipt =
    decode(OperationId.GET_SAFETY_REPORT, pathParameters = mapOf("reportId" to reportID))

suspend fun ClubContractService.createClubInvitation(clubID: String, clientMutationId: String): APIIssuedClubInvitation =
    decode(OperationId.CREATE_CLUB_INVITATION, pathParameters = mapOf("clubId" to clubID), jsonBody = mutationBody(clientMutationId))

suspend fun ClubContractService.listClubInvitations(clubID: String): List<APIClubInvitation> {
    var page = 1
    val collected = mutableListOf<APIClubInvitation>()
    while (true) {
        val response: APIClubInvitationsPage = decode(OperationId.LIST_CLUB_INVITATIONS,
            pathParameters = mapOf("clubId" to clubID), queryParameters = listOf("page" to page.toString(), "limit" to "100"))
        if (response.page != page) throw ProductPaginationException("Unexpected invitation page")
        collected += response.invitations
        if (!response.hasNextPage) return collected
        if (response.invitations.isEmpty()) throw ProductPaginationException("Non-progressing invitation page")
        page++
    }
}

suspend fun ClubContractService.revokeClubInvitation(clubID: String, invitationID: String, clientMutationId: String): APIClubInvitation =
    decode(OperationId.REVOKE_CLUB_INVITATION, pathParameters = mapOf("clubId" to clubID, "invitationId" to invitationID), jsonBody = mutationBody(clientMutationId))

suspend fun ClubContractService.acceptClubInvitation(token: String, clientMutationId: String): APIClub =
    decode<APIClubSuccessResponse>(OperationId.ACCEPT_CLUB_INVITATION, pathParameters = mapOf("token" to token), jsonBody = mutationBody(clientMutationId)).asAPIClub()
