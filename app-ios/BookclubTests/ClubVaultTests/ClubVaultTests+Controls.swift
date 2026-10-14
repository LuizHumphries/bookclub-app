import Foundation
import XCTest
@testable import Bookclub

extension ClubVaultTests {
    func testClubVaultPersonalControlsUseContextualNoteAudienceAndSafeFallback() {
        let eligible = [
            ClubBookAudienceOption(clubID: "club-a", clubName: "Readers", clubBookID: "club-book-a", bookID: "book-1")
        ]

        XCTAssertEqual(
            clubVaultDefaultNoteAudience(options: eligible, currentClubBookID: "club-book-a"),
            .selectedClubs(["club-book-a"])
        )
        XCTAssertEqual(
            clubVaultDefaultNoteAudience(options: eligible, currentClubBookID: "club-book-closed"),
            .allClubs
        )
        XCTAssertEqual(
            clubVaultDefaultNoteAudience(options: [], currentClubBookID: "club-book-a"),
            .allClubs
        )
    }
}
