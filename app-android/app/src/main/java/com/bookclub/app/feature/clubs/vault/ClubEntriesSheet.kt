package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.userbook.AnnotationKind
import com.bookclub.app.core.product.clubs.SharedClubBookEntry
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.*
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
        ClubOpenedReviewSheet(
            opened = openedEntry,
            annotationId = annotationId,
            clubId = clubId,
            clubBookId = clubBookId,
            copy = copy,
            language = language,
            actions = actions,
            viewerMembershipId = viewerMembershipId,
            viewerRating = viewerRating,
            viewerTrackedPages = viewerTrackedPages,
            onDismiss = { opened = null },
        )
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
                ClubVaultEntry(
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
                ClubEntriesPager(
                    copy = copy,
                    language = language,
                    page = current,
                    pageCount = pageCount,
                    onPrevious = { page = current - 1 },
                    onNext = { page = current + 1 },
                )
            }
        }
    }
}
