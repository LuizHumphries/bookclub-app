package com.bookclub.app.feature.clubs.detail

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.runtime.Composable
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.ClubsUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop

/** Club detail page while no snapshot exists yet: loading, or a retryable failure. */
@Composable
internal fun ClubDetailMissingState(
    clubId: String,
    clubsState: ClubsUiState,
    isLoading: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.ClubDetail,
        bottomPadding = BookclubSpace.s1,
    ) {
        BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
        if (clubsState.detailErrors[clubId] == null) {
            ClubDetailLoadingState(copy.text("clubLoading", language))
        } else {
            BookclubEmptyState(
                title = copy.text("clubLoadFailedTitle", language),
                body = clubsState.detailErrors[clubId] ?: copy.text("clubLoadFailed", language),
                icon = Icons.Outlined.Groups,
                accent = BookclubThemeValues.accents.lagoon,
                action = copy.text("clubRetry", language),
                onAction = { actions.loadClub(clubId, true) },
                isLoading = isLoading,
            )
        }
    }
}
