package com.bookclub.app.feature.clubs.detail

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.theme.BookclubThemeValues

/** The club could not be loaded and nothing is cached: a message and a retry. */
@Composable
internal fun ClubDetailErrorState(
    message: String,
    isRetrying: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onRetry: () -> Unit,
) {
    BookclubEmptyState(
        title = copy.text("clubLoadFailedTitle", language),
        body = message,
        icon = Icons.Outlined.Groups,
        accent = BookclubThemeValues.accents.lagoon,
        action = copy.text("clubRetry", language),
        onAction = onRetry,
        isLoading = isRetrying,
    )
}
