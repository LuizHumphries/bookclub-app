package com.bookclub.app.feature.clubs.models

@kotlinx.serialization.Serializable
data class APIClubReading(
    val id: String,
    val clubMembershipId: String,
    val clubBookId: String,
    val trackedPages: Long? = null,
    val outcome: String? = null,
    val startedAt: String? = null,
    val resolvedAt: String? = null,
    val sharedReadingRoundId: String? = null,
    val lifecycle: String? = null,
) {
    val isLifecycleActive: Boolean get() = lifecycle == null || lifecycle == "active"
}

@kotlinx.serialization.Serializable
data class APIClubReadingsResponse(val readings: List<APIClubReading>)
