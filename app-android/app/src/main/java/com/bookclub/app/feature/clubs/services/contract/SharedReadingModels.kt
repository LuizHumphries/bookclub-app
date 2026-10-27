package com.bookclub.app.feature.clubs.services.contract

import com.bookclub.app.feature.clubs.models.APIClubReading

enum class ClubReadingMode(val rawValue: String) { FreeChoice("free_choice"), SharedReading("shared_reading"); val id get() = rawValue }
@kotlinx.serialization.Serializable
@JvmInline value class SharedReadingRoundState(val rawValue: String) {
    companion object { val Scheduled = SharedReadingRoundState("scheduled"); val Active = SharedReadingRoundState("active"); val Finalized = SharedReadingRoundState("finalized") }
    val isKnown get() = this == Scheduled || this == Active || this == Finalized
}
@kotlinx.serialization.Serializable
data class APISharedReadingRound(val id: String, val clubId: String, val clubBookId: String, val state: SharedReadingRoundState,
    val startsAt: String, val deadlineAt: String, val durationDays: Int, val lateJoinPolicySnapshot: String? = null,
    val startedAt: String? = null, val finalizedAt: String? = null, val readings: List<APIClubReading>)
@kotlinx.serialization.Serializable
data class APISharedReadingRoundsResponse(val rounds: List<APISharedReadingRound>)
@kotlinx.serialization.Serializable
@JvmInline value class SharedReadingPollState(val rawValue: String) {
    companion object { val Open = SharedReadingPollState("open"); val Closed = SharedReadingPollState("closed") }
}
@kotlinx.serialization.Serializable
data class APISharedReadingPollOption(val clubBookId: String, val voteCount: Int)
@kotlinx.serialization.Serializable
data class APISharedReadingPoll(val id: String, val clubId: String, val state: SharedReadingPollState, val selectedClubBookId: String? = null,
    val options: List<APISharedReadingPollOption>, val totalVotes: Int, val viewerVoteClubBookId: String? = null, val createdAt: String, val closedAt: String? = null)
@kotlinx.serialization.Serializable
data class APISharedReadingPollsResponse(val polls: List<APISharedReadingPoll>)
