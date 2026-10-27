package com.bookclub.app.feature.readinginsights.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Android equivalent of SwiftUI LabeledContent for Retrospectiva facts. */
@Composable
internal fun InsightValue(label: String, value: String, style: TextStyle = BookclubThemeValues.type.bodyMedium) {
    Row(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = "$label, $value" },
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = style, color = BookclubThemeValues.colors.onSurface)
        Text(value, style = style, color = BookclubThemeValues.colors.onSurface)
    }
}
