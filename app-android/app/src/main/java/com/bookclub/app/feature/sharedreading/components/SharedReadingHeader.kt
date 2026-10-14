package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SharedReadingHeader(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        Text(
            title,
            style = BookclubThemeValues.type.headlineMedium,
        )
        Text(
            subtitle,
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
    }
}
