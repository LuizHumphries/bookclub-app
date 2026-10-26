package com.bookclub.app.feature.clubs.books.management

import com.bookclub.app.feature.clubs.books.management.models.*
import com.bookclub.app.feature.clubs.books.management.state.ClubBookManagementCoordinator
import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.models.APIClubBook
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive

internal suspend fun ClubBookManagementCoordinator.isCurrent(value: Long) = value == generation && currentCoroutineContext().isActive
suspend fun ClubBookManagementCoordinator.retryRefresh() {
    if (retryTarget != ClubBookManagementRetryTarget.Refresh) return
    val requestGeneration = beginGeneration(); phase = ClubBookManagementPhase.Refreshing
    try {
        val refreshed = refreshOperation(); if (!isCurrent(requestGeneration)) return
        val merged = mergeRefreshed(refreshed, acceptedBook, intent == ClubBookManagementIntent.Delete && resolutionFailure == null)
        snapshot = merged
        val acceptedOperation = intent?.takeIf { resolutionFailure == null && acceptedBook != null && it != ClubBookManagementIntent.Delete }
        if (intent == ClubBookManagementIntent.Delete && resolutionFailure == null) {
            val reloaded = reloadLibrary(); if (!isCurrent(requestGeneration)) return
            if (!reloaded) { refreshFailed(); return }
            installSnapshot(merged); finish(ClubBookManagementEvent.Deleted); removeBook(); return
        }
        installSnapshot(merged)
        if (acceptedOperation != null) { finish(if (acceptedOperation == ClubBookManagementIntent.Archive) ClubBookManagementEvent.Archived else ClubBookManagementEvent.Unarchived); return }
        failure = resolutionFailure ?: failure
        if (resolutionFailure == ClubBookManagementFailure.NotFound && currentBook == null) removeBook()
        phase = ClubBookManagementPhase.DeterministicFailure; retryTarget = ClubBookManagementRetryTarget.None
    } catch (_: Throwable) { if (requestGeneration == generation) refreshFailed() }
}
internal suspend fun ClubBookManagementCoordinator.execute(operation: ClubBookManagementIntent) {
    val book = currentBook ?: return
    if (book.id != clubBookID || !ClubBookManagementCapability.canManage(snapshot)) return
    val mutationID = pendingMutationID ?: mutationIDProvider(); pendingMutationID = mutationID
    val requestGeneration = beginGeneration(); phase = phaseFor(operation); failure = null; retryTarget = ClubBookManagementRetryTarget.None
    try {
        when (operation) {
            ClubBookManagementIntent.Archive, ClubBookManagementIntent.Unarchive -> {
                val returned = if (operation == ClubBookManagementIntent.Archive) archiveOperation(snapshot.club.id, clubBookID, mutationID) else unarchiveOperation(snapshot.club.id, clubBookID, mutationID)
                if (!isCurrent(requestGeneration)) return
                validate(returned)
                snapshot = snapshot.replacingClubBook(returned, clubBookID) ?: throw ClubBookManagementError.ResponseIdentityMismatch
                acceptedBook = returned; installReturnedBook(returned); lastMutationID = mutationID; pendingMutationID = null
                refreshAfterAccepted(returned, requestGeneration, operation)
            }
            ClubBookManagementIntent.Delete -> {
                deleteOperation(snapshot.club.id, clubBookID, mutationID); if (!isCurrent(requestGeneration)) return
                snapshot = snapshot.removingClubBook(clubBookID); lastMutationID = mutationID; pendingMutationID = null
                refreshAfterDelete(requestGeneration)
            }
        }
    } catch (_: CancellationException) {
        if (requestGeneration == generation) { phase = ClubBookManagementPhase.RetryableFailure; failure = ClubBookManagementFailure.Connectivity; retryTarget = ClubBookManagementRetryTarget.Mutation }
    } catch (error: Throwable) { if (requestGeneration == generation) handleMutationFailure(error, operation, requestGeneration) }
}
internal fun ClubBookManagementCoordinator.phaseFor(operation: ClubBookManagementIntent) = when (operation) {
    ClubBookManagementIntent.Archive -> ClubBookManagementPhase.Archiving
    ClubBookManagementIntent.Unarchive -> ClubBookManagementPhase.Unarchiving
    ClubBookManagementIntent.Delete -> ClubBookManagementPhase.Deleting
}
internal fun ClubBookManagementCoordinator.validate(returned: APIClubBook) {
    if (returned.id != clubBookID || returned.clubId != snapshot.club.id) throw ClubBookManagementError.ResponseIdentityMismatch
}
internal suspend fun ClubBookManagementCoordinator.refreshAfterAccepted(returned: APIClubBook, requestGeneration: Long, operation: ClubBookManagementIntent) {
    phase = ClubBookManagementPhase.Refreshing
    try {
        val refreshed = refreshOperation(); if (!isCurrent(requestGeneration)) return
        val merged = mergeRefreshed(refreshed, returned, false); snapshot = merged; installSnapshot(merged)
        finish(if (operation == ClubBookManagementIntent.Archive) ClubBookManagementEvent.Archived else ClubBookManagementEvent.Unarchived)
    } catch (_: Throwable) { if (requestGeneration == generation) refreshFailed() }
}
internal suspend fun ClubBookManagementCoordinator.refreshAfterDelete(requestGeneration: Long) {
    phase = ClubBookManagementPhase.Refreshing
    try {
        val refreshed = refreshOperation(); if (!isCurrent(requestGeneration)) return
        val merged = refreshed.removingClubBook(clubBookID)
        val reloaded = reloadLibrary(); if (!isCurrent(requestGeneration)) return
        if (!reloaded) { refreshFailed(); return }
        snapshot = merged; installSnapshot(merged); finish(ClubBookManagementEvent.Deleted); removeBook()
    } catch (_: Throwable) { if (requestGeneration == generation) refreshFailed() }
}
internal fun ClubBookManagementCoordinator.mergeRefreshed(refreshed: ClubSnapshot, accepted: APIClubBook?, deleted: Boolean): ClubSnapshot {
    var merged = refreshed.copy(clubBookPolicy = refreshed.clubBookPolicy ?: snapshot.clubBookPolicy)
    if (deleted) return merged.removingClubBook(clubBookID)
    if (accepted == null || refreshed.clubBookLoadEpoch != null) return merged
    val remote = merged.books.firstOrNull { it.id == clubBookID }
    if (remote != null) {
        if (remote.state != accepted.state || remote.clubId != accepted.clubId) merged = merged.replacingClubBook(accepted, clubBookID) ?: merged
    } else if (accepted.clubId == merged.club.id) merged = merged.copy(books = merged.books + accepted)
    return merged
}
internal fun ClubBookManagementCoordinator.finish(event: ClubBookManagementEvent) {
    completionEvent = event; phase = ClubBookManagementPhase.Succeeded; failure = null; retryTarget = ClubBookManagementRetryTarget.None; intent = null; pendingOperation = null; announce(event)
}
internal fun ClubBookManagementCoordinator.refreshFailed() {
    phase = ClubBookManagementPhase.RetryableFailure; failure = ClubBookManagementFailure.Refresh; retryTarget = ClubBookManagementRetryTarget.Refresh; announce(ClubBookManagementEvent.RefreshFailed)
}
