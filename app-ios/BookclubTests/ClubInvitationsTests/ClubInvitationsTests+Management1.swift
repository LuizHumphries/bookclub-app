import Foundation
import XCTest
@testable import Bookclub

extension ClubInvitationsTests {
    func testInvitationManagementCapabilityFailsClosedOutsideActiveOwnerOrAdmin() {
        XCTAssertTrue(
            ClubAccess.canManageInvitations(
                club: makeTestClub(viewerMembership: makeTestMembership(role: "owner"))
            )
        )
        XCTAssertTrue(
            ClubAccess.canManageInvitations(
                club: makeTestClub(viewerMembership: makeTestMembership(role: "admin"))
            )
        )
        XCTAssertFalse(
            ClubAccess.canManageInvitations(
                club: makeTestClub(viewerMembership: makeTestMembership(role: "member"))
            )
        )
        XCTAssertFalse(
            ClubAccess.canManageInvitations(
                club: makeTestClub(viewerMembership: makeTestMembership(role: "owner", state: "blocked"))
            )
        )
        XCTAssertFalse(ClubAccess.canManageInvitations(club: nil))
    }

    func testInvitationListCoordinatorTreatsBareEmptyArrayAsLoadedEmpty() async {
        let coordinator = ClubInvitationsCoordinator(
            clubID: contractFixtureUUID(1),
            list: { [] },
            revoke: { _, _ in
                XCTFail("An empty list has no invitation to revoke")
                throw CancellationError()
            }
        )

        await coordinator.load()

        XCTAssertEqual(coordinator.phase, .loaded)
        XCTAssertTrue(coordinator.rows.isEmpty)
        XCTAssertNil(coordinator.notice)
    }

    func testInvitationListCoordinatorPreservesEveryKnownAndUnknownStatusWithoutIdentityFields() async throws {
        let statuses = [
            "open", "accepted", "revoked", "capacity_rejected", "creator_blocked", "expired", "future_status"
        ]
        let invitations = try statuses.enumerated().map { index, status in
            try makeInvitationFixture(
                id: contractFixtureUUID(10 + index),
                status: status,
                createdAt: "2026-08-\(String(format: "%02d", index + 1))T00:00:00Z"
            )
        }
        let coordinator = ClubInvitationsCoordinator(
            clubID: contractFixtureUUID(1),
            list: { invitations },
            revoke: { _, _ in
                XCTFail("The status fixture has no revocation assertion")
                throw CancellationError()
            }
        )

        await coordinator.load()

        XCTAssertEqual(
            Set(coordinator.rows.map(\.typedStatus)),
            Set(statuses.map(InvitationStatus.init(rawValue:)))
        )
        for invitation in coordinator.rows {
            let labels = Set(Mirror(reflecting: invitation).children.compactMap(\.label))
            XCTAssertFalse(labels.contains("token"))
            XCTAssertFalse(labels.contains("shareUrl"))
        }
        XCTAssertEqual(coordinator.rows.first?.id, contractFixtureUUID(16))
        XCTAssertEqual(coordinator.rows.last?.id, contractFixtureUUID(10))
    }

    func testInvitationCoordinatorOnlyAllowsExactOpenStatusToRevoke() async throws {
        let invitations = try [
            makeInvitationFixture(id: contractFixtureUUID(21), status: "open"),
            makeInvitationFixture(id: contractFixtureUUID(22), status: "future_status"),
            makeInvitationFixture(id: contractFixtureUUID(23), status: "accepted")
        ]
        var revokeCallCount = 0
        let coordinator = ClubInvitationsCoordinator(
            clubID: contractFixtureUUID(1),
            list: { invitations },
            revoke: { _, _ in
                revokeCallCount += 1
                return invitations[0]
            }
        )

        await coordinator.load()

        let unknownFailure = await coordinator.revoke(invitationID: contractFixtureUUID(22))
        let acceptedFailure = await coordinator.revoke(invitationID: contractFixtureUUID(23))
        XCTAssertNil(unknownFailure)
        XCTAssertNil(acceptedFailure)
        XCTAssertEqual(revokeCallCount, 0)
        XCTAssertNil(coordinator.revokingInvitationID)
    }

