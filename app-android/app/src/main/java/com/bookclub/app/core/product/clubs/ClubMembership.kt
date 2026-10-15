package com.bookclub.app.core.product.clubs

import kotlinx.serialization.Serializable

@Serializable
data class ClubMembership(
    val id: String,
    val role: String = "member",
    val state: String = "unknown",
    val joinedAt: String? = null,
    val blockedAt: String? = null,
    val createdAt: String = "",
    val updatedAt: String = "",
    val user: ClubUser? = null,
    val availableActions: List<String>? = null,
)

@Serializable
data class ClubMembershipPolicy(
    val maxMembershipsPerClub: Int? = null,
    val totalMemberships: Int? = null,
)

@Serializable
data class ClubMembershipsResponse(
    val memberships: List<ClubMembership> = emptyList(),
    val policy: ClubMembershipPolicy? = null,
)
