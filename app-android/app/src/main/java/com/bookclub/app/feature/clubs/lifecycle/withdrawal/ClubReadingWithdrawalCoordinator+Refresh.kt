package com.bookclub.app.feature.clubs.lifecycle.withdrawal

import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.lifecycle.withdrawal.models.*
import com.bookclub.app.feature.clubs.lifecycle.withdrawal.state.ClubReadingWithdrawalCoordinator
import com.bookclub.app.feature.clubs.models.APIClubReading
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive

internal fun ClubReadingWithdrawalCoordinator.validate(returned: APIClubReading, matching: APIClubReading) {
    if (returned.id != matching.id || returned.clubMembershipId != matching.clubMembershipId || returned.clubBookId != matching.clubBookId)
        throw ClubReadingWithdrawalError.ResponseIdentityMismatch
    if (returned.outcome == null) throw ClubReadingWithdrawalError.ResponseStillActive
}
internal suspend fun ClubReadingWithdrawalCoordinator.refreshAfterAccepted(returned: APIClubReading, generation: Long) {
    phase = ClubReadingWithdrawalPhase.Refreshing; retryTarget = ClubReadingWithdrawalRetryTarget.None
    try {
        val refreshed = refreshOperation()
        if (generation != this.generation || !currentCoroutineContext().isActive) return
        val merged = merge(refreshed, returned); snapshot = merged; installSnapshot(merged)
        val libraryDidRefresh = reloadLibrary()
        if (generation != this.generation || !currentCoroutineContext().isActive) return
        installSnapshot(snapshot)
        val sharedDidRefresh = refreshShared()
        if (generation != this.generation || !currentCoroutineContext().isActive) return
        if (!libraryDidRefresh || !sharedDidRefresh) {
            phase = ClubReadingWithdrawalPhase.RetryableFailure; failure = ClubReadingWithdrawalFailure.Refresh; retryTarget = ClubReadingWithdrawalRetryTarget.Refresh
            announce(ClubReadingWithdrawalEvent.RefreshFailed); return
        }
        val event = if (returned.outcome == "withdrawn") ClubReadingWithdrawalEvent.Succeeded else ClubReadingWithdrawalEvent.Converged
        completionEvent = event; phase = ClubReadingWithdrawalPhase.Succeeded; failure = null; retryTarget = ClubReadingWithdrawalRetryTarget.None
        pendingClubID = null; pendingReadingID = null; announce(event)
    } catch (_: CancellationException) {
        if (generation != this.generation) return
        phase = ClubReadingWithdrawalPhase.RetryableFailure; failure = ClubReadingWithdrawalFailure.Refresh; retryTarget = ClubReadingWithdrawalRetryTarget.Refresh
        announce(ClubReadingWithdrawalEvent.RefreshFailed)
    } catch (_: Throwable) {
        if (generation != this.generation) return
        phase = ClubReadingWithdrawalPhase.RetryableFailure; failure = ClubReadingWithdrawalFailure.Refresh; retryTarget = ClubReadingWithdrawalRetryTarget.Refresh
        announce(ClubReadingWithdrawalEvent.RefreshFailed)
    }
}
internal fun ClubReadingWithdrawalCoordinator.merge(refresh: ClubSnapshot, accepted: APIClubReading): ClubSnapshot {
    val local = snapshot.readings.firstOrNull { it.id == accepted.id } ?: return refresh
    val remote = refresh.readings.firstOrNull { it.id == accepted.id && it.clubMembershipId == accepted.clubMembershipId && it.clubBookId == accepted.clubBookId }
        ?: return refresh.copy(readings = refresh.readings + local)
    return if (remote.outcome == null && local.outcome != null) refresh.replacingClubReading(local, remote) ?: refresh else refresh
}
internal suspend fun ClubReadingWithdrawalCoordinator.handleMutationFailure(error: Throwable, generation: Long) {
    if (generation != this.generation) return
    if (isConnectivity(error)) {
        phase = ClubReadingWithdrawalPhase.RetryableFailure; failure = ClubReadingWithdrawalFailure.Connectivity; retryTarget = ClubReadingWithdrawalRetryTarget.Mutation
        return
    }
    val mappedFailure = when (apiErrorCode(error)) {
        "CLUB_READING_NOT_ACTIVE" -> ClubReadingWithdrawalFailure.NotActive
        "CLUB_READING_NOT_FOUND", "NOT_FOUND" -> ClubReadingWithdrawalFailure.NotFound
        "CLUB_CLOSED" -> ClubReadingWithdrawalFailure.ClubClosed
        "MEMBERSHIP_NOT_ACTIVE" -> ClubReadingWithdrawalFailure.MembershipNotActive
        "FORBIDDEN" -> ClubReadingWithdrawalFailure.Forbidden
        "IDEMPOTENCY_KEY_REUSED" -> ClubReadingWithdrawalFailure.IdempotencyKeyReused
        else -> ClubReadingWithdrawalFailure.Unknown(apiErrorCode(error) ?: "unknown")
    }
    pendingMutationID = null; refreshAfterMutationFailure(mappedFailure, generation)
}
internal suspend fun ClubReadingWithdrawalCoordinator.refreshAfterMutationFailure(failure: ClubReadingWithdrawalFailure, generation: Long) {
    phase = ClubReadingWithdrawalPhase.Refreshing; this.failure = failure; retryTarget = ClubReadingWithdrawalRetryTarget.None
    try {
        val refreshed = refreshOperation()
        if (generation != this.generation || !currentCoroutineContext().isActive) return
        snapshot = refreshed; installSnapshot(refreshed)
        if (!refreshShared() || generation != this.generation) {
            phase = ClubReadingWithdrawalPhase.RetryableFailure; this.failure = ClubReadingWithdrawalFailure.Refresh; retryTarget = ClubReadingWithdrawalRetryTarget.Refresh
            announce(ClubReadingWithdrawalEvent.RefreshFailed); return
        }
        phase = ClubReadingWithdrawalPhase.DeterministicFailure; retryTarget = ClubReadingWithdrawalRetryTarget.None
        announce(ClubReadingWithdrawalEvent.Failed)
    } catch (_: CancellationException) {
        if (generation != this.generation) return
        phase = ClubReadingWithdrawalPhase.RetryableFailure; this.failure = ClubReadingWithdrawalFailure.Refresh; retryTarget = ClubReadingWithdrawalRetryTarget.Refresh
        announce(ClubReadingWithdrawalEvent.RefreshFailed)
    } catch (_: Throwable) {
        if (generation != this.generation) return
        phase = ClubReadingWithdrawalPhase.RetryableFailure; this.failure = ClubReadingWithdrawalFailure.Refresh; retryTarget = ClubReadingWithdrawalRetryTarget.Refresh
        announce(ClubReadingWithdrawalEvent.RefreshFailed)
    }
}
internal fun ClubReadingWithdrawalCoordinator.apiErrorCode(error: Throwable) = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue
internal fun ClubReadingWithdrawalCoordinator.isConnectivity(error: Throwable) = error is IOException || (error as? ApiCallException)?.failure is ApiFailure.Transport
