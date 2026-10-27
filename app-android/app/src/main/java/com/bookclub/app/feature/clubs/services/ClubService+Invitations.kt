package com.bookclub.app.feature.clubs.services

import com.bookclub.app.feature.clubs.models.APIClub
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.feature.clubs.invitations.models.*
import com.bookclub.app.app.InvitationTokenPolicy
import com.bookclub.app.feature.clubs.models.ClubServiceError
import java.util.UUID
import kotlinx.serialization.encodeToString
import com.bookclub.app.feature.clubs.detail.models.ClubInvitationRequest
import com.bookclub.app.core.network.OperationId

suspend fun ClubService.acceptInvitation(token: String, clientMutationID: String? = null): APIClub {
    val trimmed = token.trim()
    if (!InvitationTokenPolicy.isValid(trimmed)) throw ClubServiceError.emptyInvitationToken
    val mutationID = clientMutationID ?: UUID.randomUUID().toString()
    return acceptCommand {
        command("acceptInvitation:$mutationID") {
            contractService.acceptClubInvitation(trimmed, mutationID)
        }
    }
}

suspend fun ClubService.createInvitation(clubID: String, clientMutationID: String? = null): APIIssuedClubInvitation {
    val mutationID = clientMutationID ?: UUID.randomUUID().toString()
    return command("createInvitation:$clubID:$mutationID") { contractService.decode(OperationId.CREATE_CLUB_INVITATION, mapOf("clubId" to clubID), jsonBody = client.json.encodeToString(ClubInvitationRequest(mutationID))) }
}
suspend fun ClubService.listInvitations(clubID: String): List<APIClubInvitation> = contractService.listClubInvitations(clubID)
suspend fun ClubService.revokeInvitation(clubID: String, invitationID: String, clientMutationID: String): APIClubInvitation =
    command("revokeInvitation:$clubID:$invitationID") { contractService.revokeClubInvitation(clubID, invitationID, clientMutationID) }
