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

    func testCreateReactionEncodesContractFieldsAndWholeBookCanOmitRecord() async throws {
        let authService = try makeAuthService()
        let service = UserBookService(client: authService.apiClient)
        var requestPayload: [String: Any]?
        MockURLProtocol.requestHandler = { request in
            requestPayload = try JSONSerialization.jsonObject(
                with: XCTUnwrap(MockURLProtocol.bodyData(for: request))
            ) as? [String: Any]
            return (
                try Self.emptyResponse(for: request, status: 200),
                Data(#"{"annotationId":"reaction-1","ownerUserBookId":"book-1","readingRecordId":null,"text":"A warm moment","reaction":"moved","visibility":"private","clubBookIds":[],"page":null,"totalPagesSnapshot":null,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"}"#.utf8)
            )
        }
        defer { MockURLProtocol.requestHandler = nil }

        _ = try await service.createReaction(
            userBookId: "book-1",
            reaction: "moved",
            commentary: "  A warm moment  ",
            mutationID: "00000000-0000-0000-0000-000000000001"
        )

        let payload = try XCTUnwrap(requestPayload)
        XCTAssertEqual(payload["text"] as? String, "A warm moment")
        XCTAssertEqual(payload["reaction"] as? String, "moved")
        XCTAssertEqual(payload["visibility"] as? String, "private")
        XCTAssertEqual(payload["clubBookIds"] as? [String], [])
        XCTAssertNil(payload["page"])
        XCTAssertNil(payload["readingRecordId"])
        XCTAssertEqual(payload["clientMutationId"] as? String, "00000000-0000-0000-0000-000000000001")
    }

    func testCreateReactionRejectsEmptyOrOversizedCommentaryBeforeTransport() async throws {
        let authService = try makeAuthService()
        let service = UserBookService(client: authService.apiClient)
        var requestCount = 0
        MockURLProtocol.requestHandler = { _ in
            requestCount += 1
            throw URLError(.cannotConnectToHost)
        }
        defer { MockURLProtocol.requestHandler = nil }

        do {
            _ = try await service.createReaction(
                userBookId: "book-1",
                reaction: "moved",
                commentary: String(repeating: "x", count: 2_001),
                mutationID: "00000000-0000-0000-0000-000000000002"
            )
            XCTFail("Expected oversized commentary to fail validation")
        } catch UserBookAnnotationServiceError.invalidContent { }

        XCTAssertEqual(requestCount, 0)

        do {
            _ = try await service.createReaction(
                userBookId: "book-1",
                reaction: "moved",
                commentary: String(repeating: "👩‍👩‍👧‍👦", count: 300),
                mutationID: "00000000-0000-0000-0000-000000000003"
            )
            XCTFail("Expected scalar-count oversized commentary to fail validation")
        } catch UserBookAnnotationServiceError.invalidContent { }

        XCTAssertEqual(requestCount, 0)
    }

    func testReactionAudienceMutationReusesOnlyAmbiguousMutationIDs() async throws {
        let authService = try makeAuthService(tokenStore: InMemoryTokenStore())
        var entry = makeLibraryEntry(id: "reaction-book", status: .reading)
        entry.userBook.annotations = [
            makeReactionAnnotation(
                id: "reaction-1",
                reaction: "moved",
                page: 4,
                createdAt: "2026-09-01T00:00:00Z",
                text: "Keep this commentary"
            )
        ]
        let store = LibraryStore(
            service: UserBookService(client: authService.apiClient),
            books: [entry]
        )
        let responseBody = Data(#"{"annotationId":"reaction-1","ownerUserBookId":"reaction-book","readingRecordId":null,"text":"Keep this commentary","reaction":"moved","visibility":"all_clubs","clubBookIds":[],"page":4,"totalPagesSnapshot":100,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"}"#.utf8)
        var mutationIDs: [String] = []
        MockURLProtocol.requestHandler = { request in
            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let payload = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
            mutationIDs.append(try XCTUnwrap(payload["clientMutationId"] as? String))
            if mutationIDs.count == 1 {
                throw URLError(.timedOut)
            }
            return (try Self.emptyResponse(for: request, status: 200), responseBody)
        }
        defer { MockURLProtocol.requestHandler = nil }

        do {
            _ = try await store.updateNoteAudience(.allClubs, annotationID: "reaction-1", for: entry.id)
            XCTFail("Expected the response-less transport failure")
        } catch { }
        _ = try await store.updateNoteAudience(.allClubs, annotationID: "reaction-1", for: entry.id)
        XCTAssertEqual(mutationIDs.count, 2)
        XCTAssertEqual(mutationIDs[0], mutationIDs[1])

        mutationIDs.removeAll()
        MockURLProtocol.requestHandler = { request in
            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let payload = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
            mutationIDs.append(try XCTUnwrap(payload["clientMutationId"] as? String))
            if mutationIDs.count == 1 {
                return (
                    try Self.emptyResponse(for: request, status: 422),
                    Data(#"{"code":"INVALID_BODY","message":"Rejected"}"#.utf8)
                )
            }
            return (
                try Self.emptyResponse(for: request, status: 200),
                Data(#"{"annotationId":"reaction-1","ownerUserBookId":"reaction-book","readingRecordId":null,"text":"Keep this commentary","reaction":"moved","visibility":"private","clubBookIds":[],"page":4,"totalPagesSnapshot":100,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"}"#.utf8)
            )
        }
        do {
            _ = try await store.updateNoteAudience(.private, annotationID: "reaction-1", for: entry.id)
            XCTFail("Expected the deterministic validation failure")
        } catch { }
        _ = try await store.updateNoteAudience(.private, annotationID: "reaction-1", for: entry.id)
        XCTAssertEqual(mutationIDs.count, 2)
        XCTAssertNotEqual(mutationIDs[0], mutationIDs[1])
    }
}
