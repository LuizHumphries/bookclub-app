package com.bookclub.app.app.links

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import java.util.UUID

/** Owns one invitation intent and the consuming request across sheet/auth presentation. */
class AppLinkCoordinator {
    var pendingInvitation: PendingInvitationIntent? by mutableStateOf(null)
        internal set
    var acceptanceState: InvitationAcceptanceState by mutableStateOf(InvitationAcceptanceState.Idle)
        internal set
    var invitationFailure: InvitationFailure? by mutableStateOf(null)
        internal set
    internal var activeAcceptCount by mutableStateOf(0)
    internal var maxConcurrentAccepts = 0
    internal var isManualPresentationActive by mutableStateOf(false)
    internal var preserveInvitationThroughAuthentication = false
    internal var activeAcceptTask: Job? = null
    internal val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val pendingInvitationToken: String? get() = pendingInvitation?.token
    val pendingInvitationIntentID: UUID? get() = pendingInvitation?.id
    val pendingClientMutationID: String? get() = pendingInvitation?.clientMutationID
    val authenticationHandoffAlreadyAttempted: Boolean get() = pendingInvitation?.authenticationHandoffAlreadyAttempted == true
    val isAccepting: Boolean get() = activeAcceptCount > 0
    val shouldPresentRootInvitation: Boolean get() = pendingInvitation != null && !isManualPresentationActive
    val canAdoptManualInvitation: Boolean get() = activeAcceptCount == 0
    val canAcceptCurrentInvitation: Boolean get() = pendingInvitation != null && activeAcceptCount == 0 &&
        (acceptanceState == InvitationAcceptanceState.Pending || acceptanceState is InvitationAcceptanceState.Failed)
    val invitationErrorCode: String? get() = when (val state = acceptanceState) {
        is InvitationAcceptanceState.Failed -> state.code
        is InvitationAcceptanceState.Terminal -> state.code
        else -> null
    }

    companion object {
        internal val terminalAcceptanceCodes = setOf("INVITATION_EXPIRED", "TOKEN_EXPIRED", "INVITATION_REVOKED",
            "INVITATION_ALREADY_ACCEPTED", "INVITATION_NOT_FOUND", "INVALID_TOKEN", "MEMBERSHIP_ALREADY_EXISTS",
            "CLUB_CAPACITY_REACHED", "CLUB_CLOSED", "USER_CLUB_LIMIT_REACHED", "FORBIDDEN", "MEMBERSHIP_NOT_ACTIVE",
            "MEMBERSHIP_NOT_FOUND", "CLUB_NOT_FOUND", "NOT_FOUND", "BAD_REQUEST", "INVALID_BODY", "INVALID_PARAMS",
            "UNPROCESSABLE_ENTITY")
    }
}
