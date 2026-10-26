package com.bookclub.app.feature.clubs.invitations.state

import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.feature.clubs.invitations.models.*
import java.util.UUID
import kotlinx.coroutines.CancellationException

suspend fun ClubInvitationsCoordinator.revoke(invitationID: String): ClubInvitationRevokeFailure? {
    if (isDismissed || revokingInvitationID != null || !canManageInvitations || rows.firstOrNull { it.id == invitationID }?.status != "open") return null
    val mutationID = mutationIDs.getOrPut(invitationID) { UUID.randomUUID().toString() }
    mutationFence++; loadGeneration++; revokingInvitationID = invitationID; revokeFailure = null
    phase = ClubInvitationsPhase.Revoking(invitationID)
    try {
        val returned = revokeOperation(invitationID, mutationID)
        rows = rows.map { if (it.id == invitationID) returned else it }
        mutationIDs.remove(invitationID); revokingInvitationID = null; revokeFailure = null; phase = ClubInvitationsPhase.Loaded; notice = null
        return null
    } catch (error: Throwable) {
        val failure = classifyRevokeFailure(error)
        revokeFailure = failure; revokingInvitationID = null
        when (failure) {
            ClubInvitationRevokeFailure.Forbidden -> { mutationIDs.remove(invitationID); notice = ClubInvitationsNotice.LostAccess; phase = ClubInvitationsPhase.AccessLost }
            ClubInvitationRevokeFailure.NotFound, ClubInvitationRevokeFailure.Expired, ClubInvitationRevokeFailure.AlreadyRevoked,
            ClubInvitationRevokeFailure.AlreadyAccepted, ClubInvitationRevokeFailure.Conflict -> {
                if (failure == ClubInvitationRevokeFailure.Conflict) convergenceSuspended = true
                mutationIDs.remove(invitationID)
                converge(when (failure) {
                    ClubInvitationRevokeFailure.NotFound -> ClubInvitationsNotice.NotFound
                    ClubInvitationRevokeFailure.Expired -> ClubInvitationsNotice.Expired
                    ClubInvitationRevokeFailure.AlreadyRevoked -> ClubInvitationsNotice.AlreadyRevoked
                    ClubInvitationRevokeFailure.AlreadyAccepted -> ClubInvitationsNotice.AlreadyAccepted
                    else -> ClubInvitationsNotice.Conflict
                })
            }
            ClubInvitationRevokeFailure.Idempotency -> { mutationIDs.remove(invitationID); phase = ClubInvitationsPhase.RevokeFailure(invitationID) }
            ClubInvitationRevokeFailure.Connectivity, ClubInvitationRevokeFailure.Unexpected -> phase = ClubInvitationsPhase.RevokeFailure(invitationID)
        }
        return failure
    }
}
fun ClubInvitationsCoordinator.cancelRevoke(invitationID: String) {
    if (revokingInvitationID != null) return
    mutationIDs.remove(invitationID); revokeFailure = null
    if (phase == ClubInvitationsPhase.RevokeFailure(invitationID)) phase = ClubInvitationsPhase.Loaded
}
internal fun ClubInvitationsCoordinator.classifyRevokeFailure(error: Throwable): ClubInvitationRevokeFailure {
    val failure = (error as? ApiCallException)?.failure
    if (failure !is ApiFailure.UnexpectedStatus) return if (error is CancellationException || failure is ApiFailure.Transport) ClubInvitationRevokeFailure.Connectivity else ClubInvitationRevokeFailure.Unexpected
    return when (failure.code?.rawValue) {
        "FORBIDDEN" -> ClubInvitationRevokeFailure.Forbidden
        "INVITATION_NOT_FOUND" -> ClubInvitationRevokeFailure.NotFound
        "INVITATION_EXPIRED" -> ClubInvitationRevokeFailure.Expired
        "INVITATION_REVOKED" -> ClubInvitationRevokeFailure.AlreadyRevoked
        "INVITATION_ALREADY_ACCEPTED" -> ClubInvitationRevokeFailure.AlreadyAccepted
        "IDEMPOTENCY_KEY_REUSED" -> ClubInvitationRevokeFailure.Idempotency
        "CLUB_CLOSED", "CLUB_OWNERSHIP_TRANSFER_REQUIRED", "MEMBERSHIP_ROLE_CONFLICT", "MEMBERSHIP_NOT_ACTIVE", "MEMBERSHIP_NOT_FOUND", "OWNERSHIP_TRANSFER_REQUIRED" -> ClubInvitationRevokeFailure.Conflict
        else -> when (failure.status) { 404 -> ClubInvitationRevokeFailure.NotFound; 403 -> ClubInvitationRevokeFailure.Forbidden; 409 -> ClubInvitationRevokeFailure.Conflict; else -> ClubInvitationRevokeFailure.Unexpected }
    }
}
