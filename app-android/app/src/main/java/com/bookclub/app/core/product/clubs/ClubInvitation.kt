package com.bookclub.app.core.product.clubs

import kotlinx.serialization.Serializable

@Serializable
data class ClubInvitation(
    val id: String,
    val clubId: String = "",
    val creatorMembershipId: String = "",
    val status: String = "unknown",
    val closeReason: String? = null,
    val acceptedMembershipId: String? = null,
    val createdAt: String = "",
    val expiresAt: String = "",
    val closedAt: String? = null,
) {
    val isOpen: Boolean get() = status == "open"
}

@Serializable
data class ClubInvitationsResponse(
    val page: Int = 1,
    val limit: Int = 0,
    val hasNextPage: Boolean = false,
    val invitations: List<ClubInvitation> = emptyList(),
)

@Serializable
data class IssuedClubInvitation(
    val invitation: ClubInvitation,
    val token: String,
    val shareUrl: String,
)
