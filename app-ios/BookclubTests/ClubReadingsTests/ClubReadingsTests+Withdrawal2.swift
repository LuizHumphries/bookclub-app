import Foundation
import XCTest
@testable import Bookclub

extension ClubReadingsTests {
    func testWithdrawalConflictRefreshesAndDoesNotRetryMutation() async {
        let viewer = makeTestMembership(role: "member")
        let active = makeClubReading(
            membershipID: viewer.id,
            bookID: contractFixtureUUID(20),
            outcome: nil
        )
        let terminal = makeClubReading(
            id: active.id,
            membershipID: active.clubMembershipId,
            bookID: active.clubBookId,
            outcome: "abandoned"
        )
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: viewer),
            memberships: [viewer], membershipPolicy: nil, books: [], readings: [active]
        )
        var postCount = 0
        let coordinator = ClubReadingWithdrawalCoordinator(
            snapshot: snapshot,
            clubBookID: active.clubBookId,
            withdraw: { _, _, _ in
                postCount += 1
                throw APIClientError.http(
                    status: 409,
                    code: APIErrorCode(rawValue: "CLUB_READING_NOT_ACTIVE"),
                    message: "resolved"
                )
            },
            refresh: {
                snapshot.replacingClubReading(terminal, matching: active)!
            },
            reloadLibrary: { true },
            refreshShared: { true },
            idProvider: { "withdraw-conflict" }
        )

        XCTAssertTrue(coordinator.requestConfirmation())
        await coordinator.confirm()
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(coordinator.phase, .deterministicFailure)
        XCTAssertEqual(coordinator.retryTarget, .none)
        XCTAssertEqual(coordinator.snapshot.readings.first?.outcome, "abandoned")
        await coordinator.retry()
        XCTAssertEqual(postCount, 1)
    }
}
