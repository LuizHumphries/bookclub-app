import Foundation
import XCTest
@testable import Bookclub

extension ClubBooksTests {
    func testClubBookCollectionCompactsOnlyMultiBookShelvesIntoADeck() {
        XCTAssertEqual(ClubBookCollectionPresentation.resolve(bookCount: 0), .empty)
        XCTAssertEqual(ClubBookCollectionPresentation.resolve(bookCount: 1), .single)
        XCTAssertEqual(ClubBookCollectionPresentation.resolve(bookCount: 2), .deck)
        XCTAssertEqual(ClubBookCollectionPresentation.resolve(bookCount: 7), .deck)
    }

    func testClubActivityProjectionKeepsOnlyEachMembersLatestOpenReading() {
        let memberID = contractFixtureUUID(3)
        let older = makeClubReading(
            id: contractFixtureUUID(10),
            membershipID: memberID,
            bookID: contractFixtureUUID(20),
            outcome: nil,
            startedAt: "2026-08-24T00:00:00Z"
        )
        let newer = makeClubReading(
            id: contractFixtureUUID(11),
            membershipID: memberID,
            bookID: contractFixtureUUID(21),
            outcome: nil,
            startedAt: "2026-08-25T00:00:00Z"
        )
        let resolved = makeClubReading(
            id: contractFixtureUUID(12),
            membershipID: contractFixtureUUID(4),
            bookID: contractFixtureUUID(22),
            outcome: "read",
            startedAt: "2026-08-26T00:00:00Z"
        )

        let projection = latestOpenClubReadingsByMembership([older, resolved, newer])

        XCTAssertEqual(projection.count, 1)
        XCTAssertEqual(projection[memberID]?.id, newer.id)
    }

    func testClubActivityProjectionExcludesSuspendedReadings() {
        let activeMemberID = contractFixtureUUID(3)
        let suspendedMemberID = contractFixtureUUID(4)
        let active = makeClubReading(
            id: contractFixtureUUID(10),
            membershipID: activeMemberID,
            outcome: nil
        )
        let suspended = makeClubReading(
            id: contractFixtureUUID(11),
            membershipID: suspendedMemberID,
            outcome: nil,
            lifecycle: "suspended"
        )

        let projection = latestOpenClubReadingsByMembership([active, suspended])

        XCTAssertEqual(Set(projection.keys), [activeMemberID])
        XCTAssertEqual(projection[activeMemberID]?.id, active.id)
    }

    func testClubLeaderboardOffersEveryClubBookAsFilter() {
        let firstBook = makeTestClubBook(id: contractFixtureUUID(20), state: "available")
        let secondBook = makeTestClubBook(id: contractFixtureUUID(21), state: "available")
        let firstMember = makeTestMembership(id: contractFixtureUUID(3), role: "owner")
        let secondMember = makeTestMembership(id: contractFixtureUUID(4), role: "member")
        let blockedMember = makeTestMembership(
            id: contractFixtureUUID(5),
            role: "member",
            state: "blocked"
        )
        let memberships = [firstMember, secondMember, blockedMember]
        let onlyActiveReading = makeClubReading(
            membershipID: firstMember.id,
            bookID: firstBook.id,
            outcome: nil
        )

        let projection = ClubLeaderboardProjection.resolve(
            books: [firstBook, secondBook],
            readings: [onlyActiveReading],
            memberships: memberships,
            scope: nil
        )
        let inactiveBookProjection = ClubLeaderboardProjection.resolve(
            books: [firstBook, secondBook],
            readings: [onlyActiveReading],
            memberships: memberships,
            scope: secondBook.id
        )
        let noActiveReadersProjection = ClubLeaderboardProjection.resolve(
            books: [firstBook, secondBook],
            readings: [],
            memberships: memberships,
            scope: nil
        )

        XCTAssertEqual(projection.scopes.map(\.id), [firstBook.id, secondBook.id])
        XCTAssertTrue(projection.hasActiveReaders)
        XCTAssertEqual(projection.displayedRank(at: 0), 1)
        XCTAssertEqual(inactiveBookProjection.scopes.map(\.id), [firstBook.id, secondBook.id])
        XCTAssertEqual(inactiveBookProjection.rows.map(\.id), [firstMember.id, secondMember.id])
        XCTAssertEqual(inactiveBookProjection.rows.map(\.pages), [0, 0])
        XCTAssertFalse(inactiveBookProjection.hasActiveReaders)
        XCTAssertEqual(
            inactiveBookProjection.rows.indices.map { inactiveBookProjection.displayedRank(at: $0) },
            [0, 0]
        )
        XCTAssertEqual(noActiveReadersProjection.scopes.map(\.id), [firstBook.id, secondBook.id])
        XCTAssertEqual(noActiveReadersProjection.rows.map(\.id), [firstMember.id, secondMember.id])
        XCTAssertEqual(noActiveReadersProjection.rows.map(\.pages), [0, 0])
        XCTAssertFalse(noActiveReadersProjection.hasActiveReaders)
        XCTAssertEqual(
            noActiveReadersProjection.rows.indices.map { noActiveReadersProjection.displayedRank(at: $0) },
            [0, 0]
        )
    }

