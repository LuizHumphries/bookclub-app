package com.bookclub.app.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** A single "Label  value" line in the details page. */
@Composable
internal fun SearchDetailLine(title: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        Text(title, modifier = Modifier.alignByBaseline(), style = BookclubThemeValues.type.labelBold, color = BookclubThemeValues.colors.onSurfaceVariant)
        Text(value, modifier = Modifier.weight(1f).alignByBaseline(), style = BookclubThemeValues.type.bodyMedium)
    }
}
