package com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer.state

import com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer.models.*
import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.contract.*

suspend fun ClubOwnershipTransferCoordinator.confirm(): Boolean {
    val confirming = state as? OwnershipTransferState.Confirming ?: return false
    if (selectedCandidateID != confirming.candidate.id || isRefreshing || pendingMutationID != null) return false
    val mutationID = mutationIDProvider(); pendingMutationID = mutationID
    failure = null; retryTarget = OwnershipTransferRetryTarget.None; generation++
    state = OwnershipTransferState.Committing(confirming.candidate, mutationID)
    return performCommit(confirming.candidate, mutationID)
}
suspend fun ClubOwnershipTransferCoordinator.retry(): Boolean {
    val failed = state as? OwnershipTransferState.CommitFailed ?: return false
    return when (failed.retryTarget) {
        OwnershipTransferRetryTarget.None -> false
        OwnershipTransferRetryTarget.Mutation -> {
            val id = failed.mutationID ?: return false
            if (selectedCandidateID != failed.candidate.id || isRefreshing) return false
            generation++; state = OwnershipTransferState.Committing(failed.candidate, id); performCommit(failed.candidate, id)
        }
        OwnershipTransferRetryTarget.FullRefresh -> { generation++; refreshAfterCommit(failed.candidate, failed.mutationID, generation, returnedCommitInstalled) }
        OwnershipTransferRetryTarget.FreshPreview -> {
            if (candidates.none { it.id == failed.candidate.id && MembershipAction.TransferOwnership in it.availableActions }) {
                selectedCandidateID = null; retryTarget = OwnershipTransferRetryTarget.None; state = OwnershipTransferState.Selecting; false
            } else select(failed.candidate.id)
        }
    }
}
internal suspend fun ClubOwnershipTransferCoordinator.performCommit(candidate: OwnershipTransferCandidate, mutationID: String): Boolean {
    val requestGeneration = generation
    try {
        val result = commitOperation(snapshot.club.id, candidate.id, mutationID)
        if (requestGeneration != generation) return false
        val returned = validatedReturnedSnapshot(result, candidate.id)
        if (returned == null) {
            returnedCommitInstalled = false; postCommitFailure = OwnershipTransferFailure.ResultMismatch
            return refreshAfterCommit(candidate, mutationID, requestGeneration, false)
        }
        installAtomically(returned); returnedCommitInstalled = true; postCommitFailure = null; acceptedCommit()
        return refreshAfterCommit(candidate, mutationID, requestGeneration, true)
    } catch (error: Throwable) {
        if (requestGeneration != generation) return false
        val commitFailure = classify(error)
        if (commitFailure is OwnershipTransferFailure.Semantic) {
            if (commitFailure.code == "IDEMPOTENCY_KEY_REUSED") {
                idempotencyKeyReuseLocked = true; failure = commitFailure; retryTarget = OwnershipTransferRetryTarget.None
                state = OwnershipTransferState.CommitFailed(candidate, mutationID, commitFailure, retryTarget); return false
            }
            returnedCommitInstalled = false; postCommitFailure = commitFailure
            pendingRecoveryOutcome = when (commitFailure.code) {
                "MEMBERSHIP_NOT_FOUND", "MEMBERSHIP_NOT_ACTIVE" -> ClubOwnershipTransferCoordinator.RecoveryOutcome.ClearSelection
                "FORBIDDEN" -> ClubOwnershipTransferCoordinator.RecoveryOutcome.DismissIfNoLongerOwner
                else -> ClubOwnershipTransferCoordinator.RecoveryOutcome.FreshPreview
            }
            return refreshAfterCommit(candidate, mutationID, requestGeneration, false)
        }
        if (commitFailure != OwnershipTransferFailure.Connectivity) {
            returnedCommitInstalled = false; postCommitFailure = commitFailure; pendingRecoveryOutcome = ClubOwnershipTransferCoordinator.RecoveryOutcome.FreshPreview
            return refreshAfterCommit(candidate, mutationID, requestGeneration, false)
        }
        failure = commitFailure; retryTarget = OwnershipTransferRetryTarget.Mutation
        state = OwnershipTransferState.CommitFailed(candidate, mutationID, commitFailure, retryTarget); return false
    }
}
internal fun ClubOwnershipTransferCoordinator.validatedReturnedSnapshot(result: OwnershipTransferResult, candidateID: String): ClubSnapshot? {
    val previousOwner = snapshot.club.viewerMembership?.id ?: return null
    if (result.club.id != snapshot.club.id || result.previousOwnerMembership.id != previousOwner ||
        result.newOwnerMembership.id != candidateID || previousOwner == candidateID) return null
    val previous = snapshot.memberships.withIndex().filter { it.value.id == previousOwner }.singleOrNull() ?: return null
    val candidate = snapshot.memberships.withIndex().filter { it.value.id == candidateID }.singleOrNull() ?: return null
    val members = snapshot.memberships.toMutableList()
    members[previous.index] = result.previousOwnerMembership; members[candidate.index] = result.newOwnerMembership
    if (members.filter { it.role == "owner" }.singleOrNull()?.id != candidateID) return null
    return snapshot.copy(club = result.club, memberships = members)
}
internal fun ClubOwnershipTransferCoordinator.installAtomically(value: ClubSnapshot) {
    snapshot = value; club = value.club; memberships = value.memberships; atomicInstall(value)
}
