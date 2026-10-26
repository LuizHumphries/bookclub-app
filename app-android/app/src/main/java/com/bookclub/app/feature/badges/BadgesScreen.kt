package com.bookclub.app.feature.badges

import com.bookclub.app.feature.badges.models.*

import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import com.bookclub.app.ui.theme.BookclubIconSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import com.bookclub.app.feature.badges.state.BadgesLoadState
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop

/** The shared pushed destination. Home and Account both enter this exact screen. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun BadgesScreen(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val badges = state.product.badges
    val selected = badges.selectedId?.let { selectedId -> badges.items.firstOrNull { it.id == selectedId } }

    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.Achievements,
        isRefreshing = badges.state == BadgesLoadState.Refreshing,
        onRefresh = { actions.loadBadges(true) },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            com.bookclub.app.ui.components.BookclubIconButton(
                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = copy.text("backAction", language),
                onClick = actions.closeDetail,
                modifier = Modifier
                    .size(44.dp)
                    .background(BookclubThemeValues.colors.primaryFixed, CircleShape),
                tint = BookclubThemeValues.colors.onSurface,
                iconSize = BookclubIconSize.small,
            )
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.inlineIconLabel)) {
                Text(
                    copy.text("badgesTitle", language),
                    style = BookclubThemeValues.type.headlineLarge,
                    color = BookclubThemeValues.colors.primary,
                )
                Text(
                    copy.text("badgesSubtitle", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        }

        when {
            (badges.state == BadgesLoadState.Idle || badges.state == BadgesLoadState.Loading) && badges.items.isEmpty() ->
                BadgesLoadingState(copy.text("badgesLoading", language))

            badges.state == BadgesLoadState.Failed && badges.items.isEmpty() ->
                BadgesFailureState(copy, language, actions)

            badges.state == BadgesLoadState.SessionLost ->
                // intentionally no CTA: session loss is handled by the authenticated shell; this state has no local recovery action.
                BookclubEmptyState(
                    title = copy.text("badgesFailedTitle", language),
                    body = copy.text("badgesFailedBody", language),
                    icon = Icons.Outlined.Lock,
                )

            badges.state == BadgesLoadState.Loaded && badges.items.isEmpty() ->
                // intentionally no CTA: badges are a session-owned read-only catalogue; an empty catalogue has no action to perform.
                BookclubEmptyState(
                    title = copy.text("badgesEmptyTitle", language),
                    body = copy.text("badgesEmptyBody", language),
                    icon = Icons.Outlined.EmojiEvents,
                )

            badges.items.isNotEmpty() ->
                BadgeCollection(state, copy, actions)

            else ->
                BadgesFailureState(copy, language, actions)
        }
    }

    if (selected != null) {
        // Badge detail is content-sized, but it must open fully expanded so the reader can see
        // all available copy without an initial upward drag. The detail content owns overflow
        // scrolling and caps its height below the viewport for long/accessibility text.
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            sheetState = sheetState,
            onDismissRequest = actions.closeBadgesDetail,
        ) {
            BadgeDetailSheet(
                item = selected,
                familyProgress = badges.families.firstOrNull { it.family == selected.family },
                copy = copy,
                language = language,
                onClose = actions.closeBadgesDetail,
            )
        }
    }
}
