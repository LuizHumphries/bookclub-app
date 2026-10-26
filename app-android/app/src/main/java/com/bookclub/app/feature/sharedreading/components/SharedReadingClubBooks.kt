package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.bookclub.app.app.AppRoute
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.books.bookRank
import com.bookclub.app.feature.clubs.books.models.SharedReadingClubBooksPresentation
import com.bookclub.app.feature.clubs.books.components.ClubBooksDrawer
import com.bookclub.app.feature.clubs.books.components.ClubBookCollectionDrawerContent
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.feature.sharedreading.models.*
import com.bookclub.app.ui.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.BookclubSpace

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SharedReadingClubBooks(club: APIClub, books: List<APIClubBook>, readings: List<APIClubReading>,
    rounds: List<APISharedReadingRound>, currentRound: APISharedReadingRound?, openPoll: APISharedReadingPoll?, store: LibraryStore,
    copy: BookclubCopy, canManage: Boolean, canVote: Boolean, hasLoaded: Boolean, isLoading: Boolean, isSubmitting: Boolean,
    errorMessage: String?, canAddBook: Boolean, onAddBook: () -> Unit, onOpenBook: (String) -> Unit,
    onOpenPendingParticipantSelection: (APISharedReadingRound) -> Unit, onChooseManual: () -> Unit, onChooseRandom: () -> Unit,
    onStartPoll: () -> Unit, onVote: (APISharedReadingPoll, String) -> Unit, onCancelPoll: (APISharedReadingPoll) -> Unit,
    onRetry: () -> Unit, isShowingBookDrawer: MutableState<Boolean>) {
    val navigate = LocalNavigation.current
    val ordered = books.sortedBy(::bookRank)
    val retained = rounds.mapTo(mutableSetOf(), APISharedReadingRound::clubBookId)
    val eligible = books.filter { it.state == "available" && it.id !in retained }
    val presentation = SharedReadingClubBooksPresentation.resolve(rounds, listOfNotNull(openPoll), canManage, hasLoaded, isLoading, errorMessage != null)
    val pending = canVote && currentRound?.let { sharedReadingRoundNeedsParticipantSelection(it, club.viewerMembership?.id) } == true
    var pendingOpenBookID by remember { mutableStateOf<String?>(null) }
    var previousClubID by remember { mutableStateOf(club.id) }
    LaunchedEffect(club.id) {
        if (previousClubID != club.id) { previousClubID = club.id; isShowingBookDrawer.value = false; pendingOpenBookID = null }
    }
    LaunchedEffect(isShowingBookDrawer.value) {
        if (!isShowingBookDrawer.value) {
            withFrameNanos { }
            pendingOpenBookID?.let { pendingOpenBookID = null; onOpenBook(it) }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        if (errorMessage != null && presentation != SharedReadingClubBooksPresentation.Unavailable) BookclubNotice(errorMessage, true)
        when (presentation) {
            SharedReadingClubBooksPresentation.Loading -> SharedReadingBooksLoadingCard(copy.text("sharedReadingLoading"))
            is SharedReadingClubBooksPresentation.Selected -> {
                val round = currentRound?.takeIf { it.id == presentation.roundID }
                if (round == null) SharedReadingUnavailableState(errorMessage, copy, onRetry)
                else {
                    SharedReadingSelectedBookCard(round, books.firstOrNull { it.id == presentation.clubBookID }, ordered.size, copy, pending,
                        onOpenBook, { onOpenPendingParticipantSelection(round) }, { isShowingBookDrawer.value = true })
                    if (canManage && round.state in setOf(SharedReadingRoundState.Active, SharedReadingRoundState.Scheduled))
                        BookclubButton(copy.text("sharedReadingManage"), { navigate(AppRoute.SharedReading(club.id)) },
                            variant = BookclubButtonVariant.Ghost, size = BookclubButtonSize.Medium)
                    openPoll?.let { SharedReadingPollCard(it, books, copy, canManage, canVote, isSubmitting, onChooseManual, onVote, onCancelPoll) }
                }
            }
            is SharedReadingClubBooksPresentation.Voting -> {
                if (openPoll?.id == presentation.pollID) SharedReadingPollCard(openPoll, books, copy, canManage, canVote, isSubmitting, onChooseManual, onVote, onCancelPoll)
                else SharedReadingUnavailableState(errorMessage, copy, onRetry)
            }
            SharedReadingClubBooksPresentation.ManagerSelection -> {
                if (eligible.isEmpty()) SharedReadingSelectBookCard(copy, canAddBook, isSubmitting, onAddBook)
                else SharedReadingManagerSelectionCard(eligible.size, copy, isSubmitting, onChooseManual, onChooseRandom, onStartPoll)
            }
            SharedReadingClubBooksPresentation.MemberWaiting -> SharedReadingWaitingCard(copy)
            SharedReadingClubBooksPresentation.Unavailable -> SharedReadingUnavailableState(errorMessage, copy, onRetry)
        }
    }
    if (isShowingBookDrawer.value) ModalBottomSheet(onDismissRequest = { isShowingBookDrawer.value = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

        CompositionLocalProvider(LocalDismiss provides { isShowingBookDrawer.value = false }) {
            ClubBooksDrawer(copy.text("clubBooksTitle"), copy.text("closeAction")) {
                ClubBookCollectionDrawerContent(club, books, readings, store, copy, false,
                    { pendingOpenBookID = it; isShowingBookDrawer.value = false }, {}, {})
            }
        }
    }
}
