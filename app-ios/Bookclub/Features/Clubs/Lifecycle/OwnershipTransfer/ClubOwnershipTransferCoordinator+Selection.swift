import Foundation
import Observation
import SwiftUI

extension ClubOwnershipTransferCoordinator {
    /// Opens confirmation only. The mutation identifier is intentionally absent
    /// until `confirm()` is called.
    @discardableResult
    func requestConfirmation() -> Bool {
        guard case let .eligible(candidate, policy) = state,
              selectedCandidateID == candidate.id,
              !isRefreshing,
              !idempotencyKeyReuseLocked else {
            return false
        }

        failure = nil
        retryTarget = .none
        state = .confirming(candidate, policy: policy)
        return true
    }

    /// Returns from the confirmation surface to the already-authorized preview
    /// without dismissing the ownership-transfer flow itself.
    @discardableResult
    func cancelConfirmation() -> Bool {
        guard case let .confirming(candidate, policy) = state,
              pendingMutationID == nil else {
            return false
        }
        state = .eligible(candidate, policy: policy)
        failure = nil
        retryTarget = .none
        return true
    }

    /// A refresh starts by retaining the previous server-backed projection. The
    /// roster may briefly be empty while its request is in flight, but a user cannot
    /// start a new preview against that transient state.
    func updateSnapshot(
        club: APIClub,
        memberships: [APIClubMembership],
        isRefreshing: Bool
    ) {
        generation &+= 1
        self.club = club
        self.memberships = memberships
        snapshot = ClubSnapshot(
            club: club,
            memberships: memberships,
            membershipPolicy: snapshot.membershipPolicy,
            clubBookPolicy: snapshot.clubBookPolicy,
            clubBookLoadEpoch: snapshot.clubBookLoadEpoch,
            clubBookLoadGeneration: snapshot.clubBookLoadGeneration,
            books: snapshot.books,
            readings: snapshot.readings
        )

        if isRefreshing {
            self.isRefreshing = true
            candidates = serverBackedCandidates
            if case .previewing = state {
                state = .selecting
            }
            return
        }

        self.isRefreshing = false
        let resolved = OwnershipTransferCandidateResolver.resolve(
            club: club,
            memberships: memberships
        )
        idempotencyKeyReuseLocked = false
        serverBackedCandidates = resolved
        candidates = resolved

        guard let selectedCandidateID,
              resolved.contains(where: { $0.id == selectedCandidateID }) else {
            self.selectedCandidateID = nil
            state = .selecting
            return
        }

        // A completed GET invalidates an old preview even when the selected row
        // still exists. The next explicit selection obtains fresh server evidence.
        state = .selecting
    }

    /// Selects a candidate and starts its read-only preview. Selecting another
    /// candidate increments the generation, invalidating any earlier response.
    @discardableResult
    func select(candidateID: String) async -> Bool {
        guard canSelectCandidates,
              let candidate = candidates.first(where: { $0.id == candidateID }) else {
            return false
        }

        if case let .previewing(inFlightCandidate) = state,
           inFlightCandidate.id == candidateID {
            return false
        }

        generation &+= 1
        let requestGeneration = generation
        selectedCandidateID = candidateID
        pendingMutationID = nil
        failure = nil
        retryTarget = .none
        returnedCommitInstalled = false
        postCommitFailure = nil
        pendingRecoveryOutcome = nil
        state = .previewing(candidate)

        do {
            let preview = try await previewOperation(club.id, candidateID)
            guard requestGeneration == generation,
                  !isRefreshing,
                  selectedCandidateID == candidateID,
                  let currentCandidate = candidates.first(where: { $0.id == candidateID }) else {
                return false
            }

            // A preview is evidence for exactly one candidate. Never let a
            // malformed/stale response make a different row eligible.
            guard preview.candidateMembershipID == candidateID else {
                state = .selecting
                return false
            }

            if preview.eligible {
                state = .eligible(currentCandidate, policy: preview.policy)
            } else {
                // A nil rejection reason is still ineligible. Never infer an
                // eligible state from a missing explanatory string.
                state = .ineligible(
                    currentCandidate,
                    reason: preview.rejectionReason,
                    policy: preview.policy
                )
            }
            return true
        } catch {
            guard requestGeneration == generation,
                  selectedCandidateID == candidateID else {
                return false
            }
            state = .selecting
            return false
        }
    }

    @discardableResult
    func selectCandidate(_ candidateID: String) async -> Bool {
        await select(candidateID: candidateID)
    }
}
