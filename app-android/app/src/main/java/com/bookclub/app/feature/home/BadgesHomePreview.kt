package com.bookclub.app.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.app.AppRoute
import com.bookclub.app.feature.badges.state.BadgesLoadState
import com.bookclub.app.app.BadgesUiState
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.RecompositionProbe
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Home's compact preview is intentionally derived from the same collection state. */
@Composable
fun BadgesHomePreview(language: ProductLanguage, badges: BadgesUiState, copy: ProductCopy, actions: BookclubActions) {
    RecompositionProbe("BadgesHomePreview")
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        Row {
            Text(
                copy.text("badgesTitle", language),
                modifier = Modifier.weight(1f).alignByBaseline().semantics { heading() },
                style = BookclubThemeValues.type.headlineLarge,
                color = BookclubThemeValues.colors.onSurface,
            )
            if (badges.state != BadgesLoadState.Idle && badges.state != BadgesLoadState.Loading && badges.items.isNotEmpty()) {
                Text(
                    copy.text("badgeViewAll", language),
                    modifier = Modifier
                        .padding(start = BookclubSpace.s1)
                        .alignByBaseline()
                        .heightIn(min = BookclubSpace.minimumTouchTarget)
                        .clickable(role = Role.Button) { actions.openDetail(AppRoute.Badges()) },
                    style = BookclubThemeValues.type.labelBold,
                    color = BookclubThemeValues.colors.primary,
                )
            }
        }
        when {
            (badges.state == BadgesLoadState.Idle || badges.state == BadgesLoadState.Loading) && badges.items.isEmpty() ->
                HomeBadgeLoadingState(copy.text("badgesLoading", language))
            badges.state == BadgesLoadState.Failed && badges.items.isEmpty() ->
                BookclubNotice(
                    copy.text("badgesFailedBody", language),
                    isError = true,
                )
            badges.state == BadgesLoadState.SessionLost ->
                BookclubNotice(
                    copy.text("badgesFailedBody", language),
                    isError = true,
                )
            badges.state == BadgesLoadState.Loaded && badges.items.isEmpty() ->
                HomeBadgeFeatureCard(language, badges, copy, actions, featured = null)
            badges.items.isNotEmpty() -> {
                val featured = badges.items.firstOrNull { it.earnedAt != null }
                if (badges.state == BadgesLoadState.Failed) {
                    BookclubNotice(
                        badges.errorMessage ?: copy.text("badgesFailedBody", language),
                        isError = true,
                    )
                }
                HomeBadgeFeatureCard(language, badges, copy, actions, featured = featured)
            }
        }
    }
}
