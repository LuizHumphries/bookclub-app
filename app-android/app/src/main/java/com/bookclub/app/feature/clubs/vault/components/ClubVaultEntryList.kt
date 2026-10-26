package com.bookclub.app.feature.clubs.vault.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.vault.models.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Reviews
import com.bookclub.app.feature.clubs.vault.ClubVaultLoadingRows

@Composable
internal fun ClubVaultEntryList(copy: BookclubCopy, isInitialLoad: Boolean, errorMessage: String?, hasEntries: Boolean,
    reviewEntries: List<APIClubBookShared>, viewerMembershipID: String?, viewerRating: Double?, viewerTrackedPages: Long?,
    onViewMore: () -> Unit, onReport: (APIClubBookAnnotation) -> Unit) {
    when {
        isInitialLoad -> ClubVaultLoadingRows(copy.text("clubVaultLoading"))
        errorMessage != null && !hasEntries -> BookclubNotice(errorMessage, true)
        else -> Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
            errorMessage?.let { BookclubNotice(it, true) }
            if (reviewEntries.isEmpty()) BookclubEmptyState(copy.text("clubVaultReviewsEmptyTitle"), copy.text("clubVaultReviewsEmptyBody"), Icons.Outlined.Reviews, accent = BookclubThemeValues.accents.lagoon)
            else {
                reviewEntries.take(1).forEach { ClubVaultEntry(it, copy, it.membershipId == viewerMembershipID, viewerRating, viewerTrackedPages, onReport = onReport) }
                if (reviewEntries.size > 1) BookclubButton(copy.text("bookViewMore"), onViewMore, modifier = Modifier.testTag("club.annotations.view-more"), variant = BookclubButtonVariant.Tonal, size = BookclubButtonSize.Medium)
            }
        }
    }
}