    func testInvitationRevokeUsesStableMutationIDAndReplacesOnlyReturnedRow() async throws {
        let newest = try makeInvitationFixture(
            id: contractFixtureUUID(30),
            status: "open",
            createdAt: "2026-08-24T00:00:00Z"
        )
        let older = try makeInvitationFixture(
            id: contractFixtureUUID(31),
            status: "accepted",
            createdAt: "2026-08-23T00:00:00Z"
        )
        let returned = try makeInvitationFixture(
            id: newest.id,
            status: "revoked",
            createdAt: newest.createdAt,
            closedAt: "2026-08-24T01:00:00Z",
            closeReason: "revoked"
        )
        var revokeCallCount = 0
        var mutationIDs: [String] = []
        let coordinator = ClubInvitationsCoordinator(
            clubID: contractFixtureUUID(1),
            list: { [newest, older] },
            revoke: { _, mutationID in
                revokeCallCount += 1
                mutationIDs.append(mutationID)
                if revokeCallCount == 1 {
                    throw APIClientError.transport(URLError(.timedOut))
                }
                return returned
            }
        )

        await coordinator.load()
        let firstFailure = await coordinator.revoke(invitationID: newest.id)
        XCTAssertEqual(firstFailure, .connectivity)
        XCTAssertEqual(coordinator.phase, .revokeFailure(newest.id))
        XCTAssertEqual(coordinator.mutationID(for: newest.id), mutationIDs.first)
        XCTAssertEqual(coordinator.rows.map(\.id), [newest.id, older.id])
        XCTAssertEqual(coordinator.rows.first?.typedStatus, .open)

        let secondFailure = await coordinator.revoke(invitationID: newest.id)
        XCTAssertNil(secondFailure)
        XCTAssertEqual(revokeCallCount, 2)
        XCTAssertEqual(mutationIDs.count, 2)
        XCTAssertEqual(mutationIDs[0], mutationIDs[1])
        XCTAssertEqual(coordinator.rows.map(\.id), [newest.id, older.id])
        XCTAssertEqual(coordinator.rows.first?.typedStatus, .revoked)
        XCTAssertEqual(coordinator.rows[1].typedStatus, .accepted)
        XCTAssertNil(coordinator.mutationID(for: newest.id))

        // Cancellation clears the retry context deterministically and never makes a
        // second transport call by itself.
        coordinator.cancelRevoke(invitationID: newest.id)
        XCTAssertNil(coordinator.revokeFailure)
        XCTAssertEqual(coordinator.phase, .loaded)
        XCTAssertEqual(revokeCallCount, 2)
    }

    func testInvitationRefreshGenerationIgnoresStaleResponse() async throws {
        let oldInvitation = try makeInvitationFixture(
            id: contractFixtureUUID(40),
            status: "open",
            createdAt: "2026-08-23T00:00:00Z"
        )
        let newInvitation = try makeInvitationFixture(
            id: contractFixtureUUID(41),
            status: "open",
            createdAt: "2026-08-24T00:00:00Z"
        )
        let firstStarted = expectation(description: "first invitation list started")
        let secondStarted = expectation(description: "second invitation list started")
        let firstGate = InvitationAcceptanceGate()
        let secondGate = InvitationAcceptanceGate()
        var requestNumber = 0
        let coordinator = ClubInvitationsCoordinator(
            clubID: contractFixtureUUID(1),
            list: {
                requestNumber += 1
                if requestNumber == 1 {
                    firstStarted.fulfill()
                    await firstGate.wait()
                    return [oldInvitation]
                }
                secondStarted.fulfill()
                await secondGate.wait()
                return [newInvitation]
            },
            revoke: { _, _ in
                XCTFail("Refresh fencing does not revoke")
                throw CancellationError()
            }
        )

        let firstLoad = Task { await coordinator.load() }
        await fulfillment(of: [firstStarted], timeout: 1)
        let secondLoad = Task { await coordinator.refresh() }
        await fulfillment(of: [secondStarted], timeout: 1)

        await secondGate.open()
        await secondLoad.value
        XCTAssertEqual(coordinator.rows.map(\.id), [newInvitation.id])
        await firstGate.open()
        await firstLoad.value

        XCTAssertEqual(coordinator.rows.map(\.id), [newInvitation.id])
        XCTAssertEqual(coordinator.phase, .loaded)
    }

    func testInvitationRefreshFailurePreservesRowsAndNeverBecomesEmpty() async throws {
        let invitation = try makeInvitationFixture(id: contractFixtureUUID(50), status: "open")
        var requestNumber = 0
        let coordinator = ClubInvitationsCoordinator(
            clubID: contractFixtureUUID(1),
            list: {
                requestNumber += 1
                if requestNumber == 1 { return [invitation] }
                throw APIClientError.transport(URLError(.notConnectedToInternet))
            },
            revoke: { _, _ in
                XCTFail("Refresh failure does not revoke")
                throw CancellationError()
            }
        )

        await coordinator.load()
        await coordinator.refresh()

        XCTAssertEqual(coordinator.rows.map(\.id), [invitation.id])
        XCTAssertEqual(coordinator.phase, .refreshFailure)
        XCTAssertEqual(coordinator.notice, .refreshFailure)
    }

