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

import com.bookclub.app.feature.clubs.members.models.ClubMemberChange

internal fun ClubDetailViewState.handleAppear() {
    if (!hasAppeared) { hasAppeared = true; return }
    service.snapshot(clubID)?.let { projection.memberships = it.memberships; projection.membershipPolicy = it.membershipPolicy }
    scope.launch { refreshClubDetail(); loadPastReadReviews() }
}
internal fun ClubDetailViewState.handleClubDataRevisionChange() {
    val revision = store.clubDataRefreshRevision(clubID)
    if (revision == lastClubDataRefreshRevision) return
    lastClubDataRefreshRevision = revision
    service.snapshot(clubID)?.let { projection.apply(it) }
    projection.loadError = copy.text("clubLifecycleRefreshFailed").takeIf { store.clubDataRefreshFailed(clubID) }
    if (isSharedReadingMode) scope.launch { loadSharedReadingOverview() }
}
internal fun ClubDetailViewState.handleSharedReadingRoundsChange(updatedRounds: List<APISharedReadingRound>) {
    if (isSubmittingSharedReading) return
    val selected = participantSelectionRound ?: return
    val current = updatedRounds.firstOrNull { it.id == selected.id } ?: return
    if (!sharedReadingRoundNeedsParticipantSelection(current, club?.viewerMembership?.id)) participantSelectionRound = null
}
internal fun ClubDetailViewState.adoptCreatedBook(book: APIClubBook) {
    val snapshot = service.adoptCreatedClubBook(book, clubID)
    if (snapshot != null) projection.apply(snapshot)
    else if (projection.books.none { it.id == book.id }) projection.books = listOf(book) + projection.books
    toasts.show(copy.text(if (book.state == "past_read") "clubBookFinishedToast" else "clubBookAddedToast"))
}
internal fun ClubDetailViewState.adoptStartedReading(reading: APIClubReading) {
    projection.readings = listOf(reading) + projection.readings.filterNot { it.id == reading.id }
    toasts.show(copy.text("clubReadingStartedToast")); scope.launch { store.reload() }
}
internal fun ClubDetailViewState.applyMemberChange(membership: APIClubMembership, updatedMembership: APIClubMembership?) {
    if (updatedMembership != null) projection.memberships = projection.memberships.map { if (it.id == updatedMembership.id) updatedMembership else it }
    else { projection.memberships = projection.memberships.filterNot { it.id == membership.id }; decrementMembershipCapacity() }
    service.applyMemberChange(clubID, membership.id, updatedMembership)?.let { store.updateClubMemberCount(clubID, it.activeMemberCount) }
    ClubMemberChange.toast(membership, updatedMembership, copy)?.let { toasts.show(it) }
}
internal fun ClubDetailViewState.applySavedSettings(updated: APIClub) {
    projection.applyReturnedClub(updated); store.applyUpdatedClub(updated); lifecycle.adopt(updated); toasts.show(copy.text("clubSettingsSaved"))
}
internal fun ClubDetailViewState.applyInvitationsClubUpdate(updated: APIClub) {
    projection.applyReturnedClub(updated); store.updateClubProjection(updated); lifecycle.adopt(updated)
}


internal fun ClubDetailViewState.handleLifecycleEvent() {
    when (val event = projection.lastLifecycleEvent ?: return) {
        is ClubLifecycleEvent.ReturnedClubInstalled -> if (event.operation == ClubLifecycleOperation.Close) {
            closeSheetPresentationPolicy.markAcceptedMutationDismissal()
            isShowingClose = false
        }
        is ClubLifecycleEvent.MutationSucceeded -> when (event.operation) {
            ClubLifecycleOperation.Close -> {
                isShowingClose = false
                toasts.show(copy.text("clubCloseSuccess"))
            }
            ClubLifecycleOperation.Reopen -> toasts.show(copy.text("clubReopenSuccess"))
        }
        ClubLifecycleEvent.AccessChanged -> toasts.show(copy.text("clubLifecycleAccessChanged"))
        ClubLifecycleEvent.NotFound -> dismiss()
        ClubLifecycleEvent.RefreshFailed -> Unit
    }
}

internal fun ClubDetailViewState.handleLifecyclePhase(phase: ClubLifecyclePhase) {
    if (phase == ClubLifecyclePhase.NotFound) dismiss()
    else if (phase == ClubLifecyclePhase.AccessChanged) isShowingClose = false
}

internal fun ClubDetailViewState.handleCloseSheetPresentation(isPresented: Boolean) {
    if (isPresented || closeSheetPresentationPolicy.consumeDismissal() == ClubCloseSheetDismissal.AcceptedMutation) return
    if (lifecycle.operation == ClubLifecycleOperation.Close && lifecycle.phase in setOf(
            ClubLifecyclePhase.ConfirmingClose, ClubLifecyclePhase.RetryableFailure, ClubLifecyclePhase.DeterministicFailure,
        )) lifecycle.cancel()
}

internal fun ClubDetailViewState.handleLeavePhase(phase: ClubLeavePhase?) {
    when (phase) {
        ClubLeavePhase.Succeeded -> {
            isShowingLeave = false
            leaveCoordinator = null
        }
        ClubLeavePhase.OwnershipTransferRequired -> {
            isShowingLeave = false
            leaveCoordinator = null
            beginOwnershipTransfer()
        }
        else -> Unit
    }
}

internal fun ClubDetailViewState.handleLeaveSheetDismissed() {
    if (didExplicitlyCancelLeave) {
        didExplicitlyCancelLeave = false
        return
    }
    val coordinator = leaveCoordinator ?: return
    if (!coordinator.canDismiss) {
        isShowingLeave = true
        return
    }
    coordinator.cancel()
    leaveCoordinator = null
}
