import Foundation
import XCTest
@testable import Bookclub

extension NotesTests {
    func testNoteDeletionRemovesOnlyTheConfirmedOccurrence() {
        let notes = ["First note", "Repeated note", "Middle note", "Repeated note", "Last note"]
        let deletion = BookNoteDeletion(index: 3, notes: notes)

        XCTAssertEqual(deletion.remainingNotes(in: notes), ["First note", "Repeated note", "Middle note", "Last note"])
        XCTAssertNil(deletion.remainingNotes(in: Array(notes.dropFirst())))
        XCTAssertNil(BookNoteDeletion(index: -1, notes: notes).remainingNotes(in: notes))
        XCTAssertNil(BookNoteDeletion(index: notes.count, notes: notes).remainingNotes(in: notes))
        XCTAssertEqual(BookNoteDeletion(index: 0, notes: ["Only note"]).remainingNotes(in: ["Only note"]), [])
    }

    func testNoteDeletionRejectsStaleConfirmationBeforeRequesting() async throws {
        let authService = try makeAuthService(tokenStore: InMemoryTokenStore())
        let entry = makeLibraryEntry(id: "note-book", status: .reading, notes: ["New note", "Kept note"])
        let store = LibraryStore(service: UserBookService(client: authService.apiClient), books: [entry])
        MockURLProtocol.requestHandler = { _ in
            XCTFail("A stale confirmation must not send a notes replacement")
            throw URLError(.cancelled)
        }
        defer { MockURLProtocol.requestHandler = nil }

        do {
            try await store.deleteNote(BookNoteDeletion(index: 0, notes: ["Old note", "Kept note"]), for: entry.id)
            XCTFail("Expected the changed notes to invalidate confirmation")
        } catch BookNoteDeletionError.notesChanged {
            XCTAssertEqual(store.book(id: entry.id)?.notes, entry.notes)
        }
    }

