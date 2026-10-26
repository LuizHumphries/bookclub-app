package com.bookclub.app.feature.clubs.lifecycle.leave

import com.bookclub.app.feature.clubs.lifecycle.leave.models.*
import com.bookclub.app.feature.clubs.lifecycle.leave.state.ClubLeaveCoordinator
import com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer.models.OwnershipTransferCandidateResolver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

internal suspend fun ClubLeaveCoordinator.convergeClubList(generation: Long) {
    val clubID = pendingClubID ?: return
    phase = ClubLeavePhase.ConvergingClubList; retryTarget = ClubLeaveRetryTarget.None
    try {
        val clubs = clubListOperation()
        if (generation != this.generation || !currentCoroutineContext().isActive) return
        pendingMutationID = null
        if (clubs.any { it.id == clubID }) {
            failure = ClubLeaveFailure.ClubStillPresent; retryTarget = ClubLeaveRetryTarget.None
            phase = ClubLeavePhase.DeterministicFailure; announce(ClubLeaveEvent.Failure)
        } else completeDeparture(ClubLeaveEvent.Converged)
    } catch (_: CancellationException) {
        if (generation != this.generation) return
        failure = ClubLeaveFailure.ClubListConvergence; phase = ClubLeavePhase.RetryableFailure; retryTarget = ClubLeaveRetryTarget.ClubListConvergence
    } catch (_: Throwable) {
        if (generation != this.generation) return
        failure = ClubLeaveFailure.ClubListConvergence; phase = ClubLeavePhase.RetryableFailure; retryTarget = ClubLeaveRetryTarget.ClubListConvergence
    }
}
internal suspend fun ClubLeaveCoordinator.refreshProjection(generation: Long, outcome: ClubLeaveCoordinator.RefreshOutcome) {
    pendingRefreshOutcome = outcome; phase = ClubLeavePhase.Refreshing; retryTarget = ClubLeaveRetryTarget.None
    try {
        val snapshot = fullRefreshOperation()
        if (generation != this.generation || !currentCoroutineContext().isActive) return
        club = snapshot.club; memberships = snapshot.memberships; installSnapshot(snapshot)
        pendingMutationID = null
        when (outcome) {
            ClubLeaveCoordinator.RefreshOutcome.OwnershipRequired -> {
                failure = ClubLeaveFailure.OwnershipRequired; retryTarget = ClubLeaveRetryTarget.None; phase = ClubLeavePhase.OwnershipTransferRequired
                val candidates = OwnershipTransferCandidateResolver.resolve(snapshot.club, snapshot.memberships)
                if (snapshot.club.viewerMembership?.role == "owner" && snapshot.club.viewerMembership?.state == "active" && candidates.isNotEmpty()) routeOwnershipTransfer()
                announce(ClubLeaveEvent.OwnershipTransferRequired)
            }
            ClubLeaveCoordinator.RefreshOutcome.Forbidden -> {
                failure = ClubLeaveFailure.Forbidden; retryTarget = ClubLeaveRetryTarget.None; phase = ClubLeavePhase.AccessChanged; announce(ClubLeaveEvent.AccessChanged)
            }
            ClubLeaveCoordinator.RefreshOutcome.MembershipNotActive -> {
                failure = ClubLeaveFailure.MembershipNotActive; retryTarget = ClubLeaveRetryTarget.None; phase = ClubLeavePhase.AccessChanged; announce(ClubLeaveEvent.AccessChanged)
            }
            ClubLeaveCoordinator.RefreshOutcome.IdempotencyKeyReused -> {
                failure = ClubLeaveFailure.IdempotencyKeyReused; retryTarget = ClubLeaveRetryTarget.FullRefresh; phase = ClubLeavePhase.DeterministicFailure; announce(ClubLeaveEvent.Failure)
            }
            ClubLeaveCoordinator.RefreshOutcome.Unknown -> {
                failure = ClubLeaveFailure.Unknown("unknown"); retryTarget = ClubLeaveRetryTarget.FullRefresh; phase = ClubLeavePhase.DeterministicFailure; announce(ClubLeaveEvent.Failure)
            }
        }
    } catch (_: CancellationException) {
        if (generation != this.generation) return
        failure = ClubLeaveFailure.FullRefresh; phase = ClubLeavePhase.RetryableFailure; retryTarget = ClubLeaveRetryTarget.FullRefresh
    } catch (_: Throwable) {
        if (generation != this.generation) return
        failure = ClubLeaveFailure.FullRefresh; phase = ClubLeavePhase.RetryableFailure; retryTarget = ClubLeaveRetryTarget.FullRefresh
    }
}
internal fun ClubLeaveCoordinator.completeDeparture(event: ClubLeaveEvent) {
    forgetSnapshot(); removeClub(); clearClubPresentation(); dismissDetail()
    phase = ClubLeavePhase.Succeeded; retryTarget = ClubLeaveRetryTarget.None; pendingClubID = null; failure = null
    announce(event)
    val reload = reloadClubs; val notify = announce
    scope.launch { if (!reload()) notify(ClubLeaveEvent.RefreshFailed) }
}
