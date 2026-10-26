package com.bookclub.app.feature.clubs.detail

import androidx.compose.runtime.*
import com.bookclub.app.core.auth.AuthService
import com.bookclub.app.core.copy.*
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.detail.models.*
import com.bookclub.app.feature.clubs.services.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.feature.clubs.books.management.models.*
import com.bookclub.app.feature.clubs.lifecycle.*
import com.bookclub.app.feature.clubs.lifecycle.state.ClubLifecycleCoordinator
import com.bookclub.app.feature.clubs.lifecycle.models.*
import com.bookclub.app.feature.clubs.lifecycle.leave.*
import com.bookclub.app.feature.clubs.lifecycle.leave.models.*
import com.bookclub.app.feature.clubs.lifecycle.leave.state.ClubLeaveCoordinator
import com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer.state.*
import com.bookclub.app.feature.library.store.*
import com.bookclub.app.feature.search.services.BookSearchService
import com.bookclub.app.feature.sharedreading.models.*
import com.bookclub.app.feature.clubs.vault.models.isRetryableShelfMutationError
import com.bookclub.app.ui.theme.BookclubToastCenter
import kotlinx.coroutines.*
import java.util.UUID

internal fun ClubDetailViewState.resetSharedReadingOverview() {
    sharedReadingLoadGeneration++; sharedReadingRounds = emptyList(); sharedReadingPolls = emptyList(); participantSelectionRound = null
    hasLoadedSharedReading = false; isLoadingSharedReading = false; isSubmittingSharedReading = false; sharedReadingErrorMessage = null
    sharedReadingSetupEntryMode = null; isShowingSharedReadingPollSetup = false
}
internal suspend fun ClubDetailViewState.loadSharedReadingOverview() {
    if (!isSharedReadingMode) { resetSharedReadingOverview(); return }
    val generation = ++sharedReadingLoadGeneration; isLoadingSharedReading = true
    try {
        val result = coroutineScope { val rounds = async { service.contractService.listSharedReadingRounds(clubID) }; val polls = async { service.contractService.listSharedReadingPolls(clubID) }; rounds.await() to polls.await() }
        if (!isCurrentSession() || sharedReadingLoadGeneration != generation || !isSharedReadingMode) return
        sharedReadingRounds = result.first; sharedReadingPolls = result.second; hasLoadedSharedReading = true; sharedReadingErrorMessage = null
    } catch (_: CancellationException) { return }
    catch (error: Throwable) { if (!isCurrentSession() || sharedReadingLoadGeneration != generation || !isSharedReadingMode) return; hasLoadedSharedReading = true; sharedReadingErrorMessage = localizedAPIErrorMessage(error, copy, copy.text("sharedReadingLoadFailed")) }
    finally { if (sharedReadingLoadGeneration == generation) isLoadingSharedReading = false }
}
internal fun ClubDetailViewState.presentPendingParticipantSelection(round: APISharedReadingRound) {
    if (!isSharedReadingMode || !surfaceCapabilities.allowsMutation(surfaceCapabilities.canStartClubReading) || !sharedReadingRoundNeedsParticipantSelection(round, club?.viewerMembership?.id)) return
    participantSelectionRound = round
}
internal suspend fun ClubDetailViewState.selectPendingClubReading(reading: APIClubReading, round: APISharedReadingRound, selection: ClubReadingSelection, recordID: String?): Boolean {
    if (isSubmittingSharedReading || !surfaceCapabilities.allowsMutation(surfaceCapabilities.canStartClubReading) || !sharedReadingRoundNeedsParticipantSelection(round, club?.viewerMembership?.id) || reading.sharedReadingRoundId != round.id || reading.clubBookId != round.clubBookId) return false
    sharedReadingLoadGeneration++; isSubmittingSharedReading = true
    val key = sharedReadingSelectionMutationKey(reading.id, selection, recordID); val mutationID = pendingSelectionMutationIDs.getOrPut(key) { UUID.randomUUID().toString() }
    try {
        ensureCurrentSession(); val updated = service.command("selectPendingClubReading:$clubID:${reading.id}") { service.contractService.selectPendingClubReading(clubID, reading.id, selection, recordID, mutationID) }
        ensureCurrentSession(); if (updated.id != reading.id || updated.clubMembershipId != reading.clubMembershipId || updated.clubBookId != reading.clubBookId || updated.sharedReadingRoundId != round.id) throw ClubServiceError.unavailable
        sharedReadingLoadGeneration++
        sharedReadingRounds = sharedReadingRounds.map { it.replacing(updated) }
        service.adoptReturnedClubReading(updated, reading, clubID)?.let { projection.apply(it) }
        sharedReadingErrorMessage = null; store.reload()
        try { projection.apply(service.refreshSnapshot(clubID, true)) } catch (_: Throwable) { /* Keep the accepted response while reconciliation is unavailable. */ }
        service.adoptReturnedClubReading(updated, reading, clubID); service.snapshot(clubID)?.let { projection.apply(it) }
        pendingSelectionMutationIDs.remove(key); return true
    } catch (_: CancellationException) { return false }
    catch (error: Throwable) { sharedReadingErrorMessage = localizedAPIErrorMessage(error, copy, copy.text("sharedReadingUpdateFailed")); return false }
    finally { isSubmittingSharedReading = false }
}
