package com.bookclub.app.feature.clubs.detail

import androidx.compose.runtime.Composable
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.ClubsUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubBook
import com.bookclub.app.core.product.clubs.ClubSnapshot
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.sharedreading.components.SharedReadingParticipantSelectionSheet
import com.bookclub.app.feature.sharedreading.components.SharedReadingPollSetupSheet
import com.bookclub.app.feature.sharedreading.components.SharedReadingSetupSheet
import com.bookclub.app.feature.sharedreading.models.sharedReadingRoundNeedsParticipantSelection
import java.time.Instant

/** Round setup dialog, poll setup dialog and pending participant-selection sheet of the Club detail page. */
@Composable
internal fun ClubSharedReadingSheets(
    clubId: String,
    snapshot: ClubSnapshot,
    clubsState: ClubsUiState,
    library: List<LibraryBook>,
    setup: ClubDetailSharedReadingSetup,
    eligibleSharedBooks: List<ClubBook>,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    setup.isRandom?.let { startsRandom ->
        SharedReadingSetupSheet(
            books = eligibleSharedBooks,
            defaultDuration = snapshot.club.sharedReadingDurationDays,
            isMutating = clubsState.isMutating,
            copy = copy,
            language = language,
            initialRandomSelection = startsRandom,
            error = clubsState.sharedReadingErrors[clubId],
            onConfirm = { book, startsAt, duration ->
                setup.pendingBookId = book.id
                actions.createSharedReadingRound(clubId, book.id, startsAt, duration)
            },
            onDismiss = { setup.isRandom = null; setup.pendingBookId = null },
        )
    }

    if (setup.isShowingPollSetup) {
        SharedReadingPollSetupSheet(
            books = eligibleSharedBooks,
            isMutating = clubsState.isMutating,
            copy = copy,
            language = language,
            error = clubsState.sharedReadingErrors[clubId],
            onConfirm = { bookIds ->
                setup.pendingPollBookIds = bookIds
                actions.createSharedReadingPoll(clubId, bookIds)
            },
            onDismiss = { setup.isShowingPollSetup = false; setup.pendingPollBookIds = null },
        )
    }

    setup.participantSelectionRound?.let { round ->
        val viewerMembershipId = snapshot.club.viewerMembership?.id
        val viewerReading = round.readings.firstOrNull {
            it.clubMembershipId == viewerMembershipId &&
                it.lifecycle == "pending" &&
                it.outcome == null
        }
        if (viewerReading != null && sharedReadingRoundNeedsParticipantSelection(round, viewerMembershipId)) {
            SharedReadingParticipantSelectionSheet(
                round = round,
                readingId = viewerReading.id,
                books = snapshot.books,
                library = library,
                allowsReadingImport = snapshot.club.allowsReadingImport,
                deadlinePassed = runCatching { Instant.parse(round.deadlineAt) }
                    .getOrNull()
                    ?.isBefore(Instant.now()) == true,
                isMutating = clubsState.isMutating,
                error = clubsState.sharedReadingErrors[clubId],
                copy = copy,
                language = language,
                onSelect = { selection, recordId ->
                    actions.selectPendingClubReading(clubId, viewerReading.id, selection, recordId)
                },
                onDismiss = { if (!clubsState.isMutating) setup.participantSelectionRound = null },
            )
        }
    }
}
