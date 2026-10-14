package com.bookclub.app.feature.clubs.detail

import androidx.compose.runtime.Composable
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.ClubsUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubSnapshot
import com.bookclub.app.feature.clubs.models.hasPendingPastReadReview
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubNoticeLeading

/** Notices and retry actions shown under the Club identity: lifecycle state, load, past-read review and mutation feedback. */
@Composable
internal fun ClubLifecycleStatus(
    clubId: String,
    snapshot: ClubSnapshot,
    clubsState: ClubsUiState,
    isLoading: Boolean,
    isPastReadReviewLoading: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    if (snapshot.club.state != "open") {
        BookclubNotice(
            copy.text(
                if (snapshot.club.state == "closed") "clubClosedNotice" else "clubUnknownStateNotice",
                language,
            ),
            false,
        )
    }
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
            enabled = !isLoading,
            isLoading = isLoading,
        )
    }
    val pastReadReviews = clubsState.pastReadReviews[clubId].orEmpty()
    val pastReadReviewError = clubsState.pastReadReviewErrors[clubId]
    if (hasPendingPastReadReview(pastReadReviews)) {
        BookclubNotice(copy.text("clubPastReadReviewNotice", language), false)
        BookclubButton(
            copy.text("clubPastReadReviewAction", language),
            onClick = { actions.showSheet(ProductSheet.PastReadReviews(clubId)) },
            variant = BookclubButtonVariant.Text,
        )
    }
    if (pastReadReviewError != null) {
        BookclubNotice(pastReadReviewError, true)
        BookclubButton(
            copy.text("clubRetry", language),
            onClick = { actions.loadPastReadReviews(clubId, true) },
            variant = BookclubButtonVariant.Text,
            enabled = !isPastReadReviewLoading,
            isLoading = isPastReadReviewLoading,
        )
    }
    clubsState.mutationMessage?.let { BookclubNotice(it, clubsState.mutationFailed) }
}
