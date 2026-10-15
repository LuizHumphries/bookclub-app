import Foundation
import XCTest
@testable import Bookclub

extension LibraryTests {
    func testReloadGenerationFencesOldSuccessAfterNewError() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-reload-error-fence")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let clubService = ClubService(client: authService.apiClient)
        let store = LibraryStore(
            service: UserBookService(client: authService.apiClient),
            clubService: clubService
        )
        let oldStarted = expectation(description: "old reload started")
        let newStarted = expectation(description: "new reload started")
        let oldGate = InvitationAcceptanceGate()
        let requestCounter = RequestCounter()

        MockURLProtocol.asyncRequestHandler = { request in
            switch request.url?.path {
            case "/v1/clubs":
                let requestNumber = await requestCounter.next()

                if requestNumber == 1 {
                    oldStarted.fulfill()
                    await oldGate.wait()
                    let club = Self.clubResponseJSON(id: "club-old-z")
                    return (
                        try Self.emptyResponse(for: request, status: 200),
                        Data("[\(String(decoding: club, as: UTF8.self))]".utf8)
                    )
                }

                newStarted.fulfill()
                throw URLError(.notConnectedToInternet)
            case "/v1/user-books", "/v1/reading-records":
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data(#"{"items":[],"page":1,"hasNextPage":false}"#.utf8)
                )
            default:
                return (try Self.emptyResponse(for: request, status: 500), Data())
            }
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        let oldReload = Task { await store.reload() }
        await fulfillment(of: [oldStarted], timeout: 1)
        let newReload = Task { await store.reload() }
        await fulfillment(of: [newStarted], timeout: 1)

        // The current generation fails first. Its error is visible and its terminal
        // phase owns isLoading; the older success is released only afterwards.
        _ = await newReload.value
        XCTAssertFalse(store.isLoading)
        XCTAssertTrue(store.loadFailed)
        XCTAssertEqual(store.clubs.map(\.id), [])
        XCTAssertNil(clubService.snapshot(for: "club-old-z"))

        await oldGate.open()
        _ = await oldReload.value
        XCTAssertFalse(store.isLoading)
        XCTAssertTrue(store.loadFailed)
        XCTAssertEqual(store.clubs.map(\.id), [])
        XCTAssertNil(clubService.snapshot(for: "club-old-z"))
    }

    func testAcceptedOverlaySurvivesFirstReconciliationAndRetiresOnLaterResponse() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-overlay-reconcile")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let store = LibraryStore(clubService: ClubService(client: authService.apiClient))
        let requestCounter = RequestCounter()

        MockURLProtocol.asyncRequestHandler = { request in
            guard request.url?.path == "/v1/clubs" else {
                return (try Self.emptyResponse(for: request, status: 500), Data())
            }

            let requestNumber = await requestCounter.next()

            if requestNumber == 1 {
                // The accepted Club is not visible in the eventually-consistent list yet.
                return (try Self.emptyResponse(for: request, status: 200), Data("[]".utf8))
            }

            let club = Self.clubResponseJSON(id: "club-overlay-x")
            return (
                try Self.emptyResponse(for: request, status: 200),
                Data("[\(String(decoding: club, as: UTF8.self))]".utf8)
            )
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        store.upsertAcceptedClub(makeTestClub(id: "club-overlay-x"))
        _ = await store.reloadClubs()
        XCTAssertEqual(store.clubs.map(\.id), ["club-overlay-x"])

        _ = await store.reloadClubs()
        XCTAssertEqual(store.clubs.map(\.id), ["club-overlay-x"])
        XCTAssertEqual(store.clubs.filter { $0.id == "club-overlay-x" }.count, 1)
        XCTAssertEqual(store.clubs.first?.memberCount, 0)
    }

    func testClubReloadGenerationAndAcceptedOverlaySurviveOutOfOrderEventuallyConsistentResponses() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-club-generation")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let store = LibraryStore(clubService: ClubService(client: authService.apiClient))
        let firstListStarted = expectation(description: "old clubs list started")
        let firstListGate = InvitationAcceptanceGate()
        let requestCounter = RequestCounter()

