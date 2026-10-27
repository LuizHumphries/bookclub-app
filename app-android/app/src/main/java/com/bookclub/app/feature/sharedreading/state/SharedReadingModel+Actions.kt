package com.bookclub.app.feature.sharedreading.state

import com.bookclub.app.core.copy.localizedAPIErrorMessage
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.feature.library.store.reload
import com.bookclub.app.feature.sharedreading.models.*
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive

internal fun SharedReadingModel.beginLoadGeneration(): Long { loadGeneration++; return loadGeneration }
internal suspend fun SharedReadingModel.load() {
    if (!isCurrentSession()) return
    val generation = beginLoadGeneration(); isLoading = true
    try {
        val fetched = service.contractService.listSharedReadingRounds(clubID)
        if (generation != loadGeneration || !isCurrentSession() || !currentCoroutineContext().isActive) return
        val previous = rounds; rounds = fetched
        if (hasObservedRoundResponse) presentCompletionIfNeeded(previous, fetched)
        hasObservedRoundResponse = true; errorMessage = null
    } catch (_: CancellationException) { return
    } catch (error: Throwable) {
        if (generation == loadGeneration && isCurrentSession() && currentCoroutineContext().isActive)
            errorMessage = localizedAPIErrorMessage(error, copy, copy.text("sharedReadingLoadFailed"))
    } finally {
        if (generation == loadGeneration && isCurrentSession()) {
            isLoading = false
            if (currentCoroutineContext().isActive) hasLoaded = true
        }
    }
}
internal suspend fun SharedReadingModel.createRound(bookID: String, startsAt: Instant?, duration: Int): Boolean {
    if (isSubmitting || !isCurrentSession()) return false
    isSubmitting = true
    val mutationID = UUID.randomUUID().toString()
    try {
        val round = service.command("createSharedReadingRound:$clubID") {
            service.contractService.createSharedReadingRound(clubID, bookID, startsAt?.let(SharedReadingModel::isoString), duration, mutationID)
        }
        ensureCurrentSession(); rounds = listOf(round) + rounds
        if (startsAt == null && sharedReadingRoundNeedsParticipantSelection(round, club?.viewerMembership?.id)) immediateRoundToSelectID = round.id
        errorMessage = null; store.reload(); ensureCurrentSession(); return true
    } catch (error: Throwable) {
        if (isCurrentSession()) errorMessage = localizedAPIErrorMessage(error, copy, copy.text("sharedReadingSelectFailed"))
        return false
    } finally { if (isCurrentSession()) isSubmitting = false }
}
internal suspend fun SharedReadingModel.updateSchedule(round: APISharedReadingRound, startsAt: Instant, duration: Int): Boolean {
    if (isSubmitting || !isCurrentSession()) return false
    isSubmitting = true
    val mutationID = UUID.randomUUID().toString()
    try {
        val updated = service.command("patchSharedReadingRound:$clubID:${round.id}") {
            service.contractService.patchSharedReadingRound(clubID, round.id, null, SharedReadingModel.isoString(startsAt), duration, mutationID)
        }
        ensureCurrentSession(); replaceRound(updated); errorMessage = null
        store.reload(); ensureCurrentSession(); return true
    } catch (error: Throwable) {
        if (isCurrentSession()) errorMessage = sharedReadingUpdateErrorMessage(error, copy, copy.text("sharedReadingUpdateFailed"))
        return false
    } finally { if (isCurrentSession()) isSubmitting = false }
}
internal suspend fun SharedReadingModel.perform(command: SharedReadingModel.RoundCommand, round: APISharedReadingRound) {
    if (isSubmitting || !isCurrentSession()) return
    isSubmitting = true
    val mutationID = UUID.randomUUID().toString()
    try {
        val updated = when (command) {
            SharedReadingModel.RoundCommand.Start -> service.command("startSharedReadingRound:$clubID:${round.id}") {
                service.contractService.startSharedReadingRound(clubID, round.id, mutationID)
            }
            SharedReadingModel.RoundCommand.Finalize -> service.command("finalizeSharedReadingRound:$clubID:${round.id}") {
                service.contractService.finalizeSharedReadingRound(clubID, round.id, mutationID)
            }
        }
        ensureCurrentSession(); val previousState = round.state; replaceRound(updated)
        if (command == SharedReadingModel.RoundCommand.Finalize) {
            val pastReadAt = updated.finalizedAt ?: updated.deadlineAt
            locallyFinalizedBookDates = locallyFinalizedBookDates + (updated.clubBookId to pastReadAt)
            service.snapshot(clubID)?.let { snapshot ->
                snapshot.books.firstOrNull { it.id == updated.clubBookId }?.let { currentBook ->
                    service.adoptReturnedClubBook(currentBook.asPastRead(pastReadAt), clubID)
                    for (returned in updated.readings) snapshot.readings.firstOrNull { it.id == returned.id }?.let {
                        service.adoptReturnedClubReading(returned, it, clubID)
                    }
                }
            }
            if (sharedReadingDidFinalize(previousState, updated.state)) presentCompletion(updated)
        }
        errorMessage = null; store.reload(); ensureCurrentSession()
    } catch (error: Throwable) {
        if (isCurrentSession()) errorMessage = sharedReadingUpdateErrorMessage(error, copy, copy.text("sharedReadingUpdateFailed"))
    } finally { if (isCurrentSession()) isSubmitting = false }
}
internal suspend fun SharedReadingModel.extend(round: APISharedReadingRound, days: Int) {
    if (isSubmitting || !isCurrentSession()) return
    isSubmitting = true
    val mutationID = UUID.randomUUID().toString()
    try {
        val updated = service.command("extendSharedReadingRound:$clubID:${round.id}") {
            service.contractService.extendSharedReadingRound(clubID, round.id, days, mutationID)
        }
        ensureCurrentSession(); replaceRound(updated); errorMessage = null
    } catch (error: Throwable) {
        if (isCurrentSession()) errorMessage = sharedReadingUpdateErrorMessage(error, copy, copy.text("sharedReadingUpdateFailed"))
    } finally { if (isCurrentSession()) isSubmitting = false }
}
internal suspend fun SharedReadingModel.cancel(round: APISharedReadingRound) {
    if (isSubmitting || !isCurrentSession()) return
    isSubmitting = true
    val mutationID = UUID.randomUUID().toString()
    try {
        service.command("cancelSharedReadingRound:$clubID:${round.id}") {
            service.contractService.cancelSharedReadingRound(clubID, round.id, mutationID)
        }
        ensureCurrentSession(); rounds = rounds.filterNot { it.id == round.id }; errorMessage = null
        store.reload(); ensureCurrentSession()
    } catch (error: Throwable) {
        if (isCurrentSession()) errorMessage = sharedReadingUpdateErrorMessage(error, copy, copy.text("sharedReadingUpdateFailed"))
    } finally { if (isCurrentSession()) isSubmitting = false }
}
internal suspend fun SharedReadingModel.select(reading: APIClubReading, selection: ClubReadingSelection, recordID: String? = null): Boolean {
    if (isSubmitting || !isCurrentSession() || club?.state != ClubState.Open || club?.viewerMembership?.state != "active") return false
    val round = rounds.firstOrNull { candidate -> candidate.readings.any { it.id == reading.id } } ?: return false
    if (!sharedReadingRoundNeedsParticipantSelection(round, club?.viewerMembership?.id) ||
        reading.sharedReadingRoundId != round.id || reading.clubBookId != round.clubBookId) return false
    beginLoadGeneration(); isSubmitting = true
    val key = sharedReadingSelectionMutationKey(reading.id, selection, recordID)
    val mutationID = pendingSelectionMutationIDs.getOrPut(key) { UUID.randomUUID().toString() }
    try {
        val updated = service.command("selectPendingClubReading:$clubID:${reading.id}") {
            service.contractService.selectPendingClubReading(clubID, reading.id, selection, recordID, mutationID)
        }
        ensureCurrentSession()
        if (updated.id != reading.id || updated.clubMembershipId != reading.clubMembershipId ||
            updated.clubBookId != reading.clubBookId || updated.sharedReadingRoundId != round.id) throw ClubServiceError.unavailable
        beginLoadGeneration(); rounds = rounds.map { it.replacing(updated) }
        service.adoptReturnedClubReading(updated, reading, clubID); errorMessage = null
        store.reload(); ensureCurrentSession()
        try { service.refreshSnapshot(clubID, force = true) } catch (_: Throwable) { /* Accepted state remains installed. */ }
        ensureCurrentSession(); service.adoptReturnedClubReading(updated, reading, clubID)
        pendingSelectionMutationIDs.remove(key); return true
    } catch (error: Throwable) {
        if (isCurrentSession()) errorMessage = sharedReadingUpdateErrorMessage(error, copy, copy.text("sharedReadingUpdateFailed"))
        return false
    } finally { if (isCurrentSession()) isSubmitting = false }
}
internal fun SharedReadingModel.presentParticipantSelectionIfNeeded() {
    if (showingSetup || participantSelectionRound != null || !canSelectPendingParticipant || !isCurrentSession()) return
    val id = immediateRoundToSelectID ?: return
    val round = rounds.firstOrNull { it.id == id } ?: return
    immediateRoundToSelectID = null
    if (sharedReadingRoundNeedsParticipantSelection(round, club?.viewerMembership?.id)) participantSelectionRound = round
}
internal fun SharedReadingModel.replaceRound(updated: APISharedReadingRound) {
    rounds = if (rounds.any { it.id == updated.id }) rounds.map { if (it.id == updated.id) updated else it } else listOf(updated) + rounds
}
internal fun SharedReadingModel.presentCompletionIfNeeded(previousRounds: List<APISharedReadingRound>, updatedRounds: List<APISharedReadingRound>) {
    updatedRounds.firstOrNull { updated -> sharedReadingDidFinalize(previousRounds.firstOrNull { it.id == updated.id }?.state, updated.state) }?.let { presentCompletion(it) }
}
internal fun SharedReadingModel.presentCompletion(round: APISharedReadingRound) {
    if (round.state != SharedReadingRoundState.Finalized || round.id in celebratedRoundIDs || !isCurrentSession()) return
    celebratedRoundIDs += round.id
    val title = displayedBooks.firstOrNull { it.id == round.clubBookId }?.book?.title ?: copy.text("sharedReadingBookFallback")
    val clubName = club?.visibleName(copy.text("clubRestrictedFallback")) ?: copy.text("clubRestrictedFallback")
    sharedReadingCompletion = SharedReadingCompletion(clubName, title, formattedDate(round.finalizedAt ?: round.deadlineAt))
}
