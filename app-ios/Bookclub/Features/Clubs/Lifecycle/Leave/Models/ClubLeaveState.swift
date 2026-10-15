import Foundation
import Observation
import SwiftUI

/// The leave flow has a smaller state machine than Club lifecycle changes because a
/// successful leave never waits for a new Club projection: the detail route is no
/// longer valid as soon as the server answers `204`.
enum ClubLeavePhase: Equatable, Sendable {
    case idle
    case confirming
    case leaving
    case convergingClubList
    case refreshing
    case retryableFailure
    case accessChanged
    case ownershipTransferRequired
    case deterministicFailure
    case succeeded
}

enum ClubLeaveFailure: Equatable, Sendable {
    case connectivity
    case clubListConvergence
    case fullRefresh
    case forbidden
    case membershipNotActive
    case notFound
    case clubStillPresent
    case ownershipRequired
    case idempotencyKeyReused
    case unknown(String)
}

/// Every retry button in the departure surface names one of these targets. In
/// particular, a list-convergence or refresh failure can never accidentally repost the
/// destructive command.
enum ClubLeaveRetryTarget: Equatable, Sendable {
    case none
    case mutation
    case clubListConvergence
    case fullRefresh
}

enum ClubLeaveEvent: Equatable, Sendable {
    case accepted
    case converged
    case accessChanged
    case ownershipTransferRequired
    case failure
    case refreshFailed
}

enum ClubLeaveCoordinatorError: Error, Equatable, Sendable {
    case missingClubList
    case missingFullRefresh
}
