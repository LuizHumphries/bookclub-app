package com.bookclub.app.feature.clubs.detail.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.theme.BookclubThemeValues

/** The club could not be loaded and nothing is cached: a message and a retry. */
@Composable
internal fun ClubDetailErrorState(
    copy: BookclubCopy,
    message: String,
    isRetrying: Boolean,
    onRetry: () -> Unit,
) {
    BookclubEmptyState(
        title = copy.text("clubLoadFailedTitle"),
        body = message,
        icon = Icons.Outlined.Groups,
        accent = BookclubThemeValues.accents.lagoon,
        action = copy.text("clubRetry"),
        onAction = onRetry,
        isLoading = isRetrying,
    )
}
