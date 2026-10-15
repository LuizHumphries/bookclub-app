import Foundation
import Observation
import SwiftUI

enum ClubBookManagementIntent: Equatable, Sendable {
    case archive
    case unarchive
    case delete
}

enum ClubBookManagementPhase: Equatable, Sendable {
    case idle
    case confirmingArchive
    case confirmingDelete
    case archiving
    case unarchiving
    case deleting
    case refreshing
    case retryableFailure
    case deterministicFailure
    case succeeded
}

enum ClubBookManagementFailure: Equatable, Sendable {
    case connectivity
    case refresh
    case inUse
    case limitReached
    case notAvailable
    case notFound
    case clubClosed
    case membershipNotActive
    case forbidden
    case idempotencyKeyReused
    case responseMismatch
    case unknown(String)
}

enum ClubBookManagementRetryTarget: Equatable, Sendable {
    case none
    case mutation
    case refresh
}

enum ClubBookManagementEvent: Equatable, Sendable {
    case archived
    case unarchived
    case deleted
    case inUse
    case refreshFailed
}

enum ClubBookManagementError: Error, Equatable, Sendable {
    case responseIdentityMismatch
}
