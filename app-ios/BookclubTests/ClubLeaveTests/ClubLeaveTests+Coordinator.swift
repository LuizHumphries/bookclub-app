import Foundation
import XCTest
@testable import Bookclub

extension ClubLeaveTests {
    func testLeaveCoordinatorOpeningAndCancelCreateNoIDAndNoRequest() async {
        let viewer = makeTestMembership(role: "member", availableActions: [.leaveClub])
        let club = makeTestClub(viewerMembership: viewer)
        var requestCount = 0
        let coordinator = ClubLeaveCoordinator(
            club: club,
            memberships: [viewer],
            leave: { _, _ in requestCount += 1 },
            idProvider: { XCTFail("Opening or cancelling must not create an ID"); return "unused" }
        )

        XCTAssertTrue(coordinator.requestConfirmation())
        XCTAssertNil(coordinator.pendingMutationID)
        XCTAssertEqual(coordinator.phase, .confirming)

        coordinator.cancel()
        XCTAssertEqual(coordinator.phase, .idle)
        XCTAssertNil(coordinator.pendingMutationID)
        XCTAssertEqual(requestCount, 0)
    }

    func testLeaveCoordinatorUsesOneIDAndRepeatsOnlyConnectivityWithSameID() async {
        let viewer = makeTestMembership(role: "member", availableActions: [.leaveClub])
        let club = makeTestClub(viewerMembership: viewer)
        var requestIDs: [String] = []
        var attempt = 0
        let coordinator = ClubLeaveCoordinator(
            club: club,
            memberships: [viewer],
            leave: { clubID, mutationID in
                XCTAssertEqual(clubID, club.id)
                requestIDs.append(mutationID)
                attempt += 1
                if attempt == 1 {
                    throw APIClientError.transport(URLError(.notConnectedToInternet))
                }
            },
            reloadClubs: { true },
            idProvider: { "leave-stable-id" }
        )

        XCTAssertTrue(coordinator.requestConfirmation())
        await coordinator.confirm()
        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.retryTarget, .mutation)
        XCTAssertEqual(coordinator.pendingMutationID, "leave-stable-id")
        XCTAssertTrue(coordinator.requiresExplicitResolution)
        XCTAssertFalse(coordinator.canDismiss)

