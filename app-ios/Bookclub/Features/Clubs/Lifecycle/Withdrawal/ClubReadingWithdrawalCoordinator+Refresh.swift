import Foundation
import Observation
import SwiftUI

extension ClubReadingWithdrawalCoordinator {
    func validate(
        _ returned: APIClubReading,
        matching expected: APIClubReading
    ) throws {
        guard returned.id == expected.id,
              returned.clubMembershipId == expected.clubMembershipId,
              returned.clubBookId == expected.clubBookId else {
            throw ClubReadingWithdrawalError.responseIdentityMismatch
        }
        // The transport contract describes this as the withdrawn representation.
        // A different non-null terminal value is still safe to apply and converge;
        // an active/null response is not a valid withdrawal result.
        guard returned.outcome != nil else {
            throw ClubReadingWithdrawalError.responseStillActive
        }
    }

    func refreshAfterAccepted(
        _ returned: APIClubReading,
        generation requestGeneration: UInt64
    ) async {
        phase = .refreshing
        retryTarget = .none

        do {
            let refreshed = try await refreshOperation()
            guard requestGeneration == generation, !Task.isCancelled else { return }

            let merged = merge(refresh: refreshed, accepted: returned)
            snapshot = merged
            installSnapshot(merged)

            let libraryDidRefresh = await reloadLibrary()
            guard requestGeneration == generation, !Task.isCancelled else { return }

            // LibraryStore reloads the Club projection as part of its authoritative
            // fan-out. Re-install the accepted ClubReading after that request so an
            // older server projection cannot put the active object back in the vault
            // while the command's follow-up refresh is still converging.
            installSnapshot(snapshot)

            let sharedDidRefresh = await refreshShared()
            guard requestGeneration == generation, !Task.isCancelled else { return }

            guard libraryDidRefresh, sharedDidRefresh else {
                phase = .retryableFailure
                failure = .refresh
                retryTarget = .refresh
                announce(.refreshFailed)
                return
            }

            let event: ClubReadingWithdrawalEvent = returned.typedOutcome == .withdrawn
                ? .succeeded
                : .converged
            completionEvent = event
            phase = .succeeded
            failure = nil
            retryTarget = .none
            pendingClubID = nil
            pendingReadingID = nil
            announce(event)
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

    /// Applies an authoritative refresh while preserving the returned terminal
    /// reading when a refresh that started before the 200 still reports active data.
    /// A terminal refresh result wins; an omitted reading keeps the returned object so
    /// the vault cannot regress or lose the confirmed outcome during convergence.
    func merge(
        refresh refreshed: ClubSnapshot,
        accepted returned: APIClubReading
    ) -> ClubSnapshot {
        guard let local = snapshot.readings.first(where: { $0.id == returned.id }) else {
            return refreshed
        }

        guard let remote = refreshed.readings.first(where: {
            $0.id == returned.id
                && $0.clubMembershipId == returned.clubMembershipId
                && $0.clubBookId == returned.clubBookId
        }) else {
            var readings = refreshed.readings
            readings.append(local)
            return ClubSnapshot(
                club: refreshed.club,
                memberships: refreshed.memberships,
                membershipPolicy: refreshed.membershipPolicy,
                clubBookPolicy: refreshed.clubBookPolicy,
                clubBookLoadEpoch: refreshed.clubBookLoadEpoch,
                clubBookLoadGeneration: refreshed.clubBookLoadGeneration,
                books: refreshed.books,
                readings: readings
            )
        }

        guard remote.outcome == nil, local.outcome != nil else {
            return refreshed
        }
        return refreshed.replacingClubReading(local, matching: remote) ?? refreshed
    }

    func handleMutationFailure(
        _ error: Error,
        generation requestGeneration: UInt64
    ) async {
        guard requestGeneration == generation else { return }

        if isConnectivity(error) {
            phase = .retryableFailure
            failure = .connectivity
            retryTarget = .mutation
            // Keep pendingMutationID: the explicit retry must replay the same intent.
            return
        }

        let mappedFailure: ClubReadingWithdrawalFailure
        switch apiErrorCode(error) {
        case "CLUB_READING_NOT_ACTIVE":
            mappedFailure = .notActive
        case "CLUB_READING_NOT_FOUND", "NOT_FOUND":
            mappedFailure = .notFound
        case "CLUB_CLOSED":
            mappedFailure = .clubClosed
        case "MEMBERSHIP_NOT_ACTIVE":
            mappedFailure = .membershipNotActive
        case "FORBIDDEN":
            mappedFailure = .forbidden
        case "IDEMPOTENCY_KEY_REUSED":
            mappedFailure = .idempotencyKeyReused
        default:
            mappedFailure = .unknown(apiErrorCode(error) ?? "unknown")
        }

        // A semantic response never reposts the command. The follow-up GET is the
        // only safe path to learn whether a race already resolved the ClubReading.
        pendingMutationID = nil
        await refreshAfterMutationFailure(
            failure: mappedFailure,
            generation: requestGeneration
        )
    }

    func refreshAfterMutationFailure(
        failure mutationFailure: ClubReadingWithdrawalFailure,
        generation requestGeneration: UInt64
    ) async {
        phase = .refreshing
        failure = mutationFailure
        retryTarget = .none

        do {
            let refreshed = try await refreshOperation()
            guard requestGeneration == generation, !Task.isCancelled else { return }
            snapshot = refreshed
            installSnapshot(refreshed)

            guard await refreshShared(), requestGeneration == generation else {
                phase = .retryableFailure
                failure = .refresh
                retryTarget = .refresh
                announce(.refreshFailed)
                return
            }

            phase = .deterministicFailure
            retryTarget = .none
            announce(.failed)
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

    func apiErrorCode(_ error: Error) -> String? {
        (error as? APIClientError)?.errorCode?.rawValue
    }

    func isConnectivity(_ error: Error) -> Bool {
        if error is URLError { return true }
        if case APIClientError.transport = error { return true }
        return false
    }
}
