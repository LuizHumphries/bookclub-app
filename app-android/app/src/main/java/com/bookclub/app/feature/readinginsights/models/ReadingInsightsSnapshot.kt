package com.bookclub.app.feature.readinginsights.models

import kotlinx.serialization.Serializable

data class ReadingInsightsRange(val from: String, val to: String)

@Serializable
data class ReadingInsightBook(
    val bookId: String,
    val title: String,
    val coverImageUrl: String? = null,
    val pageCount: Int,
    val rating: Double? = null,
    val finishedOn: String,
)

@Serializable
data class ReadingInsightRank(val name: String, val books: Int)

@Serializable
data class ReadingInsightRating(val rating: Double, val count: Int)

@Serializable
data class ReadingInsightMonth(val month: String, val books: Int, val pages: Int)

@Serializable
data class ReadingInsightGoal(
    val year: Int,
    val targetBooks: Int,
    val finishedCount: Int,
    val reached: Boolean,
)

@Serializable
data class AdvancedStatsSnapshot(
    val timeZone: String,
    val from: String,
    val to: String,
    val booksFinished: Int,
    val pagesFinished: Int,
    val dnfCount: Int,
    val averageDaysToFinish: Double? = null,
    val longestBook: ReadingInsightBook? = null,
    val shortestBook: ReadingInsightBook? = null,
    val genres: List<ReadingInsightRank>,
    val authors: List<ReadingInsightRank>,
    val ratingDistribution: List<ReadingInsightRating>,
    val monthly: List<ReadingInsightMonth>,
    val goalHistory: List<ReadingInsightGoal>,
) {
    val range: ReadingInsightsRange get() = ReadingInsightsRange(from, to)
}

@Serializable
data class RetrospectivaTotals(
    val booksFinished: Int,
    val pagesFinished: Int,
    val dnfCount: Int,
    val averageDaysToFinish: Double? = null,
    val longestBook: ReadingInsightBook? = null,
    val shortestBook: ReadingInsightBook? = null,
)

@Serializable
data class RetrospectivaHeatmapMonth(val month: Int, val activeDays: Int, val pagesAdvanced: Int)

@Serializable
data class RetrospectivaClub(val clubId: String, val name: String, val readings: Int)

@Serializable
data class UnlockedRetrospectivaYears(val years: List<Int>)

@Serializable
data class RetrospectivaSnapshot(
    val year: Int,
    val timeZone: String,
    val totals: RetrospectivaTotals,
    val goal: ReadingInsightGoal? = null,
    val topGenres: List<ReadingInsightRank>,
    val topAuthors: List<ReadingInsightRank>,
    val bestRatedBook: ReadingInsightBook? = null,
    val firstBook: ReadingInsightBook? = null,
    val lastBook: ReadingInsightBook? = null,
    val streakRecord: Int,
    val heatmap: List<RetrospectivaHeatmapMonth>,
    val clubsReadWith: List<RetrospectivaClub>,
)

enum class RetrospectivaStoryPageKind {
    totals, goal, books, genres, authors, activity, clubs,
}

