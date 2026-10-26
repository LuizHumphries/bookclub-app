package com.bookclub.app.app.links

import java.util.UUID

enum class InvitationFailureCategory { Connectivity, UnexpectedResponse, Deterministic, Unauthorized }
data class InvitationFailure(val code: String?, val category: InvitationFailureCategory, val isTerminal: Boolean)

sealed interface InvitationAcceptanceState {
    data object Idle : InvitationAcceptanceState
    data object Pending : InvitationAcceptanceState
    data object Accepting : InvitationAcceptanceState
    data object AwaitingAuthentication : InvitationAcceptanceState
    data class Failed(val code: String?, val retryKeepsMutationID: Boolean) : InvitationAcceptanceState
    data class Terminal(val code: String?) : InvitationAcceptanceState
}

data class PendingInvitationIntent(
    val id: UUID,
    val token: String,
    val clientMutationID: String?,
    val authenticationHandoffAlreadyAttempted: Boolean,
)
