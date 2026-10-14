import Foundation
import Observation
import SwiftUI

extension ClubOwnershipTransferCoordinator {
    /// Confirms the currently presented preview. The caller-owned mutation ID is
    /// born here—never when confirmation is merely requested.
    @discardableResult
    func confirm() async -> Bool {
        guard case let .confirming(candidate, _) = state,
              selectedCandidateID == candidate.id,
              !isRefreshing,
              pendingMutationID == nil else {
            return false
        }

        let mutationID = mutationIDProvider()
        pendingMutationID = mutationID
        failure = nil
        retryTarget = .none
        generation &+= 1
        state = .committing(candidate, mutationID: mutationID)
        return await performCommit(candidate: candidate, mutationID: mutationID)
    }

    /// Repeats only the explicitly permitted operation. Connectivity retries use
    /// the exact candidate and mutation ID; a full-refresh retry never POSTs.
    @discardableResult
    func retry() async -> Bool {
        guard case let .commitFailed(candidate, mutationID, _, retryTarget) = state else {
            return false
        }

        switch retryTarget {
        case .none:
            return false
        case .mutation:
            guard let mutationID,
                  selectedCandidateID == candidate.id,
                  !isRefreshing else {
                return false
            }
            generation &+= 1
            state = .committing(candidate, mutationID: mutationID)
            return await performCommit(candidate: candidate, mutationID: mutationID)
        case .fullRefresh:
            generation &+= 1
            return await refreshAfterCommit(
                candidate: candidate,
                mutationID: mutationID,
                requestGeneration: generation,
                finalizeSuccess: returnedCommitInstalled
            )
        case .freshPreview:
            guard candidates.contains(where: {
                $0.id == candidate.id
                    && $0.availableActions.contains(.transferOwnership)
            }) else {
                selectedCandidateID = nil
                self.retryTarget = .none
                state = .selecting
                return false
            }
            return await select(candidateID: candidate.id)
        }
    }

    func performCommit(
        candidate: OwnershipTransferCandidate,
        mutationID: String
    ) async -> Bool {
        let requestGeneration = generation

        do {
            let result = try await commitOperation(
                snapshot.club.id,
                candidate.id,
                mutationID
            )
            guard requestGeneration == generation else { return false }

            guard let returnedSnapshot = validatedReturnedSnapshot(
                result,
                candidateID: candidate.id
            ) else {
                returnedCommitInstalled = false
                postCommitFailure = .resultMismatch
                return await refreshAfterCommit(
                    candidate: candidate,
                    mutationID: mutationID,
                    requestGeneration: requestGeneration,
                    finalizeSuccess: false
                )
            }

            installAtomically(returnedSnapshot)
            returnedCommitInstalled = true
            postCommitFailure = nil
            acceptedCommit()
            return await refreshAfterCommit(
                candidate: candidate,
                mutationID: mutationID,
                requestGeneration: requestGeneration,
                finalizeSuccess: true
            )
        } catch {
            guard requestGeneration == generation else { return false }
            let commitFailure = classify(error)
            if case let .semantic(code) = commitFailure {
                if code == "IDEMPOTENCY_KEY_REUSED" {
                    idempotencyKeyReuseLocked = true
                    failure = commitFailure
                    retryTarget = .none
                    state = .commitFailed(
                        candidate: candidate,
                        mutationID: mutationID,
                        failure: commitFailure,
                        retryTarget: .none
                    )
                    return false
                }
                return await recoverSemanticFailure(
                    candidate: candidate,
                    mutationID: mutationID,
                    failure: .semantic(code: code),
                    requestGeneration: requestGeneration
                )
            }
            if commitFailure != .connectivity {
                return await recoverNonTransportFailure(
                    candidate: candidate,
                    mutationID: mutationID,
                    failure: commitFailure,
                    requestGeneration: requestGeneration
                )
            }
            failure = commitFailure
            retryTarget = commitFailure == .connectivity ? .mutation : .none
            state = .commitFailed(
                candidate: candidate,
                mutationID: mutationID,
                failure: commitFailure,
                retryTarget: retryTarget
            )
            return false
        }
    }

