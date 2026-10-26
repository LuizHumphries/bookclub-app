package com.bookclub.app.feature.readinginsights.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.advancedStatsAverageDays
import com.bookclub.app.core.copy.advancedStatsBooks
import com.bookclub.app.core.copy.advancedStatsDNF
import com.bookclub.app.core.copy.advancedStatsLongestBook
import com.bookclub.app.core.copy.advancedStatsMonthFacts
import com.bookclub.app.core.copy.advancedStatsNoAverage
import com.bookclub.app.core.copy.advancedStatsPages
import com.bookclub.app.core.copy.advancedStatsShortestBook
import com.bookclub.app.core.copy.readingGoalBooksCount
import com.bookclub.app.core.copy.readingGoalNumber
import com.bookclub.app.core.copy.readingGoalReached
import com.bookclub.app.core.copy.retrospectivaActiveDays
import com.bookclub.app.core.copy.retrospectivaActivity
import com.bookclub.app.core.copy.retrospectivaAuthors
import com.bookclub.app.core.copy.retrospectivaBestBook
import com.bookclub.app.core.copy.retrospectivaBooks
import com.bookclub.app.core.copy.retrospectivaClubs
import com.bookclub.app.core.copy.retrospectivaEmpty
import com.bookclub.app.core.copy.retrospectivaFirstBook
import com.bookclub.app.core.copy.retrospectivaGenres
import com.bookclub.app.core.copy.retrospectivaGoal
import com.bookclub.app.core.copy.retrospectivaLastBook
import com.bookclub.app.core.copy.retrospectivaStreakDays
import com.bookclub.app.core.copy.retrospectivaTotals
import com.bookclub.app.feature.readinginsights.models.RetrospectivaSnapshot
import com.bookclub.app.feature.readinginsights.models.ReadingInsightBook
import com.bookclub.app.feature.readinginsights.models.RetrospectivaStoryPageKind
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun RetrospectivaStoryPage(
    kind: RetrospectivaStoryPageKind,
    snapshot: RetrospectivaSnapshot,
    copy: BookclubCopy,
) {
    val title = when (kind) {
        RetrospectivaStoryPageKind.totals -> copy.retrospectivaTotals
        RetrospectivaStoryPageKind.goal -> copy.retrospectivaGoal
        RetrospectivaStoryPageKind.books -> copy.retrospectivaBooks
        RetrospectivaStoryPageKind.genres -> copy.retrospectivaGenres
        RetrospectivaStoryPageKind.authors -> copy.retrospectivaAuthors
        RetrospectivaStoryPageKind.activity -> copy.retrospectivaActivity
        RetrospectivaStoryPageKind.clubs -> copy.retrospectivaClubs
    }
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = BookclubThemeValues.colors.surfaceContainerLowest,
        shape = RoundedCornerShape(BookclubRadius.card),
    ) {
        CompositionLocalProvider(LocalTextStyle provides BookclubThemeValues.type.bodyMedium) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(BookclubSpace.s2),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
            ) {
                Text(
                    title,
                    style = BookclubThemeValues.type.headlineLarge,
                    color = BookclubThemeValues.colors.primary,
                    modifier = Modifier.semantics { heading() },
                )
                when (kind) {
                    RetrospectivaStoryPageKind.totals -> {
                        Text(copy.advancedStatsMonthFacts(snapshot.totals.booksFinished, snapshot.totals.pagesFinished), style = BookclubThemeValues.type.headlineMedium)
                        InsightValue(copy.advancedStatsDNF, snapshot.totals.dnfCount.toString())
                        InsightValue(copy.advancedStatsAverageDays, snapshot.totals.averageDaysToFinish?.let(copy::readingGoalNumber) ?: copy.advancedStatsNoAverage)
                        snapshot.totals.longestBook?.let { InsightValue(copy.advancedStatsLongestBook, it.title) }
                        snapshot.totals.shortestBook?.let { InsightValue(copy.advancedStatsShortestBook, it.title) }
                    }
                    RetrospectivaStoryPageKind.goal -> snapshot.goal?.let { goal ->
                        Text(copy.readingGoalBooksCount(goal.finishedCount, goal.targetBooks))
                        if (goal.reached) Text(copy.readingGoalReached)
                    } ?: Text(copy.retrospectivaEmpty)
                    RetrospectivaStoryPageKind.books -> {
                        RetrospectivaBook(copy.retrospectivaBestBook, snapshot.bestRatedBook)
                        RetrospectivaBook(copy.retrospectivaFirstBook, snapshot.firstBook)
                        RetrospectivaBook(copy.retrospectivaLastBook, snapshot.lastBook)
                        if (snapshot.bestRatedBook == null && snapshot.firstBook == null && snapshot.lastBook == null) Text(copy.retrospectivaEmpty)
                    }
                    RetrospectivaStoryPageKind.genres -> {
                        snapshot.topGenres.forEach { InsightValue(it.name, it.books.toString()) }
                        if (snapshot.topGenres.isEmpty()) Text(copy.retrospectivaEmpty)
                    }
                    RetrospectivaStoryPageKind.authors -> {
                        snapshot.topAuthors.forEach { InsightValue(it.name, it.books.toString()) }
                        if (snapshot.topAuthors.isEmpty()) Text(copy.retrospectivaEmpty)
                    }
                    RetrospectivaStoryPageKind.activity -> {
                        Text(copy.retrospectivaStreakDays(snapshot.streakRecord))
                        snapshot.heatmap.forEach { month -> InsightValue(month.month.toString(), copy.retrospectivaActiveDays(month.activeDays) + " · ${month.pagesAdvanced}") }
                    }
                    RetrospectivaStoryPageKind.clubs -> {
                        snapshot.clubsReadWith.forEach { InsightValue(it.name, it.readings.toString()) }
                        if (snapshot.clubsReadWith.isEmpty()) Text(copy.retrospectivaEmpty)
                    }
                }
            }
        }
    }
}

@Composable
private fun RetrospectivaBook(label: String, book: ReadingInsightBook?) {
    if (book == null) return
    Row(
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookclubCover(
            title = book.title,
            imageReference = book.coverImageUrl,
            modifier = Modifier.clearAndSetSemantics { },
            width = BookclubCoverMetric.smallWidth,
        )
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
            Text(label, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
            Text(book.title, style = BookclubThemeValues.type.labelBold)
        }
    }
}
