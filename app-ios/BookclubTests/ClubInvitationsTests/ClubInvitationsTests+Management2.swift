import Foundation
import XCTest
@testable import Bookclub

extension ClubInvitationsTests {
    func testClubClosedConflictRefreshesClubAndPropagatesItToTheStoreCallback() async throws {
        let invitation = try makeInvitationFixture(id: contractFixtureUUID(71), status: "open")
        let openClub = makeTestClub(
            state: .open,
            viewerMembership: makeTestMembership(role: "owner")
        )
        let closedClub = makeTestClub(
            state: .closed,
            viewerMembership: makeTestMembership(role: "owner")
        )
        var clubRequestCount = 0
        var listRequestCount = 0
        let store = LibraryStore(clubs: [ClubSummary(apiClub: openClub)])
        let coordinator = ClubInvitationsCoordinator(
            clubID: openClub.id,
            list: {
                listRequestCount += 1
                return [invitation]
            },
            revoke: { _, _ in
                throw APIClientError.http(
                    status: 409,
                    code: .known("CLUB_CLOSED"),
                    message: "state changed"
                )
            },
            club: {
                clubRequestCount += 1
                return clubRequestCount == 1 ? openClub : closedClub
            },
            onClubUpdated: { store.updateClubProjection($0) }
        )

        await coordinator.load()
        XCTAssertTrue(coordinator.canManageInvitations)

        let failure = await coordinator.revoke(invitationID: invitation.id)

        XCTAssertEqual(failure, .conflict)
        XCTAssertGreaterThanOrEqual(listRequestCount, 2)
        XCTAssertGreaterThanOrEqual(clubRequestCount, 2)
        XCTAssertEqual(store.clubs.first?.state, .closed)
        XCTAssertEqual(coordinator.club?.state, .closed)
        XCTAssertFalse(coordinator.canManageInvitations)
        XCTAssertEqual(coordinator.phase, .loaded)
    }

    func testConflictConvergenceFailureSuspendsRevokeUntilAuthoritativeClubAndListRecover() async throws {
        let invitation = try makeInvitationFixture(id: contractFixtureUUID(74), status: "open")
        let openClub = makeTestClub(
            state: .open,
            viewerMembership: makeTestMembership(role: "owner")
        )
        let closedClub = makeTestClub(
            state: .closed,
            viewerMembership: makeTestMembership(role: "owner")
        )
        var listCalls = 0
        var clubCalls = 0
        var mutationIDs: [String] = []
        let coordinator = ClubInvitationsCoordinator(
            clubID: openClub.id,
            list: {
                listCalls += 1
                if listCalls == 1 || listCalls == 3 { return [invitation] }
                throw APIClientError.transport(URLError(.timedOut))
            },
            revoke: { _, mutationID in
                mutationIDs.append(mutationID)
                guard mutationIDs.count == 1 else {
                    XCTFail("A suspended conflict must not issue a second POST or UUID.")
                    throw CancellationError()
                }
                throw APIClientError.http(
                    status: 409,
                    code: .known("CLUB_CLOSED"),
                    message: "closed"
                )
            },
            club: {
                clubCalls += 1
                return clubCalls == 1 ? openClub : closedClub
            }
        )

        await coordinator.load()
        XCTAssertTrue(coordinator.canManageInvitations)

        let conflictFailure = await coordinator.revoke(invitationID: invitation.id)
        XCTAssertEqual(conflictFailure, .conflict)
        XCTAssertTrue(coordinator.convergenceSuspended)
        XCTAssertFalse(coordinator.canManageInvitations)
        XCTAssertEqual(listCalls, 2, "The failed convergence list must be the only refresh attempt so far.")
        XCTAssertEqual(clubCalls, 1, "A failed list refresh must not adopt a non-authoritative Club.")

        let suspendedFailure = await coordinator.revoke(invitationID: invitation.id)
        XCTAssertNil(suspendedFailure)
        XCTAssertEqual(mutationIDs.count, 1)

        await coordinator.refresh()
        XCTAssertFalse(coordinator.convergenceSuspended)
        XCTAssertEqual(coordinator.club?.state, .closed)
        XCTAssertFalse(coordinator.canManageInvitations)
        XCTAssertEqual(listCalls, 3)
        XCTAssertEqual(clubCalls, 2)
    }

