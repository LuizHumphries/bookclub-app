package com.bookclub.app.core.product.sharedreading

import kotlinx.serialization.Serializable

@Serializable
data class SharedReadingPollOption(
    val clubBookId: String,
    val voteCount: Int,
)

@Serializable
data class SharedReadingPoll(
    val id: String,
    val clubId: String,
    val state: String,
    val selectedClubBookId: String? = null,
    val options: List<SharedReadingPollOption>,
    val totalVotes: Int,
    val viewerVoteClubBookId: String? = null,
    val createdAt: String,
    val closedAt: String? = null,
)

@Serializable
data class SharedReadingPollsResponse(
    val polls: List<SharedReadingPoll> = emptyList(),
    val page: Int = 1,
    val limit: Int = 0,
    val hasNextPage: Boolean = false,
)
