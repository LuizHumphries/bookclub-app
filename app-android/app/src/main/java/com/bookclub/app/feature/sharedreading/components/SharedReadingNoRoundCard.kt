package com.bookclub.app.feature.sharedreading.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SharedReadingNoRoundCard(label: String) {
    BookclubCard {
        Text(
            label,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
    }
}
