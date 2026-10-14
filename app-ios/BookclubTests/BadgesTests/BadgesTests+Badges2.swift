import Foundation
import XCTest
@testable import Bookclub

extension BadgesTests {
    func testBadgesUnknownDefinitionUsesAPICopyWithoutInventedCriterion() {
        let copy = BookclubCopy(language: .englishUS)

        XCTAssertEqual(copy.badgeTitle(id: "server_future", fallback: "Future from API"), "Future from API")
        XCTAssertEqual(
            copy.badgeDescription(id: "server_future", fallback: "The server description"),
            "The server description"
        )
        XCTAssertNil(copy.badgeCriterion(id: "server_future", threshold: 99))
    }
}
