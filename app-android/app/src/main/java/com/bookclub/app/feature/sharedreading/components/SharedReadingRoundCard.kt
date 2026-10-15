package com.bookclub.app.feature.sharedreading.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SharedReadingRoundCard(
    state: String,
    title: String,
    deadlineText: String,
    copy: ProductCopy,
    language: ProductLanguage,
    content: @Composable () -> Unit,
) {
    BookclubCard {
        Text(
            when (state) {
                "active" -> copy.text("sharedReadingNow", language)
                "scheduled" -> copy.text("sharedReadingStartsSoon", language)
                else -> copy.text("sharedReadingStateUnavailable", language)
            },
            color = BookclubThemeValues.colors.primary,
        )
        Text(
            title,
            style = BookclubThemeValues.type.headlineSmall,
        )
        Text(
            deadlineText,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        content()
    }
}