    func testClubBookPolicyTravelsFromListResultIntoSnapshot() throws {
        let result = try JSONDecoder().decode(
            APIClubBooksResponse.self,
            from: Data(#"{"clubBooks":[],"policy":{"maxAvailableClubBooks":7,"availableClubBooks":3}}"#.utf8)
        )
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: makeTestMembership(role: "owner")),
            memberships: [makeTestMembership(role: "owner")],
            membershipPolicy: nil,
            clubBookPolicy: result.policy,
            books: result.clubBooks,
            readings: []
        )

        XCTAssertEqual(snapshot.clubBookPolicy?.maxAvailableClubBooks, 7)
        XCTAssertEqual(snapshot.clubBookPolicy?.availableClubBooks, 3)
    }

    func testClubBookPolicyRecognizesOnlyACompleteFullCapacity() {
        XCTAssertTrue(
            ClubBookPolicy(maxAvailableClubBooks: 4, availableClubBooks: 4).isAtCapacity
        )
        XCTAssertTrue(
            ClubBookPolicy(maxAvailableClubBooks: 4, availableClubBooks: 5).isAtCapacity
        )
        XCTAssertFalse(
            ClubBookPolicy(maxAvailableClubBooks: 4, availableClubBooks: 3).isAtCapacity
        )
        XCTAssertFalse(
            ClubBookPolicy(maxAvailableClubBooks: nil, availableClubBooks: 4).isAtCapacity
        )
    }

    func testClubBooksResultFetchesEveryPageAndRetainsCapacityPolicy() async throws {
        let authService = try makeAuthService()
        try authService.apiClient.tokenStore.save("session-token-club-books-pages")
        let service = ClubService(client: authService.apiClient)
        let clubID = contractFixtureUUID(1)
        let firstBookID = contractFixtureUUID(20)
        let secondBookID = contractFixtureUUID(21)
        let firstBook = Self.clubBookJSON(id: firstBookID, clubID: clubID)
        let secondBook = Self.clubBookJSON(id: secondBookID, clubID: clubID)
        var requestCount = 0

        MockURLProtocol.requestHandler = { request in
            requestCount += 1
            XCTAssertEqual(request.url?.path, "/v1/clubs/\(clubID)/club-books")
            XCTAssertEqual(request.url?.query, "page=\(requestCount)&limit=100")
            let body: Data
            if requestCount == 1 {
                body = Data(#"{"page":1,"limit":100,"hasNextPage":true,"clubBooks":[\#(String(decoding: firstBook, as: UTF8.self))],"policy":{"maxAvailableClubBooks":7,"availableClubBooks":5}}"#.utf8)
            } else {
                body = Data(#"{"page":2,"limit":100,"hasNextPage":false,"clubBooks":[\#(String(decoding: secondBook, as: UTF8.self))],"policy":{"maxAvailableClubBooks":7,"availableClubBooks":5}}"#.utf8)
            }
            return (try Self.emptyResponse(for: request, status: 200), body)
        }
        defer { MockURLProtocol.requestHandler = nil }

        let result = try await service.clubBooksResult(clubID: clubID)

        XCTAssertEqual(result.clubBooks.map(\.id), [firstBookID, secondBookID])
        XCTAssertEqual(result.policy?.maxAvailableClubBooks, 7)
        XCTAssertEqual(result.policy?.availableClubBooks, 5)
    }

    func testClubSummaryPublishesEveryViewerBookConnectionNotOnlyHomeFocus() {
        let viewer = makeTestMembership(role: "member")
        let current = makeTestClubBook(id: contractFixtureUUID(20), state: "available")
        let paused = makeTestClubBook(id: contractFixtureUUID(21), state: "available")
        let resolved = makeTestClubBook(id: contractFixtureUUID(22), state: "archived")
        let withdrawn = makeTestClubBook(id: contractFixtureUUID(23), state: "archived")
        let pending = makeTestClubBook(id: contractFixtureUUID(24), state: "available")
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: viewer),
            memberships: [viewer],
            membershipPolicy: nil,
            books: [current, paused, resolved, withdrawn, pending],
            readings: [
                makeClubReading(
                    id: contractFixtureUUID(30),
                    membershipID: viewer.id,
                    bookID: current.id,
                    outcome: nil
                ),
                // The Club wire cannot expose a private ReadingRecord's paused status, so
                // this remains an open ClubReading even though it is no longer Home focus.
                makeClubReading(
                    id: contractFixtureUUID(31),
                    membershipID: viewer.id,
                    bookID: paused.id,
                    outcome: nil
                ),
                makeClubReading(
                    id: contractFixtureUUID(32),
                    membershipID: viewer.id,
                    bookID: resolved.id,
                    outcome: "read"
                ),
                makeClubReading(
                    id: contractFixtureUUID(33),
                    membershipID: viewer.id,
                    bookID: withdrawn.id,
                    outcome: "withdrawn"
                ),
                makeClubReading(
                    id: contractFixtureUUID(34),
                    membershipID: viewer.id,
                    bookID: pending.id,
                    outcome: nil,
                    lifecycle: "pending"
                )
            ]
        )

        let connections = Dictionary(
            uniqueKeysWithValues: snapshot.summary.bookConnections.map {
                ($0.bookID, $0.hasViewerReading)
            }
        )
        XCTAssertEqual(connections[current.book.id], true)
        XCTAssertEqual(connections[paused.book.id], true)
        XCTAssertEqual(connections[resolved.book.id], true)
        XCTAssertEqual(connections[withdrawn.book.id], false)
        XCTAssertEqual(connections[pending.book.id], false)
    }
}
