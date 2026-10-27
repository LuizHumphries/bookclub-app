package com.bookclub.app.feature.clubs.invitations.models

enum class ClubInvitationsNotice { InitialFailure, RefreshFailure, LostAccess, NotFound, Expired, AlreadyRevoked, AlreadyAccepted, Conflict }
enum class ClubInvitationRevokeFailure { Forbidden, NotFound, Expired, AlreadyRevoked, AlreadyAccepted, Conflict, Idempotency, Connectivity, Unexpected }
sealed interface ClubInvitationsPhase {
    data object InitialLoading : ClubInvitationsPhase
    data object Loaded : ClubInvitationsPhase
    data object Refreshing : ClubInvitationsPhase
    data object InitialFailure : ClubInvitationsPhase
    data object RefreshFailure : ClubInvitationsPhase
    data object AccessLost : ClubInvitationsPhase
    data class Revoking(val invitationID: String) : ClubInvitationsPhase
    data class RevokeFailure(val invitationID: String) : ClubInvitationsPhase
}
