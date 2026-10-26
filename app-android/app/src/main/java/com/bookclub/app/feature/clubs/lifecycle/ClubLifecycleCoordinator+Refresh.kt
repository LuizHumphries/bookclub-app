package com.bookclub.app.feature.clubs.lifecycle

import com.bookclub.app.feature.clubs.lifecycle.state.ClubLifecycleCoordinator

import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.lifecycle.models.*
import com.bookclub.app.feature.clubs.models.APIClub
import com.bookclub.app.feature.clubs.models.ClubState
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive

suspend fun ClubLifecycleCoordinator.retryRefresh() {
    if (retryTarget == ClubLifecycleRetryTarget.FullRefresh) runRefresh(beginGeneration(), desiredStateAfterMutation, operation)
}
suspend fun ClubLifecycleCoordinator.retryAuthoritativeFetch() {
    if (retryTarget != ClubLifecycleRetryTarget.AuthoritativeFetch) return
    val pending = reconciliation ?: return
    val generation = beginGeneration(); retryTarget = ClubLifecycleRetryTarget.None
    when (pending) {
        is ClubLifecycleCoordinator.Reconciliation.Conflict -> convergeConflict(pending.operation, null, pending.desiredState, generation)
        is ClubLifecycleCoordinator.Reconciliation.AccessChanged -> resolveAccessChanged(pending.operation, generation)
        is ClubLifecycleCoordinator.Reconciliation.NotFound -> resolveNotFound(pending.operation, generation)
    }
}
suspend fun ClubLifecycleCoordinator.refresh() {
    if (isWorking) return
    invalidateWork(); operation = null; failure = null; pendingMutationID = null; desiredStateAfterMutation = null
    reconciliation = null; retryTarget = ClubLifecycleRetryTarget.FullRefresh
    runRefresh(generation, null, null)
}
fun ClubLifecycleCoordinator.adopt(club: APIClub) {
    invalidateWork(); this.club = club; operation = null; failure = null; pendingMutationID = null
    desiredStateAfterMutation = null; reconciliation = null; retryTarget = ClubLifecycleRetryTarget.None; phase = ClubLifecyclePhase.Idle
}
internal suspend fun ClubLifecycleCoordinator.runRefresh(generation: Long, desiredState: ClubState?, completedOperation: ClubLifecycleOperation?) {
    if (!isCurrent(generation)) return
    phase = ClubLifecyclePhase.Refreshing; retryTarget = ClubLifecycleRetryTarget.None
    try {
        var pendingSnapshot: ClubSnapshot? = null
        var pendingClub: APIClub? = null
        val projection = refreshProjection
        if (projection != null) {
            val snapshot = projection()
            if (!isCurrent(generation)) return
            if (desiredState != null && snapshot.club.state != desiredState) throw ClubLifecycleCoordinatorError.RefreshStateMismatch(desiredState, snapshot.club.state)
            pendingSnapshot = snapshot
        } else {
            val refreshed = refreshDetail()
            if (!isCurrent(generation)) return
            if (refreshed != null) {
                if (desiredState != null && refreshed.state != desiredState) throw ClubLifecycleCoordinatorError.RefreshStateMismatch(desiredState, refreshed.state)
                pendingClub = refreshed
            }
        }
        if (!isCurrent(generation)) return
        reloadLibrary()
        if (!isCurrent(generation)) return
        if (pendingSnapshot != null) { club = pendingSnapshot.club; installSnapshot(pendingSnapshot) }
        else if (pendingClub != null) club = pendingClub
        failure = null; desiredStateAfterMutation = null; reconciliation = null; retryTarget = ClubLifecycleRetryTarget.None
        operation = null; phase = ClubLifecyclePhase.Idle
        if (completedOperation != null) announce(ClubLifecycleEvent.MutationSucceeded(completedOperation))
    } catch (_: CancellationException) {
        if (isCurrent(generation)) phase = ClubLifecyclePhase.Idle
    } catch (error: Throwable) {
        if (!isCurrent(generation)) return
        if (apiErrorCode(error) == "NOT_FOUND") {
            failure = ClubLifecycleFailure.NotFound; operation = null; pendingMutationID = null; desiredStateAfterMutation = null
            reconciliation = null; retryTarget = ClubLifecycleRetryTarget.None; phase = ClubLifecyclePhase.NotFound
            forgetAndDismiss(); announce(ClubLifecycleEvent.NotFound)
        } else {
            failure = ClubLifecycleFailure.Refresh; retryTarget = ClubLifecycleRetryTarget.FullRefresh
            operation = completedOperation; phase = ClubLifecyclePhase.RetryableFailure
        }
    }
}
internal fun ClubLifecycleCoordinator.install(club: APIClub) { this.club = club; installClub(club) }
internal fun ClubLifecycleCoordinator.beginGeneration(): Long { generation++; return generation }
internal fun ClubLifecycleCoordinator.invalidateWork() { beginGeneration() }
internal suspend fun ClubLifecycleCoordinator.isCurrent(candidate: Long) = candidate == generation && currentCoroutineContext().isActive
internal fun ClubLifecycleCoordinator.apiErrorCode(error: Throwable) = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue
internal fun ClubLifecycleCoordinator.isConnectivity(error: Throwable) = error is IOException || (error as? ApiCallException)?.failure is ApiFailure.Transport
