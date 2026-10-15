package com.bookclub.app.core.product.streak

import kotlinx.serialization.Serializable

/** GET /v1/reading-stats. Streak math and the tier are server-owned. */
@Serializable
data class ReadingStats(
    val timeZone: String = "UTC",
    val asOfDate: String = "",
    val pagesAdvanced: Int = 0,
    val activeDays: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val flameTier: FlameTier = FlameTier.None,
    val completedBooks: Int = 0,
    val currentClubs: Int = 0,
)
