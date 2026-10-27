import Foundation
import XCTest
@testable import Bookclub

/// Exercises the store boundary that joins personal-library mutations to the Club
/// projections already held by an open detail screen. The transport script deliberately
/// serves the same response shape as the versioned API so these tests cover the request
/// fan-out and the cache publication, not only a closure call.
fileprivate enum LibraryMutationScenario: CaseIterable {
    case page
    case status
    case rating

    var mutationPath: String {
        switch self {
        case .page: "/v1/reading-records/reading-record-1/progress"
        case .status: "/v1/reading-records/reading-record-1/pause"
        case .rating: "/v1/user-books/user-book-1"
        }
    }
}

@MainActor
final class LibraryClubRefreshTests: XCTestCase {
    func testPersonalBookMutationsRefreshTheMatchingClubProjection() async throws {
        for scenario in LibraryMutationScenario.allCases {
            try await assertMutationRefreshesClub(scenario)
        }
    }

    func testClubRefreshFailureKeepsTheLastGoodSnapshotAndSignalsRetryableState() async throws {
        let fixture = makeFixture(scenario: .rating)
        let script = RefreshScript(fixture: fixture, failReadings: true)
        install(script)
        defer { clearHandlers() }

        let didLoad = await fixture.store.reload()
        XCTAssertTrue(didLoad)
        script.resetPaths()

        _ = try await fixture.store.setRating(4.5, for: fixture.userBookID)

        XCTAssertEqual(fixture.store.books.first?.rating, 4.5)
        XCTAssertEqual(fixture.store.clubDataRevision, 1)
        XCTAssertEqual(fixture.store.clubDataRefreshClubIDs, Set([fixture.clubID]))
        XCTAssertEqual(fixture.store.clubDataRefreshFailures, Set([fixture.clubID]))
        XCTAssertEqual(
            fixture.clubService.snapshot(for: fixture.clubID)?.readings.first?.trackedPages,
            fixture.initialTrackedPages
        )
    }

    func testFreshRestrictedClubDetailHidesStaleSummaryFromAudienceOptions() async throws {
        let fixture = makeFixture(scenario: .rating)
        fixture.clubService.forgetSnapshot(for: fixture.clubID)
        let sentinel = "Private Club Identity Sentinel"
        let script = RefreshScript(
            fixture: fixture,
            restrictedClubDetail: true,
            clubName: sentinel
        )
        install(script)
        defer { clearHandlers() }

        let didLoadSummaries = await fixture.store.reloadClubs()
        XCTAssertTrue(didLoadSummaries)
        XCTAssertEqual(fixture.store.clubs.first?.name, sentinel)
        XCTAssertEqual(fixture.store.clubs.first?.isRestricted, false)
        script.resetPaths()

        let annotationOptionsWhileRestricted = await fixture.store.annotationAudienceOptions(for: fixture.book)
        let reactionOptionsWhileRestricted = try await fixture.store.pageReactionAudienceOptions(for: fixture.book)

        XCTAssertTrue(annotationOptionsWhileRestricted.isEmpty)
        XCTAssertTrue(reactionOptionsWhileRestricted.isEmpty)
        XCTAssertTrue(script.paths.contains("/v1/clubs/\(fixture.clubID)"))
        XCTAssertEqual(fixture.store.clubs.first?.name, sentinel)

        script.setDetailRestricted(false)
        let annotationOptionsAfterRestrictionLifts = await fixture.store.annotationAudienceOptions(for: fixture.book)
        let reactionOptionsAfterRestrictionLifts = try await fixture.store.pageReactionAudienceOptions(for: fixture.book)

        XCTAssertEqual(annotationOptionsAfterRestrictionLifts.map(\.clubBookID), ["club-book-1"])
        XCTAssertEqual(annotationOptionsAfterRestrictionLifts.map(\.clubName), [sentinel])
        XCTAssertEqual(reactionOptionsAfterRestrictionLifts.map(\.clubBookID), ["club-book-1"])
        XCTAssertEqual(reactionOptionsAfterRestrictionLifts.map(\.clubName), [sentinel])
    }

