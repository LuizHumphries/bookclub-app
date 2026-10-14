package com.bookclub.app.feature.sharedreading

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.sharedreading.SharedReadingRound
import com.bookclub.app.feature.clubs.detail.models.clubCapabilities
import com.bookclub.app.feature.sharedreading.components.SharedReadingChooseAction
import com.bookclub.app.feature.sharedreading.components.SharedReadingCompletionCelebration
import com.bookclub.app.feature.sharedreading.components.SharedReadingCurrentRound
import com.bookclub.app.feature.sharedreading.components.SharedReadingHeader
import com.bookclub.app.feature.sharedreading.components.SharedReadingHistoryRow
import com.bookclub.app.feature.sharedreading.components.SharedReadingLoadingState
import com.bookclub.app.feature.sharedreading.components.SharedReadingNoRoundCard
import com.bookclub.app.feature.sharedreading.components.SharedReadingParticipantSelectionSheet
import com.bookclub.app.feature.sharedreading.components.SharedReadingScheduleSheet
import com.bookclub.app.feature.sharedreading.components.SharedReadingSetupSheet
import com.bookclub.app.feature.sharedreading.components.SharedReadingToolbar
import com.bookclub.app.feature.sharedreading.models.SharedReadingCompletion
import com.bookclub.app.feature.sharedreading.models.formatSharedDate
import com.bookclub.app.feature.sharedreading.models.parseInstant
import com.bookclub.app.feature.sharedreading.models.sharedReadingDidFinalize
import com.bookclub.app.feature.sharedreading.models.sharedReadingRoundNeedsParticipantSelection
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.PageBackdrop
import java.time.Instant

