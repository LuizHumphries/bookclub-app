package com.bookclub.app.feature.clubs.detail

import androidx.compose.runtime.Composable
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.ClubsUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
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
            ClubDetailErrorState(
                message = clubsState.detailErrors[clubId] ?: copy.text("clubLoadFailed", language),
                isRetrying = isLoading,
                copy = copy,
                language = language,
                onRetry = { actions.loadClub(clubId, true) },
            )
        }
    }
}
