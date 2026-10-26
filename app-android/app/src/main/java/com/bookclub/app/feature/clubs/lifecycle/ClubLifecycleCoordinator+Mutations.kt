package com.bookclub.app.feature.clubs.lifecycle

import com.bookclub.app.feature.clubs.lifecycle.state.ClubLifecycleCoordinator

import com.bookclub.app.feature.clubs.detail.models.ClubDetailSurfaceCapabilities
import com.bookclub.app.feature.clubs.lifecycle.models.*
import com.bookclub.app.feature.clubs.models.APIClub
import com.bookclub.app.feature.clubs.models.ClubState
import kotlinx.coroutines.CancellationException

fun ClubLifecycleCoordinator.requestCloseConfirmation() {
    if (!canStartLifecycleMutation || !ClubDetailSurfaceCapabilities.resolve(club).canCloseClub) return
    invalidateWork(); operation = ClubLifecycleOperation.Close; phase = ClubLifecyclePhase.ConfirmingClose
    failure = null; pendingMutationID = null; desiredStateAfterMutation = null; reconciliation = null
    retryTarget = ClubLifecycleRetryTarget.None
}
fun ClubLifecycleCoordinator.beginCloseConfirmation() = requestCloseConfirmation()
fun ClubLifecycleCoordinator.cancelCloseConfirmation() = cancel()
suspend fun ClubLifecycleCoordinator.confirmClose() {
    if (phase != ClubLifecyclePhase.ConfirmingClose && !(retryTarget == ClubLifecycleRetryTarget.Mutation &&
        phase == ClubLifecyclePhase.RetryableFailure && operation == ClubLifecycleOperation.Close && pendingMutationID != null)) return
    val id = pendingMutationID ?: mutationIDProvider(); pendingMutationID = id
    performMutation(ClubLifecycleOperation.Close, id)
}
suspend fun ClubLifecycleCoordinator.close() = confirmClose()
suspend fun ClubLifecycleCoordinator.reopen() {
    if (retryTarget == ClubLifecycleRetryTarget.Mutation && phase == ClubLifecyclePhase.RetryableFailure &&
        operation == ClubLifecycleOperation.Reopen && pendingMutationID != null) { retryMutation(); return }
    if (!canStartLifecycleMutation || !ClubDetailSurfaceCapabilities.resolve(club).canReopenClub) return
    invalidateWork(); operation = ClubLifecycleOperation.Reopen; failure = null; reconciliation = null
    retryTarget = ClubLifecycleRetryTarget.None; pendingMutationID = mutationIDProvider()
    performMutation(ClubLifecycleOperation.Reopen, pendingMutationID.orEmpty())
}
suspend fun ClubLifecycleCoordinator.performReopen() = reopen()
suspend fun ClubLifecycleCoordinator.retry() {
    when (retryTarget) {
        ClubLifecycleRetryTarget.Mutation -> retryMutation()
        ClubLifecycleRetryTarget.AuthoritativeFetch -> retryAuthoritativeFetch()
        ClubLifecycleRetryTarget.FullRefresh -> retryRefresh()
        ClubLifecycleRetryTarget.None -> Unit
    }
}
suspend fun ClubLifecycleCoordinator.retryMutation() {
    if (retryTarget != ClubLifecycleRetryTarget.Mutation) return
    performMutation(operation ?: return, pendingMutationID ?: return)
}
fun ClubLifecycleCoordinator.cancel() {
    invalidateWork(); operation = null; phase = ClubLifecyclePhase.Idle; failure = null
    pendingMutationID = null; desiredStateAfterMutation = null; reconciliation = null; retryTarget = ClubLifecycleRetryTarget.None
}
internal suspend fun ClubLifecycleCoordinator.performMutation(operation: ClubLifecycleOperation, mutationID: String) {
    val requestGeneration = beginGeneration()
    this.operation = operation
    phase = if (operation == ClubLifecycleOperation.Close) ClubLifecyclePhase.Closing else ClubLifecyclePhase.Reopening
    failure = null; reconciliation = null; retryTarget = ClubLifecycleRetryTarget.None
    try {
        val returned = mutation(operation, mutationID)
        if (!isCurrent(requestGeneration)) return
        install(returned); returnedClubInstalled(operation)
        lastMutationID = mutationID; pendingMutationID = null; desiredStateAfterMutation = returned.state
        runRefresh(requestGeneration, returned.state, operation)
    } catch (_: CancellationException) {
        if (isCurrent(requestGeneration)) phase = ClubLifecyclePhase.Idle
    } catch (error: Throwable) {
        if (isCurrent(requestGeneration)) handleMutationFailure(error, operation, mutationID, requestGeneration)
    }
}
internal suspend fun ClubLifecycleCoordinator.mutation(operation: ClubLifecycleOperation, mutationID: String): APIClub =
    if (operation == ClubLifecycleOperation.Close) closeOperation(mutationID) else reopenOperation(mutationID)
