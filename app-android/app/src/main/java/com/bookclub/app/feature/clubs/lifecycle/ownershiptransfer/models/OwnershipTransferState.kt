package com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer.models

import com.bookclub.app.feature.clubs.services.contract.OwnershipTransferPolicy
import com.bookclub.app.feature.clubs.services.contract.OwnershipTransferRejectionReason

sealed interface OwnershipTransferState {
    data object Selecting : OwnershipTransferState
    data class Previewing(val candidate: OwnershipTransferCandidate) : OwnershipTransferState
    data class Ineligible(val candidate: OwnershipTransferCandidate, val reason: OwnershipTransferRejectionReason?, val policy: OwnershipTransferPolicy) : OwnershipTransferState
    data class Eligible(val candidate: OwnershipTransferCandidate, val policy: OwnershipTransferPolicy) : OwnershipTransferState
    data class Confirming(val candidate: OwnershipTransferCandidate, val policy: OwnershipTransferPolicy) : OwnershipTransferState
    data class Committing(val candidate: OwnershipTransferCandidate, val mutationID: String) : OwnershipTransferState
    data class CommitFailed(val candidate: OwnershipTransferCandidate, val mutationID: String?, val failure: OwnershipTransferFailure, val retryTarget: OwnershipTransferRetryTarget) : OwnershipTransferState
    data object RefreshingAfterCommit : OwnershipTransferState
    data object Succeeded : OwnershipTransferState
    data object Dismissed : OwnershipTransferState
}
typealias ClubOwnershipTransferState = OwnershipTransferState
typealias ClubOwnershipTransferPhase = OwnershipTransferState
