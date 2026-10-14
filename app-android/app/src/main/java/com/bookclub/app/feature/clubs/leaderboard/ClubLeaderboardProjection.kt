package com.bookclub.app.feature.clubs.leaderboard

import com.bookclub.app.core.product.clubs.ClubBook

internal data class ClubLeaderboardProjection(
    val scopes: List<ClubBook>,
    val rows: List<ClubLeaderboardRow>,
    val hasActiveReaders: Boolean,
) {
    fun displayedRank(index: Int): Int = if (hasActiveReaders) index + 1 else 0
}
