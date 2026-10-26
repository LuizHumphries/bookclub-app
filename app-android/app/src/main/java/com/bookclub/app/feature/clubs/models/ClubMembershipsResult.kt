package com.bookclub.app.feature.clubs.models

import kotlinx.serialization.Serializable


data class ClubMembershipsResult(val memberships: List<APIClubMembership>, val policy: ClubMembershipPolicy?)

@Serializable
data class ClubMembershipPolicy(
    val maxMembershipsPerClub: Int? = null,
    val totalMemberships: Int? = null,
)

@Serializable
data class APIClubMembershipsResponse(val memberships: List<APIClubMembership>, val policy: ClubMembershipPolicy? = null)
