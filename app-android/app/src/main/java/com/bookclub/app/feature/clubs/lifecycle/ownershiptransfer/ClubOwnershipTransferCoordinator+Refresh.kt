package com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer.state

import com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer.models.*
import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.contract.*

import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure

suspend fun ClubOwnershipTransferCoordinator.refresh(): Boolean {
    if (isCommitInFlight || hasAmbiguousMutationFailure) return false
    val requestGeneration = ++generation
    val previous = selectedCandidate ?: candidates.firstOrNull()
    isRefreshing = true; candidates = serverBackedCandidates; state = OwnershipTransferState.RefreshingAfterCommit
    try {
        val value = fullRefreshOperation()
        if (requestGeneration != generation || !isCoherent(value, snapshot.club.id)) throw OwnershipTransferCoordinatorError.MissingFullRefreshOperation
        installAuthoritativeSnapshot(value); selectedCandidateID = null; pendingMutationID = null
        failure = null; retryTarget = OwnershipTransferRetryTarget.None; state = OwnershipTransferState.Selecting; return true
    } catch (_: Throwable) {
        if (requestGeneration != generation) return false
        isRefreshing = false; failure = OwnershipTransferFailure.Refresh; retryTarget = OwnershipTransferRetryTarget.FullRefresh
        state = previous?.let { OwnershipTransferState.CommitFailed(it, null, OwnershipTransferFailure.Refresh, retryTarget) } ?: OwnershipTransferState.Selecting
        return false
    } finally { isRefreshing = false }
}
fun ClubOwnershipTransferCoordinator.dismiss(): Boolean {
    if (!canDismiss) return false
    generation++; state = OwnershipTransferState.Dismissed; dismissFlow(); return true
}
fun ClubOwnershipTransferCoordinator.cancel(): Boolean = dismiss()
internal suspend fun ClubOwnershipTransferCoordinator.refreshAfterCommit(candidate: OwnershipTransferCandidate, mutationID: String?,
    requestGeneration: Long, finalizeSuccess: Boolean): Boolean {
    isRefreshing = true; state = OwnershipTransferState.RefreshingAfterCommit
    try {
        val value = fullRefreshOperation()
        if (requestGeneration != generation || !isCoherent(value, snapshot.club.id)) throw OwnershipTransferCoordinatorError.MissingFullRefreshOperation
        installAuthoritativeSnapshot(value)
        if (finalizeSuccess) {
            pendingRecoveryOutcome = null; failure = null; retryTarget = OwnershipTransferRetryTarget.None
            state = OwnershipTransferState.Succeeded; dismissFlow(); announce(); return true
        }
        val terminalFailure = postCommitFailure ?: OwnershipTransferFailure.ResultMismatch
        val outcome = pendingRecoveryOutcome ?: ClubOwnershipTransferCoordinator.RecoveryOutcome.FreshPreview
        pendingRecoveryOutcome = null; failure = terminalFailure
        when (outcome) {
            ClubOwnershipTransferCoordinator.RecoveryOutcome.ClearSelection -> { selectedCandidateID = null; retryTarget = OwnershipTransferRetryTarget.None; state = OwnershipTransferState.Selecting }
            ClubOwnershipTransferCoordinator.RecoveryOutcome.Terminal -> { retryTarget = OwnershipTransferRetryTarget.None; state = OwnershipTransferState.CommitFailed(candidate, mutationID, terminalFailure, retryTarget) }
            ClubOwnershipTransferCoordinator.RecoveryOutcome.DismissIfNoLongerOwner -> {
                selectedCandidateID = null
                if (value.club.viewerMembership?.let { it.role == "owner" && it.state == "active" } != true) {
                    retryTarget = OwnershipTransferRetryTarget.None; state = OwnershipTransferState.Dismissed; dismissFlow()
                } else installRecovery(candidate, mutationID, terminalFailure)
            }
            ClubOwnershipTransferCoordinator.RecoveryOutcome.FreshPreview -> { selectedCandidateID = null; installRecovery(candidate, mutationID, terminalFailure) }
        }
        return false
    } catch (_: Throwable) {
        if (requestGeneration != generation) return false
        failure = OwnershipTransferFailure.Refresh; retryTarget = OwnershipTransferRetryTarget.FullRefresh
        state = OwnershipTransferState.CommitFailed(candidate, mutationID, OwnershipTransferFailure.Refresh, retryTarget); return false
    } finally { isRefreshing = false }
}
private fun ClubOwnershipTransferCoordinator.installRecovery(candidate: OwnershipTransferCandidate, mutationID: String?, failure: OwnershipTransferFailure) {
    val current = candidates.firstOrNull { it.id == candidate.id && MembershipAction.TransferOwnership in it.availableActions }
    if (current == null) { retryTarget = OwnershipTransferRetryTarget.None; state = OwnershipTransferState.Selecting }
    else { retryTarget = OwnershipTransferRetryTarget.FreshPreview; state = OwnershipTransferState.CommitFailed(current, mutationID, failure, retryTarget) }
}
internal fun ClubOwnershipTransferCoordinator.installAuthoritativeSnapshot(value: ClubSnapshot) {
    installAtomically(value); isRefreshing = false; idempotencyKeyReuseLocked = false
    val resolved = OwnershipTransferCandidateResolver.resolve(value.club, value.memberships)
    serverBackedCandidates = resolved; candidates = resolved
    if (resolved.none { it.id == selectedCandidateID }) selectedCandidateID = null
}
internal fun ClubOwnershipTransferCoordinator.isCoherent(value: ClubSnapshot, clubID: String): Boolean = value.club.id == clubID && value.memberships.count { it.role == "owner" } == 1
internal fun ClubOwnershipTransferCoordinator.classify(error: Throwable): OwnershipTransferFailure = when (val failure = (error as? ApiCallException)?.failure) {
    is ApiFailure.Transport -> OwnershipTransferFailure.Connectivity
    is ApiFailure.UnexpectedStatus -> failure.code?.rawValue?.let(OwnershipTransferFailure::Semantic) ?: OwnershipTransferFailure.Implementation
    else -> OwnershipTransferFailure.Implementation
}
