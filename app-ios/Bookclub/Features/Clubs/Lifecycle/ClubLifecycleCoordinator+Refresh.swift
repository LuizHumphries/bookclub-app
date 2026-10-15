import Foundation
import Observation

extension ClubLifecycleCoordinator {
    func retryRefresh() async {
        guard retryTarget == .fullRefresh else { return }
        await runRefresh(
            generation: beginGeneration(),
            desiredState: desiredStateAfterMutation,
            completedOperation: operation
        )
    }

    func retryAuthoritativeFetch() async {
        guard retryTarget == .authoritativeFetch,
              let reconciliation else { return }

        let fetchGeneration = beginGeneration()
        retryTarget = .none
        switch reconciliation {
        case let .conflict(operation, desiredState):
            await convergeConflict(
                operation: operation,
                mutationID: nil,
                desiredState: desiredState,
                generation: fetchGeneration
            )
        case let .accessChanged(operation):
            await resolveAccessChanged(operation: operation, generation: fetchGeneration)
        case let .notFound(operation):
            await resolveNotFound(operation: operation, generation: fetchGeneration)
        }
    }

    /// Refreshes the current detail projections without mutating the Club locally.
    func refresh() async {
        guard !isWorking else { return }
        invalidateWork()
        operation = nil
        failure = nil
        pendingMutationID = nil
        desiredStateAfterMutation = nil
        reconciliation = nil
        retryTarget = .fullRefresh
        await runRefresh(
            generation: generation,
            desiredState: nil,
            completedOperation: nil
        )
    }

    /// Accepts a new server-backed Club projection and abandons any older work. This
    /// is useful when the detail screen is re-entered or an access-changing GET wins.
    func adopt(_ club: APIClub) {
        invalidateWork()
        self.club = club
        operation = nil
        failure = nil
        pendingMutationID = nil
        desiredStateAfterMutation = nil
        reconciliation = nil
        retryTarget = .none
        phase = .idle
    }

    func runRefresh(
        generation refreshGeneration: UInt64,
        desiredState: ClubState?,
        completedOperation: ClubLifecycleOperation?
    ) async {
        guard isCurrent(refreshGeneration) else { return }
        phase = .refreshing
        retryTarget = .none

        do {
            var pendingSnapshot: ClubSnapshot?
            var pendingClub: APIClub?

            if let refreshProjection {
                let snapshot = try await refreshProjection()
                guard isCurrent(refreshGeneration) else { return }

                // Fetch the complete projection as a value. Nothing in the detail or
                // service cache is published until its Club state agrees with the
                // returned mutation and the library refresh also succeeds.
                if let desiredState, snapshot.club.state != desiredState {
                    throw ClubLifecycleCoordinatorError.refreshStateMismatch(
                        expected: desiredState,
                        actual: snapshot.club.state
                    )
                }
                pendingSnapshot = snapshot
            } else {
                let refreshedClub = try await refreshDetail()
                guard isCurrent(refreshGeneration) else { return }

                // Legacy callers provide only a Club. The UI uses the snapshot seam
                // above so this branch never synthesizes detail content.
                if let refreshedClub {
                    if let desiredState, refreshedClub.state != desiredState {
                        throw ClubLifecycleCoordinatorError.refreshStateMismatch(
                            expected: desiredState,
                            actual: refreshedClub.state
                        )
                    }
                    pendingClub = refreshedClub
                }
            }

            guard isCurrent(refreshGeneration) else { return }

            // LibraryStore has its own generation fence. It is deliberately awaited
            // before applying the staged detail snapshot, so a failed full refresh
            // leaves the returned Club and the previous detail content intact.
            try await reloadLibrary()
            guard isCurrent(refreshGeneration) else { return }

            if let pendingSnapshot {
                club = pendingSnapshot.club
                installSnapshot(pendingSnapshot)
            } else if let pendingClub {
                club = pendingClub
            }

            failure = nil
            desiredStateAfterMutation = nil
            reconciliation = nil
            retryTarget = .none
            operation = nil
            phase = .idle
            if let completedOperation {
                announce(.mutationSucceeded(completedOperation))
            }
        } catch is CancellationError {
            guard isCurrent(refreshGeneration) else { return }
            phase = .idle
        } catch {
            guard isCurrent(refreshGeneration) else { return }
            if apiErrorCode(error) == "NOT_FOUND" {
                failure = .notFound
                operation = nil
                pendingMutationID = nil
                desiredStateAfterMutation = nil
                reconciliation = nil
                retryTarget = .none
                phase = .notFound
                forgetAndDismiss()
                announce(.notFound)
                return
            }
            failure = .refresh
            retryTarget = .fullRefresh
            operation = completedOperation
            phase = .retryableFailure
            // Keep `club` and the returned mutation projection exactly as installed.
        }
    }

    func install(_ club: APIClub) {
        self.club = club
        installClub(club)
    }

    func beginGeneration() -> UInt64 {
        generation &+= 1
        return generation
    }

    func invalidateWork() {
        _ = beginGeneration()
    }

    func isCurrent(_ candidate: UInt64) -> Bool {
        candidate == generation && !Task.isCancelled
    }

    func apiErrorCode(_ error: Error) -> String? {
        (error as? APIClientError)?.errorCode?.rawValue
    }

    func isConnectivity(_ error: Error) -> Bool {
        if let apiError = error as? APIClientError {
            switch apiError {
            case .transport:
                return true
            default:
                break
            }
        }
        return error is URLError
    }
}
