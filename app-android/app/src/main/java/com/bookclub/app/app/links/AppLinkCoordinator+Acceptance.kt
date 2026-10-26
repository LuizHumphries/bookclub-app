package com.bookclub.app.app.links

import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.feature.clubs.models.APIClub
import kotlinx.coroutines.launch
import java.util.UUID

fun AppLinkCoordinator.acceptCurrentInvitation(
    expectedIntentID: UUID,
    accept: suspend (String, String) -> APIClub,
    reload: suspend () -> Unit,
    onRequiresAuthentication: () -> Unit,
    onAccepted: (APIClub) -> Unit,
    upsertAcceptedClub: (APIClub) -> Unit = {},
): Boolean {
    val intent = pendingInvitation ?: return false
    if (intent.id != expectedIntentID || !canAcceptCurrentInvitation) return false
    val mutationID = intent.clientMutationID ?: UUID.randomUUID().toString().also {
        pendingInvitation = intent.copy(clientMutationID = it)
    }
    acceptanceState = InvitationAcceptanceState.Accepting
    invitationFailure = null; activeAcceptCount = 1; maxConcurrentAccepts = maxOf(maxConcurrentAccepts, activeAcceptCount)
    activeAcceptTask = scope.launch {
        try {
            val club = accept(intent.token, mutationID)
            finishAcceptSuccess(expectedIntentID, club, upsertAcceptedClub, reload, onAccepted)
        } catch (error: Throwable) {
            finishAcceptFailure(expectedIntentID, error, onRequiresAuthentication)
        }
    }
    return true
}

fun AppLinkCoordinator.preserveInvitationForAuthentication() {
    val intent = pendingInvitation ?: return
    pendingInvitation = intent.copy(authenticationHandoffAlreadyAttempted = true)
    preserveInvitationThroughAuthentication = true; acceptanceState = InvitationAcceptanceState.AwaitingAuthentication
}
fun AppLinkCoordinator.consumeInvitationAuthenticationPreservation(): Boolean {
    val preserve = pendingInvitation != null && preserveInvitationThroughAuthentication
    preserveInvitationThroughAuthentication = false; return preserve
}
fun AppLinkCoordinator.clearAuthenticationPreservation() { preserveInvitationThroughAuthentication = false }
fun AppLinkCoordinator.resumeInvitationAfterAuthentication() {
    if (pendingInvitation == null || activeAcceptCount != 0 || acceptanceState != InvitationAcceptanceState.AwaitingAuthentication) return
    preserveInvitationThroughAuthentication = false; acceptanceState = InvitationAcceptanceState.Pending
}

internal suspend fun AppLinkCoordinator.finishAcceptSuccess(
    intentID: UUID, club: APIClub, upsertAcceptedClub: (APIClub) -> Unit,
    reload: suspend () -> Unit, onAccepted: (APIClub) -> Unit,
) {
    try {
        if (!isCurrentIntent(intentID)) return
        upsertAcceptedClub(club)
        if (!isCurrentIntent(intentID)) return
        reload()
        if (!isCurrentIntent(intentID)) return
        pendingInvitation = null; acceptanceState = InvitationAcceptanceState.Idle; invitationFailure = null
        onAccepted(club)
    } finally { finishActiveRequest() }
}

internal fun AppLinkCoordinator.finishAcceptFailure(intentID: UUID, error: Throwable, onRequiresAuthentication: () -> Unit) {
    finishActiveRequest()
    val intent = pendingInvitation?.takeIf { it.id == intentID } ?: return
    val failure = (error as? ApiCallException)?.failure
    if (failure is ApiFailure.UnexpectedStatus && failure.status == 401 && failure.code?.rawValue !in AppLinkCoordinator.terminalAcceptanceCodes) {
        if (intent.authenticationHandoffAlreadyAttempted) {
            pendingInvitation = intent.copy(clientMutationID = null)
            invitationFailure = InvitationFailure("UNAUTHORIZED_AFTER_HANDOFF", InvitationFailureCategory.Unauthorized, true)
            acceptanceState = InvitationAcceptanceState.Terminal("UNAUTHORIZED_AFTER_HANDOFF")
        } else {
            pendingInvitation = intent.copy(authenticationHandoffAlreadyAttempted = true)
            preserveInvitationThroughAuthentication = true; acceptanceState = InvitationAcceptanceState.AwaitingAuthentication
            invitationFailure = null
            if (isCurrentIntent(intentID)) onRequiresAuthentication()
        }
        return
    }
    val projected = if (error == com.bookclub.app.feature.clubs.models.ClubServiceError.emptyInvitationToken) InvitationFailure("INVALID_TOKEN", InvitationFailureCategory.Deterministic, true) else when (failure) {
        is ApiFailure.Transport -> InvitationFailure(null, InvitationFailureCategory.Connectivity, false)
        is ApiFailure.UnexpectedStatus -> InvitationFailure(failure.code?.rawValue, InvitationFailureCategory.Deterministic,
            failure.code?.rawValue in AppLinkCoordinator.terminalAcceptanceCodes)
        else -> InvitationFailure(null, InvitationFailureCategory.UnexpectedResponse, false)
    }
    invitationFailure = projected
    when {
        projected.isTerminal -> {
            pendingInvitation = intent.copy(clientMutationID = null)
            acceptanceState = InvitationAcceptanceState.Terminal(projected.code)
        }
        projected.category == InvitationFailureCategory.Connectivity -> acceptanceState = InvitationAcceptanceState.Failed(projected.code, true)
        else -> {
            pendingInvitation = intent.copy(clientMutationID = null)
            acceptanceState = InvitationAcceptanceState.Failed(projected.code, false)
        }
    }
}

internal fun AppLinkCoordinator.finishActiveRequest() { activeAcceptCount = maxOf(0, activeAcceptCount - 1); activeAcceptTask = null }
