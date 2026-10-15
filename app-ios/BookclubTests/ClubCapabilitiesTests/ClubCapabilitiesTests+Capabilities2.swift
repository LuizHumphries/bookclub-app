import Foundation
import XCTest
@testable import Bookclub

extension ClubCapabilitiesTests {
    func testClubDetailSurfaceFailsClosedForMissingOrInactiveViewerAndNonManagerBookControls() {
        let member = makeTestMembership(role: "member")
        let activeMember = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: member),
            memberships: [member]
        )
        XCTAssertFalse(activeMember.canAddClubBook)
        XCTAssertTrue(activeMember.canStartClubReading)
        XCTAssertFalse(activeMember.canManageSharedReading)
        XCTAssertTrue(activeMember.canViewSharedReadingDetails)
        XCTAssertFalse(activeMember.canInvite)
        XCTAssertFalse(activeMember.canManageInvitations)
        XCTAssertFalse(activeMember.canManageMembers)
        XCTAssertFalse(activeMember.canDeleteClubBook)

        let owner = makeTestMembership(role: "owner")
        let validOwner = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(
                viewerMembership: owner,
                availableActions: [.edit, .delete, .close]
            ),
            memberships: [owner]
        )
        XCTAssertTrue(validOwner.canInvite)
        XCTAssertTrue(validOwner.canManageInvitations)
        XCTAssertTrue(validOwner.canAddClubBook)
        XCTAssertTrue(validOwner.canStartClubReading)
        XCTAssertTrue(validOwner.canManageSharedReading)
        XCTAssertFalse(validOwner.canViewSharedReadingDetails)
        XCTAssertTrue(validOwner.canEditSettings)
        XCTAssertTrue(validOwner.canManageMembers)
        XCTAssertTrue(validOwner.canDeleteClubBook)
        XCTAssertTrue(validOwner.canDeleteClub)
        XCTAssertTrue(validOwner.canCloseClub)
        XCTAssertFalse(validOwner.canReopenClub)
        XCTAssertFalse(validOwner.canTransferOwnership)

        let admin = makeTestMembership(role: "admin")
        let validAdmin = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: admin),
            memberships: [admin]
        )
        XCTAssertTrue(validAdmin.canAddClubBook)
        XCTAssertTrue(validAdmin.canManageSharedReading)
        XCTAssertTrue(validAdmin.canManageMembers)
        XCTAssertTrue(validAdmin.canDeleteClubBook)

        let blocked = makeTestMembership(role: "member", state: "blocked")
        let blockedSurface = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: blocked),
            memberships: [blocked]
        )
        XCTAssertFalse(blockedSurface.canAddClubBook)
        XCTAssertFalse(blockedSurface.canStartClubReading)
        XCTAssertFalse(blockedSurface.canViewSharedReadingDetails)
        XCTAssertFalse(blockedSurface.canManageMembers)
        XCTAssertFalse(blockedSurface.canDeleteClubBook)

        let missingViewer = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: nil),
            memberships: []
        )
        XCTAssertFalse(missingViewer.canAddClubBook)
        XCTAssertFalse(missingViewer.canStartClubReading)
        XCTAssertFalse(missingViewer.canManageSharedReading)
        XCTAssertFalse(missingViewer.canViewSharedReadingDetails)
        XCTAssertFalse(missingViewer.canManageMembers)
        XCTAssertFalse(missingViewer.canDeleteClubBook)

        let rosterEmpty = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(
                viewerMembership: owner,
                availableActions: [.edit, .delete, .close]
            ),
            memberships: []
        )
        XCTAssertFalse(rosterEmpty.canInvite)
        XCTAssertFalse(rosterEmpty.canManageInvitations)
        XCTAssertFalse(rosterEmpty.canAddClubBook)
        XCTAssertFalse(rosterEmpty.canStartClubReading)
        XCTAssertFalse(rosterEmpty.canManageSharedReading)
        XCTAssertFalse(rosterEmpty.canViewSharedReadingDetails)
        XCTAssertFalse(rosterEmpty.canEditSettings)
        XCTAssertFalse(rosterEmpty.canManageMembers)
        XCTAssertFalse(rosterEmpty.canDeleteClubBook)
        XCTAssertFalse(rosterEmpty.canDeleteClub)
        XCTAssertFalse(rosterEmpty.canCloseClub)
        XCTAssertFalse(rosterEmpty.canReopenClub)
        XCTAssertFalse(rosterEmpty.canTransferOwnership)

        let duplicateRoster = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: owner, availableActions: [.edit, .delete, .close]),
            memberships: [owner, owner]
        )
        XCTAssertFalse(duplicateRoster.canEditSettings)
        XCTAssertFalse(duplicateRoster.canDeleteClub)
        XCTAssertFalse(duplicateRoster.canCloseClub)

        let divergentRole = makeTestMembership(role: "admin")
        let roleMismatch = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: owner, availableActions: [.edit, .delete, .close]),
            memberships: [divergentRole]
        )
        XCTAssertFalse(roleMismatch.canInvite)
        XCTAssertFalse(roleMismatch.canEditSettings)
        XCTAssertFalse(roleMismatch.canDeleteClub)
        XCTAssertFalse(roleMismatch.canCloseClub)

        let divergentState = makeTestMembership(role: "owner", state: "blocked")
        let stateMismatch = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: owner, availableActions: [.edit, .delete, .close]),
            memberships: [divergentState]
        )
        XCTAssertFalse(stateMismatch.canInvite)
        XCTAssertFalse(stateMismatch.canEditSettings)
        XCTAssertFalse(stateMismatch.canDeleteClub)
        XCTAssertFalse(stateMismatch.canCloseClub)

        let transferTarget = makeOwnershipMembership(
            id: contractFixtureUUID(999),
            availableActions: [.transferOwnership]
        )
        let staleActions = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(
                viewerMembership: owner,
                availableActions: [.edit, .delete, .close, .reopen]
            ),
            memberships: [transferTarget]
        )
        XCTAssertFalse(staleActions.canInvite)
        XCTAssertFalse(staleActions.canManageInvitations)
        XCTAssertFalse(staleActions.canAddClubBook)
        XCTAssertFalse(staleActions.canStartClubReading)
        XCTAssertFalse(staleActions.canEditSettings)
        XCTAssertFalse(staleActions.canManageMembers)
        XCTAssertFalse(staleActions.canDeleteClub)
        XCTAssertFalse(staleActions.canDeleteClubBook)
        XCTAssertFalse(staleActions.canCloseClub)
        XCTAssertFalse(staleActions.canReopenClub)
        XCTAssertFalse(staleActions.canTransferOwnership)
    }

    func testClubDetailSurfaceHidesAddAtCapacityButKeepsBookManagement() {
        let owner = makeTestMembership(role: "owner")
        let club = makeTestClub(viewerMembership: owner)
        let full = ClubDetailSurfaceCapabilities.resolve(
            club: club,
            memberships: [owner],
            clubBookPolicy: ClubBookPolicy(
                maxAvailableClubBooks: 4,
                availableClubBooks: 4
            )
        )
        let available = ClubDetailSurfaceCapabilities.resolve(
            club: club,
            memberships: [owner],
            clubBookPolicy: ClubBookPolicy(
                maxAvailableClubBooks: 4,
                availableClubBooks: 3
            )
        )

        XCTAssertFalse(full.canAddClubBook)
        XCTAssertTrue(full.canDeleteClubBook)
        XCTAssertTrue(available.canAddClubBook)
    }

    func testClubDetailSurfaceUsesMatchingRosterLeaveActionForViewerProjection() {
        let viewerProjection = makeTestMembership(role: "admin", availableActions: nil)
        let viewerWithActions = makeTestMembership(
            id: viewerProjection.id,
            role: "admin",
            availableActions: [.leaveClub]
        )
        let surface = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: viewerProjection),
            memberships: [viewerWithActions]
        )

        XCTAssertTrue(surface.hasActionMenuEntry)
        XCTAssertTrue(surface.canLeaveClub)
        XCTAssertFalse(surface.canCloseClub)
        XCTAssertFalse(surface.canReopenClub)
        XCTAssertFalse(surface.canEditSettings)
    }

    func testLeaveCapabilityUsesOnlyMatchingMembershipActionAndFailsClosedForOwners() async {
        let viewerID = contractFixtureUUID(301)
        let clubViewer = makeOwnershipMembership(
            id: viewerID,
            role: "member",
            state: "blocked",
            availableActions: nil
        )
        let currentRow = makeOwnershipMembership(
            id: viewerID,
            role: "member",
            state: "blocked",
            availableActions: [.leaveClub]
        )
        let blocked = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: clubViewer),
            memberships: [currentRow]
        )
        XCTAssertTrue(blocked.canLeaveClub)
        XCTAssertTrue(blocked.hasRenderableMenuAction)

        let missingAction = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(
                viewerMembership: makeOwnershipMembership(
                    id: viewerID,
                    role: "member",
                    state: "blocked",
                    availableActions: nil
                )
            ),
            memberships: [
                makeOwnershipMembership(
                    id: viewerID,
                    role: "member",
                    state: "blocked",
                    availableActions: nil
                )
            ]
        )
        XCTAssertFalse(missingAction.canLeaveClub)
        XCTAssertFalse(missingAction.hasRenderableMenuAction)

        let roleMismatch = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: clubViewer),
            memberships: [
                makeOwnershipMembership(
                    id: viewerID,
                    role: "admin",
                    state: "blocked",
                    availableActions: [.leaveClub]
                )
            ]
        )
        XCTAssertFalse(roleMismatch.canLeaveClub)

        let stateMismatch = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: clubViewer),
            memberships: [
                makeOwnershipMembership(
                    id: viewerID,
                    role: "member",
                    state: "active",
                    availableActions: [.leaveClub]
                )
            ]
        )
        XCTAssertFalse(stateMismatch.canLeaveClub)

        let unrelatedAction = makeOwnershipMembership(
            id: contractFixtureUUID(12),
            role: "member",
            state: "active",
            availableActions: [.leaveClub]
        )
        let noOwnAction = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: makeTestMembership(role: "member")),
            memberships: [unrelatedAction]
        )
        XCTAssertFalse(noOwnAction.canLeaveClub)
        XCTAssertFalse(noOwnAction.hasRenderableMenuAction)

        let missingRoster = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: clubViewer),
            memberships: []
        )
        XCTAssertFalse(missingRoster.canLeaveClub)

        let owner = makeTestMembership(role: "owner")
        var requests = 0
        let ownerCoordinator = ClubLeaveCoordinator(
            club: makeTestClub(viewerMembership: owner),
            memberships: [owner],
            leave: { _, _ in requests += 1 }
        )
        XCTAssertFalse(ownerCoordinator.requestConfirmation())
        await ownerCoordinator.confirm()
        XCTAssertEqual(requests, 0)
    }
}