    func testNoteDeletionKeepsNotesOnFailureAndAppliesConfirmedSuccess() async throws {
        let authService = try makeAuthService(tokenStore: InMemoryTokenStore())
        let notes = ["First note", "Remove this note", "Last note"]
        var entry = makeLibraryEntry(id: "note-book", status: .reading)
        entry.userBook.annotations = notes.enumerated().map { offset, text in
            APIUserBookAnnotation(
                annotationId: "annotation-\(offset + 1)",
                ownerUserBookId: entry.id,
                readingRecordId: entry.record?.id,
                text: text,
                reaction: nil,
                visibility: "private",
                clubBookIds: [],
                page: nil,
                totalPagesSnapshot: nil,
                createdAt: "2026-08-0\(offset + 1)T00:00:00Z",
                updatedAt: "2026-08-0\(offset + 1)T00:00:00Z"
            )
        }
        let store = LibraryStore(service: UserBookService(client: authService.apiClient), books: [entry])
        let deletion = BookNoteDeletion(index: 1, notes: notes, annotationID: "annotation-2")
        defer { MockURLProtocol.requestHandler = nil }

        MockURLProtocol.requestHandler = { _ in throw URLError(.notConnectedToInternet) }
        do {
            try await store.deleteNote(deletion, for: entry.id)
            XCTFail("Expected deletion failure")
        } catch {
            XCTAssertEqual(store.book(id: entry.id)?.notes, notes)
        }

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "DELETE")
            XCTAssertEqual(request.url?.path, "/v1/user-books/note-book/annotations/annotation-2")
            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let payload = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
            XCTAssertNotNil(payload["clientMutationId"] as? String)
            return (try Self.emptyResponse(for: request, status: 204), Data())
        }

        try await store.deleteNote(deletion, for: entry.id)
        XCTAssertEqual(store.book(id: entry.id)?.notes, ["First note", "Last note"])
        XCTAssertEqual(store.book(id: entry.id)?.record, entry.record)
    }

    func testUserBookAnnotationsLoadAllPagesAndKeepEmptyListsSuccessful() async throws {
        let service = try makeAuthService()
        let annotationJSON = { (id: String, text: String) in
            "{\"annotationId\":\"\(id)\",\"ownerUserBookId\":\"book-1\",\"readingRecordId\":null,\"text\":\"\(text)\",\"reaction\":null,\"visibility\":\"private\",\"clubBookIds\":[],\"page\":null,\"totalPagesSnapshot\":null,\"createdAt\":\"2026-09-0\(id.suffix(1))T00:00:00Z\",\"updatedAt\":\"2026-09-01T00:00:00Z\"}"
        }
        let firstBody = "{\"items\":[\(annotationJSON("1", "First"))],\"page\":1,\"limit\":100,\"hasNextPage\":true}"
        let secondBody = "{\"items\":[\(annotationJSON("2", "Second"))],\"page\":2,\"limit\":100,\"hasNextPage\":false}"
        var requests = 0
        MockURLProtocol.requestHandler = { request in
            requests += 1
            guard let url = request.url,
                  let query = url.query,
                  let page = query.components(separatedBy: "&").first?
                    .split(separator: "=").last.map(String.init) else {
                throw URLError(.badURL)
            }
            let body: String
            switch page {
            case "1": body = firstBody
            case "2": body = secondBody
            default: throw URLError(.badURL)
            }
            return (try Self.emptyResponse(for: request, status: 200), Data(body.utf8))
        }
        defer { MockURLProtocol.requestHandler = nil }

        let userBookService = UserBookService(client: service.apiClient)
        let annotations = try await userBookService.listAnnotations(userBookId: "book-1")
        XCTAssertEqual(requests, 2)
        XCTAssertEqual(annotations.map(\.annotationId), ["1", "2"])
        XCTAssertEqual(annotations.map(\.text), ["First", "Second"])
    }

    func testUserBookAnnotationsEmptyPageMarksLibraryNotesLoaded() async throws {
        let service = try makeAuthService()
        let entry = makeLibraryEntry(id: "empty-notes-book", status: .reading)
        let store = LibraryStore(
            service: UserBookService(client: service.apiClient),
            books: [entry]
        )
        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "GET")
            XCTAssertEqual(request.url?.path, "/v1/user-books/empty-notes-book/annotations")
            return (
                try Self.emptyResponse(for: request, status: 200),
                Data(#"{"items":[],"page":1,"limit":100,"hasNextPage":false}"#.utf8)
            )
        }
        defer { MockURLProtocol.requestHandler = nil }

        try await store.loadBookDetails(id: entry.id)

        let loaded = try XCTUnwrap(store.book(id: entry.id))
        XCTAssertTrue(loaded.notesLoaded)
        XCTAssertEqual(loaded.notes, [])
    }

    func testUserBookAnnotationAudienceValidatesModesAndCanonicalizesIDs() {
        XCTAssertTrue(UserBookAnnotationAudience.allClubs.isValid)
        XCTAssertTrue(UserBookAnnotationAudience.private.isValid)
        XCTAssertEqual(
            UserBookAnnotationAudience.selectedClubs(["club-b", "club-a", "club-a"]).clubBookIDs,
            ["club-a", "club-b"]
        )
        XCTAssertFalse(UserBookAnnotationAudience.selectedClubs([]).isValid)
        XCTAssertFalse(
            UserBookAnnotationAudience(visibility: .private, clubBookIDs: ["club-a"]).isValid
        )
        XCTAssertFalse(
            UserBookAnnotationAudience(visibility: .allClubs, clubBookIDs: ["club-a"]).isValid
        )
    }

    func testUserBookAnnotationPerClubDraftPreservesIDsAndStartsOtherModesEmpty() {
        let perClub = UserBookAnnotationAudience.selectedClubs(["club-b", "club-a"])

        XCTAssertEqual(UserBookAnnotationAudience.perClubDraft(from: perClub), perClub)
        XCTAssertEqual(
            UserBookAnnotationAudience.perClubDraft(from: .allClubs),
            UserBookAnnotationAudience.selectedClubs([])
        )
        XCTAssertEqual(
            UserBookAnnotationAudience.perClubDraft(from: .private),
            UserBookAnnotationAudience.selectedClubs([])
        )
    }

    func testNotePrivacyModeSeparatesGlobalPolicyFromNewAnnotationAudience() {
        XCTAssertEqual(
            UserBookNotePrivacyMode.allClubs.defaultNewNoteAudience,
            .allClubs
        )
        XCTAssertEqual(
            UserBookNotePrivacyMode.allPrivate.defaultNewNoteAudience,
            .private
        )
        XCTAssertEqual(
            UserBookNotePrivacyMode.perClub.defaultNewNoteAudience,
            .private
        )
    }

    func testUserBookAnnotationCreateDefaultsToAllClubsAndSendsAudience() async throws {
        let service = try makeAuthService()
        var requests: [URLRequest] = []
        MockURLProtocol.requestHandler = { request in
            requests.append(request)
            XCTAssertEqual(request.httpMethod, "POST")
            return (
                try Self.emptyResponse(for: request, status: 201),
                Data(#"{"annotationId":"annotation-all","ownerUserBookId":"book-1","readingRecordId":null,"text":"A note","reaction":null,"visibility":"all_clubs","clubBookIds":[],"page":null,"totalPagesSnapshot":null,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"}"#.utf8)
            )
        }
        defer { MockURLProtocol.requestHandler = nil }

        let created = try await UserBookService(client: service.apiClient).createAnnotation(
            userBookId: "book-1",
            text: "A note",
            mutationID: "mutation-all-clubs"
        )

        XCTAssertEqual(created.audience, .allClubs)
        let body = try XCTUnwrap(MockURLProtocol.bodyData(for: requests[0]))
        let payload = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
        XCTAssertEqual(payload["visibility"] as? String, "all_clubs")
        XCTAssertEqual(payload["clubBookIds"] as? [String], [])
        XCTAssertEqual(payload["clientMutationId"] as? String, "mutation-all-clubs")
    }

    func testUserBookAnnotationCreateIsPrivateAndDeleteUsesExactID() async throws {
        let service = try makeAuthService()
        var requests: [URLRequest] = []
        MockURLProtocol.requestHandler = { request in
            requests.append(request)
            if request.httpMethod == "POST" {
                return (try Self.emptyResponse(for: request, status: 201), Data(#"{"annotationId":"annotation-1","ownerUserBookId":"book-1","readingRecordId":null,"text":"A note","reaction":null,"visibility":"private","clubBookIds":[],"page":null,"totalPagesSnapshot":null,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"}"#.utf8))
            }
            return (try Self.emptyResponse(for: request, status: 204), Data())
        }
        defer { MockURLProtocol.requestHandler = nil }

        let userBookService = UserBookService(client: service.apiClient)
        let created = try await userBookService.createPrivateAnnotation(
            userBookId: "book-1", text: "A note", mutationID: "mutation-create"
        )
        try await userBookService.deleteAnnotation(
            userBookId: "book-1", annotationID: created.annotationId, mutationID: "mutation-delete"
        )

        XCTAssertEqual(requests.map(\.httpMethod), ["POST", "DELETE"])
        XCTAssertEqual(requests[0].url?.path, "/v1/user-books/book-1/annotations")
        let createBody = try XCTUnwrap(MockURLProtocol.bodyData(for: requests[0]))
        let createPayload = try XCTUnwrap(JSONSerialization.jsonObject(with: createBody) as? [String: Any])
        XCTAssertEqual(createPayload["text"] as? String, "A note")
        XCTAssertEqual(createPayload["visibility"] as? String, "private")
        XCTAssertEqual(requests[1].url?.path, "/v1/user-books/book-1/annotations/annotation-1")
        let deleteBody = try XCTUnwrap(MockURLProtocol.bodyData(for: requests[1]))
        let deletePayload = try XCTUnwrap(JSONSerialization.jsonObject(with: deleteBody) as? [String: Any])
        XCTAssertEqual(deletePayload["clientMutationId"] as? String, "mutation-delete")
    }

    func testAnnotationLoadAndSaveFailurePreserveLastGoodProjection() async throws {
        let service = try makeAuthService()
        let annotation = try JSONDecoder().decode(
            APIUserBookAnnotation.self,
            from: Data(#"{"annotationId":"annotation-1","ownerUserBookId":"book-1","readingRecordId":null,"text":"Saved","reaction":null,"visibility":"private","clubBookIds":[],"page":null,"totalPagesSnapshot":null,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"}"#.utf8)
        )
        let entry = makeLibraryEntry(id: "book-1", status: .reading, notes: [])
        var hydrated = entry
        hydrated.userBook.annotations = [annotation]
        let store = LibraryStore(service: UserBookService(client: service.apiClient), books: [hydrated])
        MockURLProtocol.requestHandler = { _ in throw URLError(.notConnectedToInternet) }
        defer { MockURLProtocol.requestHandler = nil }

        do { try await store.loadBookDetails(id: hydrated.id); XCTFail("Expected annotation load failure") } catch { }
        XCTAssertEqual(store.book(id: hydrated.id)?.notes, ["Saved"])
        do { _ = try await store.addNote("Draft", for: hydrated.id); XCTFail("Expected annotation save failure") } catch { }
        XCTAssertEqual(store.book(id: hydrated.id)?.notes, ["Saved"])
    }

    func testAnnotationKindDecodesAndDefaultsToNote() throws {
        XCTAssertEqual(try decodeAnnotation(kind: "review").kind, .review)
        XCTAssertEqual(try decodeAnnotation(kind: "note").kind, .note)
        XCTAssertEqual(try decodeAnnotation().kind, .note)
        XCTAssertEqual(try decodeAnnotation(kind: "essay").kind, .note)
    }

    func testClubAnnotationKindIsOptionalAndMarksReviews() throws {
        func club(_ kind: String) throws -> APIClubBookAnnotation {
            try JSONDecoder().decode(APIClubBookAnnotation.self, from: Data(#"{"annotationId":"a","author":{"membershipId":"m","profile":null},"text":"Hi","reaction":null,"page":null,"totalPagesSnapshot":null,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z","visibility":"all_clubs","notesRestricted":false,"profileRestricted":true\#(kind)}"#.utf8))
        }
        XCTAssertFalse(try club("").isReview)
        XCTAssertFalse(try club(#","kind":"note""#).isReview)
        XCTAssertTrue(try club(#","kind":"review""#).isReview)
    }

    func testAnnotationKindCharacterLimitsCountUnicodeScalars() {
        XCTAssertEqual(UserBookAnnotationKind.note.characterLimit, 200)
        XCTAssertEqual(UserBookAnnotationKind.review.characterLimit, 2_000)
    }

    func testCreateAnnotationSendsKindAndEnforcesLimits() async throws {
        let service = try makeAuthService()
        let userBookService = UserBookService(client: service.apiClient)
        var requests: [URLRequest] = []
        // Built here: the handler runs on a URL-loading thread, and the helper is MainActor-isolated.
        let reviewBody = Data(annotationJSON(kind: "review").utf8)
        MockURLProtocol.requestHandler = { request in
            requests.append(request)
            return (try Self.emptyResponse(for: request, status: 201), reviewBody)
        }
        defer { MockURLProtocol.requestHandler = nil }

        let review = try await userBookService.createAnnotation(
            userBookId: "book-1", kind: .review, text: String(repeating: "r", count: 2_000), mutationID: "m-review"
        )
        XCTAssertEqual(review.kind, .review)
        let body = try XCTUnwrap(MockURLProtocol.bodyData(for: requests[0]))
        let payload = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
        XCTAssertEqual(payload["kind"] as? String, "review")

        _ = try await userBookService.createAnnotation(
            userBookId: "book-1", text: String(repeating: "n", count: 200), mutationID: "m-note"
        )
        let noteBody = try XCTUnwrap(MockURLProtocol.bodyData(for: requests[1]))
        let notePayload = try XCTUnwrap(JSONSerialization.jsonObject(with: noteBody) as? [String: Any])
        XCTAssertEqual(notePayload["kind"] as? String, "note")

        // 201 scalars; one flag emoji is two scalars, so 100 of them is exactly 200.
        _ = try await userBookService.createAnnotation(
            userBookId: "book-1", text: String(repeating: "🇧🇷", count: 100), mutationID: "m-flags"
        )
        let requestCount = requests.count

        do {
            _ = try await userBookService.createAnnotation(
                userBookId: "book-1", text: String(repeating: "n", count: 201), mutationID: "m-long-note"
            )
            XCTFail("a 201 scalar note must be rejected")
        } catch UserBookAnnotationServiceError.invalidContent {}
        do {
            _ = try await userBookService.createAnnotation(
                userBookId: "book-1", kind: .review, text: String(repeating: "r", count: 2_001), mutationID: "m-long-review"
            )
            XCTFail("a 2001 scalar review must be rejected")
        } catch UserBookAnnotationServiceError.invalidContent {}
        do {
            _ = try await userBookService.createAnnotation(
                userBookId: "book-1", kind: .review, reaction: "excited", mutationID: "m-reaction-review"
            )
            XCTFail("a reaction-only review must be rejected")
        } catch UserBookAnnotationServiceError.invalidContent {}
        XCTAssertEqual(requests.count, requestCount)
    }

    func testNotesListExcludesReviewsAndReviewIsExposedSeparately() throws {
        var entry = makeLibraryEntry(id: "book-1", status: .reading, notes: [])
        let review = try decodeAnnotation(id: "review-1", text: "My review", kind: "review")
        let note = try decodeAnnotation(id: "note-1", text: "A note")
        entry.userBook.annotations = [review, note]
        XCTAssertEqual(entry.notes, ["A note"])
        XCTAssertEqual(entry.reviewAnnotation?.annotationId, "review-1")
        XCTAssertEqual(entry.noteAnnotations.count, 2)

        entry.userBook.annotations = [note]
        XCTAssertNil(entry.reviewAnnotation)
    }

    func testSecondReviewIsRejectedLocallyAndServerConflictIsRecognized() async throws {
        let service = try makeAuthService()
        let review = try decodeAnnotation(id: "review-1", text: "My review", kind: "review")
        var hydrated = makeLibraryEntry(id: "book-1", status: .reading, notes: [])
        hydrated.userBook.annotations = [review]
        let store = LibraryStore(service: UserBookService(client: service.apiClient), books: [hydrated])
        var requestCount = 0
        MockURLProtocol.requestHandler = { _ in requestCount += 1; throw URLError(.notConnectedToInternet) }
        defer { MockURLProtocol.requestHandler = nil }

        do {
            _ = try await store.addNote("Another", kind: .review, for: "book-1")
            XCTFail("a second review must not be created")
        } catch BookNoteDeletionError.reviewAlreadyExists {}
        XCTAssertEqual(requestCount, 0)
        XCTAssertTrue(APIErrorCode.knownValues.contains("REVIEW_ALREADY_EXISTS"))
        XCTAssertEqual(
            BookclubCopy(language: .englishUS).apiErrorMessage(code: "REVIEW_ALREADY_EXISTS", fallback: "x"),
            BookclubCopy(language: .englishUS).bookReviewExists
        )
    }

    func testDeletingReviewLeavesNotesAndAllowsNewReview() async throws {
        let service = try makeAuthService()
        let review = try decodeAnnotation(id: "review-1", text: "My review", kind: "review")
        let note = try decodeAnnotation(id: "note-1", text: "A note")
        var hydrated = makeLibraryEntry(id: "book-1", status: .reading, notes: [])
        hydrated.userBook.annotations = [review, note]
        let store = LibraryStore(service: UserBookService(client: service.apiClient), books: [hydrated])
        MockURLProtocol.requestHandler = { request in (try Self.emptyResponse(for: request, status: 204), Data()) }
        defer { MockURLProtocol.requestHandler = nil }

        try await store.deleteNote(
            BookNoteDeletion(index: 0, notes: ["A note"], annotationID: "review-1"), for: "book-1"
        )
        XCTAssertNil(store.book(id: "book-1")?.reviewAnnotation)
        XCTAssertEqual(store.book(id: "book-1")?.notes, ["A note"])
    }
}
