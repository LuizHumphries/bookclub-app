package com.bookclub.app.feature.sharedreading.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SharedReadingHistoryRow(title: String, finishedText: String) {
    BookclubCard {
        Text(title)
        Text(finishedText, color = BookclubThemeValues.colors.onSurfaceVariant)
    }
}
