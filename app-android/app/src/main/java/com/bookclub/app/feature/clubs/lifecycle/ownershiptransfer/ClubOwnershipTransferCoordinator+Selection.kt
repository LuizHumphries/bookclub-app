package com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer.state

import com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer.models.*
import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.contract.*

fun ClubOwnershipTransferCoordinator.requestConfirmation(): Boolean {
    val eligible = state as? OwnershipTransferState.Eligible ?: return false
    if (selectedCandidateID != eligible.candidate.id || isRefreshing || idempotencyKeyReuseLocked) return false
    failure = null; retryTarget = OwnershipTransferRetryTarget.None
    state = OwnershipTransferState.Confirming(eligible.candidate, eligible.policy); return true
}
fun ClubOwnershipTransferCoordinator.cancelConfirmation(): Boolean {
    val confirming = state as? OwnershipTransferState.Confirming ?: return false
    if (pendingMutationID != null) return false
    state = OwnershipTransferState.Eligible(confirming.candidate, confirming.policy)
    failure = null; retryTarget = OwnershipTransferRetryTarget.None; return true
}
fun ClubOwnershipTransferCoordinator.updateSnapshot(club: APIClub, memberships: List<APIClubMembership>, isRefreshing: Boolean) {
    generation++; this.club = club; this.memberships = memberships; snapshot = snapshot.copy(club = club, memberships = memberships)
    if (isRefreshing) {
        this.isRefreshing = true; candidates = serverBackedCandidates
        if (state is OwnershipTransferState.Previewing) state = OwnershipTransferState.Selecting
        return
    }
    this.isRefreshing = false
    val resolved = OwnershipTransferCandidateResolver.resolve(club, memberships)
    idempotencyKeyReuseLocked = false; serverBackedCandidates = resolved; candidates = resolved
    if (resolved.none { it.id == selectedCandidateID }) selectedCandidateID = null
    state = OwnershipTransferState.Selecting
}
suspend fun ClubOwnershipTransferCoordinator.select(candidateID: String): Boolean {
    if (!canSelectCandidates) return false
    val candidate = candidates.firstOrNull { it.id == candidateID } ?: return false
    if ((state as? OwnershipTransferState.Previewing)?.candidate?.id == candidateID) return false
    val requestGeneration = ++generation
    selectedCandidateID = candidateID; pendingMutationID = null; failure = null; retryTarget = OwnershipTransferRetryTarget.None
    returnedCommitInstalled = false; postCommitFailure = null; pendingRecoveryOutcome = null
    state = OwnershipTransferState.Previewing(candidate)
    try {
        val preview = previewOperation(club.id, candidateID)
        if (requestGeneration != generation || isRefreshing || selectedCandidateID != candidateID) return false
        val current = candidates.firstOrNull { it.id == candidateID } ?: return false
        if (preview.candidateMembershipID != candidateID) { state = OwnershipTransferState.Selecting; return false }
        state = if (preview.eligible) OwnershipTransferState.Eligible(current, preview.policy)
            else OwnershipTransferState.Ineligible(current, preview.rejectionReason, preview.policy)
        return true
    } catch (_: Throwable) {
        if (requestGeneration != generation || selectedCandidateID != candidateID) return false
        state = OwnershipTransferState.Selecting; return false
    }
}
suspend fun ClubOwnershipTransferCoordinator.selectCandidate(candidateID: String): Boolean = select(candidateID)
