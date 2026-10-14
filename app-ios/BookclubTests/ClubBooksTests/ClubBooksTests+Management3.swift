import Foundation
import XCTest
@testable import Bookclub

extension ClubBooksTests {
    func testInUseResolutionSurvivesRefreshFailureAndRetryOffersArchiveOnly() async {
        let owner = makeTestMembership(role: "owner")
        let book = makeTestClubBook(state: "available")
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: owner),
            memberships: [owner],
            membershipPolicy: nil,
            books: [book],
            readings: [makeClubReading(bookID: book.id, outcome: nil)]
        )
        var refreshCount = 0
        var deleteCount = 0
        let coordinator = ClubBookManagementCoordinator(
            snapshot: snapshot,
            clubBookID: book.id,
            archive: { _, _, _ in self.makeTestClubBook(id: book.id, state: "archived") },
            unarchive: { _, _, _ in book },
            delete: { _, _, _ in
                deleteCount += 1
                throw APIClientError.http(
                    status: 409,
                    code: APIErrorCode(rawValue: "CLUB_BOOK_IN_USE"),
                    message: "in use"
                )
            },
            refresh: {
                refreshCount += 1
                if refreshCount == 1 { throw URLError(.timedOut) }
                return snapshot
            },
            idProvider: { "in-use-refresh-id" }
        )

        XCTAssertTrue(coordinator.requestDeleteConfirmation())
        await coordinator.confirm()
        XCTAssertEqual(deleteCount, 1)
        XCTAssertEqual(coordinator.failure, .refresh)
        XCTAssertEqual(coordinator.resolutionFailure, .inUse)
        XCTAssertEqual(coordinator.retryTarget, .refresh)

        await coordinator.retry()
        XCTAssertEqual(coordinator.failure, .inUse)
        XCTAssertEqual(coordinator.resolutionFailure, .inUse)
        XCTAssertTrue(coordinator.canOfferArchiveAlternative)
        XCTAssertEqual(deleteCount, 1)
        XCTAssertEqual(coordinator.currentBook?.id, book.id)
    }
}