    func testListStateConflictRefreshesClubAndRetriesTheInvitationListOnce() async throws {
        let closedClub = makeTestClub(
            state: .closed,
            viewerMembership: makeTestMembership(role: "owner")
        )
        var listRequestCount = 0
        var clubRequestCount = 0
        let coordinator = ClubInvitationsCoordinator(
            clubID: closedClub.id,
            list: {
                listRequestCount += 1
                if listRequestCount == 1 {
                    throw APIClientError.http(
                        status: 409,
                        code: .known("CLUB_CLOSED"),
                        message: "closed"
                    )
                }
                return []
            },
            revoke: { _, _ in
                XCTFail("A list conflict must not attempt revoke")
                throw CancellationError()
            },
            club: {
                clubRequestCount += 1
                return closedClub
            }
        )

        await coordinator.load()

        XCTAssertEqual(listRequestCount, 2)
        XCTAssertEqual(clubRequestCount, 2)
        XCTAssertTrue(coordinator.rows.isEmpty)
        XCTAssertEqual(coordinator.phase, .loaded)
        XCTAssertFalse(coordinator.canManageInvitations)
    }

    func testRevocationFenceRejectsGETStartedBeforePOSTAfterReturnedRevoked() async throws {
        let invitation = try makeInvitationFixture(id: contractFixtureUUID(72), status: "open")
        let revoked = try makeInvitationFixture(
            id: invitation.id,
            status: "revoked",
            closedAt: "2026-08-24T01:00:00Z",
            closeReason: "revoked"
        )
        let oldReadStarted = expectation(description: "old invitation GET started")
        let oldReadGate = InvitationAcceptanceGate()
        var listRequestCount = 0
        let coordinator = ClubInvitationsCoordinator(
            clubID: contractFixtureUUID(1),
            list: {
                listRequestCount += 1
                if listRequestCount == 1 { return [invitation] }
                oldReadStarted.fulfill()
                await oldReadGate.wait()
                return [invitation]
            },
            revoke: { _, _ in revoked }
        )

        await coordinator.load()
        let oldRead = Task { await coordinator.refresh() }
        await fulfillment(of: [oldReadStarted], timeout: 1)

        let revoke = Task { await coordinator.revoke(invitationID: invitation.id) }
        let revokeResult = await revoke.value
        XCTAssertNil(revokeResult)
        XCTAssertEqual(coordinator.rows.first?.typedStatus, .revoked)

        await oldReadGate.open()
        await oldRead.value
        XCTAssertEqual(coordinator.rows.first?.typedStatus, .revoked)
        XCTAssertNotEqual(coordinator.phase, .refreshing)
    }

    func testVisibleInitialCancellationBecomesRetryableInsteadOfDeadLoading() async throws {
        var requestCount = 0
        let invitation = try makeInvitationFixture(id: contractFixtureUUID(73), status: "open")
        let coordinator = ClubInvitationsCoordinator(
            clubID: contractFixtureUUID(1),
            list: {
                requestCount += 1
                if requestCount == 1 {
                    throw APIClientError.transport(URLError(.cancelled))
                }
                return [invitation]
            },
            revoke: { _, _ in invitation }
        )

        await coordinator.load()
        XCTAssertEqual(coordinator.phase, .initialFailure)
        XCTAssertFalse(coordinator.isInitialLoading)

        await coordinator.load()
        XCTAssertEqual(coordinator.phase, .loaded)
        XCTAssertEqual(coordinator.rows.map(\.id), [invitation.id])
    }
}
