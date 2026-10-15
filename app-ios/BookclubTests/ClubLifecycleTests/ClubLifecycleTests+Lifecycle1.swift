import Foundation
import XCTest
@testable import Bookclub

extension ClubLifecycleTests {
    func testReturnedClubProjectionUpdatesStoreAndServiceBeforeLaterRefresh() throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-club-projection")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let service = ClubService(client: authService.apiClient)
        let initial = makeTestClub(state: .open, availableActions: [.close])
        let returned = makeTestClub(state: .closed, availableActions: [.reopen])
        let snapshot = ClubSnapshot(
            club: initial,
            memberships: [],
            membershipPolicy: nil,
            books: [],
            readings: []
        )
        service.store(snapshot)
        let store = LibraryStore(
            clubService: service,
            clubs: [ClubSummary(apiClub: initial)]
        )

        store.applyUpdatedClub(returned)

        XCTAssertEqual(store.clubs.first?.state, ClubState.closed)
        XCTAssertEqual(service.snapshot(for: returned.id)?.club.state, ClubState.closed)
        XCTAssertEqual(service.snapshot(for: returned.id)?.club.availableActions, [.reopen])
    }

    func testSnapshotRefreshInstallsFullProjectionOnlyAfterReturnedClubFence() async {
        let viewer = makeTestMembership(role: "owner")
        let returned = makeLifecycleTestClub(
            state: .closed,
            viewerMembership: viewer,
            availableActions: [.reopen]
        )
        let stale = makeLifecycleTestClub(
            state: .open,
            viewerMembership: viewer,
            availableActions: [.close]
        )
        let staleReading = APIClubReading(
            id: contractFixtureUUID(12),
            clubMembershipId: contractFixtureUUID(3),
            clubBookId: contractFixtureUUID(11),
            trackedPages: 1,
            outcome: nil,
            startedAt: "2026-08-24T00:00:00Z",
            resolvedAt: nil
        )
        let projection = ClubDetailProjection(
            snapshot: ClubSnapshot(
                club: makeLifecycleTestClub(
                    viewerMembership: viewer,
                    availableActions: [.close]
                ),
                memberships: [viewer],
                membershipPolicy: nil,
                books: [],
                readings: []
            )
        )
        var events: [String] = []
        let coordinator = ClubLifecycleCoordinator(
            club: projection.club,
            close: { _ in returned },
            reopen: { _ in returned },
            refreshProjection: {
                events.append("refresh")
                return ClubSnapshot(
                    club: stale,
                    memberships: [viewer],
                    membershipPolicy: nil,
                    books: [],
                    readings: [staleReading]
                )
            },
            reloadLibrary: {
                events.append("library")
            },
            installReturnedClub: { club in
                projection.applyReturnedClub(club)
                events.append("install-\(club.state.rawValue)")
            },
            installRefreshedSnapshot: { snapshot in
                projection.apply(snapshot)
                events.append("projection-\(snapshot.club.state.rawValue)")
            },
            announce: { _ in events.append("announce") },
            idProvider: { "snapshot-fence-id" }
        )

        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()

        XCTAssertEqual(events, ["install-closed", "refresh"])
        XCTAssertEqual(projection.club?.state, .closed)
        XCTAssertTrue(projection.readings.isEmpty)
        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.retryTarget, .fullRefresh)
    }

    func testSnapshotRefreshInstallsReturnedProjectionBeforeLibraryAndAnnouncement() async {
        let viewer = makeTestMembership(role: "owner")
        let returned = makeLifecycleTestClub(
            state: .closed,
            viewerMembership: viewer,
            availableActions: [.reopen]
        )
        let projection = ClubDetailProjection()
        var events: [String] = []
        let coordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(
                viewerMembership: viewer,
                availableActions: [.close]
            ),
            close: { _ in returned },
            reopen: { _ in returned },
            refreshProjection: {
                events.append("refresh")
                return ClubSnapshot(
                    club: returned,
                    memberships: [viewer],
                    membershipPolicy: nil,
                    books: [],
                    readings: []
                )
            },
            reloadLibrary: {
                XCTAssertEqual(projection.club?.state, .closed)
                events.append("library")
            },
            installReturnedClub: { club in
                projection.applyReturnedClub(club)
                events.append("install")
            },
            installRefreshedSnapshot: { snapshot in
                projection.apply(snapshot)
                events.append("projection")
            },
            announce: { _ in
                XCTAssertEqual(projection.club?.state, .closed)
                events.append("announce")
            },
            idProvider: { "snapshot-order-id" }
        )

        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()

        XCTAssertEqual(events, ["install", "refresh", "library", "projection", "announce"])
    }

    func testLifecycleRefreshRejectsStaleProjectionAtomicallyAndRetriesWithoutPosting() async {
        let oldReading = APIClubReading(
            id: contractFixtureUUID(20),
            clubMembershipId: contractFixtureUUID(3),
            clubBookId: contractFixtureUUID(11),
            trackedPages: 1,
            outcome: nil,
            startedAt: "2026-08-20T00:00:00Z",
            resolvedAt: nil
        )
        let staleReading = APIClubReading(
            id: contractFixtureUUID(21),
            clubMembershipId: contractFixtureUUID(3),
            clubBookId: contractFixtureUUID(11),
            trackedPages: 99,
            outcome: nil,
            startedAt: "2026-08-24T00:00:00Z",
            resolvedAt: nil
        )
        let coherentReading = APIClubReading(
            id: contractFixtureUUID(22),
            clubMembershipId: contractFixtureUUID(3),
            clubBookId: contractFixtureUUID(11),
            trackedPages: 42,
            outcome: "withdrawn",
            startedAt: "2026-08-24T00:00:00Z",
            resolvedAt: "2026-08-24T01:00:00Z"
        )
        let viewer = makeTestMembership(role: "owner")
        let initial = makeLifecycleTestClub(
            viewerMembership: viewer,
            availableActions: [.close]
        )
        let returned = makeLifecycleTestClub(
            state: .closed,
            viewerMembership: viewer,
            availableActions: [.reopen]
        )
        let stale = makeLifecycleTestClub(
            state: .open,
            viewerMembership: viewer,
            availableActions: [.close]
        )
        let projection = ClubDetailProjection(
            snapshot: ClubSnapshot(
                club: initial,
                memberships: [viewer],
                membershipPolicy: nil,
                books: [],
                readings: [oldReading]
            )
        )
        var refreshCount = 0
        var postCount = 0
        var libraryRefreshCount = 0
        var events: [String] = []
        let coordinator = ClubLifecycleCoordinator(
            club: initial,
            close: { _ in
                postCount += 1
                events.append("post")
                return returned
            },
            reopen: { _ in returned },
            refreshProjection: {
                refreshCount += 1
                events.append("fetch-\(refreshCount)")
                if refreshCount == 1 {
                    return ClubSnapshot(
                        club: stale,
                        memberships: [viewer],
                        membershipPolicy: nil,
                        books: [],
                        readings: [staleReading]
                    )
                }
                return ClubSnapshot(
                    club: returned,
                    memberships: [viewer],
                    membershipPolicy: nil,
                    books: [],
                    readings: [coherentReading]
                )
            },
            reloadLibrary: {
                libraryRefreshCount += 1
                events.append("library")
            },
            installReturnedClub: { club in
                projection.applyReturnedClub(club)
                events.append("install-returned")
            },
            installRefreshedSnapshot: { snapshot in
                projection.apply(snapshot)
                events.append("install-snapshot")
            },
            announce: { event in
                if case .mutationSucceeded(.close) = event {
                    events.append("announce-close")
                }
            },
            returnedClubInstalled: { _ in
                events.append("sheet-dismiss")
            },
            idProvider: { "atomic-close-id" }
        )

        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()

        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(coordinator.club?.state, .closed)
        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.retryTarget, .fullRefresh)
        XCTAssertEqual(projection.club?.state, .closed)
        XCTAssertEqual(projection.readings.map(\.id), [oldReading.id])
        XCTAssertEqual(libraryRefreshCount, 0)
        XCTAssertFalse(events.contains("install-snapshot"))
        XCTAssertFalse(events.contains("announce-close"))
        XCTAssertEqual(Array(events.prefix(3)), ["post", "install-returned", "sheet-dismiss"])

        await coordinator.retry()

        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(coordinator.phase, .idle)
        XCTAssertEqual(coordinator.retryTarget, .none)
        XCTAssertEqual(projection.club?.state, .closed)
        XCTAssertEqual(projection.readings.map(\.id), [coherentReading.id])
        XCTAssertEqual(libraryRefreshCount, 1)
        XCTAssertEqual(events.suffix(4), ["fetch-2", "library", "install-snapshot", "announce-close"])
    }

    func testLifecycleConflictFetchRetryNeverRepeatsClosePost() async {
        var postCount = 0
        var fetchCount = 0
        let viewer = makeTestMembership(role: "owner")
        let closed = makeLifecycleTestClub(
            state: .closed,
            viewerMembership: viewer,
            availableActions: [.reopen]
        )
        let coordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(
                viewerMembership: viewer,
                availableActions: [.close]
            ),
            close: { _ in
                postCount += 1
                throw APIClientError.http(status: 409, code: .known("CLUB_CLOSED"), message: "closed")
            },
            reopen: { _ in closed },
            fetch: {
                fetchCount += 1
                if fetchCount == 1 { throw URLError(.notConnectedToInternet) }
                return closed
            },
            refresh: { closed },
            idProvider: { "conflict-fetch-id" }
        )

        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(coordinator.retryTarget, .authoritativeFetch)
        XCTAssertNil(coordinator.pendingMutationID)

        await coordinator.retry()

        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(fetchCount, 2)
        XCTAssertEqual(coordinator.phase, .idle)
    }

    func testLifecycleNotFoundFetchRetryNeverRepeatsClosePost() async {
        var postCount = 0
        var fetchCount = 0
        let viewer = makeTestMembership(role: "owner")
        let stillVisible = makeLifecycleTestClub(
            viewerMembership: viewer,
            availableActions: [.close]
        )
        let coordinator = ClubLifecycleCoordinator(
            club: stillVisible,
            close: { _ in
                postCount += 1
                throw APIClientError.http(status: 404, code: .known("NOT_FOUND"), message: "stale")
            },
            reopen: { _ in stillVisible },
            fetch: {
                fetchCount += 1
                if fetchCount == 1 { throw URLError(.notConnectedToInternet) }
                return stillVisible
            },
            refresh: { stillVisible },
            idProvider: { "not-found-fetch-id" }
        )

        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(coordinator.retryTarget, .authoritativeFetch)
        XCTAssertNil(coordinator.pendingMutationID)

        await coordinator.retry()

        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(fetchCount, 2)
        XCTAssertEqual(coordinator.phase, .idle)
    }
}
