import Foundation
import Observation

/// The user intent being coordinated. The mutation ID belongs to this intent and is
/// passed unchanged to the transport on an explicit retry.
enum ClubLifecycleOperation: String, Equatable, Hashable, Sendable {
    case close
    case reopen
}

/// Public lifecycle state for the detail surface. The phase deliberately does not
/// encode an optimistic Club state: only a returned or fetched `APIClub` can change
/// `club`.
enum ClubLifecyclePhase: Equatable, Sendable {
    case idle
    case confirmingClose
    case closing
    case reopening
    case refreshing
    case retryableFailure
    case deterministicFailure
    case accessChanged
    case notFound
}

enum ClubLifecycleFailure: Equatable, Sendable {
    case connectivity
    case refresh
    case forbidden
    case notFound
    case idempotencyKeyReused
    case conflict
    case unknown(String)
}

/// The only operation an explicit Retry control is allowed to repeat. Keeping this
/// typed avoids turning every retryable error into another mutation POST.
enum ClubLifecycleRetryTarget: Equatable, Sendable {
    case none
    case mutation
    case authoritativeFetch
    case fullRefresh
}

enum ClubLifecycleEvent: Equatable, Sendable {
    case returnedClubInstalled(ClubLifecycleOperation)
    case mutationSucceeded(ClubLifecycleOperation)
    case accessChanged
    case refreshFailed
    case notFound
}

enum ClubLifecycleCoordinatorError: Error, Equatable, Sendable {
    case missingAuthoritativeFetch
    case missingDetailRefresh
    case libraryRefreshFailed
    case refreshStateMismatch(expected: ClubState, actual: ClubState)
}