        MockURLProtocol.asyncRequestHandler = { request in
            let path = request.url?.path ?? ""
            if path == "/v1/clubs" {
                let requestNumber = await requestCounter.next()

                switch requestNumber {
                case 1:
                    firstListStarted.fulfill()
                    await firstListGate.wait()
                    return (try Self.emptyResponse(for: request, status: 200), Data("[]".utf8))
                case 2:
                    // The newer response still reflects eventual consistency and does
                    // not contain the just-accepted club.
                    return (try Self.emptyResponse(for: request, status: 200), Data("[]".utf8))
                default:
                    let club = Self.clubResponseJSON(id: "club-overlay")
                    return (try Self.emptyResponse(for: request, status: 200), Data("[\(String(decoding: club, as: UTF8.self))]".utf8))
                }
            }

            // The summary endpoint tolerates an unavailable detail projection. This
            // keeps the test focused on list-generation ordering while still exercising
            // ClubService.listClubSummaries rather than mutating arrays in the test.
            return (try Self.emptyResponse(for: request, status: 500), Data())
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        let oldReload = Task { await store.reloadClubs() }
        await fulfillment(of: [firstListStarted], timeout: 1)

        store.upsertAcceptedClub(makeTestClub(id: "club-overlay"))

        let newReload = Task { await store.reloadClubs() }
        let newReloadSucceeded = await newReload.value
        XCTAssertTrue(newReloadSucceeded)
        XCTAssertEqual(store.clubs.map(\.id), ["club-overlay"])

        // The old response lands last and must be fenced out by the newer generation.
        await firstListGate.open()
        let oldReloadSucceeded = await oldReload.value
        XCTAssertTrue(oldReloadSucceeded)
        XCTAssertEqual(store.clubs.map(\.id), ["club-overlay"])

        // A later response that actually contains X is now applicable: retire the
        // overlay and keep exactly one server projection, not a duplicate.
        let finalReloadSucceeded = await store.reloadClubs()
        XCTAssertTrue(finalReloadSucceeded)
        XCTAssertEqual(store.clubs.map(\.id), ["club-overlay"])
        XCTAssertEqual(store.clubs.filter { $0.id == "club-overlay" }.count, 1)
        XCTAssertEqual(store.clubs.first?.memberCount, 0)
    }

