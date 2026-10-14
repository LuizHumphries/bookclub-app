import Foundation
import XCTest
@testable import Bookclub

extension NotesTests {
    func testSummaryNotesRequireDetailAndSurviveLibraryReload() async throws {
        let service = try makeAuthService()
        var payload = try XCTUnwrap(JSONSerialization.jsonObject(
            with: Self.userBookResponseData(externalID: "summary")
        ) as? [String: Any])
        payload.removeValue(forKey: "notes")
        let summaryData = try JSONSerialization.data(withJSONObject: payload)
        let summary = try JSONDecoder().decode(APIUserBook.self, from: summaryData)
        XCTAssertNil(summary.notes)
        let pageData = try JSONSerialization.data(withJSONObject: [
            "items": [try JSONSerialization.jsonObject(with: summaryData)],
            "page": 1, "hasNextPage": false
        ])
        let annotationPageData = Data(#"{"items":[{"annotationId":"annotation-summary","ownerUserBookId":"user-book-summary","readingRecordId":null,"text":"Saved before this device opened the book","reaction":null,"visibility":"private","clubBookIds":[],"page":null,"totalPagesSnapshot":null,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"}],"page":1,"hasNextPage":false}"#.utf8)
        let store = LibraryStore(service: UserBookService(client: service.apiClient), books: [
            LibraryBook(userBook: summary, record: nil)
        ])
        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "GET", "Unknown notes must never be submitted")
            let data: Data
            switch request.url?.path {
            case "/v1/user-books/user-book-summary/annotations": data = annotationPageData
            case "/v1/user-books": data = pageData
            case "/v1/reading-records": data = Data(#"{"items":[],"page":1,"hasNextPage":false}"#.utf8)
            default: throw URLError(.badURL)
            }
            return (try Self.emptyResponse(for: request, status: 200), data)
        }
        defer { MockURLProtocol.requestHandler = nil }
        do {
            _ = try await store.setNotes(["Would erase existing notes"], for: summary.id)
            XCTFail("Editing an unloaded note array must fail")
        } catch BookNoteDeletionError.unavailable { }
        try await store.loadBookDetails(id: summary.id)
        XCTAssertEqual(store.book(id: summary.id)?.notes, ["Saved before this device opened the book"])
        let reloaded = await store.reload()
        XCTAssertTrue(reloaded)
        XCTAssertEqual(store.book(id: summary.id)?.notes, ["Saved before this device opened the book"])
        XCTAssertEqual(store.book(id: summary.id)?.notesLoaded, true)
    }

    func testAnnotationPatchOmitsUnchangedFieldsAndEncodesNullClears() async throws {
        let authService = try makeAuthService()
        let service = UserBookService(client: authService.apiClient)
        var requestCount = 0
        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "PATCH")
            requestCount += 1
            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let payload = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
            if requestCount == 1 {
                XCTAssertNil(payload["text"])
                XCTAssertTrue(payload.keys.contains("reaction"))
                XCTAssertTrue(payload["reaction"] is NSNull)
            } else {
                XCTAssertEqual(payload["text"] as? String, "Keep this commentary")
                XCTAssertNil(payload["reaction"])
            }
            return (
                try Self.emptyResponse(for: request, status: 200),
                Data(#"{"annotationId":"annotation-1","ownerUserBookId":"book-1","readingRecordId":null,"text":"Keep this commentary","reaction":null,"visibility":"private","clubBookIds":[],"page":0,"totalPagesSnapshot":100,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"}"#.utf8)
            )
        }
        defer { MockURLProtocol.requestHandler = nil }

        _ = try await service.updateAnnotation(
            userBookId: "book-1",
            annotationID: "annotation-1",
            reaction: .null,
            mutationID: "clear-reaction"
        )
        _ = try await service.updateAnnotation(
            userBookId: "book-1",
            annotationID: "annotation-1",
            text: .value("Keep this commentary"),
            mutationID: "text-only"
        )
        XCTAssertEqual(requestCount, 2)
    }
}
