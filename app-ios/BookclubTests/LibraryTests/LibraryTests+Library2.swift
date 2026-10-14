import Foundation
import XCTest
@testable import Bookclub

extension LibraryTests {
    func testLatestCompletedCorrectionDoesNotReviveAnOlderExpiredAttempt() {
        let persistence = InMemoryPendingMutationJournalDataStore()
        let journal = KeychainPendingMutationJournal(dataStore: persistence)
        let deletion = PendingMutationIntentDescriptor(
            operation: "reading.correction.delete",
            target: "old-record",
            payload: "book-1"
        )
        let replacement = PendingMutationIntentDescriptor(
            operation: "reading.correction.start",
            target: "book-1",
            payload: "old-record"
        )
        let oldDate = Date(timeIntervalSince1970: 1_000)
        journal.save(mutationID: "old-delete", intent: deletion, accountID: "account-a", createdAt: oldDate)
        journal.mark(mutationID: "old-delete", intent: deletion, accountID: "account-a", phase: .expired)
        journal.save(mutationID: "old-replacement", intent: replacement, accountID: "account-a", createdAt: oldDate)
        journal.mark(mutationID: "old-replacement", intent: replacement, accountID: "account-a", phase: .expired)
        journal.save(
            mutationID: "new-replacement",
            intent: replacement,
            accountID: "account-a",
            createdAt: Date(timeIntervalSince1970: 2_000)
        )
        journal.mark(mutationID: "new-replacement", intent: replacement, accountID: "account-a", phase: .completed)

        let finished = makeLibraryEntry(id: "book-1", status: nil)
        let store = LibraryStore(
            books: [finished],
            pendingMutationJournal: journal,
            accountID: "account-a"
        )

        XCTAssertFalse(store.hasPendingCompletionCorrection(for: "book-1"))
    }

    func testLibraryPreferredFilterFollowsReadingPriority() {
        let finished = makeLibraryEntry(id: "finished", status: .completed)
        let wantToRead = makeLibraryEntry(id: "want", status: nil)
        let store = LibraryStore(books: [finished, wantToRead])

        XCTAssertEqual(store.preferredLibraryFilter, .wantToRead)

        store.books.insert(makeLibraryEntry(id: "reading", status: .reading), at: 0)
        XCTAssertEqual(store.preferredLibraryFilter, .reading)

        store.books = [makeLibraryEntry(id: "paused", status: .paused), wantToRead]
        XCTAssertEqual(store.preferredLibraryFilter, .wantToRead)

        store.books = [makeLibraryEntry(id: "paused", status: .paused), finished]
        XCTAssertEqual(store.preferredLibraryFilter, .paused)

        store.books = [finished]
        XCTAssertEqual(store.preferredLibraryFilter, .finished)

        store.books = []
        XCTAssertEqual(store.preferredLibraryFilter, .all)
    }

