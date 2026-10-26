package com.bookclub.app.feature.readinginsights.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.advancedStatsAverageDays
import com.bookclub.app.core.copy.advancedStatsBooks
import com.bookclub.app.core.copy.advancedStatsDNF
import com.bookclub.app.core.copy.advancedStatsEmpty
import com.bookclub.app.core.copy.advancedStatsLongestBook
import com.bookclub.app.core.copy.advancedStatsNoAverage
import com.bookclub.app.core.copy.advancedStatsPages
import com.bookclub.app.core.copy.advancedStatsShortestBook
import com.bookclub.app.core.copy.readingGoalNumber
import com.bookclub.app.feature.readinginsights.models.AdvancedStatsSnapshot
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun AdvancedStatsSummaryCard(snapshot: AdvancedStatsSnapshot, copy: BookclubCopy) {
    BookclubCard(
        modifier = Modifier.testTag("advanced-stats.summary"),
        contentPadding = BookclubSpace.s2,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            InsightValue(copy.advancedStatsBooks, snapshot.booksFinished.toString())
            InsightValue(copy.advancedStatsPages, snapshot.pagesFinished.toString())
            InsightValue(copy.advancedStatsDNF, snapshot.dnfCount.toString())
            InsightValue(
                copy.advancedStatsAverageDays,
                snapshot.averageDaysToFinish?.let(copy::readingGoalNumber) ?: copy.advancedStatsNoAverage,
            )
            snapshot.longestBook?.let { InsightValue(copy.advancedStatsLongestBook, it.title) }
            snapshot.shortestBook?.let { InsightValue(copy.advancedStatsShortestBook, it.title) }
            if (snapshot.booksFinished == 0) {
                Text(
                    copy.advancedStatsEmpty,
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun InsightValue(
    label: String,
    value: String,
    style: TextStyle = BookclubThemeValues.type.bodyMedium,
) {
    Row(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
            contentDescription = "$label, $value"
        },
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = style, color = BookclubThemeValues.colors.onSurface)
        Text(value, style = style, color = BookclubThemeValues.colors.onSurface)
    }
}
