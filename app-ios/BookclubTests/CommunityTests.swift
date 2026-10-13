import XCTest
@testable import Bookclub

private final class TestClock: @unchecked Sendable {
    private let lock = NSLock()
    private var value = Date(timeIntervalSince1970: 1_800_000_000)
    func now() -> Date { lock.lock(); defer { lock.unlock() }; return value }
    func advance(_ seconds: TimeInterval) { lock.lock(); value.addTimeInterval(seconds); lock.unlock() }
}

private final class RequestCount: @unchecked Sendable {
    private let lock = NSLock()
    private var value = 0
    func bump() { lock.lock(); value += 1; lock.unlock() }
    var count: Int { lock.lock(); defer { lock.unlock() }; return value }
}

@MainActor
final class CommunityTests: XCTestCase {
    private func decode<T: Decodable>(_ type: T.Type, _ json: String) throws -> T {
        try JSONDecoder().decode(type, from: Data(json.utf8))
    }

    private func hitJSON(extra: String = "") -> String {
        """
        {"source":"google_books","externalId":"g1","title":"Dom Casmurro"\(extra)}
        """
    }

    // MARK: Decoding

    func testSearchItemDecodesWithoutCommunityFields() throws {
        let item = try decode(BookSearchItem.self, hitJSON())
        XCTAssertNil(item.communityRating)
        XCTAssertNil(item.existsLocally)
    }

