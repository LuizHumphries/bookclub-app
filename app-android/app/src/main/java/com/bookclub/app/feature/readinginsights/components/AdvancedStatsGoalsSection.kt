package com.bookclub.app.feature.readinginsights.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.advancedStatsGoals
import com.bookclub.app.core.copy.advancedStatsNoBreakdown
import com.bookclub.app.core.copy.readingGoalBooksCount
import com.bookclub.app.core.copy.readingGoalReached
import com.bookclub.app.feature.readinginsights.models.ReadingInsightGoal
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun AdvancedStatsGoalsSection(items: List<ReadingInsightGoal>, copy: BookclubCopy) {
    Column(
        modifier = Modifier.testTag("advanced-stats.goals"),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        Text(copy.advancedStatsGoals, style = BookclubThemeValues.type.headlineLarge, modifier = Modifier.semantics { heading() })
        if (items.isEmpty()) {
            Text(
                copy.advancedStatsNoBreakdown,
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
        items.forEach { goal ->
            InsightValue(
                goal.year.toString(),
                copy.readingGoalBooksCount(goal.finishedCount, goal.targetBooks) +
                    if (goal.reached) " · ${copy.readingGoalReached}" else "",
            )
        }
    }
}
