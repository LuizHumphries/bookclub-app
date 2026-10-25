import Foundation
import XCTest
@testable import Bookclub

extension ReactionsTests {
    func testReactionClubBookGateRequiresMatchingCatalogueEdition() {
        let clubBook = makeTestClubBook(state: "available")

        func personalBook(id: String, source: String = "GOOGLE_BOOKS", externalID: String?) -> APIBook {
            APIBook(
                id: id,
                source: source,
                externalId: externalID,
                title: "A club book",
                subtitle: nil,
                description: nil,
                authors: ["An author"],
                pageCount: 100,
                publisher: "Publisher",
                publishedDate: nil,
                mainCategory: nil,
                categories: [],
                coverImageUrl: nil,
                language: "en",
                averageRating: nil,
                ratingsCount: nil
            )
        }

        XCTAssertTrue(
            reactionClubBookMatchesPersonalEdition(
                clubBook,
                personalBook: personalBook(id: clubBook.book.id, externalID: clubBook.book.externalId)
            )
        )
        XCTAssertTrue(
            reactionClubBookMatchesPersonalEdition(
                clubBook,
                personalBook: personalBook(id: "personal-edition", externalID: clubBook.book.externalId)
            )
        )
        XCTAssertFalse(
            reactionClubBookMatchesPersonalEdition(
                clubBook,
                personalBook: personalBook(id: "other-edition", externalID: "other-external-id")
            )
        )
        XCTAssertFalse(
            reactionClubBookMatchesPersonalEdition(
                clubBook,
                personalBook: personalBook(id: clubBook.book.id, source: "open_library", externalID: clubBook.book.externalId)
            )
        )
        XCTAssertTrue(reactionClubBookMatchesPersonalEdition(clubBook, personalBook: nil))
    }

}