    func testAcceptedPersonalMutationWinsOverReloadThatStartedBeforeIt() async throws {
        let fixture = makeFixture(scenario: .rating)
        let gate = RequestGate()
        let script = RefreshScript(fixture: fixture)
        defer { clearHandlers() }

        MockURLProtocol.asyncRequestHandler = { request in
            if request.httpMethod == "GET",
               let path = request.url?.path,
               path == "/v1/user-books" || path == "/v1/reading-records" {
                let stale = await gate.waitForInitialLibraryRequest()
                return try script.response(for: request, staleLibraryResponse: stale)
            }
            return try script.response(for: request)
        }
        MockURLProtocol.requestHandler = nil

        let reloadTask = Task { @MainActor in
            await fixture.store.reload()
        }
        // `reload()` starts its async-let requests after the task is scheduled. Waiting
        // again here makes the ordering explicit and avoids racing the initial request.
        await gate.waitForEntry()

        _ = try await fixture.store.setRating(4.5, for: fixture.userBookID)
        await gate.release()
        _ = await reloadTask.value

        XCTAssertEqual(fixture.store.books.first?.rating, 4.5)
        XCTAssertFalse(fixture.store.isInitialLoad)
        XCTAssertFalse(fixture.store.loadFailed)
        XCTAssertEqual(fixture.store.clubDataRevision, 1)
        XCTAssertEqual(fixture.store.clubDataRefreshClubIDs, Set([fixture.clubID]))
    }

    private func assertMutationRefreshesClub(_ scenario: LibraryMutationScenario) async throws {
        let fixture = makeFixture(scenario: scenario)
        let script = RefreshScript(fixture: fixture)
        install(script)
        defer { clearHandlers() }

        let didLoad = await fixture.store.reload()
        XCTAssertTrue(didLoad)
        script.resetPaths()

        switch scenario {
        case .page:
            _ = try await fixture.store.setPage(42, for: fixture.userBookID)
        case .status:
            _ = try await fixture.store.transition(
                id: fixture.userBookID,
                to: .pause
            )
        case .rating:
            _ = try await fixture.store.setRating(4.5, for: fixture.userBookID)
        }

        let expectedPaths = Set([
            scenario.mutationPath,
            "/v1/clubs",
            "/v1/clubs/club-1",
            "/v1/clubs/club-1/memberships",
            "/v1/clubs/club-1/club-books",
            "/v1/clubs/club-1/readings"
        ])
        XCTAssertEqual(Set(script.paths), expectedPaths)
        XCTAssertEqual(fixture.store.clubDataRevision, 1)
        XCTAssertEqual(fixture.store.clubDataRefreshClubIDs, Set([fixture.clubID]))
        XCTAssertTrue(fixture.store.clubDataRefreshFailures.isEmpty)
        XCTAssertEqual(
            fixture.clubService.snapshot(for: fixture.clubID)?.readings.first?.trackedPages,
            fixture.updatedTrackedPages
        )
        XCTAssertEqual(fixture.store.clubs.first?.reading?.readerPage, fixture.updatedTrackedPages)

        switch scenario {
        case .page:
            XCTAssertEqual(fixture.store.books.first?.currentPage, 42)
        case .status:
            XCTAssertEqual(fixture.store.books.first?.status, .paused)
        case .rating:
            XCTAssertEqual(fixture.store.books.first?.rating, 4.5)
        }
    }

    private func install(_ script: RefreshScript) {
        MockURLProtocol.requestHandler = { request in
            try script.response(for: request)
        }
        MockURLProtocol.asyncRequestHandler = nil
    }

    private func clearHandlers() {
        MockURLProtocol.requestHandler = nil
        MockURLProtocol.asyncRequestHandler = nil
    }