    func testInvitationListForbiddenPreservesRowsAndUsesAccessLostDismissState() async throws {
        let invitation = try makeInvitationFixture(id: contractFixtureUUID(51), status: "open")
        var requestNumber = 0
        let coordinator = ClubInvitationsCoordinator(
            clubID: contractFixtureUUID(1),
            list: {
                requestNumber += 1
                if requestNumber == 1 { return [invitation] }
                throw APIClientError.http(
                    status: 403,
                    code: .known("FORBIDDEN"),
                    message: "forbidden"
                )
            },
            revoke: { _, _ in
                XCTFail("Forbidden list does not revoke")
                throw CancellationError()
            }
        )

        await coordinator.load()
        await coordinator.refresh()

        XCTAssertEqual(coordinator.rows.map(\.id), [invitation.id])
        XCTAssertEqual(coordinator.phase, .accessLost)
        XCTAssertEqual(coordinator.notice, .lostAccess)
        XCTAssertFalse(BookclubCopy(language: .englishUS).clubInvitationsLostAccess.isEmpty)
    }

    func testInvitationRevokeKeepsActionsDisabledWhileRequestIsInFlight() async throws {
        let invitation = try makeInvitationFixture(id: contractFixtureUUID(52), status: "open")
        let revokeStarted = expectation(description: "revoke started")
        let revokeGate = InvitationAcceptanceGate()
        let returned = try makeInvitationFixture(
            id: invitation.id,
            status: "revoked",
            closedAt: "2026-08-24T01:00:00Z",
            closeReason: "revoked"
        )
        let coordinator = ClubInvitationsCoordinator(
            clubID: contractFixtureUUID(1),
            list: { [invitation] },
            revoke: { _, _ in
                revokeStarted.fulfill()
                await revokeGate.wait()
                return returned
            }
        )

        await coordinator.load()
        let revokeTask = Task { await coordinator.revoke(invitationID: invitation.id) }
        await fulfillment(of: [revokeStarted], timeout: 1)
        XCTAssertTrue(coordinator.isRevoking(invitation.id))
        XCTAssertEqual(coordinator.phase, .revoking(invitation.id))

        await revokeGate.open()
        let revokeFailure = await revokeTask.value
        XCTAssertNil(revokeFailure)
        XCTAssertNil(coordinator.revokingInvitationID)
    }

    func testInvitationRevokeMapsContractRaceCodesAndConverges() async throws {
        let cases: [(String, ClubInvitationRevokeFailure, Int)] = [
            ("INVITATION_NOT_FOUND", .notFound, 404),
            ("INVITATION_EXPIRED", .expired, 409),
            ("INVITATION_REVOKED", .alreadyRevoked, 409),
            ("INVITATION_ALREADY_ACCEPTED", .alreadyAccepted, 409),
            ("CLUB_CLOSED", .conflict, 409),
            ("FORBIDDEN", .forbidden, 403),
            ("IDEMPOTENCY_KEY_REUSED", .idempotency, 409)
        ]

        for (code, expected, status) in cases {
            let invitation = try makeInvitationFixture(id: contractFixtureUUID(60 + cases.firstIndex(where: { $0.0 == code })!), status: "open")
            let coordinator = ClubInvitationsCoordinator(
                clubID: contractFixtureUUID(1),
                list: { [invitation] },
                revoke: { _, _ in
                    throw APIClientError.http(
                        status: status,
                        code: .known(code),
                        message: code
                    )
                }
            )

            await coordinator.load()
            let failure = await coordinator.revoke(invitationID: invitation.id)

            XCTAssertEqual(failure, expected, code)
            if expected == .forbidden {
                XCTAssertEqual(coordinator.phase, .accessLost, code)
            } else if expected == .idempotency {
                XCTAssertEqual(coordinator.phase, .revokeFailure(invitation.id), code)
                XCTAssertNil(coordinator.mutationID(for: invitation.id), code)
            } else {
                XCTAssertEqual(coordinator.phase, .loaded, code)
                XCTAssertEqual(coordinator.notice, notice(for: expected), code)
            }
        }
    }

    func testClosedClubAuthoritativelyDisablesOpenInvitationWithoutPosting() async throws {
        let invitation = try makeInvitationFixture(id: contractFixtureUUID(70), status: "open")
        let closedClub = makeTestClub(
            state: .closed,
            viewerMembership: makeTestMembership(role: "owner")
        )
        var revokeCalls = 0
        let coordinator = ClubInvitationsCoordinator(
            clubID: closedClub.id,
            list: { [invitation] },
            revoke: { _, _ in
                revokeCalls += 1
                return invitation
            },
            club: { closedClub }
        )

        await coordinator.load()

        XCTAssertEqual(coordinator.rows.first?.typedStatus, .open)
        XCTAssertEqual(coordinator.club?.state, .closed)
        XCTAssertFalse(coordinator.canManageInvitations)
        let revokeFailure = await coordinator.revoke(invitationID: invitation.id)
        XCTAssertNil(revokeFailure)
        XCTAssertEqual(revokeCalls, 0, "A contradictory open row must not create a second POST or UUID.")
    }
}
