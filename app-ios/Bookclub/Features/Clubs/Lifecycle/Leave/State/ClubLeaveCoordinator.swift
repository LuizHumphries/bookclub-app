import Foundation
import Observation
import SwiftUI

/// Coordinates one permanent departure intent. The mutation ID is created only by
/// `confirm()` and remains attached to the Club until either the POST resolves or the
/// reader explicitly cancels the recoverable error state.
@MainActor
@Observable
final class ClubLeaveCoordinator {
    typealias LeaveOperation = @MainActor (_ clubID: String, _ mutationID: String) async throws -> Void
    typealias ClubListOperation = @MainActor () async throws -> [APIClub]
    typealias FullRefreshOperation = @MainActor () async throws -> ClubSnapshot
    typealias InstallSnapshotOperation = @MainActor (_ snapshot: ClubSnapshot) -> Void
    typealias VoidOperation = @MainActor () -> Void
    typealias ReloadOperation = @MainActor () async -> Bool
    typealias EventOperation = @MainActor (_ event: ClubLeaveEvent) -> Void
    typealias MutationIDProvider = @MainActor () -> String

    let leaveOperation: LeaveOperation
    let clubListOperation: ClubListOperation
    let fullRefreshOperation: FullRefreshOperation
    let installSnapshot: InstallSnapshotOperation
    let forgetSnapshot: VoidOperation
    let removeClub: VoidOperation
    let clearClubPresentation: VoidOperation
    let dismissDetail: VoidOperation
    let reloadClubs: ReloadOperation
    let routeOwnershipTransfer: VoidOperation
    let announce: EventOperation
    let mutationIDProvider: MutationIDProvider

    var generation: UInt64 = 0
    /// A refresh retry must preserve the semantic reason that caused the refresh.
    /// In particular, an IDEMPOTENCY_KEY_REUSED response stays terminal and can
    /// never become a mutation retry merely because the follow-up refresh failed.
    var pendingRefreshOutcome: RefreshOutcome = .unknown

    var club: APIClub?
    var memberships: [APIClubMembership]
    var phase: ClubLeavePhase = .idle
    var failure: ClubLeaveFailure?
    var retryTarget: ClubLeaveRetryTarget = .none
    var pendingClubID: String?
    var pendingMutationID: String?
    var lastMutationID: String?

    init(
        club: APIClub?,
        memberships: [APIClubMembership] = [],
        leave: @escaping LeaveOperation,
        clubList: @escaping ClubListOperation = {
            throw ClubLeaveCoordinatorError.missingClubList
        },
        fullRefresh: @escaping FullRefreshOperation = {
            throw ClubLeaveCoordinatorError.missingFullRefresh
        },
        installSnapshot: @escaping InstallSnapshotOperation = { _ in },
        forgetSnapshot: @escaping VoidOperation = {},
        removeClub: @escaping VoidOperation = {},
        clearClubPresentation: @escaping VoidOperation = {},
        dismissDetail: @escaping VoidOperation = {},
        reloadClubs: @escaping ReloadOperation = { false },
        routeOwnershipTransfer: @escaping VoidOperation = {},
        announce: @escaping EventOperation = { _ in },
        idProvider: @escaping MutationIDProvider = { UUID().uuidString }
    ) {
        self.club = club
        self.memberships = memberships
        self.leaveOperation = leave
        self.clubListOperation = clubList
        self.fullRefreshOperation = fullRefresh
        self.installSnapshot = installSnapshot
        self.forgetSnapshot = forgetSnapshot
        self.removeClub = removeClub
        self.clearClubPresentation = clearClubPresentation
        self.dismissDetail = dismissDetail
        self.reloadClubs = reloadClubs
        self.routeOwnershipTransfer = routeOwnershipTransfer
        self.announce = announce
        self.mutationIDProvider = idProvider
    }

    /// Compatibility spelling for callers that use the transport operation name.
    convenience init(
        club: APIClub?,
        memberships: [APIClubMembership] = [],
        leaveClub: @escaping LeaveOperation,
        clubList: @escaping ClubListOperation = {
            throw ClubLeaveCoordinatorError.missingClubList
        },
        fullRefresh: @escaping FullRefreshOperation = {
            throw ClubLeaveCoordinatorError.missingFullRefresh
        },
        installSnapshot: @escaping InstallSnapshotOperation = { _ in },
        forgetSnapshot: @escaping VoidOperation = {},
        removeClub: @escaping VoidOperation = {},
        clearClubPresentation: @escaping VoidOperation = {},
        dismissDetail: @escaping VoidOperation = {},
        reloadClubs: @escaping ReloadOperation = { false },
        routeOwnershipTransfer: @escaping VoidOperation = {},
        announce: @escaping EventOperation = { _ in },
        idProvider: @escaping MutationIDProvider = { UUID().uuidString }
    ) {
        self.init(
            club: club,
            memberships: memberships,
            leave: leaveClub,
            clubList: clubList,
            fullRefresh: fullRefresh,
            installSnapshot: installSnapshot,
            forgetSnapshot: forgetSnapshot,
            removeClub: removeClub,
            clearClubPresentation: clearClubPresentation,
            dismissDetail: dismissDetail,
            reloadClubs: reloadClubs,
            routeOwnershipTransfer: routeOwnershipTransfer,
            announce: announce,
            idProvider: idProvider
        )
    }

    var state: ClubLeavePhase { phase }
    var mutationID: String? { pendingMutationID }
    var pendingClientMutationID: String? { pendingMutationID }
    var isWorking: Bool {
        phase == .leaving || phase == .convergingClubList || phase == .refreshing
    }
    var isBlockingClubMutations: Bool {
        isWorking || phase == .confirming
    }
    /// A transport or authoritative-list retry owns the Club intent. A system swipe
    /// cannot discard its mutation ID; only the explicit Cancel button may do that.
    var requiresExplicitResolution: Bool {
        isWorking
            || retryTarget == .mutation
            || retryTarget == .clubListConvergence
    }
    var canDismiss: Bool { !requiresExplicitResolution }

    enum RefreshOutcome {
        case ownershipRequired
        case forbidden
        case membershipNotActive
        case idempotencyKeyReused
        case unknown
    }

}

typealias ClubDepartureCoordinator = ClubLeaveCoordinator
