package com.bookclub.app.feature.clubs.detail.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.feature.clubs.books.ClubBooks
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.feature.sharedreading.components.SharedReadingClubBooks

@Composable
internal fun ClubDetailBooksSection(club: APIClub, books: List<APIClubBook>, readings: List<APIClubReading>, rounds: List<APISharedReadingRound>,
    currentRound: APISharedReadingRound?, openPoll: APISharedReadingPoll?, store: LibraryStore, copy: BookclubCopy,
    canAddBook: Boolean, canStartReading: Boolean, canManageSharedReading: Boolean, canVoteInPoll: Boolean,
    hasLoadedSharedReading: Boolean, isLoadingSharedReading: Boolean, isSubmittingSharedReading: Boolean, sharedReadingErrorMessage: String?,
    onAddBook: () -> Unit, onOpenBook: (String) -> Unit, onStartReading: (APIClubBook) -> Unit, onResumeReading: (APIClubReading) -> Unit,
    onOpenPendingParticipantSelection: (APISharedReadingRound) -> Unit, onChooseManual: () -> Unit, onChooseRandom: () -> Unit,
    onStartPoll: () -> Unit, onVote: (APISharedReadingPoll, String) -> Unit, onCancelPoll: (APISharedReadingPoll) -> Unit,
    onRetrySharedReading: () -> Unit, isShowingBookDrawer: MutableState<Boolean>) {
    if (club.readingMode == ClubReadingMode.SharedReading.rawValue) SharedReadingClubBooks(club, books, readings, rounds, currentRound, openPoll, store, copy,
        canManageSharedReading, canVoteInPoll, hasLoadedSharedReading, isLoadingSharedReading, isSubmittingSharedReading, sharedReadingErrorMessage,
        canAddBook, onAddBook, onOpenBook, onOpenPendingParticipantSelection, onChooseManual, onChooseRandom, onStartPoll, onVote, onCancelPoll,
        onRetrySharedReading, isShowingBookDrawer)
    else ClubBooks(club, books, readings, store, copy, canStartReading, canAddBook, onOpenBook, onAddBook, onStartReading, onResumeReading, isShowingBookDrawer)
}
