import Foundation
import XCTest
@testable import Bookclub

extension ReactionsTests {
    func testReactionKindMapsKnownValuesAndKeepsUnknownReadable() throws {
        XCTAssertEqual(ReactionKind(rawValue: "excited"), .excited)
        XCTAssertEqual(ReactionKind(rawValue: "future_reaction").rawValue, "future_reaction")
        XCTAssertEqual(ReactionKind(rawValue: "future_reaction").symbolName, "quote.bubble")

        let encoded = try JSONEncoder().encode(ReactionKind.surprised)
        XCTAssertEqual(String(decoding: encoded, as: UTF8.self), "\"surprised\"")
        XCTAssertEqual(try JSONDecoder().decode(ReactionKind.self, from: Data("\"future_reaction\"".utf8)).rawValue, "future_reaction")
    }

    func testFirstReactionCelebrationRequiresLoadedPersonalFeedsAndIsOneShot() {
        XCTAssertTrue(
            shouldCelebrateFirstReaction(
                hasPersonalBook: true,
                ownerAnnotationsLoaded: true,
                ownerPageReactionsLoaded: true,
                hasExistingReaction: false,
                alreadyCelebrated: false
            )
        )
        XCTAssertFalse(
            shouldCelebrateFirstReaction(
                hasPersonalBook: true,
                ownerAnnotationsLoaded: true,
                ownerPageReactionsLoaded: true,
                hasExistingReaction: true,
                alreadyCelebrated: false
            )
        )
        XCTAssertFalse(
            shouldCelebrateFirstReaction(
                hasPersonalBook: false,
                ownerAnnotationsLoaded: true,
                ownerPageReactionsLoaded: true,
                hasExistingReaction: false,
                alreadyCelebrated: false
            )
        )
        XCTAssertFalse(
            shouldCelebrateFirstReaction(
                hasPersonalBook: true,
                ownerAnnotationsLoaded: true,
                ownerPageReactionsLoaded: false,
                hasExistingReaction: false,
                alreadyCelebrated: false
            )
        )
        XCTAssertFalse(
            shouldCelebrateFirstReaction(
                hasPersonalBook: true,
                ownerAnnotationsLoaded: true,
                ownerPageReactionsLoaded: true,
                hasExistingReaction: false,
                alreadyCelebrated: true
            )
        )
    }

    func testReactionsRouteRequiresOnlyTheIdentifiersForItsInitialScope() {
        XCTAssertTrue(ReactionsRoute(userBookID: "user-book", initialScope: .yours).isValid)
        XCTAssertTrue(ReactionsRoute(clubID: "club", clubBookID: "club-book", initialScope: .club).isValid)
        XCTAssertTrue(ReactionsRoute(userBookID: "user-book", clubID: "club", clubBookID: "club-book", initialScope: .club).isValid)
        XCTAssertFalse(ReactionsRoute(initialScope: .yours).isValid)
        XCTAssertFalse(ReactionsRoute(clubID: "club", initialScope: .club).isValid)
    }
}
