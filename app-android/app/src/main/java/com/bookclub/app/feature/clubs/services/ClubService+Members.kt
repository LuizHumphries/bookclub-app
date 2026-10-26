package com.bookclub.app.feature.clubs.services

import com.bookclub.app.core.product.MembershipMutation
import com.bookclub.app.feature.clubs.models.APIClubMembership
import com.bookclub.app.feature.clubs.services.contract.MembershipAction
import com.bookclub.app.feature.clubs.services.contract.decode
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.executeEmpty
import com.bookclub.app.core.product.mutationBody
import java.util.UUID
import kotlinx.serialization.encodeToString
import com.bookclub.app.feature.clubs.detail.models.ClubCommandRequest

suspend fun ClubService.promoteMembership(clubID: String, membershipID: String): APIClubMembership =
    changeMembership(clubID, membershipID, MembershipAction.Promote)
suspend fun ClubService.demoteMembership(clubID: String, membershipID: String): APIClubMembership =
    changeMembership(clubID, membershipID, MembershipAction.Demote)
suspend fun ClubService.blockMembership(clubID: String, membershipID: String): APIClubMembership =
    changeMembership(clubID, membershipID, MembershipAction.Block)
suspend fun ClubService.unblockMembership(clubID: String, membershipID: String): APIClubMembership =
    changeMembership(clubID, membershipID, MembershipAction.Unblock)
suspend fun ClubService.removeMembership(clubID: String, membershipID: String) = command("membership:remove:$clubID:$membershipID") {
    client.executeEmpty(OperationId.REMOVE_CLUB_MEMBERSHIP, mapOf("clubId" to clubID, "membershipId" to membershipID), jsonBody = client.json.encodeToString(ClubCommandRequest(UUID.randomUUID().toString())))
}
suspend fun ClubService.changeMembership(clubID: String, membershipID: String, action: MembershipAction): APIClubMembership =
    command("membership:${action.rawValue}:$clubID:$membershipID") {
        val operation = when (action) {
            MembershipAction.Promote -> OperationId.PROMOTE_CLUB_MEMBERSHIP
            MembershipAction.Demote -> OperationId.DEMOTE_CLUB_MEMBERSHIP
            MembershipAction.Block -> OperationId.BLOCK_CLUB_MEMBERSHIP
            MembershipAction.Unblock -> OperationId.UNBLOCK_CLUB_MEMBERSHIP
            else -> throw IllegalArgumentException("Unsupported membership command")
        }
        contractService.decode(operation, mapOf("clubId" to clubID, "membershipId" to membershipID), jsonBody = client.json.encodeToString(ClubCommandRequest(UUID.randomUUID().toString())))
    }
