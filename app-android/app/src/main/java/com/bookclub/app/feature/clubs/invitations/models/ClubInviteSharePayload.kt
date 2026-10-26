package com.bookclub.app.feature.clubs.invitations.models

sealed interface ClubInviteSharePayload {
    data class URL(val value: String) : ClubInviteSharePayload
    data class Token(val value: String) : ClubInviteSharePayload
    companion object { fun from(invitation: APIIssuedClubInvitation): ClubInviteSharePayload = invitation.shareUrl?.let { URL(it) } ?: Token(invitation.token) }
}
