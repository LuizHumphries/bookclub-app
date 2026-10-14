import Foundation
import XCTest
@testable import Bookclub

extension ClubCapabilitiesTests {
    func testInvitationIssueCapabilityAllowsActiveOwnerWhenMembershipIsFull() {
        let club = makeTestClub(
            viewerMembership: makeTestMembership(role: "owner"),
            availableActions: []
        )
        let fullPolicy = ClubMembershipPolicy(maxMembershipsPerClub: 5, totalMemberships: 5)
        let snapshot = ClubSnapshot(
            club: club,
            memberships: [makeTestMembership(role: "owner")],
            membershipPolicy: fullPolicy,
            books: [],
            readings: []
        )

        XCTAssertTrue(ClubAccess.canIssueInvitation(club: snapshot.club))
    }

    func testInvitationIssueCapabilityAllowsActiveAdminWithoutMembershipPolicy() {
        let club = makeTestClub(viewerMembership: makeTestMembership(role: "admin"))

        XCTAssertTrue(ClubAccess.canIssueInvitation(club: club))
    }

    func testInvitationIssueCapabilityRequiresActiveOwnerOrAdminInOpenClub() {
        let member = makeTestMembership(role: "member")

        XCTAssertFalse(
            ClubAccess.canIssueInvitation(
                club: makeTestClub(viewerMembership: member)
            )
        )
        XCTAssertFalse(
            ClubAccess.canIssueInvitation(
                club: makeTestClub(viewerMembership: makeTestMembership(role: "owner", state: "blocked"))
            )
        )
        XCTAssertFalse(
            ClubAccess.canIssueInvitation(
                club: makeTestClub(viewerMembership: makeTestMembership(role: "admin", state: "inactive"))
            )
        )
        XCTAssertFalse(
            ClubAccess.canIssueInvitation(
                club: makeTestClub(state: .closed, viewerMembership: makeTestMembership(role: "owner"))
            )
        )
    }

    func testInvitationIssueCapabilityFailsClosedWithoutViewerMembership() {
        XCTAssertFalse(ClubAccess.canIssueInvitation(club: makeTestClub()))
        XCTAssertFalse(ClubAccess.canIssueInvitation(club: nil))
    }

    func testToolbarCapabilityModelFiltersItemsWithoutRoleWideMenuGate() {
        let memberViewer = makeTestMembership(role: "member")
        let member = ClubDetailToolbarCapabilities.resolve(
            club: makeTestClub(
                viewerMembership: memberViewer,
                availableActions: []
            ),
            memberships: [memberViewer]
        )
        let editorViewer = makeTestMembership(role: "member")
        let editor = ClubDetailToolbarCapabilities.resolve(
            club: makeTestClub(
                viewerMembership: editorViewer,
                availableActions: [.edit]
            ),
            memberships: [editorViewer]
        )
        let closerViewer = makeTestMembership(role: "member")
        let closer = ClubDetailToolbarCapabilities.resolve(
            club: makeTestClub(
                viewerMembership: closerViewer,
                availableActions: [.close]
            ),
            memberships: [closerViewer]
        )

        XCTAssertFalse(member.hasVisibleActions)
        XCTAssertTrue(editor.hasVisibleActions)
        XCTAssertFalse(editor.canInvite)
        XCTAssertFalse(editor.canManageInvitations)
        XCTAssertTrue(editor.canEditClub)
        XCTAssertTrue(closer.hasVisibleActions)
        XCTAssertFalse(closer.canEditClub)
        XCTAssertFalse(closer.canManageClubSettings)
    }