@Composable
fun SharedReadingScreen(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val clubs = state.product.clubs
    val snapshot = clubs.snapshots[clubId]
    val rounds = clubs.sharedReadingRounds[clubId].orEmpty()
    val currentRound = rounds.firstOrNull { it.state == "active" }
        ?: rounds.firstOrNull { it.state == "scheduled" }
        ?: rounds.firstOrNull { it.state != "finalized" }
    val finalizedRounds = rounds.filter { it.state == "finalized" }
    val retainedBookIds = rounds.mapTo(mutableSetOf(), SharedReadingRound::clubBookId)
    val eligibleBooks = snapshot?.books.orEmpty().filter {
        it.state == "available" && it.id !in retainedBookIds
    }
    val canSelectPendingParticipant = snapshot?.let { clubCapabilities(it).canStartReading } == true
    val canManage = snapshot?.club?.let { it.isOpen && it.canManage } == true
    val isLoading = clubId in clubs.sharedReadingLoadingClubIds
    val isInitialLoading = clubId !in clubs.sharedReadingRounds && clubs.sharedReadingErrors[clubId] == null
    val isMutating = clubs.isMutating
    val currentRoundViewerReading = currentRound?.readings?.firstOrNull {
        it.clubMembershipId == snapshot?.club?.viewerMembership?.id && it.outcome == null
    }
    val linkedLibraryBook = currentRound?.let { round ->
        snapshot?.books?.firstOrNull { it.id == round.clubBookId }?.let { target ->
            state.product.library.entries.firstOrNull {
                it.book.source == target.book.source &&
                    (it.book.id == target.book.id ||
                        (!target.book.externalId.isNullOrBlank() &&
                            it.book.externalId == target.book.externalId))
            }
        }
    }
    val canOpenLibrary = linkedLibraryBook != null &&
        currentRoundViewerReading?.lifecycle != "pending" &&
        currentRoundViewerReading?.lifecycle != "suspended"

    var showingSetup by remember(clubId) { mutableStateOf(false) }
    var pendingBookId by remember(clubId) { mutableStateOf<String?>(null) }
    var participantSelectionRound by remember(clubId) { mutableStateOf<SharedReadingRound?>(null) }
    LaunchedEffect(rounds, pendingBookId, canSelectPendingParticipant) {
        val createdRound = pendingBookId?.let { bookId ->
            rounds.firstOrNull { it.clubBookId == bookId }
        }
        if (createdRound != null) {
            showingSetup = false
            pendingBookId = null
            if (canSelectPendingParticipant && sharedReadingRoundNeedsParticipantSelection(
                    createdRound,
                    snapshot.club.viewerMembership?.id,
                )) {
                participantSelectionRound = createdRound
            }
        }
    }
    LaunchedEffect(rounds, participantSelectionRound, isMutating, canSelectPendingParticipant) {
        val selectedRound = participantSelectionRound ?: return@LaunchedEffect
        val current = rounds.firstOrNull { it.id == selectedRound.id } ?: return@LaunchedEffect
        if (!isMutating && (!canSelectPendingParticipant || !sharedReadingRoundNeedsParticipantSelection(
                current,
                snapshot.club.viewerMembership?.id,
            ))) {
            participantSelectionRound = null
        }
    }
    var editingRound by remember(clubId) { mutableStateOf<SharedReadingRound?>(null) }
    var observedRounds by remember(clubId) { mutableStateOf<List<SharedReadingRound>?>(null) }
    var celebratedRoundIds by remember(clubId) { mutableStateOf(emptySet<String>()) }
    var completion by remember(clubId) { mutableStateOf<SharedReadingCompletion?>(null) }

    LaunchedEffect(rounds, clubId in clubs.sharedReadingRounds) {
        if (clubId !in clubs.sharedReadingRounds) return@LaunchedEffect

        val previousRounds = observedRounds
        if (previousRounds != null) {
            val newlyFinalized = rounds.firstOrNull { updated ->
                sharedReadingDidFinalize(
                    previousState = previousRounds.firstOrNull { it.id == updated.id }?.state,
                    currentState = updated.state,
                ) && updated.id !in celebratedRoundIds
            }
            if (newlyFinalized != null) {
                celebratedRoundIds = celebratedRoundIds + newlyFinalized.id
                completion = SharedReadingCompletion(
                    clubName = snapshot?.club?.visibleName
                        ?: copy.text("clubRestrictedFallback", language),
                    bookTitle = snapshot?.books
                        ?.firstOrNull { it.id == newlyFinalized.clubBookId }
                        ?.book
                        ?.title
                        ?: copy.text("sharedReadingBookFallback", language),
                    finishedDate = formatSharedDate(
                        newlyFinalized.finalizedAt ?: newlyFinalized.deadlineAt,
                        language,
                    ),
                )
            }
        }
        observedRounds = rounds
    }

    LaunchedEffect(clubId) {
        actions.loadClub(clubId, false)
        actions.loadSharedReadingRounds(clubId)
    }

    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.Literary,
        isRefreshing = isLoading && !isInitialLoading,
        onRefresh = { actions.loadSharedReadingRounds(clubId) },
        bottomPadding = BookclubSpace.s1,
    ) {
        BookclubBackHeader(
            copy.text("backAction", language),
            actions.closeDetail,
            trailing = if (canOpenLibrary) {
                {
                    SharedReadingToolbar(
                        label = copy.text("clubVaultOpenLibrary", language),
                        enabled = !isMutating,
                        onOpenLibrary = {
                            linkedLibraryBook?.let { entry ->
                                actions.openDetail(AppRoute.PersonalBook(entry.id))
                            }
                        },
                    )
                }
            } else {
                null
            },
        )
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackLg)) {
            SharedReadingHeader(
                title = copy.text("sharedReadingTitle", language),
                subtitle = copy.text("sharedReadingSubtitle", language),
            )

            if (isInitialLoading) {
                SharedReadingLoadingState(copy.text("sharedReadingLoading", language), canManage)
            } else {
                clubs.sharedReadingErrors[clubId]?.let { error ->
                    BookclubNotice(error, true)
                }

                if (currentRound != null) {
                    SharedReadingCurrentRound(
                        round = currentRound,
                        books = snapshot?.books.orEmpty(),
                        library = state.product.library.entries,
                        viewerMembershipId = snapshot?.club?.viewerMembership?.id,
                        allowsReadingImport = snapshot?.club?.allowsReadingImport ?: true,
                        allowParticipantSelection = canSelectPendingParticipant,
                        canManage = canManage,
                        isMutating = isMutating,
                        copy = copy,
                        language = language,
                        actions = actions,
                        clubId = clubId,
                        onEdit = { editingRound = it },
                    )
                } else if (clubs.sharedReadingErrors[clubId] == null) {
                    SharedReadingNoRoundCard(copy.text("sharedReadingNoRound", language))
                }

                if (canManage && currentRound == null) {
                    if (eligibleBooks.isEmpty()) {
                        BookclubNotice(copy.text("sharedReadingNoEligibleBooks", language), false)
                    } else {
                        SharedReadingChooseAction(
                            label = copy.text("sharedReadingChoose", language),
                            isSubmitting = isMutating,
                            onChoose = { showingSetup = true },
                        )
                    }
                }

                if (finalizedRounds.isNotEmpty()) {
                    BookclubSectionTitle(copy.text("sharedReadingHistory", language))
                    finalizedRounds.forEach { round ->
                        SharedReadingHistoryRow(
                            round = round,
                            books = snapshot?.books.orEmpty(),
                            copy = copy,
                            language = language,
                        )
                    }
                }
            }
        }
    }

    if (showingSetup) {
        SharedReadingSetupSheet(
            books = eligibleBooks,
            defaultDuration = snapshot?.club?.sharedReadingDurationDays ?: 30,
            isMutating = isMutating,
            copy = copy,
            language = language,
            error = clubs.sharedReadingErrors[clubId],
            onConfirm = { book, startsAt, duration ->
                pendingBookId = book.id
                actions.createSharedReadingRound(clubId, book.id, startsAt, duration)
            },
            onDismiss = { showingSetup = false; pendingBookId = null },
        )
    }

    editingRound?.let { round ->
        SharedReadingScheduleSheet(
            round = round,
            isMutating = isMutating,
            copy = copy,
            language = language,
            onConfirm = { startsAt, duration ->
                actions.patchSharedReadingRound(clubId, round.id, startsAt, duration)
                editingRound = null
            },
            onDismiss = { editingRound = null },
        )
    }

    participantSelectionRound?.let { round ->
        val viewerMembershipId = snapshot?.club?.viewerMembership?.id
        val viewerReading = round.readings.firstOrNull {
            it.clubMembershipId == viewerMembershipId &&
                it.lifecycle == "pending" &&
                it.outcome == null
        }
        if (viewerReading != null && sharedReadingRoundNeedsParticipantSelection(round, viewerMembershipId)) {
            SharedReadingParticipantSelectionSheet(
                round = round,
                readingId = viewerReading.id,
                books = snapshot?.books.orEmpty(),
                library = state.product.library.entries,
                allowsReadingImport = snapshot?.club?.allowsReadingImport ?: true,
                deadlinePassed = parseInstant(round.deadlineAt)?.isBefore(Instant.now()) == true,
                isMutating = isMutating,
                error = clubs.sharedReadingErrors[clubId],
                copy = copy,
                language = language,
                onSelect = { selection, recordId ->
                    actions.selectPendingClubReading(clubId, viewerReading.id, selection, recordId)
                },
                onDismiss = { if (!isMutating) participantSelectionRound = null },
            )
        }
    }

    completion?.let { recap ->
        SharedReadingCompletionCelebration(
            completion = recap,
            copy = copy,
            language = language,
            onDismiss = { completion = null },
        )
    }
}