    func testGlobalReloadAppliesClubsWhenLibraryDomainFails() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-club-reload")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let store = LibraryStore(
            service: UserBookService(client: authService.apiClient),
            clubService: ClubService(client: authService.apiClient)
        )
        let clubJSON = Self.clubResponseJSON(id: "club-independent")
        let clubListJSON = Data(
            "[\(String(decoding: clubJSON, as: UTF8.self))]".utf8
        )

        MockURLProtocol.requestHandler = { request in
            switch request.url?.path {
            case "/v1/clubs":
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    clubListJSON
                )
            case "/v1/clubs/club-independent/memberships":
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data(#"{"memberships":[]}"#.utf8)
                )
            case "/v1/clubs/club-independent/club-books":
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data(#"{"page":1,"limit":100,"hasNextPage":false,"clubBooks":[],"policy":null}"#.utf8)
                )
            case "/v1/clubs/club-independent/readings":
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data(#"{"readings":[]}"#.utf8)
                )
            case "/v1/user-books", "/v1/reading-records":
                throw URLError(.notConnectedToInternet)
            default:
                XCTFail("Unexpected request: \(request.url?.path ?? "missing path")")
                throw URLError(.badURL)
            }
        }
        defer { MockURLProtocol.requestHandler = nil }

        await store.reload()

        XCTAssertEqual(store.clubs.map(\.id), ["club-independent"])
        XCTAssertTrue(store.loadFailed)
    }

    func testRemovingClubTombstonesOldResponsesAndFiltersFirstPostRemovalSnapshot() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-removal-tombstone")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let clubService = ClubService(client: authService.apiClient)
        let store = LibraryStore(
            clubService: clubService,
            clubs: [ClubSummary(apiClub: makeTestClub(id: "club-x"))]
        )
        let oldStarted = expectation(description: "old club response started")
        let oldGate = InvitationAcceptanceGate()
        let requestCounter = RequestCounter()

        MockURLProtocol.asyncRequestHandler = { request in
            guard request.url?.path == "/v1/clubs" else {
                return (try Self.emptyResponse(for: request, status: 500), Data())
            }

            let requestNumber = await requestCounter.next()

            switch requestNumber {
            case 1:
                oldStarted.fulfill()
                await oldGate.wait()
                let club = Self.clubResponseJSON(id: "club-x")
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data("[\(String(decoding: club, as: UTF8.self))]".utf8)
                )
            case 2:
                // The first response after removal is stale on the server. The local
                // tombstone must filter X and remain active.
                let club = Self.clubResponseJSON(id: "club-x")
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data("[\(String(decoding: club, as: UTF8.self))]".utf8)
                )
            default:
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data("[]".utf8)
                )
            }
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        let oldReload = Task { await store.reloadClubs() }
        await fulfillment(of: [oldStarted], timeout: 1)
        store.removeClub(id: "club-x")
        XCTAssertEqual(store.clubs.map(\.id), [])

        await oldGate.open()
        _ = await oldReload.value
        XCTAssertEqual(store.clubs.map(\.id), [])
        XCTAssertNil(clubService.snapshot(for: "club-x"))

        _ = await store.reloadClubs()
        XCTAssertEqual(store.clubs.map(\.id), [])
        XCTAssertNil(clubService.snapshot(for: "club-x"))
        _ = await store.reloadClubs()
        XCTAssertEqual(store.clubs.map(\.id), [])
    }

    func testExplicitRejoinRetiresRemovalTombstoneExactlyOnce() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-removal-rejoin")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let store = LibraryStore(
            clubService: ClubService(client: authService.apiClient),
            clubs: [ClubSummary(apiClub: makeTestClub(id: "club-x"))]
        )

        MockURLProtocol.asyncRequestHandler = { request in
            guard request.url?.path == "/v1/clubs" else {
                return (try Self.emptyResponse(for: request, status: 500), Data())
            }
            let club = Self.clubResponseJSON(id: "club-x")
            return (
                try Self.emptyResponse(for: request, status: 200),
                Data("[\(String(decoding: club, as: UTF8.self))]".utf8)
            )
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        store.removeClub(id: "club-x")
        _ = await store.reloadClubs()
        XCTAssertEqual(store.clubs.map(\.id), [])

        store.upsertAcceptedClub(makeTestClub(id: "club-x"))
        XCTAssertEqual(store.clubs.map(\.id), ["club-x"])
        _ = await store.reloadClubs()
        XCTAssertEqual(store.clubs.map(\.id), ["club-x"])
        XCTAssertEqual(store.clubs.filter { $0.id == "club-x" }.count, 1)
    }

    func testLibraryReloadCannotReplaceReturnedClubWithStaleListProjection() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-lifecycle-overlay")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let service = ClubService(client: authService.apiClient)
        let initial = makeTestClub(state: .open, availableActions: [.close])
        let returned = makeTestClub(state: .closed, availableActions: [.reopen])
        service.store(
            ClubSnapshot(
                club: initial,
                memberships: [],
                membershipPolicy: nil,
                books: [],
                readings: []
            )
        )
        let store = LibraryStore(
            clubService: service,
            clubs: [ClubSummary(apiClub: initial)]
        )
        let requestCounter = RequestCounter()

        MockURLProtocol.asyncRequestHandler = { request in
            if request.url?.path == "/v1/clubs" {
                let requestNumber = await requestCounter.next()
                let source = Self.clubResponseJSON(id: returned.id)
                let response: Data
                if requestNumber == 1 {
                    response = source
                } else {
                    response = Data(
                        String(decoding: source, as: UTF8.self)
                            .replacingOccurrences(of: "\"state\":\"open\"", with: "\"state\":\"closed\"")
                            .replacingOccurrences(of: "\"closedAt\":null", with: "\"closedAt\":\"2026-08-24T00:00:00Z\"")
                            .replacingOccurrences(of: "\"availableActions\":[]", with: "\"availableActions\":[\"reopen_club\"]")
                            .data(using: .utf8)!
                    )
                }
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data("[\(String(decoding: response, as: UTF8.self))]".utf8)
                )
            }
            return (try Self.emptyResponse(for: request, status: 500), Data())
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        store.applyUpdatedClub(returned)
        _ = await store.reloadClubs()

        XCTAssertEqual(store.clubs.first?.state, .closed)
        XCTAssertEqual(service.snapshot(for: returned.id)?.club.state, .closed)
        XCTAssertEqual(service.snapshot(for: returned.id)?.club.availableActions, [.reopen])

        _ = await store.reloadClubs()
        XCTAssertEqual(store.clubs.first?.state, .closed)
        XCTAssertEqual(service.snapshot(for: returned.id)?.club.state, .closed)
    }
}
