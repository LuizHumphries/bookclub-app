import Foundation
import XCTest
@testable import Bookclub

extension ClubReadingsTests {
    func testClubReadingHistoryIsLimitedToOwnerAndAdmin() {
        XCTAssertTrue(ClubAccess.canViewReadingHistory(role: "owner"))
        XCTAssertTrue(ClubAccess.canViewReadingHistory(role: "admin"))
        XCTAssertFalse(ClubAccess.canViewReadingHistory(role: "member"))
        XCTAssertFalse(ClubAccess.canViewReadingHistory(role: nil))
    }

    func testClubReadingOutcomesKeepNilActiveAndUnknownTerminal() {
        XCTAssertNil(makeClubReading(outcome: nil).typedOutcome)
        XCTAssertEqual(makeClubReading(outcome: "read").typedOutcome, .read)
        XCTAssertEqual(makeClubReading(outcome: "abandoned").typedOutcome, .abandoned)
        XCTAssertEqual(makeClubReading(outcome: "withdrawn").typedOutcome, .withdrawn)
        XCTAssertEqual(
            makeClubReading(outcome: "future_terminal").typedOutcome,
            .unknown("future_terminal")
        )
    }

    func testClubSnapshotSelectsOnlyViewerActiveReadingForRequestedBook() {
        let viewer = makeTestMembership(role: "member")
        let other = APIClubMembership(
            id: contractFixtureUUID(4),
            role: "member",
            state: "active",
            joinedAt: nil,
            blockedAt: nil,
            createdAt: "2026-08-24T00:00:00Z",
            updatedAt: "2026-08-24T00:00:00Z",
            user: nil,
            availableActions: nil
        )
        let active = makeClubReading(
            id: contractFixtureUUID(10),
            membershipID: viewer.id,
            bookID: contractFixtureUUID(20),
            outcome: nil
        )
        let readings = [
            active,
            makeClubReading(
                id: contractFixtureUUID(11),
                membershipID: other.id,
                bookID: active.clubBookId,
                outcome: nil
            ),
            makeClubReading(
                id: contractFixtureUUID(12),
                membershipID: viewer.id,
                bookID: active.clubBookId,
                outcome: "withdrawn"
            ),
            makeClubReading(
                id: contractFixtureUUID(13),
                membershipID: viewer.id,
                bookID: active.clubBookId,
                outcome: "future_terminal"
            )
        ]
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: viewer),
            memberships: [viewer, other],
            membershipPolicy: nil,
            books: [],
            readings: readings
        )

        XCTAssertEqual(
            snapshot.viewerActiveReading(for: active.clubBookId)?.id,
            active.id
        )
        XCTAssertNil(snapshot.viewerActiveReading(for: contractFixtureUUID(21)))
        XCTAssertNil(
            ClubSnapshot(
                club: makeTestClub(state: .closed, viewerMembership: viewer),
                memberships: [viewer], membershipPolicy: nil, books: [], readings: [active]
            ).viewerActiveReading(for: active.clubBookId)
        )
        let blocked = makeTestMembership(role: "member", state: "blocked")
        XCTAssertNil(
            ClubSnapshot(
                club: makeTestClub(viewerMembership: blocked),
                memberships: [blocked], membershipPolicy: nil, books: [], readings: [active]
            ).viewerActiveReading(for: active.clubBookId)
        )

        let viewerActive = makeTestMembership(role: "member", state: "active")
        let rosterBlocked = makeTestMembership(role: "member", state: "blocked")
        XCTAssertNil(
            ClubSnapshot(
                club: makeTestClub(viewerMembership: viewerActive),
                memberships: [rosterBlocked], membershipPolicy: nil, books: [], readings: [active]
            ).viewerActiveReading(for: active.clubBookId),
            "A blocked roster projection must not be overridden by an active viewer projection."
        )

        let viewerBlocked = makeTestMembership(role: "member", state: "blocked")
        let rosterActive = makeTestMembership(role: "member", state: "active")
        XCTAssertNil(
            ClubSnapshot(
                club: makeTestClub(viewerMembership: viewerBlocked),
                memberships: [rosterActive], membershipPolicy: nil, books: [], readings: [active]
            ).viewerActiveReading(for: active.clubBookId),
            "A blocked viewer projection must not be overridden by an active roster projection."
        )

        XCTAssertNil(
            ClubSnapshot(
                club: makeTestClub(viewerMembership: viewer),
                memberships: [], membershipPolicy: nil, books: [], readings: [active]
            ).viewerActiveReading(for: active.clubBookId),
            "A missing roster must never authorize ClubReading withdrawal."
        )

        XCTAssertNil(
            ClubSnapshot(
                club: makeTestClub(viewerMembership: viewer),
                memberships: [viewer, viewer], membershipPolicy: nil, books: [], readings: [active]
            ).viewerActiveReading(for: active.clubBookId),
            "A duplicate roster projection must fail closed for withdrawal."
        )

        let roleMismatch = makeTestMembership(id: viewer.id, role: "admin")
        XCTAssertNil(
            ClubSnapshot(
                club: makeTestClub(viewerMembership: viewer),
                memberships: [roleMismatch], membershipPolicy: nil, books: [], readings: [active]
            ).viewerActiveReading(for: active.clubBookId),
            "A viewer/roster role mismatch must never authorize ClubReading withdrawal."
        )

        let unknownRole = makeTestMembership(id: viewer.id, role: "future_role")
        XCTAssertNil(
            ClubSnapshot(
                club: makeTestClub(viewerMembership: viewer),
                memberships: [unknownRole], membershipPolicy: nil, books: [], readings: [active]
            ).viewerActiveReading(for: active.clubBookId),
            "An unknown roster role must fail closed for ClubReading withdrawal."
        )
    }

    func testClubSnapshotReplacementRequiresMatchingReadingMemberAndBook() {
        let viewer = makeTestMembership(role: "member")
        let active = makeClubReading(
            membershipID: viewer.id,
            bookID: contractFixtureUUID(20),
            outcome: nil
        )
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: viewer),
            memberships: [viewer], membershipPolicy: nil, books: [], readings: [active]
        )
        let withdrawn = makeClubReading(
            id: active.id,
            membershipID: active.clubMembershipId,
            bookID: active.clubBookId,
            outcome: "withdrawn"
        )

        let replaced = snapshot.replacingClubReading(withdrawn, matching: active)
        XCTAssertEqual(replaced?.readings.first?.outcome, "withdrawn")

        let wrongBook = makeClubReading(
            id: active.id,
            membershipID: active.clubMembershipId,
            bookID: contractFixtureUUID(22),
            outcome: "withdrawn"
        )
        XCTAssertNil(snapshot.replacingClubReading(wrongBook, matching: active))
    }

    func testWithdrawReadingPostsExactContractAndValidatesReturnedIdentity() async throws {
        let authService = try makeAuthService()
        try authService.apiClient.tokenStore.save("session-token-withdraw")
        let service = ClubService(client: authService.apiClient)
        let viewer = makeTestMembership(role: "member")
        let clubID = contractFixtureUUID(1)
        let reading = makeClubReading(
            id: contractFixtureUUID(10),
            membershipID: viewer.id,
            bookID: contractFixtureUUID(20),
            outcome: nil
        )
        service.store(
            ClubSnapshot(
                club: makeTestClub(id: clubID, viewerMembership: viewer),
                memberships: [viewer], membershipPolicy: nil, books: [], readings: [reading]
            )
        )
        let mutationID = "withdraw-mutation-1"
        defer { MockURLProtocol.requestHandler = nil }
        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(
                request.url?.path,
                "/v1/clubs/\(clubID)/readings/\(reading.id)/withdraw"
            )
            XCTAssertEqual(request.value(forHTTPHeaderField: "Accept"), "application/json")
            XCTAssertEqual(request.value(forHTTPHeaderField: "Content-Type"), "application/json")
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-withdraw"
            )
            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let object = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
            XCTAssertEqual(Set(object.keys), Set(["clientMutationId"]))
            XCTAssertEqual(object["clientMutationId"] as? String, mutationID)
            let response = try self.jsonData([
                "id": reading.id,
                "clubMembershipId": reading.clubMembershipId,
                "clubBookId": reading.clubBookId,
                "outcome": "withdrawn"
            ])
            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: nil
                )),
                response
            )
        }

        let returned = try await service.withdrawReading(
            clubID: clubID,
            readingID: reading.id,
            mutationID: mutationID
        )
        XCTAssertEqual(returned.id, reading.id)
        XCTAssertEqual(returned.clubMembershipId, reading.clubMembershipId)
        XCTAssertEqual(returned.clubBookId, reading.clubBookId)
        XCTAssertEqual(returned.typedOutcome, .withdrawn)
    }

    func testClubReadingWithdrawalCancelSendsNoRequestAndRetryReusesMutationID() async {
        let viewer = makeTestMembership(role: "member")
        let active = makeClubReading(
            membershipID: viewer.id,
            bookID: contractFixtureUUID(20),
            outcome: nil
        )
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: viewer),
            memberships: [viewer], membershipPolicy: nil, books: [], readings: [active]
        )

        var requestCount = 0
        var mutationIDs: [String] = []
        let coordinator = ClubReadingWithdrawalCoordinator(
            snapshot: snapshot,
            clubBookID: active.clubBookId,
            withdraw: { _, _, mutationID in
                requestCount += 1
                mutationIDs.append(mutationID)
                if requestCount == 1 {
                    throw APIClientError.transport(URLError(.timedOut))
                }
                return self.makeClubReading(
                    id: active.id,
                    membershipID: active.clubMembershipId,
                    bookID: active.clubBookId,
                    outcome: "withdrawn"
                )
            },
            refresh: {
                snapshot.replacingClubReading(
                    self.makeClubReading(
                        id: active.id,
                        membershipID: active.clubMembershipId,
                        bookID: active.clubBookId,
                        outcome: "withdrawn"
                    ),
                    matching: active
                )!
            },
            reloadLibrary: { true },
            refreshShared: { true },
            idProvider: { "withdraw-intent-1" }
        )

        XCTAssertTrue(coordinator.requestConfirmation())
        coordinator.cancel()
        XCTAssertEqual(requestCount, 0)

        XCTAssertTrue(coordinator.requestConfirmation())
        await coordinator.confirm()
        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.retryTarget, .mutation)
        XCTAssertTrue(coordinator.requiresExplicitResolution)
        XCTAssertFalse(coordinator.canDismiss)
        XCTAssertEqual(coordinator.pendingMutationID, "withdraw-intent-1")
        // Interactive dismissal is disabled in the Sheet while this ambiguous intent
        // is pending. The only valid resolutions are retry with this ID or explicit
        // cancellation by the reader.
        await coordinator.retry()
        XCTAssertEqual(mutationIDs, ["withdraw-intent-1", "withdraw-intent-1"])
        XCTAssertEqual(coordinator.phase, .succeeded)
    }

    func testWithdrawalStaleRefreshCannotRestoreActiveOutcome() async {
        let viewer = makeTestMembership(role: "member")
        let active = makeClubReading(
            membershipID: viewer.id,
            bookID: contractFixtureUUID(20),
            outcome: nil
        )
        let withdrawn = makeClubReading(
            id: active.id,
            membershipID: active.clubMembershipId,
            bookID: active.clubBookId,
            outcome: "withdrawn"
        )
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: viewer),
            memberships: [viewer], membershipPolicy: nil, books: [], readings: [active]
        )
        var installed: [ClubSnapshot] = []
        let coordinator = ClubReadingWithdrawalCoordinator(
            snapshot: snapshot,
            clubBookID: active.clubBookId,
            withdraw: { _, _, _ in withdrawn },
            refresh: { snapshot },
            installSnapshot: { installed.append($0) },
            reloadLibrary: { true },
            refreshShared: { true },
            idProvider: { "withdraw-intent-stale" }
        )

        XCTAssertTrue(coordinator.requestConfirmation())
        await coordinator.confirm()

        XCTAssertEqual(coordinator.phase, .succeeded)
        XCTAssertEqual(coordinator.snapshot.readings.first?.outcome, "withdrawn")
        XCTAssertEqual(installed.last?.readings.first?.outcome, "withdrawn")
    }
}
