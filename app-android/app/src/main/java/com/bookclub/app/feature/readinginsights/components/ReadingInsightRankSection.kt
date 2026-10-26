package com.bookclub.app.feature.readinginsights.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.readinginsights.models.ReadingInsightRank
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ReadingInsightRankSection(
    title: String,
    items: List<ReadingInsightRank>,
    emptyText: String,
    copy: BookclubCopy,
    identifier: String,
) {
    Column(modifier = Modifier.testTag(identifier), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(BookclubSpace.stackSm)) {
        Text(
            title,
            style = BookclubThemeValues.type.headlineLarge,
            color = BookclubThemeValues.colors.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        if (items.isEmpty()) {
            Text(emptyText, style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
        items.forEach { InsightValue(it.name, it.books.toString()) }
    }
}
