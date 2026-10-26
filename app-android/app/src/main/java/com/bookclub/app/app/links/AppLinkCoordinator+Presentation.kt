package com.bookclub.app.app.links

import com.bookclub.app.app.InvitationTokenPolicy
import java.util.UUID

fun AppLinkCoordinator.stageInvitation(token: String) {
    if (!InvitationTokenPolicy.isValid(token) || pendingInvitation?.token == token) return
    val id = UUID.randomUUID()
    pendingInvitation = PendingInvitationIntent(id, token, id.toString(), false)
    acceptanceState = InvitationAcceptanceState.Pending
    invitationFailure = null
}

fun AppLinkCoordinator.adoptManualInvitation(token: String): PendingInvitationIntent? {
    val normalized = InvitationTokenPolicy.normalizeManualValue(token) ?: return null
    if (!canAdoptManualInvitation) return null
    pendingInvitation?.takeIf { it.token == normalized }?.let {
        if (acceptanceState !is InvitationAcceptanceState.Terminal) {
            acceptanceState = InvitationAcceptanceState.Pending; invitationFailure = null
        }
        return it
    }
    val id = UUID.randomUUID()
    val intent = PendingInvitationIntent(id, normalized, id.toString(), false)
    pendingInvitation = intent; acceptanceState = InvitationAcceptanceState.Pending; invitationFailure = null
    return intent
}

fun AppLinkCoordinator.beginManualPresentation() { isManualPresentationActive = true }
fun AppLinkCoordinator.endManualPresentation() { isManualPresentationActive = false }
fun AppLinkCoordinator.releaseManualPresentationForAuthentication() { isManualPresentationActive = false }
fun AppLinkCoordinator.clearInvitation() {
    pendingInvitation = null; acceptanceState = InvitationAcceptanceState.Idle
    invitationFailure = null; preserveInvitationThroughAuthentication = false
}
fun AppLinkCoordinator.cancelInvitation(): Boolean {
    if (activeAcceptCount != 0 || acceptanceState == InvitationAcceptanceState.AwaitingAuthentication) return false
    clearInvitation(); return true
}
fun AppLinkCoordinator.handleInvitationSheetDismiss(expectedIntentID: UUID): Boolean {
    if (!isCurrentIntent(expectedIntentID) || activeAcceptCount != 0 ||
        acceptanceState == InvitationAcceptanceState.AwaitingAuthentication || preserveInvitationThroughAuthentication) return false
    return when (acceptanceState) {
        InvitationAcceptanceState.Pending, is InvitationAcceptanceState.Failed, is InvitationAcceptanceState.Terminal -> cancelInvitation()
        else -> false
    }
}
fun AppLinkCoordinator.sessionDidSignOut(): Boolean {
    if (consumeInvitationAuthenticationPreservation()) { isManualPresentationActive = false; return true }
    clearInvitation(); isManualPresentationActive = false; return false
}
fun AppLinkCoordinator.sessionDidBecomeAuthenticated() { clearAuthenticationPreservation(); resumeInvitationAfterAuthentication() }
fun AppLinkCoordinator.explicitSignOut() { clearInvitation(); isManualPresentationActive = false }
fun AppLinkCoordinator.isCurrentIntent(intentID: UUID): Boolean = pendingInvitation?.id == intentID