    func testAcceptedClubRemainsVisibleAndRoutesWhenUnrelatedReloadsFail() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-accepted-club")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let store = LibraryStore(
            service: UserBookService(client: authService.apiClient),
            clubService: ClubService(client: authService.apiClient)
        )
        let coordinator = AppLinkCoordinator()
        let token = validInvitationToken("accepted-club")
        let acceptedClub = Self.clubResponseJSON(id: "club-accepted")
        var navigation = AppShellNavigationState()

        MockURLProtocol.requestHandler = { request in
            switch request.url?.path {
            case "/v1/club-invitations/\(token)/accept":
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    acceptedClub
                )
            case "/v1/clubs", "/v1/user-books", "/v1/reading-records":
                throw URLError(.notConnectedToInternet)
            default:
                XCTFail("Unexpected request: \(request.url?.path ?? "missing path")")
                throw URLError(.badURL)
            }
        }
        defer { MockURLProtocol.requestHandler = nil }

        coordinator.stageInvitation(token: token)
        let intentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)
        XCTAssertTrue(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: intentID,
                accept: { token, mutationID in
                    try await store.acceptClubInvitation(
                        token: token,
                        clientMutationID: mutationID
                    )
                },
                reload: {
                    _ = await store.reloadClubs()
                },
                onRequiresAuthentication: {
                    XCTFail("This fixture has an authenticated session")
                },
                onAccepted: { club in
                    navigation.navigate(.club(club.id))
                },
                upsertAcceptedClub: { club in
                    store.upsertAcceptedClub(club)
                }
            )
        )

        await waitForAcceptanceToSettle(coordinator)

        XCTAssertEqual(store.clubs.map(\.id), ["club-accepted"])
        XCTAssertEqual(navigation.selectedTab, .clubs)
        XCTAssertEqual(navigation.path, [.club("club-accepted")])
        XCTAssertNil(coordinator.pendingInvitationToken)

        // The global reload observes all three failures, but its independent-domain
        // policy must preserve the authoritative Club already published by acceptance.
        await store.reload()
        XCTAssertEqual(store.clubs.map(\.id), ["club-accepted"])
        XCTAssertTrue(store.loadFailed)
    }

    func testObsoleteAcceptanceResponseCannotPublishIntoReplacementIntent() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-obsolete-accept")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let store = LibraryStore(clubService: ClubService(client: authService.apiClient))
        let coordinator = AppLinkCoordinator()
        let firstToken = validInvitationToken("obsolete-first")
        let secondToken = validInvitationToken("obsolete-second")
        let firstResponseStarted = expectation(description: "first accept response held")
        let firstResponseGate = InvitationAcceptanceGate()
        var routedClubIDs: [String] = []

        MockURLProtocol.asyncRequestHandler = { request in
            let path = request.url?.path ?? ""
            if path == "/v1/club-invitations/\(firstToken)/accept" {
                firstResponseStarted.fulfill()
                await firstResponseGate.wait()
                return (try Self.emptyResponse(for: request, status: 200), Self.clubResponseJSON(id: "club-first"))
            }
            if path == "/v1/club-invitations/\(secondToken)/accept" {
                return (try Self.emptyResponse(for: request, status: 200), Self.clubResponseJSON(id: "club-second"))
            }
            XCTFail("Unexpected request: \(path)")
            throw URLError(.badURL)
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        coordinator.stageInvitation(token: firstToken)
        let firstIntentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)
        XCTAssertTrue(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: firstIntentID,
                accept: { token, mutationID in
                    try await store.acceptClubInvitation(token: token, clientMutationID: mutationID)
                },
                reload: {},
                onRequiresAuthentication: { XCTFail("The authenticated fixture must not hand off") },
                onAccepted: { routedClubIDs.append($0.id) },
                upsertAcceptedClub: { store.upsertAcceptedClub($0) }
            )
        )
        await fulfillment(of: [firstResponseStarted], timeout: 1)

        coordinator.stageInvitation(token: secondToken)
        let secondIntentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)
        await firstResponseGate.open()
        await waitForAcceptanceToSettle(coordinator)

        // A's 200 arrived after B replaced it. A pure transport cannot publish A, reload,
        // clear B, report an error, or route to A.
        XCTAssertEqual(store.clubs.map(\.id), [])
        XCTAssertEqual(coordinator.pendingInvitationToken, secondToken)
        XCTAssertEqual(coordinator.pendingInvitationIntentID, secondIntentID)
        XCTAssertEqual(coordinator.acceptanceState, .pending)
        XCTAssertNil(coordinator.invitationFailure)
        XCTAssertEqual(routedClubIDs, [])

        XCTAssertTrue(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: secondIntentID,
                accept: { token, mutationID in
                    try await store.acceptClubInvitation(token: token, clientMutationID: mutationID)
                },
                reload: {},
                onRequiresAuthentication: { XCTFail("The authenticated fixture must not hand off") },
                onAccepted: { routedClubIDs.append($0.id) },
                upsertAcceptedClub: { store.upsertAcceptedClub($0) }
            )
        )
        await waitForAcceptanceToSettle(coordinator)

        XCTAssertEqual(store.clubs.map(\.id), ["club-second"])
        XCTAssertEqual(routedClubIDs, ["club-second"])
        XCTAssertNil(coordinator.pendingInvitationToken)
    }

    func testInitialLoadingRetryDoesNotReplaceAResolvedEmptyLibraryDuringLaterRefreshes() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-loading-state")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let store = LibraryStore(service: UserBookService(client: authService.apiClient))
        let initialRetryStarted = expectation(description: "initial retry started")
        let refreshRetryStarted = expectation(description: "refresh retry started")
        let initialGate = InvitationAcceptanceGate()
        let refreshGate = InvitationAcceptanceGate()
        let counter = RequestCounter()

        MockURLProtocol.asyncRequestHandler = { request in
            if request.url?.path == "/v1/user-books" {
                switch await counter.next() {
                case 1, 3:
                    throw URLError(.notConnectedToInternet)
                case 2:
                    initialRetryStarted.fulfill()
                    await initialGate.wait()
                default:
                    refreshRetryStarted.fulfill()
                    await refreshGate.wait()
                }
            }
            return (
                try Self.emptyResponse(for: request, status: 200),
                Data(#"{"items":[],"page":1,"hasNextPage":false}"#.utf8)
            )
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        XCTAssertTrue(store.isInitialLoad)
        let initialResult = await store.reload()
        XCTAssertFalse(initialResult)
        XCTAssertFalse(store.isInitialLoad)

        let initialRetry = Task { await store.reload() }
        await fulfillment(of: [initialRetryStarted], timeout: 1)
        XCTAssertTrue(store.isInitialLoad)
        await initialGate.open()
        let retryResult = await initialRetry.value
        XCTAssertTrue(retryResult)
        XCTAssertFalse(store.isInitialLoad)

        let refreshResult = await store.reload()
        XCTAssertFalse(refreshResult)
        let refreshRetry = Task { await store.reload() }
        await fulfillment(of: [refreshRetryStarted], timeout: 1)
        XCTAssertTrue(store.isLoading)
        XCTAssertFalse(store.isInitialLoad)
        await refreshGate.open()
        _ = await refreshRetry.value
    }

    func testReloadGenerationFencesOldSuccessWhileNewReloadIsLoading() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-reload-success-fence")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let clubService = ClubService(client: authService.apiClient)
        let store = LibraryStore(
            service: UserBookService(client: authService.apiClient),
            clubService: clubService
        )
        let oldStarted = expectation(description: "old reload started")
        let newStarted = expectation(description: "new reload started")
        let oldGate = InvitationAcceptanceGate()
        let newGate = InvitationAcceptanceGate()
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
                await newGate.wait()
                let club = Self.clubResponseJSON(id: "club-new-y")
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data("[\(String(decoding: club, as: UTF8.self))]".utf8)
                )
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

        // Z is the old response. It finishes first, but must not publish clubs, flags,
        // or turn off the loading state owned by Y.
        await oldGate.open()
        _ = await oldReload.value
        XCTAssertTrue(store.isLoading)
        XCTAssertEqual(store.clubs.map(\.id), [])
        XCTAssertFalse(store.loadFailed)
        XCTAssertNil(clubService.snapshot(for: "club-old-z"))
        XCTAssertNil(clubService.snapshot(for: "club-new-y"))

        await newGate.open()
        _ = await newReload.value
        XCTAssertFalse(store.isLoading)
        XCTAssertFalse(store.loadFailed)
        XCTAssertEqual(store.clubs.map(\.id), ["club-new-y"])
        XCTAssertNil(clubService.snapshot(for: "club-old-z"))
        XCTAssertNil(clubService.snapshot(for: "club-new-y"))
    }
}
