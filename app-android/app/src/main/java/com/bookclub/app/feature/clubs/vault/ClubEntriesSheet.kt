package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.userbook.AnnotationKind
import com.bookclub.app.core.product.clubs.SharedClubBookEntry
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.feature.clubs.vault.models.CLUB_ENTRIES_PAGE_SIZE

/** Every member's entry for the selected tab, five per page; the club page itself shows one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClubEntriesSheet(
    entries: List<SharedClubBookEntry>,
    clubId: String,
    clubBookId: String,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    viewerMembershipId: String?,
    viewerRating: Double?,
    viewerTrackedPages: Int?,
    tab: String,
    onDismiss: () -> Unit,
) {
    var page by remember { mutableStateOf(1) }
    val pageCount = maxOf(1, (entries.size + CLUB_ENTRIES_PAGE_SIZE - 1) / CLUB_ENTRIES_PAGE_SIZE)
    val current = page.coerceIn(1, pageCount)
    val scroll = rememberScrollState()
    var opened by remember { mutableStateOf<Pair<SharedClubBookEntry, String>?>(null) }
    LaunchedEffect(current) { scroll.scrollTo(0) }
    opened?.let { (openedEntry, annotationId) ->
        ModalBottomSheet(
            onDismissRequest = { opened = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            modifier = Modifier.testTag("club.review.sheet"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = BookclubSpace.containerMargin)
                    .padding(bottom = BookclubSpace.containerMargin),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
            ) {
                Text(
                    copy.text("bookTabReviews", language),
                    modifier = Modifier.semantics { heading() },
                    style = BookclubThemeValues.type.headlineSmall,
                    color = BookclubThemeValues.colors.onSurface,
                )
                SharedVaultCard(
                    entry = openedEntry,
                    clubId = clubId,
                    clubBookId = clubBookId,
                    copy = copy,
                    language = language,
                    actions = actions,
                    isViewer = openedEntry.membershipId == viewerMembershipId,
                    viewerRating = viewerRating,
                    viewerTrackedPages = viewerTrackedPages,
                    tab = AnnotationKind.REVIEW,
                    fullReviewId = annotationId,
                )
            }
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = Modifier.testTag("club.entries.sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scroll)
                .padding(horizontal = BookclubSpace.containerMargin)
                .padding(bottom = BookclubSpace.containerMargin),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
        ) {
            Text(
                copy.text(if (tab == AnnotationKind.REVIEW) "bookTabReviews" else "bookTabNotes", language),
                modifier = Modifier.semantics { heading() },
                style = BookclubThemeValues.type.headlineSmall,
                color = BookclubThemeValues.colors.onSurface,
            )
            entries.drop((current - 1) * CLUB_ENTRIES_PAGE_SIZE).take(CLUB_ENTRIES_PAGE_SIZE).forEach {
                SharedVaultCard(
                    entry = it,
                    clubId = clubId,
                    clubBookId = clubBookId,
                    copy = copy,
                    language = language,
                    actions = actions,
                    isViewer = it.membershipId == viewerMembershipId,
                    viewerRating = viewerRating,
                    viewerTrackedPages = viewerTrackedPages,
                    tab = tab,
                    onOpenReview = { id -> opened = it to id },
                )
            }
            if (pageCount > 1) {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    Text(
                        copy.text(
                            "homePageOf",
                            language,
                            parameters = mapOf("page" to current.toString(), "total" to pageCount.toString()),
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("club.entries.page"),
                        style = BookclubThemeValues.type.labelBold,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                        BookclubButton(
                            label = copy.text("communityNotesPreviousPage", language),
                            onClick = { page = current - 1 },
                            modifier = Modifier.weight(1f).testTag("club.entries.previous"),
                            variant = BookclubButtonVariant.Tonal,
                            size = BookclubButtonSize.Medium,
                            enabled = current > 1,
                        )
                        BookclubButton(
                            label = copy.text("communityNotesNextPage", language),
                            onClick = { page = current + 1 },
                            modifier = Modifier.weight(1f).testTag("club.entries.next"),
                            variant = BookclubButtonVariant.Tonal,
                            size = BookclubButtonSize.Medium,
                            enabled = current < pageCount,
                        )
                    }
                }
            }
        }
    }
}
