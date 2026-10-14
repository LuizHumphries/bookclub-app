package com.bookclub.app.feature.clubs.detail

import com.bookclub.app.feature.clubs.leaderboard.ClubLeaderboard
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.PastReadReviewsLoadState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.app.SessionState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.sharedreading.SharedReadingRound
import com.bookclub.app.feature.clubs.books.ClubBooksSection
import com.bookclub.app.feature.clubs.detail.ClubDetailLoadingState
import com.bookclub.app.feature.clubs.hasPendingPastReadReview
import com.bookclub.app.feature.clubs.isPastReadReviewsLoading
import com.bookclub.app.feature.clubs.members.ClubMembersSection
import com.bookclub.app.feature.clubs.readings.ClubReadingsSection
import com.bookclub.app.feature.clubs.readings.clubCapabilities
import com.bookclub.app.feature.sharedreading.*
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubFloatingActionButton
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubNoticeLeading
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop
import java.time.Instant

@Composable
fun ClubDetailScreen(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val clubsState = state.product.clubs
    val snapshot = clubsState.snapshots[clubId]
    val isLoading = clubId in clubsState.loadingClubIds
    val pastReadReviewLoadState = clubsState.pastReadReviewStates[clubId]
        ?: PastReadReviewsLoadState.Idle
    val isPastReadReviewLoading = isPastReadReviewsLoading(pastReadReviewLoadState)
    LaunchedEffect(clubId) {
        actions.loadClub(clubId, false)
        actions.loadPastReadReviews(clubId, false)
    }

    if (snapshot == null) {
        BookclubPage(
            flow = BookclubPageFlow.Page,
            backdrop = PageBackdrop.ClubDetail,
            bottomPadding = BookclubSpace.s1,
        ) {
            BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
            if (clubsState.detailErrors[clubId] == null) {
                ClubDetailLoadingState(copy.text("clubLoading", language))
            } else {
                BookclubEmptyState(
                    title = copy.text("clubLoadFailedTitle", language),
                    body = clubsState.detailErrors[clubId] ?: copy.text("clubLoadFailed", language),
                    icon = Icons.Outlined.Groups,
                    accent = BookclubThemeValues.accents.lagoon,
                    action = copy.text("clubRetry", language),
                    onAction = { actions.loadClub(clubId, true) },
                    isLoading = isLoading,
                )
            }
        }
        return
    }

    val capabilities = clubCapabilities(snapshot)
    val sharedReadingRounds = clubsState.sharedReadingRounds[clubId].orEmpty()
    val sharedReadingPolls = clubsState.sharedReadingPolls[clubId].orEmpty()
    val retainedSharedBookIds = sharedReadingRounds.mapTo(mutableSetOf(), SharedReadingRound::clubBookId)
    val eligibleSharedBooks = snapshot.books.filter {
        it.state == "available" && it.id !in retainedSharedBookIds
    }
    var sharedReadingSetupIsRandom by remember(clubId) { mutableStateOf<Boolean?>(null) }
    var isShowingPollSetup by remember(clubId) { mutableStateOf(false) }
    var pendingSharedBookId by remember(clubId) { mutableStateOf<String?>(null) }
    var pendingPollBookIds by remember(clubId) { mutableStateOf<List<String>?>(null) }
    var participantSelectionRound by remember(clubId) { mutableStateOf<SharedReadingRound?>(null) }
    LaunchedEffect(sharedReadingRounds, pendingSharedBookId) {
        if (pendingSharedBookId != null && sharedReadingRounds.any { it.clubBookId == pendingSharedBookId }) {
            sharedReadingSetupIsRandom = null
            pendingSharedBookId = null
        }
    }
    LaunchedEffect(sharedReadingPolls, pendingPollBookIds) {
        if (pendingPollBookIds != null && sharedReadingPolls.any { poll ->
                poll.state == "open" && poll.options.map { it.clubBookId }.toSet() == pendingPollBookIds?.toSet()
            }) {
            isShowingPollSetup = false
            pendingPollBookIds = null
        }
    }
    LaunchedEffect(sharedReadingRounds, participantSelectionRound, clubsState.isMutating) {
        val selectedRound = participantSelectionRound ?: return@LaunchedEffect
        val current = sharedReadingRounds.firstOrNull { it.id == selectedRound.id }
            ?: return@LaunchedEffect
        if (!clubsState.isMutating && !sharedReadingRoundNeedsParticipantSelection(
                current,
                snapshot.club.viewerMembership?.id,
            )) {
            participantSelectionRound = null
        }
    }

    LaunchedEffect(clubId, snapshot.club.readingMode) {
        if (snapshot.club.readingMode == "shared_reading") {
            actions.loadSharedReadingRounds(clubId)
        }
    }

    Box(Modifier.fillMaxSize()) {
        BookclubPage(
            flow = BookclubPageFlow.Page,
            backdrop = PageBackdrop.ClubDetail,
            isRefreshing = isLoading,
            onRefresh = {
                actions.loadClub(clubId, true)
                actions.loadPastReadReviews(clubId, true)
                if (snapshot.club.readingMode == "shared_reading") {
                    actions.loadSharedReadingRounds(clubId)
                }
            },
            bottomPadding = BookclubSpace.s1,
        ) {
            ClubDetailTopBar(
                snapshot, capabilities, state, copy, actions,
                showBookCollection = if (snapshot.club.readingMode == "shared_reading") {
                    currentSharedReadingRound(sharedReadingRounds) == null
                } else {
                    snapshot.books.count { it.state != "past_read" } <= 1
                },
            )
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackLg)) {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
                    ClubIdentity(snapshot, copy, language)
                    if (snapshot.club.state != "open") {
                        BookclubNotice(
                            copy.text(
                                if (snapshot.club.state == "closed") "clubClosedNotice" else "clubUnknownStateNotice",
                                language,
                            ),
                            false,
                        )
                    }
                    val acceptedRefresh = clubId in clubsState.acceptedMutationRefreshClubIds
                    if (isLoading && acceptedRefresh) {
                        BookclubNotice(
                            copy.text("clubLifecycleRefreshing", language),
                            leading = BookclubNoticeLeading.Progress,
                        )
                    }
                    clubsState.detailErrors[clubId]?.let { error ->
                        BookclubNotice(
                            if (acceptedRefresh) copy.text("clubLifecycleRefreshFailed", language) else error,
                            true,
                        )
                        BookclubButton(
                            copy.text(if (acceptedRefresh) "clubLifecycleRefresh" else "clubRetry", language),
                            onClick = { actions.loadClub(clubId, true) },
                            variant = BookclubButtonVariant.Text,
                            enabled = !isLoading,
                            isLoading = isLoading,
                        )
                    }
                    val pastReadReviews = clubsState.pastReadReviews[clubId].orEmpty()
                    val pastReadReviewError = clubsState.pastReadReviewErrors[clubId]
                    if (hasPendingPastReadReview(pastReadReviews)) {
                        BookclubNotice(copy.text("clubPastReadReviewNotice", language), false)
                        BookclubButton(
                            copy.text("clubPastReadReviewAction", language),
                            onClick = { actions.showSheet(ProductSheet.PastReadReviews(clubId)) },
                            variant = BookclubButtonVariant.Text,
                        )
                    }
                    if (pastReadReviewError != null) {
                        BookclubNotice(pastReadReviewError, true)
                        BookclubButton(
                            copy.text("clubRetry", language),
                            onClick = { actions.loadPastReadReviews(clubId, true) },
                            variant = BookclubButtonVariant.Text,
                            enabled = !isPastReadReviewLoading,
                            isLoading = isPastReadReviewLoading,
                        )
                    }
                    clubsState.mutationMessage?.let { BookclubNotice(it, clubsState.mutationFailed) }
                    ClubStats(
                        snapshot, copy, language,
                        onOpenMembers = { actions.openDetail(AppRoute.ClubMembers(clubId)) },
                        onOpenBooks = { actions.showSheet(ProductSheet.ClubBooks(clubId)) },
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    BookclubSectionTitle(copy.text("clubBooksTitle", language))
                    if (snapshot.club.readingMode == "shared_reading") {
                        SharedReadingClubBooksSection(
                            snapshot = snapshot,
                            rounds = sharedReadingRounds,
                            polls = sharedReadingPolls,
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
                            onChooseManual = { sharedReadingSetupIsRandom = false },
                            onChooseRandom = { sharedReadingSetupIsRandom = true },
                            onStartPoll = { isShowingPollSetup = true },
                            onOpenPendingParticipantSelection = { round ->
                                if (!isLoading && capabilities.canStartReading &&
                                    sharedReadingRoundNeedsParticipantSelection(
                                        round,
                                        snapshot.club.viewerMembership?.id,
                                    )
                                ) {
                                    participantSelectionRound = round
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

                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    BookclubSectionTitle(copy.text("clubCompetitionTitle", language))
                    ClubLeaderboard(snapshot, copy, language)
                }

                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    BookclubSectionTitle(copy.text("clubMembersTitle", language))
                    ClubMembersSection(
                        snapshot,
                        capabilities,
                        copy,
                        language,
                        (state.session as? SessionState.Authenticated)?.user?.id,
                        actions,
                    )
                }

                if (snapshot.club.viewerMembership?.role in setOf("owner", "admin")) {
                    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                        BookclubSectionTitle(
                            title = copy.text("clubReadingsTitle", language),
                            count = snapshot.readings.size,
                        )
                        ClubReadingsSection(snapshot, copy, language)
                    }
                }
            }
            Spacer(Modifier.height(BookclubSpace.bottomContentInset))
        }

        Column(
            modifier = Modifier.align(Alignment.BottomEnd).padding(BookclubSpace.containerMargin),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            if (capabilities.canInvite) {
                BookclubFloatingActionButton(
                    onClick = { actions.showSheet(ProductSheet.ClubInvite(clubId)) },
                    modifier = Modifier.testTag("club.invite.open"),
                    size = BookclubSpace.floatingActionCompact,
                    containerColor = BookclubThemeValues.colors.primaryFixed,
                    contentColor = BookclubThemeValues.colors.onPrimaryFixedVariant,
                ) {
                    Icon(
                        Icons.Outlined.PersonAdd,
                        contentDescription = copy.text("clubInviteAction", language),
                        modifier = Modifier.size(BookclubIconSize.large),
                    )
                }
            }
            if (capabilities.canAddBook || capabilities.canAddPastRead) {
                BookclubFloatingActionButton(
                    onClick = { actions.showSheet(ProductSheet.ClubBookPicker(clubId)) },
                    size = BookclubSpace.floatingActionProminent,
                    containerColor = BookclubThemeValues.colors.primary,
                    contentColor = BookclubThemeValues.colors.onPrimary,
                ) {
                    Icon(
                        Icons.Outlined.Add,
                        contentDescription = copy.text("clubAddBookAction", language),
                        modifier = Modifier.size(BookclubIconSize.floatingAction),
                    )
                }
            }
        }
    }

    sharedReadingSetupIsRandom?.let { startsRandom ->
        SharedReadingSetupDialog(
            books = eligibleSharedBooks,
            defaultDuration = snapshot.club.sharedReadingDurationDays,
            isMutating = clubsState.isMutating,
            copy = copy,
            language = language,
            initialRandomSelection = startsRandom,
            error = clubsState.sharedReadingErrors[clubId],
            onConfirm = { book, startsAt, duration ->
                pendingSharedBookId = book.id
                actions.createSharedReadingRound(clubId, book.id, startsAt, duration)
            },
            onDismiss = { sharedReadingSetupIsRandom = null; pendingSharedBookId = null },
        )
    }

    if (isShowingPollSetup) {
        SharedReadingPollSetupDialog(
            books = eligibleSharedBooks,
            isMutating = clubsState.isMutating,
            copy = copy,
            language = language,
            error = clubsState.sharedReadingErrors[clubId],
            onConfirm = { bookIds ->
                pendingPollBookIds = bookIds
                actions.createSharedReadingPoll(clubId, bookIds)
            },
            onDismiss = { isShowingPollSetup = false; pendingPollBookIds = null },
        )
    }

    participantSelectionRound?.let { round ->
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
                library = state.product.library.entries,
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
                onDismiss = { if (!clubsState.isMutating) participantSelectionRound = null },
            )
        }
    }
}
