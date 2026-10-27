package com.bookclub.app.feature.clubs.detail.components

import com.bookclub.app.feature.clubs.services.ClubReadingSelection

import androidx.compose.runtime.*
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.feature.sharedreading.components.*
import com.bookclub.app.feature.sharedreading.models.*
import com.bookclub.app.ui.LocalDismiss
import java.time.Instant

@Composable
internal fun ClubSharedReadingSheets(club: APIClub, books: List<APIClubBook>, eligibleBooks: List<APIClubBook>, store: LibraryStore,
    isSubmitting: Boolean, errorMessage: String?, setupEntryMode: MutableState<SharedReadingSetupEntryMode?>,
    participantSelectionRound: MutableState<APISharedReadingRound?>, isShowingPollSetup: MutableState<Boolean>,
    onCreateRound: suspend (String, Instant?, Int) -> Boolean,
    onSelectParticipation: suspend (APIClubReading, APISharedReadingRound, ClubReadingSelection, String?) -> Boolean,
    onCreatePoll: suspend (List<String>) -> Boolean, content: @Composable () -> Unit) {
    content()
    setupEntryMode.value?.let { mode -> CompositionLocalProvider(LocalDismiss provides { setupEntryMode.value = null }) {
        SharedReadingSetupSheet(eligibleBooks, club.sharedReadingDurationDays ?: 30, mode, isSubmitting, onCreateRound)
    } }
    participantSelectionRound.value?.let { round ->
        val reading = round.readings.firstOrNull { it.clubMembershipId == club.viewerMembership?.id && it.lifecycle == "pending" && it.outcome == null }
        if (reading != null && sharedReadingRoundNeedsParticipantSelection(round, club.viewerMembership?.id)) {
            val book = books.firstOrNull { it.id == round.clubBookId }; val passed = sharedReadingDeadlinePassed(round)
            CompositionLocalProvider(LocalDismiss provides { participantSelectionRound.value = null }) {
                SharedReadingParticipantSelectionSheet(book, sharedReadingEligibleImportRecords(round, book, club, store, passed),
                    sharedReadingPreferredImportRecordID(book, store), passed, isSubmitting, errorMessage,
                    { selection, id -> onSelectParticipation(reading, round, selection, id) }, { participantSelectionRound.value = null })
            }
        }
    }
    if (isShowingPollSetup.value) CompositionLocalProvider(LocalDismiss provides { isShowingPollSetup.value = false }) {
        SharedReadingPollSetupSheet(eligibleBooks, isSubmitting, onCreatePoll)
    }
}