    func testSearchItemDecodesCommunityRatingAndExistsLocally() throws {
        let item = try decode(
            BookSearchItem.self,
            hitJSON(extra: #","communityRating":{"average":4.5,"count":1},"existsLocally":true"#)
        )
        XCTAssertEqual(item.communityRating, CommunityRating(average: 4.5, count: 1))
        XCTAssertEqual(item.existsLocally, true)
    }

    func testCommunityRatingRejectsOutOfRangeValues() {
        XCTAssertThrowsError(try decode(CommunityRating.self, #"{"average":4.5,"count":0}"#))
        XCTAssertThrowsError(try decode(CommunityRating.self, #"{"average":5.5,"count":2}"#))
    }

    func testCommunityNotesPageDecodesRestrictedAndAnonymousItems() throws {
        let page = try decode(CommunityNotesPage.self, """
        {"page":1,"limit":20,"hasNextPage":true,"items":[
          {"noteId":"n1","text":"Loved it","restricted":false,"createdAt":"2026-10-01T10:00:00Z","updatedAt":"2026-10-01T10:00:00Z"},
          {"noteId":"n2","text":null,"restricted":true,"createdAt":"2026-10-01T10:00:00Z","updatedAt":"2026-10-01T10:00:00Z"}
        ]}
        """)
        XCTAssertEqual(page.items.map(\.noteID), ["n1", "n2"])
        XCTAssertEqual(page.items[1].restricted, true)
        XCTAssertNil(page.items[1].text)
        XCTAssertTrue(page.hasNextPage)
    }

    private func annotationJSON(visibility: String, shared: String = "") -> String {
        """
        {"annotationId":"a1","ownerUserBookId":"u1","readingRecordId":null,"text":"hi","reaction":null,
         "visibility":"\(visibility)","clubBookIds":[],"page":null,"totalPagesSnapshot":null,
         "createdAt":"2026-10-01T10:00:00Z","updatedAt":"2026-10-01T10:00:00Z"\(shared)}
        """
    }

    func testAnnotationDecodesWithAndWithoutSharedWithCommunity() throws {
        let missing = try decode(APIUserBookAnnotation.self, annotationJSON(visibility: "all_clubs"))
        XCTAssertFalse(missing.sharedWithCommunity)
        let on = try decode(
            APIUserBookAnnotation.self,
            annotationJSON(visibility: "all_clubs", shared: #","sharedWithCommunity":true"#)
        )
        XCTAssertTrue(on.sharedWithCommunity)
    }

    func testBookDecodesCommunityRatingWhenPresent() throws {
        let rating = try decode(CommunityRating.self, #"{"average":3,"count":12}"#)
        XCTAssertEqual(rating.count, 12)
    }

    // MARK: Copy

    func testVoterCountAndAccessibilityCopy() {
        let en = BookclubCopy(language: .englishUS)
        XCTAssertEqual(en.communityRatingLabel, "Bookclub")
        XCTAssertEqual(en.communityRatingVoters(1), "1 voter")
        XCTAssertEqual(en.communityRatingVoters(12), "12 voters")
        XCTAssertEqual(
            en.communityRatingAccessibility(average: 4.5, count: 1),
            "Bookclub rating 4.5 out of 5 from 1 voter"
        )
        let pt = BookclubCopy(language: .portugueseBR)
        XCTAssertEqual(pt.communityRatingVoters(1), "1 voto")
        XCTAssertEqual(pt.communityRatingVoters(12), "12 votos")
    }

    // MARK: Share rules

    func testShareSwitchOfferedOnlyForSharableAudiences() {
        XCTAssertTrue(CommunityShareRules.isOffered(forNewNoteIn: .allClubs))
        XCTAssertFalse(CommunityShareRules.isOffered(forNewNoteIn: .allPrivate))
        XCTAssertFalse(CommunityShareRules.isOffered(forNewNoteIn: .perClub))
        XCTAssertTrue(UserBookAnnotationVisibility.isSharable(.club))
        XCTAssertFalse(UserBookAnnotationVisibility.isSharable(.private))
    }

    func testShareDraftClearsWhenAudienceBecomesPrivate() {
        XCTAssertTrue(CommunityShareRules.draft(true, afterChangingTo: .allClubs))
        XCTAssertFalse(CommunityShareRules.draft(true, afterChangingTo: .allPrivate))
        XCTAssertFalse(CommunityShareRules.draft(false, afterChangingTo: .allClubs))
    }

    func testSavedNoteOffersSwitchOnlyWhenNotPrivate() throws {
        let priv = try decode(APIUserBookAnnotation.self, annotationJSON(visibility: "private"))
        let club = try decode(APIUserBookAnnotation.self, annotationJSON(visibility: "club"))
        XCTAssertFalse(CommunityShareRules.isOffered(for: priv))
        XCTAssertTrue(CommunityShareRules.isOffered(for: club))
    }

    // MARK: Safety target

    func testCommunityNoteTargetEncodesWithoutAuthor() throws {
        let data = try JSONEncoder().encode(SafetyReportTarget.communityNote(bookID: "b1", noteID: "n1"))
        let json = try XCTUnwrap(JSONSerialization.jsonObject(with: data) as? [String: String])
        XCTAssertEqual(json, ["type": "community_note", "bookId": "b1", "noteId": "n1"])
    }

    // MARK: Notes model

    private func note(_ id: String) -> CommunityNote {
        CommunityNote(noteID: id, text: "t", restricted: false, createdAt: "", updatedAt: "")
    }

    private func page(_ n: Int, ids: [String], next: Bool) -> CommunityNotesPage {
        CommunityNotesPage(page: n, limit: 20, hasNextPage: next, items: ids.map(note))
    }

    func testNotesPagerNeverAdvertisesPastTheEndpointsMaximumPage() async {
        let model = CommunityNotesModel(bookID: "b") { _, p, _ in
            CommunityNotesPage(page: p, limit: 5, hasNextPage: true, total: 6000, items: [self.note("a")])
        }
        await model.reload()
        XCTAssertEqual(model.sheetPageCount, CommunityNotesModel.maxPage)
    }

    func testNotesModelPagesFiveAtATimeFromTheTotal() async {
        var requested: [(Int, Int)] = []
        let model = CommunityNotesModel(bookID: "b") { _, p, limit in
            requested.append((p, limit))
            return p == 1
                ? CommunityNotesPage(page: 1, limit: 5, hasNextPage: true, total: 12, items: ["a", "b"].map(self.note))
                : CommunityNotesPage(page: p, limit: 5, hasNextPage: p < 3, total: 12, items: ["b", "c"].map(self.note))
        }
        await model.reload()
        XCTAssertEqual(model.phase, .loaded)
        XCTAssertEqual(model.sheetPageCount, 3)
        await model.showSheetPage(2)
        XCTAssertEqual(model.sheetPage, 2)
        XCTAssertEqual(model.sheetNotes.map(\.noteID), ["b", "c"])
        XCTAssertEqual(model.notes.map(\.noteID), ["a", "b"], "the preview keeps page one")
        XCTAssertEqual(requested.map(\.1), [5, 5])
        await model.showSheetPage(4)
        XCTAssertEqual(model.sheetPage, 2, "a page past the last is ignored")
        model.resetSheet()
        XCTAssertEqual(model.sheetPage, 1)
    }

    func testNotesModelWithoutTotalOnlyKnowsTheNextPage() async {
        let model = CommunityNotesModel(bookID: "b") { _, _, _ in self.page(1, ids: ["a"], next: true) }
        await model.reload()
        XCTAssertNil(model.total)
        XCTAssertEqual(model.sheetPageCount, 2)
    }

    func testNotesModelEmptyAndFailureStates() async {
        let empty = CommunityNotesModel(bookID: "b") { _, _, _ in self.page(1, ids: [], next: false) }
        await empty.reload()
        XCTAssertEqual(empty.phase, .loaded)
        XCTAssertTrue(empty.notes.isEmpty)

        let failing = CommunityNotesModel(bookID: "b") { _, _, _ in throw URLError(.notConnectedToInternet) }
        await failing.reload()
        XCTAssertEqual(failing.phase, .failed)
    }

    func testNotesModelSheetPageFailureKeepsThePageShowing() async {
        let model = CommunityNotesModel(bookID: "b") { _, p, _ in
            if p == 1 { return CommunityNotesPage(page: 1, limit: 5, hasNextPage: true, total: 9, items: [self.note("a")]) }
            throw URLError(.timedOut)
        }
        await model.reload()
        await model.showSheetPage(2)
        XCTAssertEqual(model.phase, .loaded)
        XCTAssertTrue(model.sheetFailed)
        XCTAssertEqual(model.sheetPage, 1)
        XCTAssertEqual(model.sheetNotes.map(\.noteID), ["a"])
    }

    func testNotesModelNotFoundIsTerminalAndClearsNotes() async {
        var first = true
        let model = CommunityNotesModel(bookID: "b") { _, p, _ in
            if first { first = false; return self.page(1, ids: ["a"], next: true) }
            throw APIClientError.http(status: 404, code: .known("NOT_FOUND"), message: "gone")
        }
        await model.reload()
        await model.reload()
        XCTAssertEqual(model.phase, .notFound)
        XCTAssertTrue(model.notes.isEmpty)
        XCTAssertFalse(model.hasNextPage)
    }

    func testNotesModelIgnoresStaleFirstLoad() async {
        let slow = AsyncGate()
        var call = 0
        let model = CommunityNotesModel(bookID: "b") { _, _, _ in
            call += 1
            if call == 1 {
                await slow.wait()
                return self.page(1, ids: ["old"], next: false)
            }
            return self.page(1, ids: ["new"], next: false)
        }
        let first = Task { await model.reload() }
        await Task.yield()
        await model.reload()
        await slow.open()
        await first.value
        XCTAssertEqual(model.notes.map(\.noteID), ["new"])
    }

    // MARK: Cache staleness

    private func makeClient(counter: RequestCount, average: @escaping @Sendable () -> Double) throws -> APIClient {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("token")
        let configuration = URLSessionConfiguration.ephemeral
        configuration.protocolClasses = [MockURLProtocol.self]
        MockURLProtocol.requestHandler = { request in
            counter.bump()
            let body = """
            {"page":1,"hasNextPage":false,"items":[{"source":"google_books","externalId":"g1","title":"T",
            "communityRating":{"average":\(average()),"count":2}}]}
            """
            let response = HTTPURLResponse(url: request.url!, statusCode: 200, httpVersion: nil, headerFields: nil)!
            return (response, Data(body.utf8))
        }
        return APIClient(
            baseURL: URL(string: "https://bookclub-api-staging.vercel.app")!,
            session: URLSession(configuration: configuration),
            tokenStore: tokenStore
        )
    }

    func testSearchCacheExpiresSoRatingsDoNotGoStale() async throws {
        defer { MockURLProtocol.requestHandler = nil }
        let counter = RequestCount()
        let clock = TestClock()
        let client = try makeClient(counter: counter) { 4 }
        let model = SearchViewModel(service: BookSearchService(client: client), now: { clock.now() })

        model.term = "dom"
        model.submit(language: .englishUS)
        for _ in 0..<200 where model.results.isEmpty { try await Task.sleep(for: .milliseconds(10)) }
        XCTAssertEqual(counter.count, 1)

        // Within the lifetime the cached page answers.
        model.submit(language: .englishUS)
        for _ in 0..<20 { try await Task.sleep(for: .milliseconds(10)) }
        XCTAssertEqual(counter.count, 1)

        // Past the lifetime the term is fetched again.
        clock.advance(SearchViewModel.cachedPageLifetime + 1)
        model.submit(language: .englishUS)
        for _ in 0..<200 where counter.count < 2 { try await Task.sleep(for: .milliseconds(10)) }
        XCTAssertEqual(counter.count, 2)
    }

    func testClubPickerGateExpiresCachedResults() throws {
        let clock = TestClock()
        var gate = ClubBookSearchRequestGate(now: { clock.now() }, lifetime: 60)
        guard case let .start(generation) = gate.begin(query: "dom") else { return XCTFail("expected start") }
        XCTAssertTrue(gate.complete(query: "dom", generation: generation, results: []))
        if case .cached = gate.begin(query: "dom") {} else { XCTFail("expected cached") }
        clock.advance(61)
        if case .start = gate.begin(query: "dom") {} else { XCTFail("expected a fresh start after expiry") }
    }

    // MARK: Annotation service rule

    func testServiceRejectsSharingForPrivateAudience() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("token")
        let configuration = URLSessionConfiguration.ephemeral
        configuration.protocolClasses = [MockURLProtocol.self]
        let counter = RequestCount()
        MockURLProtocol.requestHandler = { request in
            counter.bump()
            throw URLError(.badServerResponse)
        }
        defer { MockURLProtocol.requestHandler = nil }
        let service = UserBookService(client: APIClient(
            baseURL: URL(string: "https://bookclub-api-staging.vercel.app")!,
            session: URLSession(configuration: configuration),
            tokenStore: tokenStore
        ))
        do {
            _ = try await service.updateAnnotation(
                userBookId: "u1", annotationID: "a1", mutationID: "m1",
                audience: .private, sharedWithCommunity: true
            )
            XCTFail("expected invalidAudience")
        } catch UserBookAnnotationServiceError.invalidAudience {}
        XCTAssertEqual(counter.count, 0)
    }
}

private actor AsyncGate {
    private var opened = false
    private var waiters: [CheckedContinuation<Void, Never>] = []
    func wait() async {
        if opened { return }
        await withCheckedContinuation { waiters.append($0) }
    }
    func open() {
        opened = true
        waiters.forEach { $0.resume() }
        waiters = []
    }
}