internal suspend fun ClubLifecycleCoordinator.handleMutationFailure(error: Throwable, operation: ClubLifecycleOperation, mutationID: String, generation: Long) {
    val code = apiErrorCode(error)
    when {
        isConnectivity(error) -> {
            failure = ClubLifecycleFailure.Connectivity; phase = ClubLifecyclePhase.RetryableFailure; this.operation = operation
            pendingMutationID = mutationID; desiredStateAfterMutation = null; reconciliation = null; retryTarget = ClubLifecycleRetryTarget.Mutation
        }
        code == "CLUB_CLOSED" && operation == ClubLifecycleOperation.Close -> convergeConflict(operation, mutationID, ClubState.Closed, generation)
        code == "CLUB_NOT_CLOSED" && operation == ClubLifecycleOperation.Reopen -> convergeConflict(operation, mutationID, ClubState.Open, generation)
        code == "FORBIDDEN" -> resolveAccessChanged(operation, generation)
        code == "NOT_FOUND" -> resolveNotFound(operation, generation)
        code == "IDEMPOTENCY_KEY_REUSED" -> {
            failure = ClubLifecycleFailure.IdempotencyKeyReused; phase = ClubLifecyclePhase.DeterministicFailure
            this.operation = null; pendingMutationID = null; desiredStateAfterMutation = null; reconciliation = null
            retryTarget = ClubLifecycleRetryTarget.FullRefresh
        }
        else -> convergeConflict(operation, null, if (operation == ClubLifecycleOperation.Close) ClubState.Closed else ClubState.Open, generation)
    }
}
internal suspend fun ClubLifecycleCoordinator.convergeConflict(operation: ClubLifecycleOperation, mutationID: String?, desiredState: ClubState, generation: Long) {
    try {
        val fetched = fetchAuthoritativeClub()
        if (!isCurrent(generation)) return
        if (fetched.state != desiredState) {
            failure = ClubLifecycleFailure.Conflict; phase = ClubLifecyclePhase.DeterministicFailure; this.operation = null
            pendingMutationID = null; desiredStateAfterMutation = null; reconciliation = null; retryTarget = ClubLifecycleRetryTarget.FullRefresh
            return
        }
        install(fetched); if (mutationID != null) lastMutationID = mutationID
        pendingMutationID = null; desiredStateAfterMutation = desiredState; reconciliation = null; retryTarget = ClubLifecycleRetryTarget.None
        runRefresh(generation, desiredState, operation)
    } catch (_: CancellationException) { return
    } catch (error: Throwable) {
        if (!isCurrent(generation)) return
        if (apiErrorCode(error) == "NOT_FOUND") resolveNotFound(operation, generation) else {
            failure = if (isConnectivity(error)) ClubLifecycleFailure.Connectivity else ClubLifecycleFailure.Refresh
            phase = ClubLifecyclePhase.RetryableFailure; this.operation = operation; pendingMutationID = null
            desiredStateAfterMutation = desiredState; reconciliation = ClubLifecycleCoordinator.Reconciliation.Conflict(operation, desiredState)
            retryTarget = ClubLifecycleRetryTarget.AuthoritativeFetch
        }
    }
}
internal suspend fun ClubLifecycleCoordinator.resolveAccessChanged(operation: ClubLifecycleOperation, generation: Long) {
    try {
        val fetched = fetchAuthoritativeClub()
        if (!isCurrent(generation)) return
        install(fetched)
    } catch (_: CancellationException) { return
    } catch (error: Throwable) {
        if (!isCurrent(generation)) return
        failure = if (isConnectivity(error)) ClubLifecycleFailure.Connectivity else ClubLifecycleFailure.Refresh
        phase = ClubLifecyclePhase.RetryableFailure; this.operation = operation; pendingMutationID = null; desiredStateAfterMutation = null
        reconciliation = ClubLifecycleCoordinator.Reconciliation.AccessChanged(operation); retryTarget = ClubLifecycleRetryTarget.AuthoritativeFetch
        return
    }
    if (!isCurrent(generation)) return
    failure = ClubLifecycleFailure.Forbidden; phase = ClubLifecyclePhase.AccessChanged; this.operation = operation
    pendingMutationID = null; desiredStateAfterMutation = null; reconciliation = null; retryTarget = ClubLifecycleRetryTarget.None
    announce(ClubLifecycleEvent.AccessChanged)
}
internal suspend fun ClubLifecycleCoordinator.resolveNotFound(operation: ClubLifecycleOperation, generation: Long) {
    try {
        val fetched = fetchAuthoritativeClub()
        if (!isCurrent(generation)) return
        install(fetched); failure = ClubLifecycleFailure.NotFound; this.operation = null; pendingMutationID = null; reconciliation = null
        desiredStateAfterMutation = fetched.state; retryTarget = ClubLifecycleRetryTarget.None
        runRefresh(generation, fetched.state, null)
    } catch (_: CancellationException) { return
    } catch (error: Throwable) {
        if (!isCurrent(generation)) return
        if (apiErrorCode(error) == "NOT_FOUND") {
            failure = ClubLifecycleFailure.NotFound; phase = ClubLifecyclePhase.NotFound; this.operation = null
            pendingMutationID = null; desiredStateAfterMutation = null; reconciliation = null; retryTarget = ClubLifecycleRetryTarget.None
            forgetAndDismiss(); announce(ClubLifecycleEvent.NotFound)
        } else {
            failure = if (isConnectivity(error)) ClubLifecycleFailure.Connectivity else ClubLifecycleFailure.Refresh
            phase = ClubLifecyclePhase.RetryableFailure; this.operation = operation; pendingMutationID = null; desiredStateAfterMutation = null
            reconciliation = ClubLifecycleCoordinator.Reconciliation.NotFound(operation); retryTarget = ClubLifecycleRetryTarget.AuthoritativeFetch
        }
    }
}
