import Foundation
import XCTest
@testable import Bookclub

extension ClubLifecycleTests {
    func testLifecycleForbiddenFetchRetryNeverRepeatsClosePost() async {
        var postCount = 0
        var fetchCount = 0
        let viewer = makeTestMembership(role: "owner")
        let updated = makeLifecycleTestClub(viewerMembership: viewer)
        let coordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(
                viewerMembership: viewer,
                availableActions: [.close]
            ),
            close: { _ in
                postCount += 1
                throw APIClientError.http(status: 403, code: .known("FORBIDDEN"), message: "changed")
            },
            reopen: { _ in updated },
            fetch: {
                fetchCount += 1
                if fetchCount == 1 { throw URLError(.notConnectedToInternet) }
                return updated
            },
            refresh: { updated },
            idProvider: { "forbidden-fetch-id" }
        )

        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(coordinator.retryTarget, .authoritativeFetch)
        XCTAssertNil(coordinator.pendingMutationID)

        await coordinator.retry()

        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(fetchCount, 2)
        XCTAssertEqual(coordinator.phase, .accessChanged)
    }

    func testLifecycleUnknownHTTPFetchRetryNeverRepeatsClosePost() async {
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
                throw APIClientError.http(status: 500, code: .known("INTERNAL_SERVER_ERROR"), message: "unknown")
            },
            reopen: { _ in closed },
            fetch: {
                fetchCount += 1
                if fetchCount == 1 { throw URLError(.notConnectedToInternet) }
                return closed
            },
            refresh: { closed },
            idProvider: { "unknown-fetch-id" }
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

    func testLifecycleIdempotencyRetryRefreshesOnlyAndBlocksNewIntentUntilRefresh() async {
        var postCount = 0
        var refreshCount = 0
        var generatedIDs = 0
        let viewer = makeTestMembership(role: "owner")
        let open = makeLifecycleTestClub(
            viewerMembership: viewer,
            availableActions: [.close]
        )
        let coordinator = ClubLifecycleCoordinator(
            club: open,
            close: { _ in
                postCount += 1
                throw APIClientError.http(
                    status: 409,
                    code: .known("IDEMPOTENCY_KEY_REUSED"),
                    message: "implementation failure"
                )
            },
            reopen: { _ in open },
            refresh: {
                refreshCount += 1
                return open
            },
            idProvider: {
                generatedIDs += 1
                return "idempotency-id"
            }
        )

        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(coordinator.retryTarget, .fullRefresh)
        XCTAssertNil(coordinator.pendingMutationID)

        coordinator.requestCloseConfirmation()
        XCTAssertEqual(coordinator.phase, .deterministicFailure)
        XCTAssertEqual(generatedIDs, 1)

        await coordinator.retry()

        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(refreshCount, 1)
        XCTAssertEqual(generatedIDs, 1)
        XCTAssertEqual(coordinator.retryTarget, .none)
        XCTAssertEqual(coordinator.phase, .idle)
    }

    func testReopenProjectionNeverReactivatesWithdrawnReadings() {
        let withdrawn = APIClubReading(
            id: contractFixtureUUID(10),
            clubMembershipId: contractFixtureUUID(3),
            clubBookId: contractFixtureUUID(11),
            trackedPages: 42,
            outcome: "withdrawn",
            startedAt: "2026-08-20T00:00:00Z",
            resolvedAt: "2026-08-24T00:00:00Z"
        )
        let projection = ClubDetailProjection(
            snapshot: ClubSnapshot(
                club: makeTestClub(state: .closed, availableActions: [.reopen]),
                memberships: [],
                membershipPolicy: nil,
                books: [],
                readings: [withdrawn]
            )
        )

        projection.applyReturnedClub(makeTestClub(state: .open, availableActions: [.close]))

        XCTAssertEqual(projection.club?.state, ClubState.open)
        XCTAssertEqual(projection.readings.map(\.outcome), ["withdrawn"])
    }

    func testLifecycleCloseConfirmationDoesNotPostAndCancelAbandonsIntent() async {
        var postCount = 0
        var generatedIDs = 0
        let viewer = makeTestMembership(role: "owner")
        let coordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(
                viewerMembership: viewer,
                availableActions: [.close]
            ),
            close: { _ in
                postCount += 1
                return self.makeLifecycleTestClub(
                    state: .closed,
                    viewerMembership: viewer,
                    availableActions: [.reopen]
                )
            },
            reopen: { _ in
                self.makeLifecycleTestClub(
                    viewerMembership: viewer,
                    availableActions: [.close]
                )
            },
            idProvider: {
                generatedIDs += 1
                return "close-intent-id"
            }
        )

        coordinator.requestCloseConfirmation()
        XCTAssertEqual(coordinator.phase, .confirmingClose)
        XCTAssertEqual(postCount, 0)
        XCTAssertEqual(generatedIDs, 0)

        coordinator.cancel()
        XCTAssertEqual(coordinator.phase, .idle)
        XCTAssertNil(coordinator.pendingMutationID)
        XCTAssertEqual(postCount, 0)
    }

    func testLifecycleCloseInstallsReturnedClubBeforeOneRefreshLibraryReloadAndAnnouncement() async {
        var events: [String] = []
        let viewer = makeTestMembership(role: "owner")
        let returned = makeLifecycleTestClub(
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
                events.append("post")
                return returned
            },
            reopen: { _ in returned },
            refresh: {
                events.append("detail-refresh")
                return returned
            },
            reloadLibrary: {
                events.append("library-reload")
            },
            installReturnedClub: { club in
                events.append("install-\(club.state.rawValue)")
            },
            announce: { event in
                if case .mutationSucceeded(.close) = event {
                    events.append("announce-close")
                }
            },
            returnedClubInstalled: { operation in
                if operation == .close {
                    events.append("dismiss-close-sheet")
                }
            },
            idProvider: { "close-intent-id" }
        )

        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()

        XCTAssertEqual(
            events,
            [
                "post",
                "install-closed",
                "dismiss-close-sheet",
                "detail-refresh",
                "library-reload",
                "announce-close"
            ]
        )
        XCTAssertEqual(coordinator.club?.state, ClubState.closed)
        XCTAssertEqual(coordinator.phase, .idle)
        XCTAssertNil(coordinator.pendingMutationID)
    }

    func testAcceptedCloseSheetDismissalDoesNotCancelRefreshFailureButManualDismissalDoes() async {
        var acceptedPolicy = ClubCloseSheetPresentationPolicy()

        var postCount = 0
        var refreshCount = 0
        var announcements = 0
        var sheetPresented = true
        let viewer = makeTestMembership(role: "owner")
        let returned = makeLifecycleTestClub(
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
                return returned
            },
            reopen: { _ in returned },
            refresh: {
                refreshCount += 1
                if refreshCount == 1 {
                    throw APIClientError.transport(URLError(.timedOut))
                }
                return returned
            },
            announce: { _ in announcements += 1 },
            returnedClubInstalled: { operation in
                if operation == .close {
                    acceptedPolicy.markAcceptedMutationDismissal()
                    sheetPresented = false
                }
            },
            idProvider: { "close-intent-id" }
        )

        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()

        XCTAssertFalse(sheetPresented)
        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.retryTarget, .fullRefresh)
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(announcements, 0)

        // The accepted dismissal is a presentation event, not cancellation. A
        // refresh failure remains actionable and retrying it must not POST again.
        XCTAssertEqual(acceptedPolicy.consumeDismissal(), .acceptedMutation)
        await coordinator.retry()
        XCTAssertEqual(coordinator.phase, .idle)
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(refreshCount, 2)
        XCTAssertEqual(announcements, 1)

        var manualPolicy = ClubCloseSheetPresentationPolicy()
        let manualDismissal = manualPolicy.consumeDismissal()
        XCTAssertEqual(manualDismissal, .manual)
        coordinator.adopt(makeLifecycleTestClub(
            viewerMembership: viewer,
            availableActions: [.close]
        ))
        coordinator.requestCloseConfirmation()
        XCTAssertEqual(coordinator.phase, .confirmingClose)
        coordinator.cancel()
        XCTAssertEqual(coordinator.phase, .idle)
    }
}