    func testClubDetailCapabilitiesUseIndependentServerActionsForDeleteEditAndLifecycle() {
        let deleteViewer = makeTestMembership(role: "member")
        let deleteOnly = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(
                state: .open,
                viewerMembership: deleteViewer,
                availableActions: [.delete]
            ),
            memberships: [deleteViewer]
        )
        let editViewer = makeTestMembership(role: "member")
        let editOnly = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(
                state: .open,
                viewerMembership: editViewer,
                availableActions: [.edit]
            ),
            memberships: [editViewer]
        )
        let closeViewer = makeTestMembership(role: "member")
        let closeOnly = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(
                state: .open,
                viewerMembership: closeViewer,
                availableActions: [.close]
            ),
            memberships: [closeViewer]
        )
        let reopenViewer = makeTestMembership(role: "member")
        let reopenOnly = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(
                state: .closed,
                viewerMembership: reopenViewer,
                availableActions: [.reopen]
            ),
            memberships: [reopenViewer]
        )

        XCTAssertTrue(deleteOnly.canDeleteClub)
        XCTAssertFalse(deleteOnly.canEditSettings)
        XCTAssertTrue(deleteOnly.canManageClubSettings)
        XCTAssertTrue(deleteOnly.hasRenderableMenuAction)
        XCTAssertTrue(editOnly.canEditSettings)
        XCTAssertFalse(editOnly.canDeleteClub)
        XCTAssertTrue(closeOnly.canCloseClub)
        XCTAssertFalse(closeOnly.canReopenClub)
        XCTAssertTrue(reopenOnly.canReopenClub)
        XCTAssertFalse(reopenOnly.canCloseClub)
    }

    func testClosedLeaveCapabilityKeepsTheActionMenuRenderable() {
        let viewer = makeTestMembership(role: "member", availableActions: [.leaveClub])
        let capabilities = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(
                state: .closed,
                viewerMembership: viewer,
                availableActions: []
            )
        )

        XCTAssertTrue(capabilities.canLeaveClub)
        XCTAssertTrue(capabilities.hasRenderableMenuAction)
        XCTAssertTrue(capabilities.hasActionMenuEntry)
    }

    func testClubLifecycleActionTableUsesStateAndServerActionsNotRole() {
        let ownerWithoutAction = ClubLifecycleCapabilities.resolve(
            club: makeTestClub(
                state: .open,
                viewerMembership: makeTestMembership(role: "owner"),
                availableActions: []
            )
        )
        XCTAssertFalse(ownerWithoutAction.canClose)
        XCTAssertFalse(ownerWithoutAction.canReopen)

        let openWithClose = ClubLifecycleCapabilities.resolve(
            club: makeTestClub(
                state: .open,
                viewerMembership: makeTestMembership(role: "member"),
                availableActions: [.close]
            )
        )
        XCTAssertTrue(openWithClose.canClose)
        XCTAssertFalse(openWithClose.canReopen)

        let closedWithReopen = ClubLifecycleCapabilities.resolve(
            club: makeTestClub(
                state: .closed,
                viewerMembership: makeTestMembership(role: "member"),
                availableActions: [.reopen]
            )
        )
        XCTAssertFalse(closedWithReopen.canClose)
        XCTAssertTrue(closedWithReopen.canReopen)

        let mismatchedOpen = ClubLifecycleCapabilities.resolve(
            club: makeTestClub(state: .open, availableActions: [.reopen])
        )
        let mismatchedClosed = ClubLifecycleCapabilities.resolve(
            club: makeTestClub(state: .closed, availableActions: [.close])
        )
        let unknownState = ClubLifecycleCapabilities.resolve(
            club: makeTestClub(state: .unknown, availableActions: [.close, .reopen])
        )
        XCTAssertFalse(mismatchedOpen.canClose || mismatchedOpen.canReopen)
        XCTAssertFalse(mismatchedClosed.canClose || mismatchedClosed.canReopen)
        XCTAssertFalse(unknownState.canClose || unknownState.canReopen)
    }

    func testClubReadOnlyFailsClosedForClosedAndUnknownStates() {
        XCTAssertFalse(makeTestClub(state: .open).isReadOnly)
        XCTAssertTrue(makeTestClub(state: .closed).isReadOnly)
        XCTAssertTrue(makeTestClub(state: .unknown).isReadOnly)
    }

    func testNonManagerLeaveActionKeepsExtensibleActionMenuEntryPoint() {
        let viewer = APIClubMembership(
            id: contractFixtureUUID(3),
            role: "member",
            state: "active",
            joinedAt: nil,
            blockedAt: nil,
            createdAt: "2026-08-24T00:00:00Z",
            updatedAt: "2026-08-24T00:00:00Z",
            user: nil,
            availableActions: [.leaveClub]
        )
        let capabilities = ClubLifecycleCapabilities.resolve(
            club: makeTestClub(viewerMembership: viewer, availableActions: [])
        )
        let toolbar = ClubDetailToolbarCapabilities.resolve(
            club: makeTestClub(viewerMembership: viewer, availableActions: [])
        )

        XCTAssertTrue(capabilities.canLeave)
        XCTAssertTrue(capabilities.hasActionMenuEntry)
        XCTAssertTrue(toolbar.hasActionMenuEntry)
        XCTAssertFalse(toolbar.canEditClub)
        XCTAssertFalse(toolbar.canManageClubSettings)
    }

    func testClubDetailSurfaceCapabilitiesHideClosedMutationsButKeepReadableContentAndReopen() {
        let openViewer = makeTestMembership(role: "owner")
        let open = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(
                state: .open,
                viewerMembership: openViewer,
                availableActions: [.close]
            ),
            memberships: [openViewer]
        )
        let closedViewer = makeTestMembership(role: "owner")
        let closed = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(
                state: .closed,
                viewerMembership: closedViewer,
                availableActions: [.reopen]
            ),
            memberships: [closedViewer]
        )
        let unknownViewer = makeTestMembership(role: "owner")
        let unknown = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(
                state: .unknown,
                viewerMembership: unknownViewer,
                availableActions: [.close, .reopen]
            ),
            memberships: [unknownViewer]
        )

        XCTAssertTrue(open.canAddClubBook)
        XCTAssertTrue(open.canStartClubReading)
        XCTAssertTrue(open.canManageSharedReading)
        XCTAssertTrue(open.canCloseClub)
        XCTAssertFalse(open.canReopenClub)
        XCTAssertTrue(open.readableContentVisible)

        XCTAssertFalse(closed.canAddClubBook)
        XCTAssertFalse(closed.canStartClubReading)
        XCTAssertFalse(closed.canManageSharedReading)
        XCTAssertFalse(closed.canInvite)
        XCTAssertFalse(closed.canManageInvitations)
        XCTAssertFalse(closed.canLeaveClub)
        XCTAssertFalse(closed.canEditSettings)
        XCTAssertFalse(closed.canCloseClub)
        XCTAssertTrue(closed.canReopenClub)
        XCTAssertTrue(closed.readableContentVisible)

        XCTAssertFalse(unknown.canAddClubBook)
        XCTAssertFalse(unknown.canStartClubReading)
        XCTAssertFalse(unknown.canManageSharedReading)
        XCTAssertFalse(unknown.canCloseClub)
        XCTAssertFalse(unknown.canReopenClub)
        XCTAssertTrue(unknown.readableContentVisible)
    }
}
