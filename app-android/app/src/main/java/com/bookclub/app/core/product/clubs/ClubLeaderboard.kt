package com.bookclub.app.core.product.clubs

import kotlinx.serialization.Serializable

@Serializable
data class ClubLeaderboardEntry(
    val rank: Int,
    val membershipId: String,
    val user: ClubUser,
    val trackedPages: Int = 0,
    val activeDays: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val completedBooks: Int = 0,
)

@Serializable
data class ClubLeaderboard(
    val metric: String,
    val entries: List<ClubLeaderboardEntry> = emptyList(),
)
