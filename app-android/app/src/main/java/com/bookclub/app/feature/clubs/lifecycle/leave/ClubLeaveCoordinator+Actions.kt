package com.bookclub.app.feature.clubs.lifecycle.leave

import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.feature.clubs.detail.models.ClubDetailSurfaceCapabilities
import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.lifecycle.leave.models.*
import com.bookclub.app.feature.clubs.lifecycle.leave.state.ClubLeaveCoordinator
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive

fun ClubLeaveCoordinator.requestConfirmation(): Boolean {
    val current = club ?: return false
    if (phase != ClubLeavePhase.Idle || !ClubDetailSurfaceCapabilities.resolve(current, memberships).canLeaveClub ||
        (memberships.firstOrNull { it.id == current.viewerMembership?.id }?.role ?: current.viewerMembership?.role) == "owner") return false
    generation++; pendingClubID = current.id; pendingMutationID = null; lastMutationID = null
    failure = null; retryTarget = ClubLeaveRetryTarget.None; phase = ClubLeavePhase.Confirming
    return true
}
fun ClubLeaveCoordinator.beginConfirmation() { requestConfirmation() }
fun ClubLeaveCoordinator.cancelConfirmation() = cancel()
fun ClubLeaveCoordinator.cancel() {
    if (isWorking) return
    generation++; pendingClubID = null; pendingMutationID = null; failure = null
    retryTarget = ClubLeaveRetryTarget.None; phase = ClubLeavePhase.Idle
}
suspend fun ClubLeaveCoordinator.confirm() {
    if (phase != ClubLeavePhase.Confirming && !(phase == ClubLeavePhase.RetryableFailure && retryTarget == ClubLeaveRetryTarget.Mutation)) return
    val clubID = pendingClubID ?: return
    val mutationID = pendingMutationID ?: mutationIDProvider(); pendingMutationID = mutationID
    val requestGeneration = generation
    phase = ClubLeavePhase.Leaving; failure = null; retryTarget = ClubLeaveRetryTarget.None
    try {
        leaveOperation(clubID, mutationID)
        if (requestGeneration != generation || !currentCoroutineContext().isActive) return
        lastMutationID = mutationID; pendingMutationID = null
        completeDeparture(ClubLeaveEvent.Accepted)
    } catch (_: CancellationException) {
        if (requestGeneration != generation) return
        phase = ClubLeavePhase.RetryableFailure; failure = ClubLeaveFailure.Connectivity; retryTarget = ClubLeaveRetryTarget.Mutation
    } catch (error: Throwable) {
        if (requestGeneration == generation) handleFailure(error, clubID, mutationID, requestGeneration)
    }
}
suspend fun ClubLeaveCoordinator.confirmLeave() = confirm()
suspend fun ClubLeaveCoordinator.retry() {
    when (retryTarget) {
        ClubLeaveRetryTarget.Mutation -> confirm()
        ClubLeaveRetryTarget.ClubListConvergence -> convergeClubList(beginGeneration())
        ClubLeaveRetryTarget.FullRefresh -> refreshProjection(beginGeneration(), pendingRefreshOutcome)
        ClubLeaveRetryTarget.None -> Unit
    }
}
suspend fun ClubLeaveCoordinator.retryMutation() { if (retryTarget == ClubLeaveRetryTarget.Mutation) confirm() }
suspend fun ClubLeaveCoordinator.retryClubListConvergence() { if (retryTarget == ClubLeaveRetryTarget.ClubListConvergence) convergeClubList(beginGeneration()) }
suspend fun ClubLeaveCoordinator.retryFullRefresh() { if (retryTarget == ClubLeaveRetryTarget.FullRefresh) refreshProjection(beginGeneration(), pendingRefreshOutcome) }
fun ClubLeaveCoordinator.adopt(snapshot: ClubSnapshot) {
    if (phase !in setOf(ClubLeavePhase.Idle, ClubLeavePhase.AccessChanged, ClubLeavePhase.DeterministicFailure, ClubLeavePhase.OwnershipTransferRequired)) return
    club = snapshot.club; memberships = snapshot.memberships; installSnapshot(snapshot)
}
internal suspend fun ClubLeaveCoordinator.handleFailure(error: Throwable, clubID: String, mutationID: String, generation: Long) {
    if (isConnectivity(error)) {
        failure = ClubLeaveFailure.Connectivity; phase = ClubLeavePhase.RetryableFailure
        pendingClubID = clubID; pendingMutationID = mutationID; retryTarget = ClubLeaveRetryTarget.Mutation
        return
    }
    when (apiErrorCode(error)) {
        "NOT_FOUND", "MEMBERSHIP_NOT_FOUND" -> convergeClubList(generation)
        "CLUB_OWNERSHIP_TRANSFER_REQUIRED", "OWNERSHIP_TRANSFER_REQUIRED" -> refreshProjection(generation, ClubLeaveCoordinator.RefreshOutcome.OwnershipRequired)
        "FORBIDDEN" -> refreshProjection(generation, ClubLeaveCoordinator.RefreshOutcome.Forbidden)
        "MEMBERSHIP_NOT_ACTIVE" -> refreshProjection(generation, ClubLeaveCoordinator.RefreshOutcome.MembershipNotActive)
        "IDEMPOTENCY_KEY_REUSED" -> refreshProjection(generation, ClubLeaveCoordinator.RefreshOutcome.IdempotencyKeyReused)
        else -> refreshProjection(generation, ClubLeaveCoordinator.RefreshOutcome.Unknown)
    }
}
internal fun ClubLeaveCoordinator.beginGeneration(): Long { generation++; return generation }
internal fun ClubLeaveCoordinator.apiErrorCode(error: Throwable) = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue
internal fun ClubLeaveCoordinator.isConnectivity(error: Throwable) = error is IOException || (error as? ApiCallException)?.failure is ApiFailure.Transport
