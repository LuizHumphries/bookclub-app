package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SharedReadingSelectedBookDetails(
    modifier: Modifier,
    title: String,
    author: String?,
    stateLabel: String?,
    timingLabel: String,
    pendingHint: String? = null,
    titleMaxLines: Int = 3,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        stateLabel?.let {
            Text(it, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
        Text(
            title,
            style = BookclubThemeValues.type.headlineLarge,
            color = BookclubThemeValues.colors.onSurface,
            maxLines = titleMaxLines,
            overflow = TextOverflow.Ellipsis,
        )
        author?.takeIf(String::isNotBlank)?.let {
            Text(
                it,
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(timingLabel, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
        pendingHint?.let {
            Text(it, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.primary)
        }
    }
}
