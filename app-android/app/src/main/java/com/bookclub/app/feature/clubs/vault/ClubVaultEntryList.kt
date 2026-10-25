package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

/** Shared reviews: loading rows, error, empty state, first card and "view more". */
@Composable
internal fun ClubVaultEntryList(
    shared: List<SharedClubBookEntry>?,
    sharedError: String?,
    local: LibraryEntry?,
    clubId: String,
    clubBookId: String,
    viewerMembershipId: String?,
    viewerTrackedPages: Int?,
    allEntriesOpen: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    onAllEntriesOpenChange: (Boolean) -> Unit,
) {
    when {
        shared == null && sharedError == null ->
            ClubVaultLoadingRows(copy.text("clubVaultLoading", language))
        sharedError != null && shared == null -> BookclubNotice(sharedError, true)
        else -> {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
                sharedError?.let { BookclubNotice(it, true) }
                val inTab = shared.orEmpty().filter { entry ->
                    entry.visibleAnnotations.any { it.isReview }
                }
                if (inTab.isEmpty()) {
                    BookclubEmptyState(
                        copy.text("clubVaultReviewsEmptyTitle", language),
                        copy.text("clubVaultReviewsEmptyBody", language),
                        Icons.Outlined.StarOutline,
                        accent = BookclubThemeValues.accents.lagoon,
                    )
                } else {
                    inTab.take(1).forEach {
                        ClubVaultEntry(
                            entry = it,
                            clubId = clubId,
                            clubBookId = clubBookId,
                            copy = copy,
                            language = language,
                            actions = actions,
                            isViewer = it.membershipId == viewerMembershipId,
                            viewerRating = local?.userBook?.rating,
                            viewerTrackedPages = viewerTrackedPages,
                        )
                    }
                    if (inTab.size > 1) {
                        BookclubButton(
                            label = copy.text("bookViewMore", language),
                            onClick = { onAllEntriesOpenChange(true) },
                            modifier = Modifier.testTag("club.annotations.view-more"),
                            variant = BookclubButtonVariant.Tonal,
                            size = BookclubButtonSize.Medium,
                        )
                    }
                    if (allEntriesOpen) {
                        ClubEntriesSheet(
                            entries = inTab,
                            clubId = clubId,
                            clubBookId = clubBookId,
                            copy = copy,
                            language = language,
                            actions = actions,
                            viewerMembershipId = viewerMembershipId,
                            viewerRating = local?.userBook?.rating,
                            viewerTrackedPages = viewerTrackedPages,
                            onDismiss = { onAllEntriesOpenChange(false) },
                        )
                    }
                }
            }
        }
    }
}