    fileprivate struct Fixture {
        let store: LibraryStore
        let clubService: ClubService
        let scenario: LibraryMutationScenario
        let userBookID: String
        let clubID: String
        let book: APIBook
        let initialUserBook: APIUserBook
        let initialRecord: APIReadingRecord
        let userBook: APIUserBook
        let record: APIReadingRecord
        let initialTrackedPages: Int
        let updatedTrackedPages: Int
    }

    private func makeFixture(scenario: LibraryMutationScenario) -> Fixture {
        let book = makeBook()
        var initialUserBook = APIUserBook(
            id: "user-book-1",
            origin: "search",
            rating: 3.0,
            notes: ["An existing note"],
            createdAt: "2026-09-01T00:00:00Z",
            updatedAt: "2026-09-09T00:00:00Z",
            book: book
        )
        initialUserBook.annotations = [
            APIUserBookAnnotation(
                annotationId: "annotation-1",
                ownerUserBookId: "user-book-1",
                readingRecordId: "reading-record-1",
                text: "An existing note",
                reaction: nil,
                visibility: "private",
                clubBookIds: [],
                page: nil,
                totalPagesSnapshot: nil,
                createdAt: "2026-09-01T00:00:00Z",
                updatedAt: "2026-09-09T00:00:00Z"
            )
        ]
        let initialRecord = APIReadingRecord(
            id: "reading-record-1",
            userBookId: initialUserBook.id,
            status: .reading,
            currentPage: 10,
            totalPagesSnapshot: book.pageCount,
            startedAt: "2026-09-01T00:00:00Z",
            completedAt: nil,
            updatedAt: "2026-09-09T00:00:00Z",
            book: book
        )

        let clubBook = makeClubBook(book: book)
        let membership = makeMembership()
        let club = makeClub(membership: membership)
        let initialReading = makeClubReading(trackedPages: 10)
        let snapshot = ClubSnapshot(
            club: club,
            memberships: [membership],
            membershipPolicy: nil,
            books: [clubBook],
            readings: [initialReading]
        )

        let client = makeClient()
        let userBookService = UserBookService(client: client)
        let clubService = ClubService(client: client)
        clubService.store(snapshot)

        let libraryBook = LibraryBook(
            userBook: initialUserBook,
            record: initialRecord,
            history: [initialRecord]
        )
        let store = LibraryStore(
            service: userBookService,
            clubService: clubService,
            books: [libraryBook],
            clubs: [snapshot.summary]
        )

        return Fixture(
            store: store,
            clubService: clubService,
            scenario: scenario,
            userBookID: initialUserBook.id,
            clubID: club.id,
            book: book,
            initialUserBook: initialUserBook,
            initialRecord: initialRecord,
            userBook: updatedUserBook(for: scenario, initial: initialUserBook),
            record: updatedRecord(for: scenario, initial: initialRecord),
            initialTrackedPages: 10,
            updatedTrackedPages: 42
        )
    }

    private func makeClient() -> APIClient {
        let tokenStore = InMemoryTokenStore()
        try? tokenStore.save("library-club-refresh-test-token")
        let configuration = URLSessionConfiguration.ephemeral
        configuration.protocolClasses = [MockURLProtocol.self]
        return APIClient(
            baseURL: URL(string: "https://bookclub-api-staging.vercel.app")!,
            session: URLSession(configuration: configuration),
            tokenStore: tokenStore
        )
    }

    private func makeBook() -> APIBook {
        APIBook(
            id: "book-1",
            source: "google_books",
            externalId: "google-book-1",
            title: "A test book",
            subtitle: nil,
            description: nil,
            authors: ["A Test Author"],
            pageCount: 100,
            publisher: "Test Publisher",
            publishedDate: nil,
            mainCategory: nil,
            categories: [],
            coverImageUrl: nil,
            language: "en",
            averageRating: nil,
            ratingsCount: nil
        )
    }

