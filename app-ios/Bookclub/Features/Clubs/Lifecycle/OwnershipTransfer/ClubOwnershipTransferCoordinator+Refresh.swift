import Foundation
import Observation
import SwiftUI

extension ClubOwnershipTransferCoordinator {
    /// Performs an authoritative roster refresh without starting a mutation. This is
    /// the only recovery offered for an unknown or missing preview reason and for
    /// semantic failures whose server projection may have changed.
    @discardableResult
    func refresh() async -> Bool {
        guard !isCommitInFlight, !hasAmbiguousMutationFailure else { return false }

        generation &+= 1
        let requestGeneration = generation
        let previousCandidate = selectedCandidate ?? candidates.first
        isRefreshing = true
        defer { isRefreshing = false }
        candidates = serverBackedCandidates
        state = .refreshingAfterCommit

        do {
            let refreshedSnapshot = try await fullRefreshOperation()
            guard requestGeneration == generation,
                  isCoherent(refreshedSnapshot, forClubID: snapshot.club.id) else {
                throw OwnershipTransferCoordinatorError.missingFullRefreshOperation
            }
            installAuthoritativeSnapshot(refreshedSnapshot)
            selectedCandidateID = nil
            pendingMutationID = nil
            failure = nil
            retryTarget = .none
            state = .selecting
            return true
        } catch {
            guard requestGeneration == generation else { return false }
            isRefreshing = false
            failure = .refresh
            retryTarget = .fullRefresh
            if let previousCandidate {
                state = .commitFailed(
                    candidate: previousCandidate,
                    mutationID: nil,
                    failure: .refresh,
                    retryTarget: .fullRefresh
                )
            } else {
                state = .selecting
            }
            return false
        }
    }

    /// A manual dismissal is unavailable while a mutation is in flight or its
    /// connectivity outcome is ambiguous.
    @discardableResult
    func dismiss() -> Bool {
        guard canDismiss else { return false }
        generation &+= 1
        state = .dismissed
        dismissFlow()
        return true
    }

    @discardableResult
    func cancel() -> Bool {
        dismiss()
    }

    func refreshAfterCommit(
        candidate: OwnershipTransferCandidate,
        mutationID: String?,
        requestGeneration: UInt64,
        finalizeSuccess: Bool
    ) async -> Bool {
        isRefreshing = true
        defer { isRefreshing = false }
        state = .refreshingAfterCommit

        do {
            let refreshedSnapshot = try await fullRefreshOperation()
            guard requestGeneration == generation,
                  isCoherent(refreshedSnapshot, forClubID: snapshot.club.id) else {
                throw OwnershipTransferCoordinatorError.missingFullRefreshOperation
            }
            installAuthoritativeSnapshot(refreshedSnapshot)

            if finalizeSuccess {
                pendingRecoveryOutcome = nil
                failure = nil
                retryTarget = .none
                state = .succeeded
                dismissFlow()
                announce()
                return true
            }

            let terminalFailure = postCommitFailure ?? .resultMismatch
            let outcome = pendingRecoveryOutcome ?? .freshPreview
            pendingRecoveryOutcome = nil
            failure = terminalFailure

            switch outcome {
            case .clearSelection:
                selectedCandidateID = nil
                retryTarget = .none
                state = .selecting
            case .dismissIfNoLongerOwner:
                selectedCandidateID = nil
                if isViewerActiveOwner(in: refreshedSnapshot) {
                    if let refreshedCandidate = candidates.first(where: {
                        $0.id == candidate.id
                            && $0.availableActions.contains(.transferOwnership)
                    }) {
                        retryTarget = .freshPreview
                        state = .commitFailed(
                            candidate: refreshedCandidate,
                            mutationID: mutationID,
                            failure: terminalFailure,
                            retryTarget: .freshPreview
                        )
                    } else {
                        retryTarget = .none
                        state = .selecting
                    }
                } else {
                    retryTarget = .none
                    state = .dismissed
                    dismissFlow()
                }
            case .terminal:
                retryTarget = .none
                state = .commitFailed(
                    candidate: candidate,
                    mutationID: mutationID,
                    failure: terminalFailure,
                    retryTarget: .none
                )
            case .freshPreview:
                selectedCandidateID = nil
                if let refreshedCandidate = candidates.first(where: {
                    $0.id == candidate.id
                        && $0.availableActions.contains(.transferOwnership)
                }) {
                    retryTarget = .freshPreview
                    state = .commitFailed(
                        candidate: refreshedCandidate,
                        mutationID: mutationID,
                        failure: terminalFailure,
                        retryTarget: .freshPreview
                    )
                } else {
                    retryTarget = .none
                    state = .selecting
                }
            }
            return false
        } catch {
            guard requestGeneration == generation else { return false }
            failure = .refresh
            retryTarget = .fullRefresh
            state = .commitFailed(
                candidate: candidate,
                mutationID: mutationID,
                failure: .refresh,
                retryTarget: .fullRefresh
            )
            return false
        }
    }

    func installAuthoritativeSnapshot(_ newSnapshot: ClubSnapshot) {
        installAtomically(newSnapshot)
        isRefreshing = false
        idempotencyKeyReuseLocked = false

        let resolved = OwnershipTransferCandidateResolver.resolve(
            club: newSnapshot.club,
            memberships: newSnapshot.memberships
        )
        serverBackedCandidates = resolved
        candidates = resolved
        if let selectedCandidateID,
           resolved.contains(where: { $0.id == selectedCandidateID }) == false {
            self.selectedCandidateID = nil
        }
    }

    func isCoherent(_ snapshot: ClubSnapshot, forClubID clubID: String) -> Bool {
        snapshot.club.id == clubID
            && snapshot.memberships.filter { $0.role == "owner" }.count == 1
    }

    func isViewerActiveOwner(in snapshot: ClubSnapshot) -> Bool {
        guard let viewerMembership = snapshot.club.viewerMembership else { return false }
        return viewerMembership.role == "owner" && viewerMembership.state == "active"
    }

    func classify(_ error: Error) -> OwnershipTransferFailure {
        if isConnectivityError(error) { return .connectivity }
        if let apiError = error as? APIClientError,
           let code = apiError.errorCode {
            return .semantic(code: code.rawValue)
        }
        return .implementation
    }

    func isConnectivityError(_ error: Error) -> Bool {
        if error is URLError { return true }
        if case let APIClientError.transport(underlying) = error {
            return underlying is URLError
        }
        return false
    }
}
