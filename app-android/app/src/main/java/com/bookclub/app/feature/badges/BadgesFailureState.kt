package com.bookclub.app.feature.badges

import com.bookclub.app.feature.badges.models.*

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubEmptyState

@Composable
internal fun BadgesFailureState(copy: ProductCopy, language: ProductLanguage, actions: BookclubActions) {
    BookclubEmptyState(
        title = copy.text("badgesFailedTitle", language),
        body = copy.text("badgesFailedBody", language),
        icon = Icons.Outlined.Refresh,
        action = copy.text("clubRetry", language),
        onAction = { actions.loadBadges(true) },
    )
}
