import Foundation
import Observation
import SwiftUI

enum OwnershipTransferState: Equatable, Sendable {
    case selecting
    case previewing(OwnershipTransferCandidate)
    case ineligible(
        OwnershipTransferCandidate,
        reason: OwnershipTransferRejectionReason?,
        policy: OwnershipTransferPolicy
    )
    case eligible(OwnershipTransferCandidate, policy: OwnershipTransferPolicy)
    case confirming(OwnershipTransferCandidate, policy: OwnershipTransferPolicy)
    case committing(OwnershipTransferCandidate, mutationID: String)
    case commitFailed(
        candidate: OwnershipTransferCandidate,
        mutationID: String?,
        failure: OwnershipTransferFailure,
        retryTarget: OwnershipTransferRetryTarget
    )
    case refreshingAfterCommit
    case succeeded
    case dismissed
}

typealias ClubOwnershipTransferState = OwnershipTransferState

typealias ClubOwnershipTransferPhase = OwnershipTransferState
