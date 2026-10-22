import Foundation
import XCTest
@testable import Bookclub

extension LibraryTests {
    func testEqualAndDownwardPageCorrectionsWorkWhenReadingTimezoneSyncFails() async throws {
        for (targetPage, label) in [(12, "equal"), (5, "downward")] {
            let tokenStore = InMemoryTokenStore()
            try tokenStore.save("session-token-\(label)-page-correction")
            let authService = try makeAuthService(tokenStore: tokenStore)
            let entry = makeLibraryEntry(id: "\(label)-correction", status: .reading)
            var syncAttempts = 0
            var requestedPage: Int?
            let service = UserBookService(
                client: authService.apiClient,
                prepareReadingTimeZone: {
                    syncAttempts += 1
                    throw URLError(.notConnectedToInternet)
                }
            )
            let store = LibraryStore(service: service, books: [entry])

            MockURLProtocol.requestHandler = { request in
                XCTAssertEqual(request.url?.path, "/v1/reading-records/record-\(label)-correction/progress")
                XCTAssertEqual(request.httpMethod, "POST")
                let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
                let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
                requestedPage = try XCTUnwrap(json["page"] as? Int)
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data("""
                    {"id":"record-\(label)-correction","userBookId":"\(label)-correction","status":"reading","currentPage":\(targetPage),"totalPagesSnapshot":100,"startedAt":"2026-08-01T00:00:00Z","completedAt":null,"updatedAt":"2026-08-02T00:00:00Z","book":{"id":"book-\(label)-correction","source":"google_books","externalId":"\(label)-correction","title":"A book","subtitle":null,"description":null,"authors":["An author"],"pageCount":100,"publisher":"Publisher","publishedDate":null,"mainCategory":null,"categories":[],"coverImageUrl":null,"language":"en","averageRating":null,"ratingsCount":null}}
                    """.utf8)
                )
            }
            defer { MockURLProtocol.requestHandler = nil }

            let updated = try await store.setPage(targetPage, for: entry.id)

            XCTAssertEqual(syncAttempts, 0, "\(label) page corrections do not add activity")
            XCTAssertEqual(requestedPage, targetPage)
            XCTAssertEqual(updated?.currentPage, targetPage)
            XCTAssertEqual(store.book(id: entry.id)?.currentPage, targetPage)
        }
    }

    func testCompletingAtTheExistingLastPageStillRequiresTimezoneSync() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-complete-timezone")
        let authService = try makeAuthService(tokenStore: tokenStore)
        var entry = makeLibraryEntry(id: "complete-timezone", status: .reading)
        let original = try XCTUnwrap(entry.record)
        entry.record = APIReadingRecord(
            id: original.id,
            userBookId: original.userBookId,
            status: .reading,
            currentPage: 100,
            totalPagesSnapshot: original.totalPagesSnapshot,
            startedAt: original.startedAt,
            completedAt: nil,
            updatedAt: original.updatedAt,
            book: original.book
        )
        var syncAttempts = 0
        var requestPaths: [String] = []
        let service = UserBookService(
            client: authService.apiClient,
            prepareReadingTimeZone: {
                syncAttempts += 1
                throw URLError(.notConnectedToInternet)
            }
        )
        let store = LibraryStore(service: service, books: [entry])
        MockURLProtocol.requestHandler = { request in
            requestPaths.append(request.url?.path ?? "")
            return (
                try Self.emptyResponse(for: request, status: 200),
                Data("""
                {"id":"record-complete-timezone","userBookId":"complete-timezone","status":"reading","currentPage":100,"totalPagesSnapshot":100,"startedAt":"2026-08-01T00:00:00Z","completedAt":null,"updatedAt":"2026-08-02T00:00:00Z","book":{"id":"book-complete-timezone","source":"google_books","externalId":"complete-timezone","title":"A book","subtitle":null,"description":null,"authors":["An author"],"pageCount":100,"publisher":"Publisher","publishedDate":null,"mainCategory":null,"categories":[],"coverImageUrl":null,"language":"en","averageRating":null,"ratingsCount":null}}
                """.utf8)
            )
        }
        defer { MockURLProtocol.requestHandler = nil }

        _ = try await store.setPage(100, for: entry.id)
        do {
            _ = try await store.transition(id: entry.id, to: .complete)
            XCTFail("Completing a reading can create activity even when its page is unchanged")
        } catch let error as URLError {
            XCTAssertEqual(error.code, .notConnectedToInternet)
        }

        XCTAssertEqual(syncAttempts, 1)
        XCTAssertEqual(requestPaths, ["/v1/reading-records/record-complete-timezone/progress"])
        XCTAssertEqual(store.book(id: entry.id)?.status, .reading)
    }

    func testWarmCacheCannotBypassForcedRefreshFailureOrPositiveProgressRetry() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-warm-timezone-cache")
        let authService = try makeAuthService(tokenStore: tokenStore)
        authService.currentUser = AuthUser(
            id: "warm-timezone-reader",
            name: "Reader",
            email: "reader@example.com",
            emailVerified: true,
            image: nil
        )
        let defaults = UserDefaults(suiteName: "reading-timezone-warm-cache.\(UUID().uuidString)")!
        let script = ForcedReadingTimeZoneRefreshScript()
        MockURLProtocol.asyncRequestHandler = { request in
            await script.respond(to: request)
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        var now = Date(timeIntervalSince1970: 1_000)
        let generation = authService.sessionGeneration
        let synchronizer = ReadingTimeZoneSynchronizer(
            settingsService: EngagementSettingsService(client: authService.apiClient),
            defaults: defaults,
            currentTimeZoneIdentifier: { "America/Sao_Paulo" },
            isCurrent: { accountID, currentGeneration in
                authService.currentUser?.id == accountID && authService.sessionGeneration == currentGeneration
            },
            now: { now }
        )
        let initial = try await synchronizer.synchronize(
            accountID: "warm-timezone-reader",
            generation: generation
        )
        XCTAssertEqual(initial.timeZone, "America/Sao_Paulo")

        now.addTimeInterval(11)
        let forcedRefresh = Task {
            try await synchronizer.synchronize(
                accountID: "warm-timezone-reader",
                generation: generation,
                forceRefresh: true
            )
        }
        await script.waitForForcedRefresh()

        let waiterStarted = TestAsyncSignal()
        let waiterFinished = TestAsyncSignal()
        let waiter = Task {
            await waiterStarted.signal()
            let result: Result<EngagementSettings, Error>
            do {
                result = .success(try await synchronizer.synchronize(
                    accountID: "warm-timezone-reader",
                    generation: generation
                ))
            } catch {
                result = .failure(error)
            }
            await waiterFinished.signal()
            return result
        }
        await waiterStarted.wait()
        try await Task.sleep(for: .milliseconds(50))
        let waiterFinishedBeforeRefresh = await waiterFinished.isSignaled()
        XCTAssertFalse(waiterFinishedBeforeRefresh)

        let entry = makeLibraryEntry(id: "warm-cache-book", status: .reading)
        var preparationAttempts = 0
        let service = UserBookService(
            client: authService.apiClient,
            prepareReadingTimeZone: {
                preparationAttempts += 1
                _ = try await synchronizer.synchronize(
                    accountID: "warm-timezone-reader",
                    generation: generation
                )
            }
        )
        let store = LibraryStore(service: service, books: [entry])

        let positiveSaveStarted = TestAsyncSignal()
        let positiveSaveFinished = TestAsyncSignal()
        let positiveSave = Task<Result<LibraryBook?, Error>, Never> {
            await positiveSaveStarted.signal()
            let result: Result<LibraryBook?, Error>
            do {
                result = .success(try await store.setPage(25, for: entry.id))
            } catch {
                result = .failure(error)
            }
            await positiveSaveFinished.signal()
            return result
        }
        await positiveSaveStarted.wait()
        try await Task.sleep(for: .milliseconds(50))
        let positiveSaveFinishedBeforeRefresh = await positiveSaveFinished.isSignaled()
        XCTAssertFalse(positiveSaveFinishedBeforeRefresh)

        await script.releaseForcedRefresh()
        do {
            _ = try await forcedRefresh.value
            XCTFail("A failed foreground refresh must remain a failure")
        } catch {
            // Expected: the forced GET failed.
        }
        let waiterResult = await waiter.value
        if case .success = waiterResult {
            XCTFail("A same-key waiter must observe the forced refresh failure")
        }
        if case .success = await positiveSave.value {
            XCTFail("Positive progress must wait for the forced refresh and remain blocked on failure")
        }
        let requestsAfterActiveRefreshFailure = await script.requests()
        XCTAssertEqual(
            requestsAfterActiveRefreshFailure,
            [
                "GET /v1/engagement-settings",
                "GET /v1/engagement-settings",
            ]
        )

        do {
            _ = try await store.setPage(25, for: entry.id)
            XCTFail("A positive page save must retry synchronization after the failed refresh")
        } catch {
            // Expected: GET 3 fails, and no progress request may be sent.
        }
        XCTAssertEqual(preparationAttempts, 2)
        let requestsAfterFailedRefresh = await script.requests()
        XCTAssertEqual(
            requestsAfterFailedRefresh,
            [
                "GET /v1/engagement-settings",
                "GET /v1/engagement-settings",
                "GET /v1/engagement-settings",
            ]
        )

        let saved = try await store.setPage(25, for: entry.id)
        XCTAssertEqual(saved?.currentPage, 25)
        XCTAssertEqual(preparationAttempts, 3)
        let requestsAfterRetry = await script.requests()
        XCTAssertEqual(
            requestsAfterRetry,
            [
                "GET /v1/engagement-settings",
                "GET /v1/engagement-settings",
                "GET /v1/engagement-settings",
                "GET /v1/engagement-settings",
                "POST /v1/reading-records/record-warm-cache-book/progress",
            ]
        )
    }

    func testAbandonedPassMustStartAgainBeforeDownwardPageIsSaved() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-abandoned-timezone")
        let authService = try makeAuthService(tokenStore: tokenStore)
        var entry = makeLibraryEntry(id: "abandoned-timezone", status: .abandoned)
        let abandoned = try XCTUnwrap(entry.record)
        entry.record = APIReadingRecord(
            id: abandoned.id,
            userBookId: abandoned.userBookId,
            status: .abandoned,
            currentPage: 25,
            totalPagesSnapshot: abandoned.totalPagesSnapshot,
            startedAt: abandoned.startedAt,
            completedAt: nil,
            abandonedAt: abandoned.abandonedAt,
            updatedAt: abandoned.updatedAt,
            book: abandoned.book
        )
        var requests: [String] = []
        var preparationAttempts = 0
        var allowPreparation = false
        let service = UserBookService(
            client: authService.apiClient,
            prepareReadingTimeZone: {
                preparationAttempts += 1
                guard allowPreparation else { throw URLError(.notConnectedToInternet) }
            }
        )
        let store = LibraryStore(service: service, books: [entry])
        MockURLProtocol.requestHandler = { request in
            let path = request.url?.path ?? ""
            requests.append("\(request.httpMethod ?? "") \(path)")
            if path == "/v1/user-books/\(entry.id)/reading-records" {
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data("""
                    {"id":"record-abandoned-restart","userBookId":"abandoned-timezone","status":"reading","currentPage":0,"totalPagesSnapshot":100,"startedAt":"2026-08-03T00:00:00Z","completedAt":null,"updatedAt":"2026-08-03T00:00:00Z","book":{"id":"book-abandoned-timezone","source":"google_books","externalId":"abandoned-timezone","title":"A book","subtitle":null,"description":null,"authors":["An author"],"pageCount":100,"publisher":"Publisher","publishedDate":null,"mainCategory":null,"categories":[],"coverImageUrl":null,"language":"en","averageRating":null,"ratingsCount":null}}
                    """.utf8)
                )
            }
            if path == "/v1/reading-records/record-abandoned-restart/progress" {
                XCTAssertTrue(allowPreparation, "The retry must synchronize before sending positive progress")
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data("""
                    {"id":"record-abandoned-restart","userBookId":"abandoned-timezone","status":"reading","currentPage":12,"totalPagesSnapshot":100,"startedAt":"2026-08-03T00:00:00Z","completedAt":null,"updatedAt":"2026-08-04T00:00:00Z","book":{"id":"book-abandoned-timezone","source":"google_books","externalId":"abandoned-timezone","title":"A book","subtitle":null,"description":null,"authors":["An author"],"pageCount":100,"publisher":"Publisher","publishedDate":null,"mainCategory":null,"categories":[],"coverImageUrl":null,"language":"en","averageRating":null,"ratingsCount":null}}
                    """.utf8)
                )
            }
            return (try Self.emptyResponse(for: request, status: 500), Data("unexpected request".utf8))
        }
        defer { MockURLProtocol.requestHandler = nil }

        let started = try await store.startReading(id: entry.id)
        XCTAssertEqual(started?.record?.id, "record-abandoned-restart")
        XCTAssertEqual(started?.currentPage, 0)
        XCTAssertEqual(requests, ["POST /v1/user-books/abandoned-timezone/reading-records"])

        do {
            _ = try await store.setPage(12, for: entry.id)
            XCTFail("Progress on the new pass must wait for timezone preparation")
        } catch let error as URLError {
            XCTAssertEqual(error.code, .notConnectedToInternet)
        }
        XCTAssertEqual(preparationAttempts, 1)
        XCTAssertEqual(requests, ["POST /v1/user-books/abandoned-timezone/reading-records"])
        XCTAssertEqual(store.book(id: entry.id)?.record?.id, "record-abandoned-restart")
        XCTAssertEqual(store.book(id: entry.id)?.currentPage, 0)

        allowPreparation = true
        let saved = try await store.setPage(12, for: entry.id)
        XCTAssertEqual(saved?.currentPage, 12)
        XCTAssertEqual(preparationAttempts, 2)
        XCTAssertEqual(
            requests,
            [
                "POST /v1/user-books/abandoned-timezone/reading-records",
                "POST /v1/reading-records/record-abandoned-restart/progress",
            ]
        )
    }

    func testReadingHistoryKeepsEarlierPassesAndCalculatesDuration() throws {
        let book = APIBook(
            id: "book-1", source: "google_books", externalId: "book-1",
            title: "A book", subtitle: nil, description: nil, authors: ["A reader"],
            pageCount: 100, publisher: "Publisher", publishedDate: nil,
            mainCategory: nil, categories: [], coverImageUrl: nil, language: "en",
            averageRating: nil, ratingsCount: nil
        )
        let previous = APIReadingRecord(
            id: "reading-1", userBookId: "user-book-1", status: .completed,
            currentPage: 100, totalPagesSnapshot: 100,
            startedAt: "2026-08-01T00:00:00Z", completedAt: "2026-08-03T00:00:00Z",
            updatedAt: "2026-08-03T00:00:00Z", book: book
        )
        let current = APIReadingRecord(
            id: "reading-2", userBookId: "user-book-1", status: .reading,
            currentPage: 12, totalPagesSnapshot: 100,
            startedAt: "2026-08-04T00:00:00Z", completedAt: nil,
            updatedAt: "2026-08-04T00:00:00Z", book: book
        )
        let entry = LibraryBook(
            userBook: APIUserBook(
                id: "user-book-1", origin: "personal", rating: nil, notes: [],
                createdAt: "2026-08-01T00:00:00Z", updatedAt: "2026-08-04T00:00:00Z", book: book
            ),
            record: current,
            history: [current, previous]
        )

        XCTAssertEqual(entry.previousReadings.map(\.id), ["reading-1"])
        XCTAssertEqual(try XCTUnwrap(previous.elapsedDuration), 172_800, accuracy: 0.1)

        let wantToRead = LibraryBook(
            userBook: APIUserBook(
                id: "user-book-2", origin: "personal", rating: nil, notes: [],
                createdAt: "2026-08-05T00:00:00Z", updatedAt: "2026-08-05T00:00:00Z", book: book
            ),
            record: nil
        )
        let store = LibraryStore(books: [wantToRead])

        XCTAssertTrue(wantToRead.isWantToRead)
        XCTAssertEqual(store.entries(for: .wantToRead).map(\.id), ["user-book-2"])
        XCTAssertEqual(store.activeReading?.id, "user-book-2")
    }

    func testLibraryQuerySortsAndFiltersAgainstTheSelectedRecordAndLocalDate() throws {
        func book(_ id: String, _ title: String, _ categories: [String]) -> APIBook {
            APIBook(
                id: id, source: "google_books", externalId: id, title: title, subtitle: nil,
                description: nil, authors: ["Author"], pageCount: 336, publisher: "Publisher",
                publishedDate: nil, mainCategory: nil, categories: categories, coverImageUrl: nil,
                language: "en", averageRating: nil, ratingsCount: nil
            )
        }

        let b1 = book("b1", "Élan", [" Fantasy ", "fantasy"])
        let b2 = book("b2", "A book", ["Fantasy"])
        let b3 = book("b3", "The book", [])
        let b1Record = APIReadingRecord(
            id: "r1", userBookId: "b1", status: .completed, currentPage: 336, totalPagesSnapshot: 336,
            startedAt: "2026-01-01T00:00:00Z", completedAt: "2024-02-29T12:00:00.000Z",
            updatedAt: "2026-09-03T00:00:00Z", book: b1
        )
        let b2Old = APIReadingRecord(
            id: "r2-old", userBookId: "b2", status: .completed, currentPage: 336, totalPagesSnapshot: 336,
            startedAt: "2020-01-01T00:00:00Z", completedAt: "2020-01-01T00:00:00Z",
            updatedAt: "2026-01-01T00:00:00Z", book: b2
        )
        let b2Current = APIReadingRecord(
            id: "r2", userBookId: "b2", status: .paused, currentPage: 12, totalPagesSnapshot: 336,
            startedAt: "2026-09-01T00:00:00Z", completedAt: nil,
            updatedAt: "2026-09-02T00:00:00Z", book: b2
        )
        let b3Record = APIReadingRecord(
            id: "r3", userBookId: "b3", status: .completed, currentPage: 336, totalPagesSnapshot: 336,
            startedAt: "2026-01-01T00:00:00Z", completedAt: nil,
            updatedAt: "2026-09-04T00:00:00Z", book: b3
        )
        let entries = [
            LibraryBook(
                userBook: APIUserBook(id: "b1", origin: "personal", rating: nil, notes: [], createdAt: "2026-01-01T00:00:00Z", updatedAt: "2026-09-01T00:00:00Z", book: b1),
                record: b1Record, history: [b1Record]
            ),
            LibraryBook(
                userBook: APIUserBook(id: "b2", origin: "personal", rating: nil, notes: [], createdAt: "2024-03-01T01:00:00Z", updatedAt: "2026-09-05T00:00:00Z", book: b2),
                record: b2Current, history: [b2Old, b2Current]
            ),
            LibraryBook(
                userBook: APIUserBook(id: "b3", origin: "personal", rating: nil, notes: [], createdAt: "2026-03-01T00:00:00Z", updatedAt: "2026-08-01T00:00:00Z", book: b3),
                record: b3Record, history: [b3Record]
            )
        ]
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "America/Sao_Paulo")!

        XCTAssertEqual(LibraryQuery(sort: .latestActivity).applying(to: entries, filter: .all).map(\.id), ["b2", "b3", "b1"])
        XCTAssertEqual(LibraryQuery(sort: .dateAdded).applying(to: entries, filter: .all).map(\.id), ["b3", "b1", "b2"])
        XCTAssertEqual(LibraryQuery(sort: .titleAZ).applying(to: entries, filter: .all).map(\.id), ["b2", "b1", "b3"])
        XCTAssertEqual(LibraryQuery(sort: .titleZA).applying(to: entries, filter: .all).map(\.id), ["b3", "b1", "b2"])
        XCTAssertEqual(
            LibraryQuery(date: .year(2024)).applying(to: entries, filter: .all, calendar: calendar).map(\.id),
            ["b2", "b1"]
        )
        XCTAssertEqual(
            LibraryQuery(date: .custom(start: calendar.date(from: DateComponents(year: 2024, month: 2, day: 29))!, end: calendar.date(from: DateComponents(year: 2024, month: 2, day: 29))!))
                .applying(to: entries, filter: .all, calendar: calendar).map(\.id),
            ["b2", "b1"]
        )
        XCTAssertEqual(
            LibraryQuery(genre: .unknown).applying(to: entries, filter: .all).map(\.id),
            ["b3"]
        )
        XCTAssertEqual(
            LibraryQuery(genre: .category("fantasy"), date: .year(2024))
                .applying(to: entries, filter: .finished, calendar: calendar).map(\.id),
            ["b1"]
        )
        let specialCaseBook = book("b4", "Straße", ["  FANTASY\u{00A0}  "])
        let specialCaseEntry = LibraryBook(
            userBook: APIUserBook(
                id: "b4", origin: "personal", rating: nil, notes: [],
                createdAt: "2026-01-01T00:00:00Z", updatedAt: "2026-01-01T00:00:00Z",
                book: specialCaseBook
            ),
            record: nil
        )
        XCTAssertEqual(
            LibraryQuery(genre: .category("fantasy"))
                .applying(to: [specialCaseEntry], filter: .all).map(\.id),
            ["b4"]
        )
        XCTAssertEqual(entries[1].selectedLibraryDate, APITimestamp.parse("2024-03-01T01:00:00Z"))
        XCTAssertNil(entries[2].selectedLibraryDate)
    }

    func testLibraryQueryEmptyResetClearsOnlyGenreAndDateFilters() {
        let query = LibraryQuery(sort: .titleZA, genre: .unknown, date: .year(2024))

        XCTAssertTrue(query.hasContentFilters)
        let cleared = query.withoutContentFilters
        XCTAssertEqual(cleared.sort, .titleZA)
        XCTAssertFalse(cleared.hasContentFilters)
    }

    func testDeleteReadingRecordUsesAuthenticatedDeleteAndMutationID() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-1")
        let configuration = try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "https://bookclub-api-staging.vercel.app",
            "APP_LINK_BASE_URL": "https://bookclub-api-staging.vercel.app"
        ])
        let sessionConfiguration = URLSessionConfiguration.ephemeral
        sessionConfiguration.protocolClasses = [MockURLProtocol.self]
        let client = APIClient(
            baseURL: configuration.apiBaseURL,
            session: URLSession(configuration: sessionConfiguration),
            tokenStore: tokenStore
        )
        let service = UserBookService(client: client)
        defer { MockURLProtocol.requestHandler = nil }

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "DELETE")
            XCTAssertEqual(request.url?.path, "/v1/reading-records/reading-1")
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-1"
            )

            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(
                JSONSerialization.jsonObject(with: body) as? [String: String]
            )
            XCTAssertFalse(json["clientMutationId"]?.isEmpty ?? true)

            return (try Self.emptyResponse(for: request, status: 204), Data())
        }

        try await service.deleteReadingRecord(recordID: "reading-1")
    }

    func testReadAgainCreatesNewPassAndKeepsCompletedRecord() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-return-to-reading")
        let authService = try makeAuthService(tokenStore: tokenStore)
        var finished = makeLibraryEntry(id: "finished-book", status: .completed)
        finished.history = [try XCTUnwrap(finished.record)]
        let store = LibraryStore(
            service: UserBookService(client: authService.apiClient),
            books: [finished]
        )

        MockURLProtocol.requestHandler = { request in
            switch request.url?.path {
            case "/v1/user-books/finished-book/reading-records":
                XCTAssertEqual(request.httpMethod, "POST")
                let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
                let json = try XCTUnwrap(
                    JSONSerialization.jsonObject(with: body) as? [String: String]
                )
                XCTAssertEqual(json["entryMode"], "live")
                XCTAssertFalse(json["clientMutationId"]?.isEmpty ?? true)
                return (
                    try Self.emptyResponse(for: request, status: 201),
                    Data(#"{"id":"record-returned","userBookId":"finished-book","status":"reading","currentPage":0,"totalPagesSnapshot":100,"startedAt":"2026-08-03T00:00:00Z","completedAt":null,"updatedAt":"2026-08-03T00:00:00Z","book":{"id":"book-finished-book","source":"google_books","externalId":"finished-book","title":"A book","subtitle":null,"description":null,"authors":["An author"],"pageCount":100,"publisher":"Publisher","publishedDate":null,"mainCategory":null,"categories":[],"coverImageUrl":null,"language":"en","averageRating":null,"ratingsCount":null}}"#.utf8)
                )
            case "/v1/reading-records/record-finished-book/reset":
                return (
                    try Self.emptyResponse(for: request, status: 409),
                    Data(#"{"code":"INVALID_READING_RECORD_TRANSITION","message":"Completed reading records are final."}"#.utf8)
                )
            default:
                XCTFail("Unexpected request: \(request.url?.path ?? "missing path")")
                throw URLError(.badURL)
            }
        }
        defer { MockURLProtocol.requestHandler = nil }

        let result = try await store.startReading(id: "finished-book")
        let reopened = try XCTUnwrap(result)

        XCTAssertEqual(reopened.record?.id, "record-returned")
        XCTAssertEqual(reopened.status, .reading)
        XCTAssertEqual(reopened.currentPage, 0)
        XCTAssertEqual(reopened.previousReadings.map(\.id), ["record-finished-book"])
    }

    func testDidNotFinishReplacesMistakenCompletionWithActiveReading() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-did-not-finish")
        let authService = try makeAuthService(tokenStore: tokenStore)
        var finished = makeLibraryEntry(id: "mistaken-finish", status: .completed)
        let mistakenCompletion = try XCTUnwrap(finished.record)
        let previousCompletion = APIReadingRecord(
            id: "record-previous", userBookId: finished.id, status: .completed,
            currentPage: 100, totalPagesSnapshot: 100,
            startedAt: "2026-07-01T00:00:00Z",
            completedAt: "2026-07-02T00:00:00Z",
            updatedAt: "2026-07-02T00:00:00Z", book: finished.book
        )
        finished.history = [previousCompletion, mistakenCompletion]
        let journalPersistence = InMemoryPendingMutationJournalDataStore()
        let pendingMutationJournal = KeychainPendingMutationJournal(dataStore: journalPersistence)
        let pendingMutationAccountScope = PendingMutationAccountScope(
            accountID: "account-a",
            journal: pendingMutationJournal
        )
        let store = LibraryStore(
            service: UserBookService(client: authService.apiClient),
            books: [finished],
            pendingMutationJournal: pendingMutationJournal,
            pendingMutationAccountScope: pendingMutationAccountScope
        )
        let requestCounter = RequestCounter()

        MockURLProtocol.asyncRequestHandler = { request in
            let requestNumber = await requestCounter.next()
            switch request.url?.path {
            case "/v1/reading-records/record-mistaken-finish":
                XCTAssertEqual(requestNumber, 1)
                XCTAssertEqual(request.httpMethod, "DELETE")
                let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
                let json = try XCTUnwrap(
                    JSONSerialization.jsonObject(with: body) as? [String: String]
                )
                XCTAssertFalse(json["clientMutationId"]?.isEmpty ?? true)
                return (try Self.emptyResponse(for: request, status: 204), Data())
            case "/v1/user-books/mistaken-finish/reading-records":
                XCTAssertEqual(requestNumber, 2)
                XCTAssertEqual(request.httpMethod, "POST")
                return (
                    try Self.emptyResponse(for: request, status: 201),
                    Data(#"{"id":"record-corrected","userBookId":"mistaken-finish","status":"reading","currentPage":0,"totalPagesSnapshot":100,"startedAt":"2026-08-03T00:00:00Z","completedAt":null,"updatedAt":"2026-08-03T00:00:00Z","book":{"id":"book-mistaken-finish","source":"google_books","externalId":"mistaken-finish","title":"A book","subtitle":null,"description":null,"authors":["An author"],"pageCount":100,"publisher":"Publisher","publishedDate":null,"mainCategory":null,"categories":[],"coverImageUrl":null,"language":"en","averageRating":null,"ratingsCount":null}}"#.utf8)
                )
            case "/v1/reading-records/record-mistaken-finish/reset":
                return (
                    try Self.emptyResponse(for: request, status: 409),
                    Data(#"{"code":"INVALID_READING_RECORD_TRANSITION","message":"Completed reading records are final."}"#.utf8)
                )
            default:
                XCTFail("Unexpected request: \(request.url?.path ?? "missing path")")
                throw URLError(.badURL)
            }
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        let result = try await store.correctMistakenCompletion(id: "mistaken-finish")
        let corrected = try XCTUnwrap(result)

        let completedRequestCount = await requestCounter.count()
        XCTAssertEqual(completedRequestCount, 2)
        XCTAssertEqual(corrected.record?.id, "record-corrected")
        XCTAssertEqual(corrected.status, .reading)
        XCTAssertEqual(corrected.currentPage, 0)
        XCTAssertEqual(corrected.previousReadings.map(\.id), ["record-previous"])
        let persistedJournal = String(
            decoding: try XCTUnwrap(journalPersistence.data),
            as: UTF8.self
        )
        XCTAssertTrue(persistedJournal.contains("reading.correction.delete"))
        XCTAssertTrue(persistedJournal.contains("reading.correction.start"))
        XCTAssertTrue(persistedJournal.contains("\"phase\":\"completed\""))
    }

    func testRestartedCompletionCorrectionUsesOriginalRecordAfterOlderHistoryBecomesCurrent() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-restarted-correction")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let finished = makeLibraryEntry(id: "restarted-correction", status: .completed)
        let oldRecord = try XCTUnwrap(finished.record)
        let olderRecord = APIReadingRecord(
            id: "record-older",
            userBookId: finished.id,
            status: .completed,
            currentPage: 80,
            totalPagesSnapshot: 100,
            startedAt: "2026-07-01T00:00:00Z",
            completedAt: "2026-07-02T00:00:00Z",
            updatedAt: "2026-07-02T00:00:00Z",
            book: finished.book
        )
        let reloaded = LibraryBook(
            userBook: finished.userBook,
            record: olderRecord,
            history: [olderRecord]
        )
        let persistence = InMemoryPendingMutationJournalDataStore()
        let journal = KeychainPendingMutationJournal(dataStore: persistence)
        let scope = PendingMutationAccountScope(accountID: "account-a", journal: journal)
        let deletion = PendingMutationIntentDescriptor(
            operation: "reading.correction.delete",
            target: oldRecord.id,
            payload: finished.id
        )
        let replacement = PendingMutationIntentDescriptor(
            operation: "reading.correction.start",
            target: finished.id,
            payload: oldRecord.id
        )
        let createdAt = Date()
        journal.save(mutationID: "delete-id", intent: deletion, accountID: "account-a", createdAt: createdAt)
        journal.mark(mutationID: "delete-id", intent: deletion, accountID: "account-a", phase: .completed)
        journal.save(mutationID: "replacement-id", intent: replacement, accountID: "account-a", createdAt: createdAt)
        let store = LibraryStore(
            service: UserBookService(client: authService.apiClient),
            books: [reloaded],
            pendingMutationJournal: journal,
            pendingMutationAccountScope: scope
        )

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/user-books/restarted-correction/reading-records")
            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let payload = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: String])
            XCTAssertEqual(payload["clientMutationId"], "replacement-id")
            return (
                try Self.emptyResponse(for: request, status: 201),
                Data(#"{"id":"record-corrected-after-restart","userBookId":"restarted-correction","status":"reading","currentPage":0,"totalPagesSnapshot":100,"startedAt":"2026-08-03T00:00:00Z","completedAt":null,"updatedAt":"2026-08-03T00:00:00Z","book":{"id":"book-restarted-correction","source":"google_books","externalId":"restarted-correction","title":"A book","subtitle":null,"description":null,"authors":["An author"],"pageCount":100,"publisher":"Publisher","publishedDate":null,"mainCategory":null,"categories":[],"coverImageUrl":null,"language":"en","averageRating":null,"ratingsCount":null}}"#.utf8)
            )
        }
        defer { MockURLProtocol.requestHandler = nil }

        let corrected = try await store.correctMistakenCompletion(id: finished.id)

        XCTAssertEqual(corrected?.record?.id, "record-corrected-after-restart")
        XCTAssertEqual(corrected?.previousReadings.map(\.id), [olderRecord.id])
        XCTAssertEqual(journal.latest(for: replacement, accountID: "account-a")?.phase, .completed)
        XCTAssertEqual(journal.latest(for: deletion, accountID: "account-a")?.phase, .completed)
    }
}

