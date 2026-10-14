import Foundation
import Observation
import SwiftUI

/// Production state machine for the invitation screen. It is intentionally independent
/// from SwiftUI view state: tests drive this coordinator through the same list/revoke
/// operations the screen uses, including stale responses and retry behavior.
@MainActor
@Observable
final class ClubInvitationsCoordinator {
    typealias ListOperation = @MainActor () async throws -> [APIClubInvitation]
    typealias RevokeOperation = @MainActor (String, String) async throws -> APIClubInvitation
    typealias ClubOperation = @MainActor () async throws -> APIClub

    let clubID: String
    let listOperation: ListOperation
    let revokeOperation: RevokeOperation
    let clubOperation: ClubOperation?
    let onClubUpdated: @MainActor (APIClub) -> Void

    var rows: [APIClubInvitation] = []
    var club: APIClub?
    var phase: ClubInvitationsPhase = .initialLoading
    var notice: ClubInvitationsNotice?
    var revokingInvitationID: String?
    var revokeFailure: ClubInvitationRevokeFailure?
    /// A conflict invalidates the cached Club and invitation row together. Revoke stays
    /// suspended until one successful load has fetched both authoritative resources.
    var convergenceSuspended = false

    var loadGeneration: UInt64 = 0
    /// A mutation advances this fence before its POST starts. Every list read captures
    /// the fence at start, so an older GET can never overwrite the returned mutation.
    var mutationFence: UInt64 = 0
    var initialRequestInFlight = false
    var mutationIDs: [String: String] = [:]
    var isDismissed = false

    init(
        clubID: String,
        list: @escaping ListOperation,
        revoke: @escaping RevokeOperation,
        club: ClubOperation? = nil,
        onClubUpdated: @escaping @MainActor (APIClub) -> Void = { _ in }
    ) {
        self.clubID = clubID
        self.listOperation = list
        self.revokeOperation = revoke
        self.clubOperation = club
        self.onClubUpdated = onClubUpdated
    }

    convenience init(
        clubID: String,
        service: ClubService,
        onClubUpdated: @escaping @MainActor (APIClub) -> Void = { _ in }
    ) {
        self.init(
            clubID: clubID,
            list: {
                try await service.listInvitations(clubID: clubID)
            },
            revoke: { invitationID, mutationID in
                try await service.revokeInvitation(
                    clubID: clubID,
                    invitationID: invitationID,
                    clientMutationID: mutationID
                )
            },
            club: {
                try await service.club(id: clubID)
            },
            onClubUpdated: onClubUpdated
        )
    }

    var isInitialLoading: Bool { phase == .initialLoading }

    var isRefreshing: Bool { phase == .refreshing }

    /// A production coordinator cannot revoke from a stale open row. The Club response is
    /// authoritative for both state and the temporary owner/admin capability.
    var canManageInvitations: Bool {
        guard !convergenceSuspended else { return false }
        guard clubOperation != nil else { return true }
        guard let club else { return false }
        return club.state == .open && ClubAccess.canManageInvitations(club: club)
    }

    func isRevoking(_ invitationID: String) -> Bool {
        revokingInvitationID == invitationID
    }

    func mutationID(for invitationID: String) -> String? {
        mutationIDs[invitationID]
    }

    func markVisible() {
        isDismissed = false
    }

    /// Distinguishes navigation dismissal from a cancellation while the screen remains
    /// alive (for example a task replacement). A dismissed screen must not publish state;
    /// a visible screen gets a real retryable failure state instead of a dead spinner.
    func markDismissed() {
        isDismissed = true
        loadGeneration &+= 1
        initialRequestInFlight = false
    }

}

// MARK: - Screen
