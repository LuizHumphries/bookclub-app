package com.bookclub.app.feature.clubs.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubSnapshot
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace

/**
 * The top of the club detail: identity, the read-only notice, the lifecycle status slot, the
 * past-read review prompt, mutation feedback and the stats strip.
 */
@Composable
internal fun ClubDetailHeader(
    snapshot: ClubSnapshot,
    copy: ProductCopy,
    language: ProductLanguage,
    hasPendingPastReadReviews: Boolean,
    pastReadReviewError: String?,
    isLoadingPastReadReviews: Boolean,
    mutationMessage: String?,
    mutationFailed: Boolean,
    onReviewPastReads: () -> Unit,
    onRetryPastReadReviews: () -> Unit,
    onOpenMembers: () -> Unit,
    onOpenBooks: () -> Unit,
    status: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
        ClubIdentityHeader(snapshot, copy, language)
        if (snapshot.club.state != "open") {
            ClubReadOnlyNotice(snapshot.club.state, copy, language)
        }
        status()
        if (hasPendingPastReadReviews) {
            ClubPastReadReviewBanner(copy, language, onReviewPastReads)
        }
        if (pastReadReviewError != null) {
            ClubPastReadReviewError(
                pastReadReviewError, isLoadingPastReadReviews, copy, language, onRetryPastReadReviews,
            )
        }
        mutationMessage?.let { BookclubNotice(it, mutationFailed) }
        ClubStatsStrip(snapshot, copy, language, onOpenMembers, onOpenBooks)
    }
}