private actor ForcedReadingTimeZoneRefreshScript {
    private var settingsReads = 0
    private var recordedRequests: [String] = []
    private var forcedRefreshStarted = false
    private var forcedRefreshWaiters: [CheckedContinuation<Void, Never>] = []
    private var forcedRefreshReleaseContinuation: CheckedContinuation<Void, Never>?

    func respond(to request: URLRequest) async -> (HTTPURLResponse, Data) {
        let method = request.httpMethod ?? ""
        let path = request.url?.path ?? ""
        recordedRequests.append("\(method) \(path)")

        if method == "GET", path == "/v1/engagement-settings" {
            settingsReads += 1
            switch settingsReads {
            case 1, 4:
                return response(request, status: 200, body: settings("America/Sao_Paulo"))
            case 2:
                forcedRefreshStarted = true
                let waiters = forcedRefreshWaiters
                forcedRefreshWaiters.removeAll()
                waiters.forEach { $0.resume() }
                await withCheckedContinuation { forcedRefreshReleaseContinuation = $0 }
                return response(request, status: 503, body: "refresh failed")
            case 3:
                return response(request, status: 503, body: "retry required")
            default:
                return response(request, status: 500, body: "unexpected settings read")
            }
        }

        if method == "POST", path == "/v1/reading-records/record-warm-cache-book/progress" {
            return response(request, status: 200, body: """
            {"id":"record-warm-cache-book","userBookId":"warm-cache-book","status":"reading","currentPage":25,"totalPagesSnapshot":100,"startedAt":"2026-08-01T00:00:00Z","completedAt":null,"updatedAt":"2026-08-04T00:00:00Z","book":{"id":"book-warm-cache-book","source":"google_books","externalId":"warm-cache-book","title":"A book","subtitle":null,"description":null,"authors":["An author"],"pageCount":100,"publisher":"Publisher","publishedDate":null,"mainCategory":null,"categories":[],"coverImageUrl":null,"language":"en","averageRating":null,"ratingsCount":null}}
            """)
        }
        return response(request, status: 500, body: "unexpected request")
    }

    func waitForForcedRefresh() async {
        if forcedRefreshStarted { return }
        await withCheckedContinuation { forcedRefreshWaiters.append($0) }
    }

    func releaseForcedRefresh() {
        forcedRefreshReleaseContinuation?.resume()
        forcedRefreshReleaseContinuation = nil
    }

    func requests() -> [String] { recordedRequests }

    private func settings(_ timeZone: String) -> String {
        """
        {"timeZone":"\(timeZone)","streakReminderEnabled":true,"streakReminderLocalHour":20,"newClubBookNotificationsEnabled":true,"milestoneNotificationEnabled":true,"lastPresentedChangelogSequence":4}
        """
    }

    private func response(_ request: URLRequest, status: Int, body: String) -> (HTTPURLResponse, Data) {
        (
            HTTPURLResponse(url: request.url!, statusCode: status, httpVersion: nil, headerFields: nil)!,
            Data(body.utf8)
        )
    }
}

private actor TestAsyncSignal {
    private var signaled = false
    private var waiters: [CheckedContinuation<Void, Never>] = []

    func signal() {
        signaled = true
        let pending = waiters
        waiters.removeAll()
        pending.forEach { $0.resume() }
    }

    func wait() async {
        if signaled { return }
        await withCheckedContinuation { waiters.append($0) }
    }

    func isSignaled() -> Bool { signaled }
}
