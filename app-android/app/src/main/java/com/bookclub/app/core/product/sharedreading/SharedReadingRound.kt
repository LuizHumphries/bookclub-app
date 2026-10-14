package com.bookclub.app.core.product.sharedreading

import com.bookclub.app.core.product.clubs.ClubReading
import kotlinx.serialization.Serializable

@Serializable
data class SharedReadingRound(
    val id: String,
    val clubId: String,
    val clubBookId: String,
    val state: String,
    val startsAt: String,
    val deadlineAt: String,
    val durationDays: Int,
    val lateJoinPolicySnapshot: String? = null,
    val startedAt: String? = null,
    val finalizedAt: String? = null,
    val readings: List<ClubReading> = emptyList(),
)

@Serializable
data class SharedReadingRoundsResponse(
    val rounds: List<SharedReadingRound> = emptyList(),
    val page: Int = 1,
    val limit: Int = 0,
    val hasNextPage: Boolean = false,
)
