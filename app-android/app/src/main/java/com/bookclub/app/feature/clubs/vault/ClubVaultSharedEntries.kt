package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FormatQuote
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

/** Shared notes or reviews for the active tab: loading rows, error, empty state, first card and "view more". */
@Composable
internal fun ClubVaultSharedEntries(
    shared: List<SharedClubBookEntry>?,
    sharedError: String?,
    vaultTab: String,
    local: LibraryEntry?,
    hasOwnReview: Boolean,
    clubId: String,
    clubBookId: String,
    viewerMembershipId: String?,
    viewerTrackedPages: Int?,
    allEntriesOpen: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    onRequestEditor: (() -> Unit)?,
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
                    if (vaultTab == AnnotationKind.REVIEW) {
                        entry.visibleAnnotations.any { it.isReview }
                    } else {
                        true
                    }
                }
                if (inTab.isEmpty()) {
                    val reviews = vaultTab == AnnotationKind.REVIEW
                    BookclubEmptyState(
                        copy.text(if (reviews) "clubVaultReviewsEmptyTitle" else "clubVaultEmptyTitle", language),
                        copy.text(if (reviews) "clubVaultReviewsEmptyBody" else "clubVaultEmptyBody", language),
                        if (reviews) Icons.Outlined.StarOutline else Icons.Outlined.FormatQuote,
                        accent = if (reviews) BookclubThemeValues.accents.lagoon else BookclubThemeValues.accents.amber,
                        action = local?.let {
                            copy.text(
                                when {
                                    !reviews -> "clubVaultAddNote"
                                    hasOwnReview -> "bookEditReviewShort"
                                    else -> "clubVaultAddReview"
                                },
                                language,
                            )
                        },
                        onAction = onRequestEditor,
                        actionVariant = BookclubButtonVariant.Ghost,
                    )
                } else {
                    inTab.take(1).forEach {
                        SharedVaultCard(
                            entry = it,
                            clubId = clubId,
                            clubBookId = clubBookId,
                            copy = copy,
                            language = language,
                            actions = actions,
                            isViewer = it.membershipId == viewerMembershipId,
                            viewerRating = local?.userBook?.rating,
                            viewerTrackedPages = viewerTrackedPages,
                            tab = vaultTab,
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
                            tab = vaultTab,
                            onDismiss = { onAllEntriesOpenChange(false) },
                        )
                    }
                }
            }
        }
    }
}
