package com.bookclub.app.feature.clubs.services.contract

import com.bookclub.app.feature.clubs.models.APIClubUser
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class APIClubLeaderboardEntry(
    val rank: Int,
    @SerialName("membershipId") val membershipID: String,
    val user: APIClubUser,
    val trackedPages: Long,
    val activeDays: Int,
    val currentStreak: Int,
    val longestStreak: Int,
    val completedBooks: Int,
) {
    val id: String get() = membershipID
}

@Serializable
data class APIClubLeaderboard(val metric: String, val entries: List<APIClubLeaderboardEntry>)
