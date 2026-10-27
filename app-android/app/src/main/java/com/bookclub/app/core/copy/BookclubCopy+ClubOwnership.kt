package com.bookclub.app.core.copy

import com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer.models.OwnershipTransferFailure
import com.bookclub.app.feature.clubs.services.contract.OwnershipTransferRejectionReason

internal fun BookclubCopy.clubLeaderboardRank(rank: Int): String =
    text("clubLeaderboardRank", parameters = mapOf("rank" to rank.toString()))

internal fun BookclubCopy.clubTransferRole(role: String) = text("clubTransferRole", when (role) { "owner" -> 1; "admin" -> 2; "member" -> 3; else -> 4 })
internal fun BookclubCopy.clubTransferState(state: String) = text("clubTransferState", when (state) { "active" -> 1; "blocked" -> 2; else -> 3 })
internal fun BookclubCopy.clubTransferEligibility(eligible: Boolean?) = text("clubTransferEligibility", when (eligible) { true -> 1; false -> 2; null -> 3 })
internal fun BookclubCopy.clubTransferRejection(reason: OwnershipTransferRejectionReason?): String = when (reason) {
    OwnershipTransferRejectionReason.MembershipNotFound -> text("clubTransferMembershipNotFound")
    OwnershipTransferRejectionReason.MembershipNotActive -> text("clubTransferMembershipNotActive")
    OwnershipTransferRejectionReason.MembershipRoleConflict -> text("clubTransferMembershipRoleConflict")
    OwnershipTransferRejectionReason.UserClubLimitReached -> text("clubTransferRejection")
    else -> text("clubTransferUnknownReason")
}
internal fun BookclubCopy.clubTransferFailure(failure: OwnershipTransferFailure): String = when (failure) {
    OwnershipTransferFailure.Connectivity -> text("clubTransferFailure", 1)
    OwnershipTransferFailure.ResultMismatch -> text("clubTransferFailure", 2)
    OwnershipTransferFailure.Refresh -> text("clubTransferFailure", 3)
    OwnershipTransferFailure.Implementation -> text("clubTransferFailure", 4)
    is OwnershipTransferFailure.Semantic -> when (failure.code) {
        "USER_CLUB_LIMIT_REACHED" -> text("clubTransferFailure", 5)
        "MEMBERSHIP_NOT_FOUND" -> text("clubTransferMembershipNotFound")
        "MEMBERSHIP_NOT_ACTIVE" -> text("clubTransferMembershipNotActive")
        "MEMBERSHIP_ROLE_CONFLICT", "OWNERSHIP_TRANSFER_REQUIRED", "CLUB_OWNERSHIP_TRANSFER_REQUIRED", "CLUB_CLOSED" -> text("clubTransferMembershipRoleConflict")
        "FORBIDDEN" -> text("clubTransferFailure", 6)
        "IDEMPOTENCY_KEY_REUSED" -> text("clubTransferFailure", 7)
        else -> text("clubTransferFailure", 8)
    }
}
internal fun BookclubCopy.clubTransferAccessibility(name: String, role: String, state: String, eligible: Boolean?): String =
    text("clubTransferAccessibility", parameters = mapOf("name" to name, "clubTransferRole(role)" to clubTransferRole(role),
        "clubTransferState(state)" to clubTransferState(state), "clubTransferEligibility(eligible)" to clubTransferEligibility(eligible)))
