package com.bookclub.app.feature.search

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bookclub.app.ui.theme.BookclubThemeValues

/** A titled value in the details row (publisher, year, pages). */
@Composable
internal fun SearchDetailFact(title: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(title, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
        Text(value, style = BookclubThemeValues.type.labelBold)
    }
}
