package com.bookclub.app.feature.readinginsights.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.advancedStatsRatings
import com.bookclub.app.core.copy.readingGoalNumber
import com.bookclub.app.feature.readinginsights.models.ReadingInsightRating
import com.bookclub.app.ui.theme.BookclubSpace

@Composable
internal fun AdvancedStatsRatingsSection(items: List<ReadingInsightRating>, copy: BookclubCopy) {
    Column(
        modifier = Modifier.testTag("advanced-stats.ratings"),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        Text(copy.advancedStatsRatings, style = com.bookclub.app.ui.theme.BookclubThemeValues.type.headlineLarge, modifier = Modifier.semantics { heading() })
        items.forEach { InsightValue(copy.readingGoalNumber(it.rating), it.count.toString()) }
    }
}