    private func makeMembership() -> APIClubMembership {
        APIClubMembership(
            id: "membership-1",
            role: "member",
            state: "active",
            joinedAt: "2026-09-01T00:00:00Z",
            blockedAt: nil,
            createdAt: "2026-09-01T00:00:00Z",
            updatedAt: "2026-09-01T00:00:00Z",
            user: nil,
            availableActions: nil
        )
    }

    private func makeClub(membership: APIClubMembership) -> APIClub {
        APIClub(
            id: "club-1",
            name: "Readers",
            description: nil,
            avatarPreset: nil,
            state: .open,
            allowsReadingImport: true,
            readingMode: ClubReadingMode.freeChoice.rawValue,
            sharedReadingDurationDays: nil,
            lateJoinPolicy: nil,
            closedAt: nil,
            createdAt: "2026-09-01T00:00:00Z",
            updatedAt: "2026-09-01T00:00:00Z",
            viewerMembership: membership,
            availableActions: []
        )
    }

    private func makeClubBook(book: APIBook) -> APIClubBook {
        APIClubBook(
            id: "club-book-1",
            clubId: "club-1",
            state: "available",
            registeredAt: "2026-09-01T00:00:00Z",
            archivedAt: nil,
            createdAt: "2026-09-01T00:00:00Z",
            updatedAt: "2026-09-01T00:00:00Z",
            book: book
        )
    }

    private func makeClubReading(trackedPages: Int) -> APIClubReading {
        APIClubReading(
            id: "club-reading-1",
            clubMembershipId: "membership-1",
            clubBookId: "club-book-1",
            trackedPages: trackedPages,
            outcome: nil,
            startedAt: "2026-09-01T00:00:00Z",
            resolvedAt: nil,
            lifecycle: "active"
        )
    }

    private func updatedUserBook(
        for scenario: LibraryMutationScenario,
        initial: APIUserBook
    ) -> APIUserBook {
        APIUserBook(
            id: initial.id,
            origin: initial.origin,
            rating: scenario == .rating ? 4.5 : initial.rating,
            notes: initial.notes,
            createdAt: initial.createdAt,
            updatedAt: "2026-09-10T00:00:00Z",
            book: initial.book
        )
    }

    private func updatedRecord(
        for scenario: LibraryMutationScenario,
        initial: APIReadingRecord
    ) -> APIReadingRecord {
        APIReadingRecord(
            id: initial.id,
            userBookId: initial.userBookId,
            status: scenario == .status ? .paused : initial.status,
            currentPage: scenario == .page ? 42 : initial.currentPage,
            totalPagesSnapshot: initial.totalPagesSnapshot,
            startedAt: initial.startedAt,
            completedAt: initial.completedAt,
            updatedAt: "2026-09-10T00:00:00Z",
            book: initial.book
        )
    }
}

private final class RefreshScript: @unchecked Sendable {
    private let fixture: LibraryClubRefreshTests.Fixture
    private let failReadings: Bool
    private let clubName: String
    private var restrictedClubDetail: Bool
    private let lock = NSLock()
    private var recordedPaths: [String] = []

    init(
        fixture: LibraryClubRefreshTests.Fixture,
        failReadings: Bool = false,
        restrictedClubDetail: Bool = false,
        clubName: String = "Readers"
    ) {
        self.fixture = fixture
        self.failReadings = failReadings
        self.restrictedClubDetail = restrictedClubDetail
        self.clubName = clubName
    }

    func setDetailRestricted(_ restricted: Bool) {
        lock.lock()
        restrictedClubDetail = restricted
        lock.unlock()
    }

    private var isDetailRestricted: Bool {
        lock.lock()
        defer { lock.unlock() }
        return restrictedClubDetail
    }

    var paths: [String] {
        lock.lock()
        defer { lock.unlock() }
        return recordedPaths
    }

