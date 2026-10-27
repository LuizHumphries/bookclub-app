package com.bookclub.app.feature.badges.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun BadgesFailureState(copy: BookclubCopy, retry: () -> Unit) {
    BookclubEmptyState(copy.text("badgesFailedTitle"), copy.text("badgesFailedBody"), Icons.Outlined.Refresh,
        accent = BookclubThemeValues.accents.cobalt, action = copy.text("clubRetry"), onAction = retry)
}
