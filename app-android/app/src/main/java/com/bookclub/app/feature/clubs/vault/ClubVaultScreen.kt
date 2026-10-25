package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.feature.clubs.detail.models.clubCapabilities
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.PageBackdrop

@Composable
fun ClubVaultScreen(
    clubId: String,
    clubBookId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[clubId]
    val book = snapshot?.books?.firstOrNull { it.id == clubBookId }
    val key = "$clubId:$clubBookId"
    val shared = state.product.clubs.sharedEntries[key]
    LaunchedEffect(clubId, clubBookId, snapshot?.club?.readingMode) {
        actions.loadClub(clubId, false)
        actions.loadSharedClubBook(clubId, clubBookId)
        if (snapshot?.club?.readingMode == "shared_reading") {
            actions.loadSharedReadingRounds(clubId)
        }
    }
    if (book == null) {
        ClubVaultBookUnavailable(clubId, state, copy, actions)
        return
    }
    val local = state.product.library.entries.firstOrNull {
        (it.book.source == book.book.source && it.book.id == book.book.id) ||
            (it.book.source == book.book.source &&
                !it.book.externalId.isNullOrBlank() &&
                it.book.externalId == book.book.externalId)
    }
    var allEntriesOpen by remember(clubId, clubBookId) { mutableStateOf(false) }
    val viewerReading = if (book.state == "past_read") {
        null
    } else {
        snapshot.readings.filter {
            it.clubMembershipId == snapshot.club.viewerMembership?.id && it.clubBookId == clubBookId && it.isOpen
        }.maxByOrNull { it.startedAt.orEmpty() }
    }
    val viewerPendingReading = if (book.state == "past_read") {
        null
    } else {
        snapshot.readings.firstOrNull {
            it.clubMembershipId == snapshot.club.viewerMembership?.id &&
                it.clubBookId == clubBookId &&
                it.isPending &&
                it.outcome == null
        }
    }
    val needsSharedReadingSelection = snapshot.club.readingMode == "shared_reading" &&
        snapshot.club.state == "open" &&
        snapshot.club.viewerMembership?.state == "active" &&
        viewerPendingReading != null
    // An accepted ClubReading is already linked to a server-side personal record.
    // Until that record is present in the local projection, page editing could
    // create a second unlinked reading from this vault.
    val needsLibraryHydration = viewerReading != null && local?.currentRecord == null
    val libraryProjectionUnavailable = local == null && (
        state.product.library.isInitialLoad ||
            state.product.library.isLoading ||
            state.product.library.libraryLoadFailed
        )
    val libraryAddKey = book.book.externalId
    val isAddingToLibrary = state.product.library.addingExternalBookId == libraryAddKey
    val canManage = clubCapabilities(snapshot).canManageBooks
    var menuOpen by remember(clubId, clubBookId) { mutableStateOf(false) }
    val viewerMembershipId = snapshot.club.viewerMembership?.id
    val viewerTrackedPages = viewerReading?.trackedPages

    val sharedError = state.product.clubs.sharedErrors[key]

    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.None,
        isRefreshing = (clubId in state.product.clubs.loadingClubIds ||
            key in state.product.clubs.sharedLoadingKeys) && shared != null,
        onRefresh = {
            actions.loadClub(clubId, true)
            actions.loadSharedClubBook(clubId, clubBookId)
        },
    ) {
        BookclubBackHeader(
            copy.text("backAction", language),
            actions.closeDetail,
            trailing = if (canManage && book.state in setOf("available", "archived", "past_read")) {
                {
                    ClubVaultManageMenu(
                        clubId = clubId,
                        clubBookId = clubBookId,
                        bookState = book.state,
                        isSharedReading = snapshot.club.readingMode == "shared_reading",
                        enabled = !state.product.clubs.isMutating,
                        expanded = menuOpen,
                        copy = copy,
                        language = language,
                        actions = actions,
                        onExpandedChange = { menuOpen = it },
                    )
                }
            } else null,
        )

        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackLg)) {
            ClubVaultBookHeader(book, copy, language)

            ClubVaultReaderActions(
                clubId = clubId,
                book = book,
                local = local,
                state = state,
                needsSharedReadingSelection = needsSharedReadingSelection,
                needsLibraryHydration = needsLibraryHydration,
                libraryProjectionUnavailable = libraryProjectionUnavailable,
                isAddingToLibrary = isAddingToLibrary,
                libraryAddKey = libraryAddKey,
                copy = copy,
                language = language,
                actions = actions,
            )

            if (viewerReading != null) {
                BookclubButton(
                    copy.text("clubRemoveReadingAction", language),
                    onClick = { actions.showSheet(ProductSheet.ClubReadingWithdrawal(clubId, viewerReading.id)) },
                    variant = BookclubButtonVariant.Ghost,
                    size = BookclubButtonSize.Medium,
                    enabled = !state.product.clubs.isMutating,
                )
            }

            local?.let { entry ->
                ClubVaultPersonalRating(
                    entry = entry,
                    isMutating = entry.id in state.product.library.mutatingIds,
                    copy = copy,
                    language = language,
                    actions = actions,
                )
            }

            if (shared != null || sharedError == null) {
                ClubVaultVerdictSection(shared, sharedError, local?.userBook?.rating, copy, language)
            }

            ClubVaultNotesSection(
                shared = shared,
                sharedError = sharedError,
                local = local,
                allEntriesOpen = allEntriesOpen,
                clubId = clubId,
                clubBookId = clubBookId,
                viewerMembershipId = viewerMembershipId,
                viewerTrackedPages = viewerTrackedPages,
                copy = copy,
                language = language,
                actions = actions,
                onAllEntriesOpenChange = { allEntriesOpen = it },
            )

            ClubVaultReactionsLink(local?.id, clubId, clubBookId, copy, language, actions)
        }
    }
}
