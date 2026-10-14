package com.bookclub.app.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BadgesLoadState
import com.bookclub.app.app.BadgesUiState
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.RecompositionProbe
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Home's compact preview is intentionally derived from the same collection state. */
@Composable
fun BadgesHomePreview(language: ProductLanguage, badges: BadgesUiState, copy: ProductCopy, actions: BookclubActions) {
    RecompositionProbe("BadgesHomePreview")
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                copy.text("badgesTitle", language),
                modifier = Modifier.weight(1f),
                style = BookclubThemeValues.type.headlineLarge,
                color = BookclubThemeValues.colors.onSurface,
            )
            if (badges.items.isNotEmpty()) {
                BookclubButton(
                    label = copy.text("badgeViewAll", language),
                    onClick = { actions.openDetail(com.bookclub.app.app.AppRoute.Badges()) },
                    modifier = Modifier,
                    variant = BookclubButtonVariant.Text,
                    size = BookclubButtonSize.Small,
                    fullWidth = false,
                )
            }
        }
        when {
            (badges.state == BadgesLoadState.Idle || badges.state == BadgesLoadState.Loading) && badges.items.isEmpty() ->
                HomeBadgeLoadingState(copy.text("badgesLoading", language))
            badges.state == BadgesLoadState.Failed && badges.items.isEmpty() ->
                androidx.compose.material3.Text(
                    copy.text("badgesFailedBody", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.error,
                )
            badges.state == BadgesLoadState.SessionLost ->
                androidx.compose.material3.Text(
                    copy.text("badgesFailedBody", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.error,
                )
            badges.state == BadgesLoadState.Loaded && badges.items.isEmpty() ->
                HomeBadgeFeatureCard(language, badges, copy, actions, featured = null)
            badges.items.isNotEmpty() -> {
                val featured = badges.items.firstOrNull { it.earnedAt != null }
                if (badges.state == BadgesLoadState.Failed) {
                    androidx.compose.material3.Text(
                        badges.errorMessage ?: copy.text("badgesFailedBody", language),
                        style = BookclubThemeValues.type.bodyMedium,
                        color = BookclubThemeValues.colors.error,
                    )
                }
                HomeBadgeFeatureCard(language, badges, copy, actions, featured = featured)
            }
        }
    }
}
