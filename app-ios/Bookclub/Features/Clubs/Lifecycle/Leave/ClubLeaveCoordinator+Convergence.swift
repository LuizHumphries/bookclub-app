import Foundation
import Observation
import SwiftUI

extension ClubLeaveCoordinator {
    func convergeClubList(generation requestGeneration: UInt64) async {
        guard let clubID = pendingClubID else { return }
        phase = .convergingClubList
        retryTarget = .none

        do {
            let clubs = try await clubListOperation()
            guard requestGeneration == generation, !Task.isCancelled else { return }
            if clubs.contains(where: { $0.id == clubID }) {
                pendingMutationID = nil
                failure = .clubStillPresent
                retryTarget = .none
                phase = .deterministicFailure
                announce(.failure)
            } else {
                pendingMutationID = nil
                completeDeparture(event: .converged)
            }
        } catch is CancellationError {
            guard requestGeneration == generation else { return }
            failure = .clubListConvergence
            phase = .retryableFailure
            retryTarget = .clubListConvergence
        } catch {
            guard requestGeneration == generation else { return }
            failure = .clubListConvergence
            phase = .retryableFailure
            retryTarget = .clubListConvergence
        }
    }

    func refreshProjection(
        generation requestGeneration: UInt64,
        outcome: RefreshOutcome
    ) async {
        pendingRefreshOutcome = outcome
        phase = .refreshing
        retryTarget = .none

        do {
            let snapshot = try await fullRefreshOperation()
            guard requestGeneration == generation, !Task.isCancelled else { return }
            club = snapshot.club
            memberships = snapshot.memberships
            installSnapshot(snapshot)

            switch outcome {
            case .ownershipRequired:
                pendingMutationID = nil
                failure = .ownershipRequired
                retryTarget = .none
                phase = .ownershipTransferRequired
                let candidates = OwnershipTransferCandidateResolver.resolve(
                    club: snapshot.club,
                    memberships: snapshot.memberships
                )
                if snapshot.club.viewerMembership?.role == "owner",
                   snapshot.club.viewerMembership?.state == "active",
                   !candidates.isEmpty {
                    routeOwnershipTransfer()
                }
                announce(.ownershipTransferRequired)
            case .forbidden:
                pendingMutationID = nil
                failure = .forbidden
                retryTarget = .none
                phase = .accessChanged
                announce(.accessChanged)
            case .membershipNotActive:
                pendingMutationID = nil
                failure = .membershipNotActive
                retryTarget = .none
                phase = .accessChanged
                announce(.accessChanged)
            case .idempotencyKeyReused:
                pendingMutationID = nil
                failure = .idempotencyKeyReused
                // A terminal idempotency error may only be retried as a refresh. The
                // target is intentionally not `.mutation`.
                retryTarget = .fullRefresh
                phase = .deterministicFailure
                announce(.failure)
            case .unknown:
                pendingMutationID = nil
                failure = .unknown("unknown")
                // Unknown semantic failures keep the Club intact and can only
                // repeat the authoritative projection refresh, never the POST.
                retryTarget = .fullRefresh
                phase = .deterministicFailure
                announce(.failure)
            }
        } catch is CancellationError {
            guard requestGeneration == generation else { return }
            failure = .fullRefresh
            phase = .retryableFailure
            retryTarget = .fullRefresh
        } catch {
            guard requestGeneration == generation else { return }
            failure = .fullRefresh
            phase = .retryableFailure
            retryTarget = .fullRefresh
        }
    }

    func completeDeparture(event: ClubLeaveEvent) {
        // This order is load-bearing. The Club cache and summary disappear before any
        // route is dismissed, and the list refresh starts only after the private detail
        // has been left. Personal LibraryStore books are never touched here.
        forgetSnapshot()
        removeClub()
        clearClubPresentation()
        dismissDetail()
        phase = .succeeded
        retryTarget = .none
        pendingClubID = nil
        failure = nil
        announce(event)

        let reloadClubs = self.reloadClubs
        let announce = self.announce
        Task { @MainActor in
            if await reloadClubs() == false {
                announce(.refreshFailed)
            }
        }
    }
}
