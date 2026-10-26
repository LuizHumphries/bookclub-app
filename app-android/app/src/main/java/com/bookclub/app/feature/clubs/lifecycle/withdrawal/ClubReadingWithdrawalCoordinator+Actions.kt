package com.bookclub.app.feature.clubs.lifecycle.withdrawal

import com.bookclub.app.feature.clubs.lifecycle.withdrawal.models.*
import com.bookclub.app.feature.clubs.lifecycle.withdrawal.state.ClubReadingWithdrawalCoordinator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive

fun ClubReadingWithdrawalCoordinator.requestConfirmation(): Boolean {
    if (phase != ClubReadingWithdrawalPhase.Idle) return false
    val reading = snapshot.viewerActiveReading(clubBookID) ?: return false
    generation++; targetReading = reading; acceptedReading = null; pendingClubID = snapshot.club.id
    pendingReadingID = reading.id; pendingMutationID = null; lastMutationID = null; completionEvent = null
    failure = null; retryTarget = ClubReadingWithdrawalRetryTarget.None; phase = ClubReadingWithdrawalPhase.Confirming
    return true
}
fun ClubReadingWithdrawalCoordinator.beginConfirmation() { requestConfirmation() }
fun ClubReadingWithdrawalCoordinator.cancel() {
    if (isWorking) return
    generation++; targetReading = null; acceptedReading = null; pendingClubID = null; pendingReadingID = null
    pendingMutationID = null; failure = null; retryTarget = ClubReadingWithdrawalRetryTarget.None; completionEvent = null
    phase = ClubReadingWithdrawalPhase.Idle
}
fun ClubReadingWithdrawalCoordinator.cancelConfirmation() = cancel()
suspend fun ClubReadingWithdrawalCoordinator.confirm() {
    if (phase != ClubReadingWithdrawalPhase.Confirming && !(phase == ClubReadingWithdrawalPhase.RetryableFailure && retryTarget == ClubReadingWithdrawalRetryTarget.Mutation)) return
    val clubID = pendingClubID ?: return
    val readingID = pendingReadingID ?: return
    val expected = targetReading ?: return
    val mutationID = pendingMutationID ?: mutationIDProvider(); pendingMutationID = mutationID
    val generation = beginGeneration()
    phase = ClubReadingWithdrawalPhase.Withdrawing; failure = null; retryTarget = ClubReadingWithdrawalRetryTarget.None
    try {
        val returned = withdrawOperation(clubID, readingID, mutationID)
        if (generation != this.generation || !currentCoroutineContext().isActive) return
        validate(returned, expected)
        val replaced = snapshot.replacingClubReading(returned, expected) ?: throw ClubReadingWithdrawalError.ResponseIdentityMismatch
        snapshot = replaced; acceptedReading = returned; installSnapshot(replaced)
        lastMutationID = mutationID; pendingMutationID = null
        refreshAfterAccepted(returned, generation)
    } catch (_: CancellationException) {
        if (generation != this.generation) return
        phase = ClubReadingWithdrawalPhase.RetryableFailure; failure = ClubReadingWithdrawalFailure.Connectivity; retryTarget = ClubReadingWithdrawalRetryTarget.Mutation
    } catch (error: Throwable) {
        if (generation == this.generation) handleMutationFailure(error, generation)
    }
}
suspend fun ClubReadingWithdrawalCoordinator.withdraw() = confirm()
suspend fun ClubReadingWithdrawalCoordinator.retry() {
    when (retryTarget) {
        ClubReadingWithdrawalRetryTarget.Mutation -> confirm()
        ClubReadingWithdrawalRetryTarget.Refresh -> {
            val generation = beginGeneration()
            val accepted = acceptedReading
            if (accepted != null) refreshAfterAccepted(accepted, generation)
            else refreshAfterMutationFailure(failure ?: ClubReadingWithdrawalFailure.Refresh, generation)
        }
        ClubReadingWithdrawalRetryTarget.None -> Unit
    }
}
suspend fun ClubReadingWithdrawalCoordinator.retryMutation() { if (retryTarget == ClubReadingWithdrawalRetryTarget.Mutation) confirm() }
suspend fun ClubReadingWithdrawalCoordinator.retryRefresh() { if (retryTarget == ClubReadingWithdrawalRetryTarget.Refresh) retry() }
internal fun ClubReadingWithdrawalCoordinator.beginGeneration(): Long { generation++; return generation }
