import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

extension ClubDetailView {
    func handleDeletedClub() {
        service.forgetSnapshot(for: clubID)
        store.removeClub(id: clubID)
        onDeparted()
        dismiss()
    }

    /// Builds the ownership flow from the current projection. The coordinator owns
    /// preview/commit intent, while this shell remains responsible for installing one
    /// coherent snapshot into every local projection and for announcing success.
    func beginOwnershipTransfer() {
        guard surfaceCapabilities.canTransferOwnership,
              let snapshot = ownershipTransferSnapshot,
              !isShowingOwnershipTransfer,
              lifecycle.phase != .refreshing,
              ownershipTransferCoordinator?.isRefreshing != true else {
            return
        }

        let detailProjection = projection
        let detailService = service
        let detailStore = store
        let detailLifecycle = lifecycle
        let detailClubID = clubID
        let detailToasts = toasts
        let detailCopy = copy

        ownershipTransferCoordinator = ClubOwnershipTransferCoordinator(
            snapshot: snapshot,
            preview: { clubID, candidateMembershipID in
                try await detailService.previewOwnershipTransfer(
                    clubID: clubID,
                    candidateMembershipID: candidateMembershipID
                )
            },
            commit: { clubID, candidateMembershipID, mutationID in
                try await detailService.transferOwnership(
                    clubID: clubID,
                    candidateMembershipID: candidateMembershipID,
                    mutationID: mutationID
                )
            },
            fullRefresh: {
                let clubBookLoadEpoch = detailService.clubBookLoadEpoch(for: detailClubID)
                let clubBookLoadGeneration = detailService.beginClubBookCollectionLoad(for: detailClubID)
                async let clubRequest = detailService.club(id: detailClubID)
                async let membershipsRequest = detailService.memberships(clubID: detailClubID)
                async let booksRequest = detailService.clubBooksResult(
                    clubID: detailClubID,
                    loadGeneration: clubBookLoadGeneration
                )
                async let readingsRequest = detailService.readings(clubID: detailClubID)

                let membershipResult = try await membershipsRequest
                let booksResult = try await booksRequest
                return ClubSnapshot(
                    club: try await clubRequest,
                    memberships: membershipResult.memberships,
                    membershipPolicy: membershipResult.policy,
                    clubBookPolicy: booksResult.policy,
                    clubBookLoadEpoch: clubBookLoadEpoch,
                    clubBookLoadGeneration: clubBookLoadGeneration,
                    books: booksResult.clubBooks,
                    readings: try await readingsRequest
                )
            },
            atomicInstall: { newSnapshot in
                let reconciled = detailService.store(newSnapshot)
                detailProjection.apply(reconciled)
                detailStore.applyUpdatedClub(reconciled.club)
                detailLifecycle.adopt(reconciled.club)
            },
            acceptedCommit: {},
            dismissFlow: {},
            announce: {
                detailToasts.show(detailCopy.clubTransferSuccess)
            }
        )
        isShowingOwnershipTransfer = true
    }

    var canStartLeave: Bool {
        guard let club else { return false }
        let viewerMembership = memberships.first { $0.id == club.viewerMembership?.id }
            ?? club.viewerMembership
        return surfaceCapabilities.canLeaveClub && viewerMembership?.role != "owner"
    }

    /// Creates one departure coordinator for the current Club projection. The coordinator
    /// owns the request ID and semantic retries; this view only wires cache/store,
    /// navigation, and the shell toast center.
    func beginLeaveConfirmation() {
        guard canStartLeave,
              let currentClub = club,
              leaveCoordinator == nil,
              lifecycle.phase != .refreshing else {
            return
        }

        let detailProjection = projection
        let detailService = service
        let detailStore = store
        let detailLifecycle = lifecycle
        let detailClubID = clubID
        let detailToasts = toasts
        let detailCopy = copy
        let departureRouteCleanup = onDeparted
        let detailDismiss = dismiss

        let coordinator = ClubLeaveCoordinator(
            club: currentClub,
            memberships: memberships,
            leave: { id, mutationID in
                try await detailService.leaveClub(id: id, mutationID: mutationID)
            },
            clubList: {
                try await detailService.listClubs()
            },
            fullRefresh: {
                let clubBookLoadEpoch = detailService.clubBookLoadEpoch(for: detailClubID)
                let clubBookLoadGeneration = detailService.beginClubBookCollectionLoad(for: detailClubID)
                async let clubRequest = detailService.club(id: detailClubID)
                async let membershipsRequest = detailService.memberships(clubID: detailClubID)
                async let booksRequest = detailService.clubBooksResult(
                    clubID: detailClubID,
                    loadGeneration: clubBookLoadGeneration
                )
                async let readingsRequest = detailService.readings(clubID: detailClubID)

                let membershipResult = try await membershipsRequest
                let booksResult = try await booksRequest
                return ClubSnapshot(
                    club: try await clubRequest,
                    memberships: membershipResult.memberships,
                    membershipPolicy: membershipResult.policy,
                    clubBookPolicy: booksResult.policy,
                    clubBookLoadEpoch: clubBookLoadEpoch,
                    clubBookLoadGeneration: clubBookLoadGeneration,
                    books: booksResult.clubBooks,
                    readings: try await readingsRequest
                )
            },
            installSnapshot: { snapshot in
                let reconciled = detailService.store(snapshot)
                detailProjection.apply(reconciled)
                detailStore.updateClubProjection(reconciled.club)
                detailLifecycle.adopt(reconciled.club)
            },
            forgetSnapshot: {
                detailService.forgetSnapshot(for: detailClubID)
            },
            removeClub: {
                detailStore.removeClub(id: detailClubID)
            },
            clearClubPresentation: {
                // Invalidate the route before dismissing it. This also drops any stale
                // ClubBook/invitation route that SwiftUI queued behind the detail.
                departureRouteCleanup()
            },
            dismissDetail: {
                detailDismiss()
            },
            reloadClubs: {
                await detailStore.reloadClubs()
            },
            routeOwnershipTransfer: {},
            announce: { event in
                switch event {
                case .accepted:
                    detailToasts.show(detailCopy.clubLeaveSuccess)
                case .converged:
                    detailToasts.show(detailCopy.clubLeaveConverged)
                case .refreshFailed:
                    detailToasts.show(detailCopy.clubLeaveRefreshFailed)
                case .accessChanged, .ownershipTransferRequired, .failure:
                    break
                }
            }
        )

        guard coordinator.requestConfirmation() else { return }
        didExplicitlyCancelLeave = false
        leaveCoordinator = coordinator
        isShowingLeave = true
    }

    func decrementMembershipCapacity() {
        guard let policy = membershipPolicy,
              let totalMemberships = policy.totalMemberships else {
            return
        }
        projection.membershipPolicy = ClubMembershipPolicy(
            maxMembershipsPerClub: policy.maxMembershipsPerClub,
            totalMemberships: max(0, totalMemberships - 1)
        )
    }
}
