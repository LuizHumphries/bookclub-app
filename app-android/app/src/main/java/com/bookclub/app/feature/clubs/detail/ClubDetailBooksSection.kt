package com.bookclub.app.feature.clubs.detail

import androidx.compose.runtime.Composable
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubSnapshot
import com.bookclub.app.feature.clubs.books.ClubBooksSection
import com.bookclub.app.feature.clubs.ClubCapabilities
import com.bookclub.app.feature.sharedreading.SharedReadingClubBooksSection
import com.bookclub.app.feature.sharedreading.sharedReadingRoundNeedsParticipantSelection

/** Books block of the Club detail page: the Shared Reading board or the free-choice book list. */
@Composable
internal fun ClubDetailBooksSection(
    clubId: String,
    snapshot: ClubSnapshot,
    capabilities: ClubCapabilities,
    state: BookclubUiState,
    isLoading: Boolean,
    setup: ClubDetailSharedReadingSetup,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    val clubsState = state.product.clubs
    ClubDetailSection(copy.text("clubBooksTitle", language)) {
        if (snapshot.club.readingMode == "shared_reading") {
            SharedReadingClubBooksSection(
                snapshot = snapshot,
                rounds = clubsState.sharedReadingRounds[clubId].orEmpty(),
                polls = clubsState.sharedReadingPolls[clubId].orEmpty(),
                hasLoaded = clubsState.sharedReadingRounds.containsKey(clubId) &&
                    clubsState.sharedReadingPolls.containsKey(clubId),
                isLoading = clubId in clubsState.sharedReadingLoadingClubIds,
                error = clubsState.sharedReadingErrors[clubId],
                canManage = capabilities.canManageBooks && !isLoading,
                canVote = capabilities.canStartReading && !isLoading,
                isMutating = clubsState.isMutating,
                copy = copy,
                language = language,
                actions = actions,
                canAddBook = capabilities.canAddBook || capabilities.canAddPastRead,
                onAddBook = { actions.showSheet(ProductSheet.ClubBookPicker(snapshot.club.id)) },
                onChooseManual = { setup.isRandom = false },
                onChooseRandom = { setup.isRandom = true },
                onStartPoll = { setup.isShowingPollSetup = true },
                onOpenPendingParticipantSelection = { round ->
                    if (!isLoading && capabilities.canStartReading &&
                        sharedReadingRoundNeedsParticipantSelection(
                            round,
                            snapshot.club.viewerMembership?.id,
                        )
                    ) {
                        setup.participantSelectionRound = round
                    }
                },
            )
        } else {
            ClubBooksSection(
                snapshot = snapshot,
                library = state.product.library.entries,
                capabilities = capabilities,
                isMutating = clubsState.isMutating,
                copy = copy,
                language = language,
                actions = actions,
            )
        }
    }
}