    func recoverSemanticFailure(
        candidate: OwnershipTransferCandidate,
        mutationID: String?,
        failure: OwnershipTransferFailure,
        requestGeneration: UInt64
    ) async -> Bool {
        guard case let .semantic(code) = failure else { return false }
        returnedCommitInstalled = false
        postCommitFailure = failure
        pendingRecoveryOutcome = recoveryOutcome(for: code)
        return await refreshAfterCommit(
            candidate: candidate,
            mutationID: mutationID,
            requestGeneration: requestGeneration,
            finalizeSuccess: false
        )
    }

    func recoverNonTransportFailure(
        candidate: OwnershipTransferCandidate,
        mutationID: String?,
        failure: OwnershipTransferFailure,
        requestGeneration: UInt64
    ) async -> Bool {
        returnedCommitInstalled = false
        postCommitFailure = failure
        pendingRecoveryOutcome = .freshPreview
        return await refreshAfterCommit(
            candidate: candidate,
            mutationID: mutationID,
            requestGeneration: requestGeneration,
            finalizeSuccess: false
        )
    }

    func recoveryOutcome(for code: String) -> RecoveryOutcome {
        switch code {
        case "MEMBERSHIP_NOT_FOUND", "MEMBERSHIP_NOT_ACTIVE":
            return .clearSelection
        case "FORBIDDEN":
            return .dismissIfNoLongerOwner
        case "USER_CLUB_LIMIT_REACHED",
             "MEMBERSHIP_ROLE_CONFLICT",
             "OWNERSHIP_TRANSFER_REQUIRED",
             "CLUB_OWNERSHIP_TRANSFER_REQUIRED",
             "CLUB_CLOSED":
            return .freshPreview
        default:
            // Unknown server codes and non-transport API failures get an
            // authoritative GET before the user can begin fresh evidence.
            return .freshPreview
        }
    }

    func validatedReturnedSnapshot(
        _ result: OwnershipTransferResult,
        candidateID: String
    ) -> ClubSnapshot? {
        let previousOwnerID = snapshot.club.viewerMembership?.id
        guard result.club.id == snapshot.club.id,
              let previousOwnerID,
              result.previousOwnerMembership.id == previousOwnerID,
              result.newOwnerMembership.id == candidateID,
              previousOwnerID != candidateID else {
            return nil
        }

        let previousRows = snapshot.memberships.indices.filter {
            snapshot.memberships[$0].id == previousOwnerID
        }
        let candidateRows = snapshot.memberships.indices.filter {
            snapshot.memberships[$0].id == candidateID
        }
        guard previousRows.count == 1, candidateRows.count == 1 else { return nil }

        var memberships = snapshot.memberships
        memberships[previousRows[0]] = result.previousOwnerMembership
        memberships[candidateRows[0]] = result.newOwnerMembership
        let ownerRows = memberships.filter { $0.role == "owner" }
        guard ownerRows.count == 1,
              ownerRows[0].id == candidateID else {
            return nil
        }

        return ClubSnapshot(
            club: result.club,
            memberships: memberships,
            membershipPolicy: snapshot.membershipPolicy,
            clubBookPolicy: snapshot.clubBookPolicy,
            clubBookLoadEpoch: snapshot.clubBookLoadEpoch,
            clubBookLoadGeneration: snapshot.clubBookLoadGeneration,
            books: snapshot.books,
            readings: snapshot.readings
        )
    }

    func installAtomically(_ newSnapshot: ClubSnapshot) {
        snapshot = newSnapshot
        club = newSnapshot.club
        memberships = newSnapshot.memberships
        atomicInstall(newSnapshot)
    }
}