        await coordinator.retry()
        XCTAssertEqual(requestIDs, ["leave-stable-id", "leave-stable-id"])
        XCTAssertEqual(coordinator.phase, .succeeded)
        XCTAssertNil(coordinator.pendingMutationID)
    }

    func testLeaveCoordinator204CleanupOrderAndReloadFollowDismissal() async {
        let viewer = makeTestMembership(role: "member", availableActions: [.leaveClub])
        let club = makeTestClub(viewerMembership: viewer)
        var events: [String] = []
        let coordinator = ClubLeaveCoordinator(
            club: club,
            memberships: [viewer],
            leave: { _, _ in events.append("post") },
            forgetSnapshot: { events.append("forget") },
            removeClub: { events.append("remove") },
            clearClubPresentation: { events.append("clear") },
            dismissDetail: { events.append("dismiss") },
            reloadClubs: {
                events.append("reload")
                return true
            },
            announce: { event in
                if event == .accepted { events.append("success") }
            },
            idProvider: { "leave-order-id" }
        )

        XCTAssertTrue(coordinator.requestConfirmation())
        await coordinator.confirm()
        XCTAssertEqual(Array(events.prefix(5)), ["post", "forget", "remove", "clear", "dismiss"])

        // The list refresh is deliberately detached from the dismissal transition.
        await Task.yield()
        XCTAssertTrue(events.contains("reload"))
        XCTAssertTrue(events.contains("success"))
        XCTAssertLessThan(events.firstIndex(of: "dismiss")!, events.firstIndex(of: "success")!)
        XCTAssertLessThan(events.firstIndex(of: "dismiss")!, events.firstIndex(of: "reload")!)
    }

    func testLeaveCoordinator404ConvergesOnlyWhenAuthoritativeClubListIsAbsent() async {
        let viewer = makeTestMembership(role: "member", availableActions: [.leaveClub])
        let club = makeTestClub(viewerMembership: viewer)
        var absentEvents: [String] = []
        let absent = ClubLeaveCoordinator(
            club: club,
            memberships: [viewer],
            leave: { _, _ in
                throw APIClientError.http(status: 404, code: .known("NOT_FOUND"), message: "gone")
            },
            clubList: { [] },
            forgetSnapshot: { absentEvents.append("forget") },
            removeClub: { absentEvents.append("remove") },
            dismissDetail: { absentEvents.append("dismiss") },
            reloadClubs: { true },
            idProvider: { "converge-absent" }
        )
        XCTAssertTrue(absent.requestConfirmation())
        await absent.confirm()
        XCTAssertEqual(absent.phase, .succeeded)
        XCTAssertEqual(absentEvents, ["forget", "remove", "dismiss"])

        let present = ClubLeaveCoordinator(
            club: club,
            memberships: [viewer],
            leave: { _, _ in
                throw APIClientError.http(status: 404, code: .known("MEMBERSHIP_NOT_FOUND"), message: "stale")
            },
            clubList: { [club] },
            reloadClubs: { true },
            idProvider: { "converge-present" }
        )
        XCTAssertTrue(present.requestConfirmation())
        await present.confirm()
        XCTAssertEqual(present.phase, .deterministicFailure)
        XCTAssertEqual(present.failure, .clubStillPresent)
        XCTAssertEqual(present.retryTarget, .none)
    }

    func testLeaveCoordinatorConvergenceRetryKeepsMutationIDAndNeverReposts() async {
        let viewer = makeTestMembership(role: "member", availableActions: [.leaveClub])
        let club = makeTestClub(viewerMembership: viewer)
        var postIDs: [String] = []
        var listAttempts = 0
        let coordinator = ClubLeaveCoordinator(
            club: club,
            memberships: [viewer],
            leave: { _, mutationID in
                postIDs.append(mutationID)
                throw APIClientError.http(
                    status: 404,
                    code: .known("NOT_FOUND"),
                    message: "eventual"
                )
            },
            clubList: {
                listAttempts += 1
                if listAttempts == 1 {
                    throw APIClientError.transport(URLError(.timedOut))
                }
                return []
            },
            reloadClubs: { true },
            idProvider: { "convergence-stable-id" }
        )

        XCTAssertTrue(coordinator.requestConfirmation())
        await coordinator.confirm()
        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.retryTarget, .clubListConvergence)
        XCTAssertEqual(coordinator.pendingMutationID, "convergence-stable-id")
        XCTAssertTrue(coordinator.requiresExplicitResolution)
        XCTAssertFalse(coordinator.canDismiss)

        await coordinator.retry()
        XCTAssertEqual(postIDs, ["convergence-stable-id"])
        XCTAssertEqual(listAttempts, 2)
        XCTAssertEqual(coordinator.phase, .succeeded)
    }

    func testLeaveCoordinatorExplicitCancelClearsRecoverableIntent() async {
        let viewer = makeTestMembership(role: "member", availableActions: [.leaveClub])
        let club = makeTestClub(viewerMembership: viewer)
        let coordinator = ClubLeaveCoordinator(
            club: club,
            memberships: [viewer],
            leave: { _, _ in
                throw APIClientError.transport(URLError(.notConnectedToInternet))
            },
            idProvider: { "cancel-stable-id" }
        )

        XCTAssertTrue(coordinator.requestConfirmation())
        await coordinator.confirm()
        XCTAssertTrue(coordinator.requiresExplicitResolution)
        XCTAssertEqual(coordinator.pendingMutationID, "cancel-stable-id")

        coordinator.cancel()

        XCTAssertEqual(coordinator.phase, .idle)
        XCTAssertNil(coordinator.pendingClubID)
        XCTAssertNil(coordinator.pendingMutationID)
        XCTAssertFalse(coordinator.requiresExplicitResolution)
    }

    func testLeaveCoordinatorOwnershipRequiredRefreshesAndOnlyRoutesTransfer() async {
        let staleViewer = makeTestMembership(role: "member", availableActions: [.leaveClub])
        let owner = makeOwnershipMembership(id: contractFixtureUUID(3), role: "owner", availableActions: nil)
        let candidate = makeOwnershipMembership(
            id: contractFixtureUUID(12),
            availableActions: [.transferOwnership]
        )
        let initial = makeTestClub(viewerMembership: staleViewer)
        let refreshed = makeTestClub(viewerMembership: owner)
        let snapshot = makeOwnershipSnapshot(club: refreshed, memberships: [owner, candidate])
        var routeCount = 0
        var installCount = 0
        var requestCount = 0
        let coordinator = ClubLeaveCoordinator(
            club: initial,
            memberships: [staleViewer],
            leave: { _, _ in
                requestCount += 1
                throw APIClientError.http(
                    status: 409,
                    code: .known("CLUB_OWNERSHIP_TRANSFER_REQUIRED"),
                    message: "transfer first"
                )
            },
            fullRefresh: { snapshot },
            installSnapshot: { _ in installCount += 1 },
            reloadClubs: { true },
            routeOwnershipTransfer: { routeCount += 1 },
            idProvider: { "ownership-required-id" }
        )

        XCTAssertTrue(coordinator.requestConfirmation())
        await coordinator.confirm()
        XCTAssertEqual(requestCount, 1)
        XCTAssertEqual(installCount, 1)
        XCTAssertEqual(routeCount, 1)
        XCTAssertEqual(coordinator.phase, .ownershipTransferRequired)
        XCTAssertEqual(coordinator.retryTarget, .none)
    }

    func testLeaveCoordinatorIdempotencyKeyReuseNeverRepostsAndUnknownRefreshDoesNotRetryMutation() async {
        let viewer = makeTestMembership(role: "member", availableActions: [.leaveClub])
        let club = makeTestClub(viewerMembership: viewer)
        var postCount = 0
        var refreshCount = 0
        let snapshot = makeOwnershipSnapshot(club: club, memberships: [viewer])
        let coordinator = ClubLeaveCoordinator(
            club: club,
            memberships: [viewer],
            leave: { _, _ in
                postCount += 1
                throw APIClientError.http(
                    status: 409,
                    code: .known("IDEMPOTENCY_KEY_REUSED"),
                    message: "used"
                )
            },
            fullRefresh: {
                refreshCount += 1
                return snapshot
            },
            reloadClubs: { true },
            idProvider: { "idempotency-terminal-id" }
        )

        XCTAssertTrue(coordinator.requestConfirmation())
        await coordinator.confirm()
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(coordinator.failure, .idempotencyKeyReused)
        XCTAssertEqual(coordinator.retryTarget, .fullRefresh)

        await coordinator.retry()
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(refreshCount, 2)

        var unknownPostCount = 0
        var unknownRefreshCount = 0
        let unknownCoordinator = ClubLeaveCoordinator(
            club: club,
            memberships: [viewer],
            leave: { _, _ in
                unknownPostCount += 1
                throw APIClientError.http(
                    status: 409,
                    code: .known("FUTURE_LEAVE_CONFLICT"),
                    message: "future"
                )
            },
            fullRefresh: {
                unknownRefreshCount += 1
                return snapshot
            },
            idProvider: { "unknown-leave-id" }
        )
        XCTAssertTrue(unknownCoordinator.requestConfirmation())
        await unknownCoordinator.confirm()
        XCTAssertEqual(unknownPostCount, 1)
        XCTAssertEqual(unknownCoordinator.retryTarget, .fullRefresh)
        await unknownCoordinator.retry()
        XCTAssertEqual(unknownPostCount, 1)
        XCTAssertEqual(unknownRefreshCount, 2)
    }
}