    func resetPaths() {
        lock.lock()
        recordedPaths.removeAll()
        lock.unlock()
    }

    func response(
        for request: URLRequest,
        staleLibraryResponse: Bool = false
    ) throws -> (HTTPURLResponse, Data) {
        guard let url = request.url, let method = request.httpMethod else {
            throw URLError(.badURL)
        }
        let path = url.path
        lock.lock()
        recordedPaths.append(path)
        lock.unlock()

        let data: Data
        let status: Int
        switch (method, path) {
        case ("POST", fixture.scenario.mutationPath):
            markMutationAccepted()
            data = fixture.scenario == .page || fixture.scenario == .status
                ? recordJSON(fixture.record)
                : userBookJSON(fixture.userBook)
            status = 200
        case ("PATCH", "/v1/user-books/\(fixture.userBookID)"):
            markMutationAccepted()
            data = userBookJSON(fixture.userBook)
            status = 200
        case ("GET", "/v1/user-books") where staleLibraryResponse:
            data = pageJSON(items: [userBookJSON(fixture.staleUserBook)], page: 1)
            status = 200
        case ("GET", "/v1/reading-records") where staleLibraryResponse:
            data = pageJSON(items: [recordJSON(fixture.staleRecord)], page: 1)
            status = 200
        case ("GET", "/v1/user-books"):
            data = pageJSON(
                items: [userBookJSON(mutationAccepted ? fixture.userBook : fixture.initialUserBook)],
                page: 1
            )
            status = 200
        case ("GET", "/v1/reading-records"):
            data = pageJSON(
                items: [recordJSON(mutationAccepted ? fixture.record : fixture.initialRecord)],
                page: 1
            )
            status = 200
        case ("GET", "/v1/clubs"):
            data = clubListJSON(
                clubID: fixture.clubID,
                book: fixture.book,
                clubBookID: fixture.clubBookID,
                trackedPages: fixture.updatedTrackedPages
            )
            status = 200
        case ("GET", "/v1/clubs/\(fixture.clubID)"):
            data = clubJSON(clubID: fixture.clubID)
            status = 200
        case ("GET", "/v1/clubs/\(fixture.clubID)/memberships"):
            data = membershipsJSON
            status = 200
        case ("GET", "/v1/clubs/\(fixture.clubID)/club-books"):
            data = clubBooksJSON(book: fixture.book, clubBookID: fixture.clubBookID)
            status = 200
        case ("GET", "/v1/clubs/\(fixture.clubID)/readings") where failReadings:
            data = errorJSON
            status = 500
        case ("GET", "/v1/clubs/\(fixture.clubID)/readings"):
            data = readingsJSON(
                membershipID: fixture.membershipID,
                clubBookID: fixture.clubBookID,
                trackedPages: fixture.updatedTrackedPages
            )
            status = 200
        default:
            throw URLError(.resourceUnavailable)
        }

        guard let response = HTTPURLResponse(
            url: url,
            statusCode: status,
            httpVersion: nil,
            headerFields: nil
        ) else {
            throw URLError(.badServerResponse)
        }
        return (response, data)
    }

    private var mutationAccepted: Bool {
        lock.lock()
        defer { lock.unlock() }
        return didAcceptMutation
    }

    private var didAcceptMutation = false

    private func markMutationAccepted() {
        lock.lock()
        didAcceptMutation = true
        lock.unlock()
    }

