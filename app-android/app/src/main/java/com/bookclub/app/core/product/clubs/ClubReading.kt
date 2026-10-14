package com.bookclub.app.core.product.clubs

import kotlinx.serialization.Serializable

@Serializable
data class ClubReading(
    val id: String,
    val clubMembershipId: String,
    val clubBookId: String,
    val sharedReadingRoundId: String? = null,
    val lifecycle: String = "active",
    val trackedPages: Int? = null,
    val outcome: String? = null,
    val startedAt: String? = null,
    val resolvedAt: String? = null,
) {
    val isOpen: Boolean get() = lifecycle == "active" && outcome == null
    val isPending: Boolean get() = lifecycle == "pending"
    val isSuspended: Boolean get() = lifecycle == "suspended"
}

@Serializable
data class ClubReadingsResponse(val readings: List<ClubReading> = emptyList())
