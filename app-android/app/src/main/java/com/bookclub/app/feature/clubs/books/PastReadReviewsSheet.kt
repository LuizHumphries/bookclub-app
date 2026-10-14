package com.bookclub.app.feature.clubs.books

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.PastReadReviewsLoadState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.PastReadReview
import com.bookclub.app.feature.clubs.overview.CancelSheet
import com.bookclub.app.feature.clubs.overview.ClubSheetColumn
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubNoticeLeading
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun PastReadReviewsSheet(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val reviews = state.product.clubs.pastReadReviews[clubId].orEmpty()
        .filter(PastReadReview::pendingReview)
    val loadState = state.product.clubs.pastReadReviewStates[clubId] ?: PastReadReviewsLoadState.Idle
    val error = state.product.clubs.pastReadReviewErrors[clubId]
    val isMutating = state.product.clubs.isMutating
    LaunchedEffect(clubId) { actions.loadPastReadReviews(clubId, false) }

    ClubSheetColumn {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                copy.text("clubPastReadReviewTitle", language),
                modifier = Modifier.weight(1f),
                style = BookclubThemeValues.type.headlineMedium,
            )
            BookclubIconButton(
                icon = Icons.Outlined.Close,
                contentDescription = copy.text("closeAction", language),
                onClick = actions.dismissSheet,
            )
        }
        Text(
            copy.text("clubPastReadReviewSubtitle", language),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        if (loadState == PastReadReviewsLoadState.Loading && reviews.isEmpty()) {
            CircularProgressIndicator(color = BookclubThemeValues.colors.primary)
        } else if (error != null && reviews.isEmpty()) {
            BookclubNotice(error, true)
            BookclubButton(
                copy.text("clubRetry", language),
                onClick = { actions.loadPastReadReviews(clubId, true) },
                variant = BookclubButtonVariant.Text,
                enabled = loadState != PastReadReviewsLoadState.Loading,
                isLoading = loadState == PastReadReviewsLoadState.Loading,
            )
        } else if (loadState == PastReadReviewsLoadState.Loaded && reviews.isEmpty()) {
            // intentionally no CTA: an empty review queue has nothing to resolve; new imports appear after refresh.
            BookclubEmptyState(
                title = copy.text("clubPastReadReviewEmpty", language),
                body = copy.text("clubPastReadReviewSubtitle", language),
                icon = Icons.Outlined.AutoStories,
                accent = BookclubThemeValues.accents.cobalt,
            )
        } else {
            if (loadState == PastReadReviewsLoadState.Refreshing) {
                BookclubNotice(copy.text("clubLoading", language), leading = com.bookclub.app.ui.components.BookclubNoticeLeading.Progress)
            }
            reviews.forEach { review ->
                PastReadReviewCard(review, language, copy, actions, clubId, isMutating)
            }
            error?.let {
                BookclubNotice(it, true)
                BookclubButton(
                    copy.text("clubPastReadReviewRetry", language),
                    onClick = { actions.loadPastReadReviews(clubId, true) },
                    variant = BookclubButtonVariant.Text,
                    enabled = loadState != PastReadReviewsLoadState.Refreshing,
                    isLoading = loadState == PastReadReviewsLoadState.Refreshing,
                )
            }
        }
        CancelSheet(language, copy, actions, enabled = !isMutating)
    }
}

@Composable
private fun PastReadReviewCard(
    review: PastReadReview,
    language: ProductLanguage,
    copy: ProductCopy,
    actions: BookclubActions,
    clubId: String,
    isMutating: Boolean,
) {
    BookclubCard(contentPadding = BookclubSpace.cardPadding) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
        ) {
            BookclubCover(
                review.book.title,
                review.book.normalizedCoverUrl,
                width = BookclubCoverMetric.smallWidth,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
                Text(review.book.title, style = BookclubThemeValues.type.headlineSmall)
                Text(
                    review.book.authorLine,
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (review.pendingReview) {
                    Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                        BookclubButton(
                            copy.text("clubPastReadReviewRead", language),
                            onClick = { actions.resolvePastReadReview(clubId, review.clubBookId, "read") },
                            variant = BookclubButtonVariant.Tonal,
                            size = BookclubButtonSize.Small,
                            fullWidth = false,
                            enabled = !isMutating,
                        )
                        BookclubButton(
                            copy.text("clubPastReadReviewNotRead", language),
                            onClick = { actions.resolvePastReadReview(clubId, review.clubBookId, "not_read") },
                            variant = BookclubButtonVariant.Text,
                            size = BookclubButtonSize.Small,
                            fullWidth = false,
                            enabled = !isMutating,
                        )
                    }
                }
            }
        }
    }
}
