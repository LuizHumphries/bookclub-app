package com.bookclub.app.feature.clubs.detail.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.detail.models.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

@Composable
internal fun ClubDetailHeader(club: APIClub, copy: BookclubCopy, memberCount: Int, bookCount: Int, pageCount: Long, dayCount: Int,
    hasPendingPastReadReviews: Boolean, pastReadReviewError: String?, isLoadingPastReadReviews: Boolean,
    onReviewPastReads: () -> Unit, onRetryPastReadReviews: () -> Unit, onOpenMembers: () -> Unit, onOpenBooks: () -> Unit,
    status: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
        ClubIdentityHeader(club, copy, memberCount)
        if (club.state.isReadOnly) ClubReadOnlyNotice(club.state, copy)
        status()
        if (hasPendingPastReadReviews) ClubPastReadReviewBanner(copy, onReviewPastReads)
        pastReadReviewError?.let { ClubPastReadReviewError(copy, it, isLoadingPastReadReviews, onRetryPastReadReviews) }
        ClubStatsStrip(memberCount, bookCount, pageCount, dayCount, copy, onOpenMembers, onOpenBooks)
    }
}
