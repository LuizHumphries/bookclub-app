import Foundation
import Observation
import SwiftUI

extension ClubBookManagementCoordinator {
    func handleMutationFailure(
        _ error: Error,
        operation: ClubBookManagementIntent,
        generation requestGeneration: UInt64
    ) async {
        if isConnectivity(error) {
            phase = .retryableFailure
            failure = .connectivity
            retryTarget = .mutation
            return
        }

        let mapped = mapFailure(error)
        resolutionFailure = mapped
        if mapped == .idempotencyKeyReused {
            // Keep the original ID attached to the intent. A replacement would
            // turn an implementation failure into a different server mutation.
            phase = .deterministicFailure
            failure = mapped
            retryTarget = .none
            return
        }

        pendingMutationID = nil
        phase = .refreshing
        failure = mapped
        retryTarget = .none

        do {
            let refreshed = try await refreshOperation()
            guard requestGeneration == generation, !Task.isCancelled else { return }
            let merged = mergeRefreshed(refreshed, accepted: nil, deleted: false)
            snapshot = merged
            installSnapshot(merged)

            if mapped == .notFound && currentBook == nil {
                removeBook()
            }

            phase = .deterministicFailure
            failure = mapped
            announce(mapped == .inUse ? .inUse : .refreshFailed)
        } catch is CancellationError {
            guard requestGeneration == generation else { return }
            phase = .retryableFailure
            failure = .refresh
            retryTarget = .refresh
            announce(.refreshFailed)
        } catch {
            guard requestGeneration == generation else { return }
            phase = .retryableFailure
            failure = .refresh
            retryTarget = .refresh
            announce(.refreshFailed)
        }
    }

    func mapFailure(_ error: Error) -> ClubBookManagementFailure {
        if error is ClubBookManagementError { return .responseMismatch }
        switch apiErrorCode(error) {
        case "CLUB_BOOK_IN_USE": return .inUse
        case "CLUB_BOOK_LIMIT_REACHED": return .limitReached
        case "CLUB_BOOK_NOT_AVAILABLE": return .notAvailable
        case "CLUB_BOOK_NOT_FOUND", "NOT_FOUND": return .notFound
        case "CLUB_CLOSED": return .clubClosed
        case "MEMBERSHIP_NOT_ACTIVE": return .membershipNotActive
        case "FORBIDDEN": return .forbidden
        case "IDEMPOTENCY_KEY_REUSED": return .idempotencyKeyReused
        default: return .unknown(apiErrorCode(error) ?? "unknown")
        }
    }

    func apiErrorCode(_ error: Error) -> String? {
        (error as? APIClientError)?.errorCode?.rawValue
    }

    func isConnectivity(_ error: Error) -> Bool {
        if error is URLError { return true }
        if case APIClientError.transport = error { return true }
        return false
    }
}
