import Foundation
import Observation
import SwiftUI

extension ClubReadingWithdrawalCoordinator {
    /// Confirmation is a presentation-only transition. No mutation ID is generated
    /// and no network operation begins until the reader taps the confirm action.
    @discardableResult
    func requestConfirmation() -> Bool {
        guard phase == .idle,
              let reading = snapshot.viewerActiveReading(for: clubBookID) else {
            return false
        }

        generation &+= 1
        targetReading = reading
        acceptedReading = nil
        pendingClubID = snapshot.club.id
        pendingReadingID = reading.id
        pendingMutationID = nil
        lastMutationID = nil
        completionEvent = nil
        failure = nil
        retryTarget = .none
        phase = .confirming
        return true
    }

    func beginConfirmation() {
        _ = requestConfirmation()
    }

    /// Cancelling a confirmation or a recoverable failure sends no request. An
    /// in-flight POST/GET must finish or be explicitly superseded by its generation
    /// fence before the sheet can be dismissed.
    func cancel() {
        guard !isWorking else { return }
        generation &+= 1
        targetReading = nil
        acceptedReading = nil
        pendingClubID = nil
        pendingReadingID = nil
        pendingMutationID = nil
        failure = nil
        retryTarget = .none
        completionEvent = nil
        phase = .idle
    }

    func cancelConfirmation() {
        cancel()
    }

    /// Confirms a fresh intent or retries an ambiguous transport failure with the
    /// original Club ID, reading ID, payload, and mutation ID.
    func confirm() async {
        guard phase == .confirming
                || (phase == .retryableFailure && retryTarget == .mutation)
        else { return }
        guard let clubID = pendingClubID,
              let readingID = pendingReadingID,
              let expected = targetReading else { return }

        let mutationID = pendingMutationID ?? mutationIDProvider()
        pendingMutationID = mutationID
        let requestGeneration = beginGeneration()
        phase = .withdrawing
        failure = nil
        retryTarget = .none

        do {
            let returned = try await withdrawOperation(clubID, readingID, mutationID)
            guard requestGeneration == generation, !Task.isCancelled else { return }
            try validate(returned, matching: expected)

            guard let replaced = snapshot.replacingClubReading(returned, matching: expected) else {
                throw ClubReadingWithdrawalError.responseIdentityMismatch
            }

            // The 200 response is the first point at which a local outcome may
            // change. It is installed before any follow-up refresh begins.
            snapshot = replaced
            acceptedReading = returned
            installSnapshot(replaced)
            lastMutationID = mutationID
            pendingMutationID = nil
            await refreshAfterAccepted(returned, generation: requestGeneration)
        } catch is CancellationError {
            guard requestGeneration == generation else { return }
            phase = .retryableFailure
            failure = .connectivity
            retryTarget = .mutation
        } catch {
            guard requestGeneration == generation else { return }
            await handleMutationFailure(
                error,
                generation: requestGeneration
            )
        }
    }

    func withdraw() async {
        await confirm()
    }

    func retry() async {
        switch retryTarget {
        case .mutation:
            await confirm()
        case .refresh:
            let refreshGeneration = beginGeneration()
            if let acceptedReading {
                await refreshAfterAccepted(acceptedReading, generation: refreshGeneration)
            } else {
                await refreshAfterMutationFailure(
                    failure: failure ?? .refresh,
                    generation: refreshGeneration
                )
            }
        case .none:
            return
        }
    }

    func retryMutation() async {
        guard retryTarget == .mutation else { return }
        await confirm()
    }

    func retryRefresh() async {
        guard retryTarget == .refresh else { return }
        await retry()
    }

    func beginGeneration() -> UInt64 {
        generation &+= 1
        return generation
    }
}
