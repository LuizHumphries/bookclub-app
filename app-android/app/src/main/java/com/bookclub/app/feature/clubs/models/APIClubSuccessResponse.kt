package com.bookclub.app.feature.clubs.models

import com.bookclub.app.feature.clubs.services.contract.ClubAction
import kotlinx.serialization.Required
import kotlinx.serialization.Serializable

@Serializable
data class APIClubSuccessResponse(val id: String, val name: String, @Required val description: String? = null, val avatarPreset: String? = null,
    val state: ClubState, val allowsReadingImport: Boolean, val readingMode: String? = null, val sharedReadingDurationDays: Int? = null,
    val lateJoinPolicy: String? = null, @Required val closedAt: String? = null, val createdAt: String, val updatedAt: String,
    val viewerMembership: APIClubViewerMembershipResponse, val availableActions: List<ClubAction>, val isRestricted: Boolean = false) {
    fun asAPIClub() = APIClub(id, name, description.takeUnless { isRestricted }, avatarPreset.takeUnless { isRestricted }, state,
        allowsReadingImport, readingMode, sharedReadingDurationDays, lateJoinPolicy, closedAt, createdAt, updatedAt,
        viewerMembership.asAPIClubMembership(), availableActions, isRestricted)
}
