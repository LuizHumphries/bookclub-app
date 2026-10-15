package com.bookclub.app.feature.clubs.detail

import androidx.compose.runtime.Composable
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.ClubsUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubNoticeLeading

/** What the club's refresh is doing right now: a refresh in progress, or a detail failure with its retry. */
@Composable
internal fun ClubLifecycleStatus(
    clubId: String,
    clubsState: ClubsUiState,
    isLoading: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    val acceptedRefresh = clubId in clubsState.acceptedMutationRefreshClubIds
    if (isLoading && acceptedRefresh) {
        BookclubNotice(
            copy.text("clubLifecycleRefreshing", language),
            leading = BookclubNoticeLeading.Progress,
        )
    }
    clubsState.detailErrors[clubId]?.let { error ->
        BookclubNotice(
            if (acceptedRefresh) copy.text("clubLifecycleRefreshFailed", language) else error,
            true,
        )
        BookclubButton(
            copy.text(if (acceptedRefresh) "clubLifecycleRefresh" else "clubRetry", language),
            onClick = { actions.loadClub(clubId, true) },
            variant = BookclubButtonVariant.Text,
            size = BookclubButtonSize.Medium,
            enabled = !isLoading,
            isLoading = isLoading,
        )
    }
}