    private var errorJSON: Data {
        Data(#"{"code":"INTERNAL_SERVER_ERROR","message":"Refresh failed"}"#.utf8)
    }

    private var membershipsJSON: Data {
        jsonData([
            "memberships": [[
                "id": "membership-1",
                "role": "member",
                "state": "active",
                "joinedAt": "2026-09-01T00:00:00Z",
                "blockedAt": NSNull(),
                "createdAt": "2026-09-01T00:00:00Z",
                "updatedAt": "2026-09-01T00:00:00Z"
            ]],
            "policy": NSNull()
        ])
    }

    private func pageJSON(items: [Data], page: Int) -> Data {
        jsonData([
            "items": items.map(jsonObject),
            "page": page,
            "hasNextPage": false
        ])
    }

    private func clubJSON(clubID: String) -> Data {
        jsonData([
            "id": clubID,
            "name": clubName,
            "description": NSNull(),
            "image": NSNull(),
            "state": "open",
            "allowsReadingImport": true,
            "readingMode": "free_choice",
            "sharedReadingDurationDays": NSNull(),
            "lateJoinPolicy": NSNull(),
            "closedAt": NSNull(),
            "createdAt": "2026-09-01T00:00:00Z",
            "updatedAt": "2026-09-10T00:00:00Z",
            "viewerMembership": [
                "id": "membership-1",
                "role": "member",
                "state": "active",
                "joinedAt": "2026-09-01T00:00:00Z",
                "blockedAt": NSNull(),
                "createdAt": "2026-09-01T00:00:00Z",
                "updatedAt": "2026-09-01T00:00:00Z"
            ],
            "availableActions": [],
            "isRestricted": isDetailRestricted
        ])
    }

    private func clubListJSON(
        clubID: String,
        book: APIBook,
        clubBookID: String,
        trackedPages: Int
    ) -> Data {
        guard var club = jsonObject(clubJSON(clubID: clubID)) as? [String: Any] else {
            return Data("{}".utf8)
        }
        // The list projection is intentionally stale: it still advertises an unrestricted
        // raw identity while a later detail response carries the current restriction.
        club["isRestricted"] = false
        club["summary"] = [
            "memberCount": 1,
            "bookCount": 1,
            "bookConnections": [[
                "bookId": book.id,
                "externalId": book.externalId ?? "",
                "hasViewerReading": true
            ]],
            "viewerReading": [
                "clubBookId": clubBookID,
                "book": bookObject(book),
                "trackedPages": trackedPages,
                "readerCount": 1
            ]
        ]
        return jsonData([club])
    }

    private func clubBooksJSON(book: APIBook, clubBookID: String) -> Data {
        jsonData([
            "clubBooks": [[
                "id": clubBookID,
                "clubId": "club-1",
                "state": "available",
                "registeredAt": "2026-09-01T00:00:00Z",
                "archivedAt": NSNull(),
                "createdAt": "2026-09-01T00:00:00Z",
                "updatedAt": "2026-09-10T00:00:00Z",
                "book": bookObject(book)
            ]],
            "policy": NSNull(),
            "page": 1,
            "limit": 100,
            "hasNextPage": false
        ])
    }

    private func readingsJSON(
        membershipID: String,
        clubBookID: String,
        trackedPages: Int
    ) -> Data {
        jsonData([
            "readings": [[
                "id": "club-reading-1",
                "clubMembershipId": membershipID,
                "clubBookId": clubBookID,
                "sharedReadingRoundId": NSNull(),
                "lifecycle": "active",
                "trackedPages": trackedPages,
                "outcome": NSNull(),
                "startedAt": "2026-09-01T00:00:00Z",
                "resolvedAt": NSNull()
            ]]
        ])
    }

    private func bookObject(_ book: APIBook) -> [String: Any] {
        [
            "id": book.id,
            "source": book.source,
            "externalId": book.externalId ?? "",
            "title": book.title,
            "subtitle": NSNull(),
            "description": NSNull(),
            "authors": book.authors,
            "pageCount": book.pageCount,
            "publisher": book.publisher,
            "publishedDate": NSNull(),
            "mainCategory": NSNull(),
            "categories": book.categories,
            "coverImageUrl": NSNull(),
            "language": book.language ?? "en",
            "averageRating": NSNull(),
            "ratingsCount": NSNull()
        ]
    }

    private func userBookObject(_ userBook: APIUserBook) -> [String: Any] {
        [
            "id": userBook.id,
            "origin": userBook.origin,
            "rating": userBook.rating ?? NSNull(),
            "notes": userBook.notes ?? [],
            "createdAt": userBook.createdAt,
            "updatedAt": userBook.updatedAt,
            "book": bookObject(userBook.book)
        ]
    }

    private func recordObject(_ record: APIReadingRecord) -> [String: Any] {
        [
            "id": record.id,
            "userBookId": record.userBookId,
            "status": record.status.rawValue,
            "currentPage": record.currentPage,
            "totalPagesSnapshot": record.totalPagesSnapshot,
            "startedAt": record.startedAt ?? NSNull(),
            "completedAt": record.completedAt ?? NSNull(),
            "updatedAt": record.updatedAt,
            "book": bookObject(record.book)
        ]
    }

    private func userBookJSON(_ userBook: APIUserBook) -> Data {
        jsonData(userBookObject(userBook))
    }

    private func annotationJSON(id: String, text: String) -> Data {
        jsonData([
            "annotationId": id,
            "ownerUserBookId": fixture.userBookID,
            "readingRecordId": fixture.record.id,
            "text": text,
            "reaction": NSNull(),
            "visibility": "private",
            "clubBookIds": [],
            "page": NSNull(),
            "totalPagesSnapshot": NSNull(),
            "createdAt": "2026-09-10T00:00:00Z",
            "updatedAt": "2026-09-10T00:00:00Z"
        ])
    }

    private func recordJSON(_ record: APIReadingRecord) -> Data {
        jsonData(recordObject(record))
    }

    private func jsonData(_ object: Any) -> Data {
        (try? JSONSerialization.data(withJSONObject: object, options: [])) ?? Data("{}".utf8)
    }

    private func jsonObject(_ data: Data) -> Any {
        (try? JSONSerialization.jsonObject(with: data, options: [])) ?? NSNull()
    }
}

private extension LibraryClubRefreshTests.Fixture {
    var staleUserBook: APIUserBook {
        APIUserBook(
            id: userBookID,
            origin: userBook.origin,
            rating: 1,
            notes: userBook.notes,
            createdAt: userBook.createdAt,
            updatedAt: "2026-09-09T00:00:00Z",
            book: book
        )
    }

