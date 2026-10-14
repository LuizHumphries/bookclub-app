import Foundation
import Observation
import SwiftUI

extension ClubLeaveCoordinator {
    /// Opening the confirmation is deliberately side-effect free: no UUID, no request,
    /// and no local projection change.
    @discardableResult
    func requestConfirmation() -> Bool {
        guard phase == .idle,
              let club,
              ClubDetailSurfaceCapabilities.resolve(
                  club: club,
                  memberships: memberships
              ).canLeaveClub,
              // A server projection should never grant leave to an owner, but keep the
              // owner prerequisite fail-closed if a stale or malformed projection does.
              (memberships.first { $0.id == club.viewerMembership?.id }?.role
                  ?? club.viewerMembership?.role) != "owner" else {
            return false
        }

        generation &+= 1
        pendingClubID = club.id
        pendingMutationID = nil
        lastMutationID = nil
        failure = nil
        retryTarget = .none
        phase = .confirming
        return true
    }

    func beginConfirmation() {
        _ = requestConfirmation()
    }

    func cancelConfirmation() {
        cancel()
    }

    /// Cancelling an open confirmation or a recoverable error never creates a UUID or
    /// sends a request. It cannot dismiss a sheet while the POST/list/refresh is active.
    func cancel() {
        guard !isWorking else { return }
        generation &+= 1
        pendingClubID = nil
        pendingMutationID = nil
        failure = nil
        retryTarget = .none
        phase = .idle
    }

    /// Confirms a new intent, or retries only a connectivity failure with the original
    /// Club ID and mutation ID.
    func confirm() async {
        guard phase == .confirming
                || (phase == .retryableFailure && retryTarget == .mutation)
        else { return }
        guard let clubID = pendingClubID else { return }
        let mutationID = pendingMutationID ?? mutationIDProvider()
        pendingMutationID = mutationID
        let requestGeneration = generation
        phase = .leaving
        failure = nil
        retryTarget = .none

        do {
            try await leaveOperation(clubID, mutationID)
            guard requestGeneration == generation, !Task.isCancelled else { return }
            lastMutationID = mutationID
            pendingMutationID = nil
            completeDeparture(event: .accepted)
        } catch is CancellationError {
            guard requestGeneration == generation else { return }
            phase = .retryableFailure
            failure = .connectivity
            retryTarget = .mutation
        } catch {
            guard requestGeneration == generation else { return }
            await handleFailure(
                error,
                clubID: clubID,
                mutationID: mutationID,
                generation: requestGeneration
            )
        }
    }

    func confirmLeave() async {
        await confirm()
    }

    func retry() async {
        switch retryTarget {
        case .mutation:
            await confirm()
        case .clubListConvergence:
            await convergeClubList(generation: beginGeneration())
        case .fullRefresh:
            await refreshProjection(
                generation: beginGeneration(),
                outcome: pendingRefreshOutcome
            )
        case .none:
            return
        }
    }

    func retryMutation() async {
        guard retryTarget == .mutation else { return }
        await confirm()
    }

    func retryClubListConvergence() async {
        guard retryTarget == .clubListConvergence else { return }
        await convergeClubList(generation: beginGeneration())
    }

    func retryFullRefresh() async {
        guard retryTarget == .fullRefresh else { return }
        await refreshProjection(
            generation: beginGeneration(),
            outcome: pendingRefreshOutcome
        )
    }

    /// A new server-backed snapshot replaces the projection without reopening a pending
    /// departure. This is used when the detail screen refreshes after an ownership or
    /// membership race.
    func adopt(_ snapshot: ClubSnapshot) {
        guard phase == .idle || phase == .accessChanged || phase == .deterministicFailure
            || phase == .ownershipTransferRequired else { return }
        club = snapshot.club
        memberships = snapshot.memberships
        installSnapshot(snapshot)
    }

    func handleFailure(
        _ error: Error,
        clubID: String,
        mutationID: String,
        generation requestGeneration: UInt64
    ) async {
        if isConnectivity(error) {
            failure = .connectivity
            phase = .retryableFailure
            pendingClubID = clubID
            pendingMutationID = mutationID
            retryTarget = .mutation
            return
        }

        switch apiErrorCode(error) {
        case "NOT_FOUND", "MEMBERSHIP_NOT_FOUND":
            await convergeClubList(generation: requestGeneration)
        case "CLUB_OWNERSHIP_TRANSFER_REQUIRED", "OWNERSHIP_TRANSFER_REQUIRED":
            await refreshProjection(generation: requestGeneration, outcome: .ownershipRequired)
        case "FORBIDDEN":
            await refreshProjection(generation: requestGeneration, outcome: .forbidden)
        case "MEMBERSHIP_NOT_ACTIVE":
            await refreshProjection(generation: requestGeneration, outcome: .membershipNotActive)
        case "IDEMPOTENCY_KEY_REUSED":
            await refreshProjection(generation: requestGeneration, outcome: .idempotencyKeyReused)
        default:
            await refreshProjection(generation: requestGeneration, outcome: .unknown)
        }
    }

    func beginGeneration() -> UInt64 {
        generation &+= 1
        return generation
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
