package com.bookclub.app.feature.readinginsights.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.advancedStatsMonthFacts
import com.bookclub.app.core.copy.advancedStatsMonthly
import com.bookclub.app.feature.readinginsights.models.ReadingInsightMonth
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun AdvancedStatsMonthlySection(items: List<ReadingInsightMonth>, copy: BookclubCopy) {
    Column(
        modifier = Modifier.testTag("advanced-stats.monthly"),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        Text(copy.advancedStatsMonthly, style = BookclubThemeValues.type.headlineLarge, modifier = Modifier.semantics { heading() })
        items.forEach { InsightValue(it.month, copy.advancedStatsMonthFacts(it.books, it.pages)) }
    }
}