    var staleRecord: APIReadingRecord {
        APIReadingRecord(
            id: record.id,
            userBookId: record.userBookId,
            status: .reading,
            currentPage: 10,
            totalPagesSnapshot: record.totalPagesSnapshot,
            startedAt: record.startedAt,
            completedAt: nil,
            updatedAt: "2026-09-09T00:00:00Z",
            book: book
        )
    }

    var clubBookID: String { "club-book-1" }
    var membershipID: String { "membership-1" }
}

private actor RequestGate {
    private var isOpen = false
    private var enteredCount = 0
    private var entrySatisfied = false
    private var staleLibraryResponsesRemaining = 2
    private var entryWaiters: [CheckedContinuation<Void, Never>] = []
    private var releaseWaiters: [CheckedContinuation<Void, Never>] = []

    func wait() async {
        enteredCount += 1
        if enteredCount >= 2, !entrySatisfied {
            entrySatisfied = true
            let pending = entryWaiters
            entryWaiters.removeAll()
            pending.forEach { $0.resume() }
        }
        if isOpen { return }
        await withCheckedContinuation { releaseWaiters.append($0) }
    }

    func waitForEntry() async {
        if entrySatisfied { return }
        await withCheckedContinuation { entryWaiters.append($0) }
    }

    func waitForInitialLibraryRequest() async -> Bool {
        guard staleLibraryResponsesRemaining > 0 else { return false }
        staleLibraryResponsesRemaining -= 1
        await wait()
        return true
    }

    func release() {
        isOpen = true
        let pending = releaseWaiters
        releaseWaiters.removeAll()
        pending.forEach { $0.resume() }
    }
}
