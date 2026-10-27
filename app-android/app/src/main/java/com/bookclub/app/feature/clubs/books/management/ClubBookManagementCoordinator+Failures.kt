package com.bookclub.app.feature.clubs.books.management

import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.feature.clubs.books.management.models.*
import com.bookclub.app.feature.clubs.books.management.state.ClubBookManagementCoordinator
import kotlinx.coroutines.CancellationException
import java.io.IOException

internal suspend fun ClubBookManagementCoordinator.handleMutationFailure(error: Throwable, operation: ClubBookManagementIntent, requestGeneration: Long) {
    if (isConnectivity(error)) {
        phase = ClubBookManagementPhase.RetryableFailure; failure = ClubBookManagementFailure.Connectivity; retryTarget = ClubBookManagementRetryTarget.Mutation; return
    }
    val mapped = mapFailure(error); resolutionFailure = mapped
    if (mapped == ClubBookManagementFailure.IdempotencyKeyReused) { phase = ClubBookManagementPhase.DeterministicFailure; failure = mapped; retryTarget = ClubBookManagementRetryTarget.None; return }
    pendingMutationID = null; phase = ClubBookManagementPhase.Refreshing; failure = mapped; retryTarget = ClubBookManagementRetryTarget.None
    try {
        val refreshed = refreshOperation(); if (!isCurrent(requestGeneration)) return
        val merged = mergeRefreshed(refreshed, null, false); snapshot = merged; installSnapshot(merged)
        if (mapped == ClubBookManagementFailure.NotFound && currentBook == null) removeBook()
        phase = ClubBookManagementPhase.DeterministicFailure; failure = mapped
        announce(if (mapped == ClubBookManagementFailure.InUse) ClubBookManagementEvent.InUse else ClubBookManagementEvent.RefreshFailed)
    } catch (_: Throwable) { if (requestGeneration == generation) refreshFailed() }
}
internal fun ClubBookManagementCoordinator.mapFailure(error: Throwable): ClubBookManagementFailure {
    if (error is ClubBookManagementError) return ClubBookManagementFailure.ResponseMismatch
    return when (val code = apiErrorCode(error)) {
        "CLUB_BOOK_IN_USE" -> ClubBookManagementFailure.InUse
        "CLUB_BOOK_LIMIT_REACHED" -> ClubBookManagementFailure.LimitReached
        "CLUB_BOOK_NOT_AVAILABLE" -> ClubBookManagementFailure.NotAvailable
        "CLUB_BOOK_NOT_FOUND", "NOT_FOUND" -> ClubBookManagementFailure.NotFound
        "CLUB_CLOSED" -> ClubBookManagementFailure.ClubClosed
        "MEMBERSHIP_NOT_ACTIVE" -> ClubBookManagementFailure.MembershipNotActive
        "FORBIDDEN" -> ClubBookManagementFailure.Forbidden
        "IDEMPOTENCY_KEY_REUSED" -> ClubBookManagementFailure.IdempotencyKeyReused
        else -> ClubBookManagementFailure.Unknown(code ?: "unknown")
    }
}
internal fun ClubBookManagementCoordinator.apiErrorCode(error: Throwable): String? =
    ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue
internal fun ClubBookManagementCoordinator.isConnectivity(error: Throwable) = error is IOException || error is CancellationException || (error as? ApiCallException)?.failure is ApiFailure.Transport
