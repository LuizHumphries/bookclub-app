package com.bookclub.app.feature.clubs.models

import kotlinx.serialization.Required
import kotlinx.serialization.Serializable

@Serializable
data class APIClubViewerMembershipResponse(val id: String, val role: String, val state: String, val joinedAt: String,
    @Required val blockedAt: String? = null, val createdAt: String, val updatedAt: String) {
    fun asAPIClubMembership() = APIClubMembership(id, role, state, joinedAt, blockedAt, createdAt, updatedAt, null, null)
}
