import Foundation
import XCTest
@testable import Bookclub

extension BookclubTestCase {
    func annotationJSON(id: String = "annotation-1", text: String = "Saved", kind: String? = nil) -> String {
        let kindField = kind.map { #","kind":"\#($0)""# } ?? ""
        return #"{"annotationId":"\#(id)","ownerUserBookId":"book-1","readingRecordId":null,"text":"\#(text)","reaction":null,"visibility":"private","clubBookIds":[],"page":null,"totalPagesSnapshot":null,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"\#(kindField)}"#
    }

    func decodeAnnotation(id: String = "annotation-1", text: String = "Saved", kind: String? = nil) throws -> APIUserBookAnnotation {
        try JSONDecoder().decode(APIUserBookAnnotation.self, from: Data(annotationJSON(id: id, text: text, kind: kind).utf8))
    }

    func makeLibraryEntry(
        id: String,
        status: ReadingStatus?,
        externalID: String? = nil,
        bookID: String? = nil,
        origin: String = "personal",
        notes: [String] = []
    ) -> LibraryBook {
        let book = APIBook(
            id: bookID ?? "book-\(id)", source: "google_books", externalId: externalID ?? id,
            title: "A book", subtitle: nil, description: nil, authors: ["An author"],
            pageCount: 100, publisher: "Publisher", publishedDate: nil,
            mainCategory: nil, categories: [], coverImageUrl: nil,
            language: "en", averageRating: nil, ratingsCount: nil
        )
        let record = status.map { status in
            APIReadingRecord(
                id: "record-\(id)", userBookId: id, status: status, currentPage: status == .completed ? 100 : 12,
                totalPagesSnapshot: 100, startedAt: "2026-08-01T00:00:00Z",
                completedAt: status == .completed ? "2026-08-02T00:00:00Z" : nil,
                updatedAt: "2026-08-02T00:00:00Z", book: book
            )
        }
        return LibraryBook(
            userBook: APIUserBook(
                id: id, origin: origin, rating: nil, notes: notes,
                createdAt: "2026-08-01T00:00:00Z", updatedAt: "2026-08-01T00:00:00Z", book: book
            ),
            record: record
        )
    }

    func makeSearchItem(
        externalID: String,
        bookID: String? = nil,
        authors: [String] = ["An author"]
    ) throws -> BookSearchItem {
        var payload: [String: Any] = [
            "source": "google_books",
            "externalId": externalID,
            "title": "A book",
            "authors": authors,
            "publisher": "Publisher"
        ]
        if let bookID {
            payload["id"] = bookID
        }
        return try JSONDecoder().decode(
            BookSearchItem.self,
            from: try JSONSerialization.data(withJSONObject: payload, options: [])
        )
    }

    func makeBadge(
        id: String,
        family: BadgeFamily,
        threshold: Int? = nil,
        earnedAt: String? = nil,
        seenAt: String? = nil
    ) -> BadgeDefinition {
        BadgeDefinition(
            id: id,
            family: family,
            title: "API (id)",
            description: "API description for (id)",
            threshold: threshold,
            earnedAt: earnedAt,
            seenAt: seenAt
        )
    }
}
