import Foundation
import XCTest
@testable import Bookclub

extension ClubLifecycleTests {
    func testLifecycleConnectivityRetryUsesSameIDForCloseAndReopenAndCancelClearsIt() async {
        var closeIDs: [String] = []
        var reopenIDs: [String] = []
        var closeAttempts = 0
        var reopenAttempts = 0
        let viewer = makeTestMembership(role: "owner")
        let closed = makeLifecycleTestClub(
            state: .closed,
            viewerMembership: viewer,
            availableActions: [.reopen]
        )
        let open = makeLifecycleTestClub(
            state: .open,
            viewerMembership: viewer,
            availableActions: [.close]
        )
        let coordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(
                viewerMembership: viewer,
                availableActions: [.close]
            ),
            close: { id in
                closeIDs.append(id)
                closeAttempts += 1
                if closeAttempts == 1 {
                    throw APIClientError.transport(URLError(.notConnectedToInternet))
                }
                return closed
            },
            reopen: { id in
                reopenIDs.append(id)
                reopenAttempts += 1
                if reopenAttempts == 1 {
                    throw APIClientError.transport(URLError(.notConnectedToInternet))
                }
                return open
            },
            refresh: { closed },
            idProvider: {
                closeAttempts == 0 ? "close-intent-id" : "reopen-intent-id"
            }
        )

        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()
        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.pendingMutationID, "close-intent-id")
        await coordinator.retry()
        XCTAssertEqual(closeIDs, ["close-intent-id", "close-intent-id"])

        coordinator.adopt(closed)
        await coordinator.reopen()
        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.pendingMutationID, "reopen-intent-id")
        coordinator.cancel()
        XCTAssertNil(coordinator.pendingMutationID)
        XCTAssertEqual(reopenIDs, ["reopen-intent-id"])
    }

    func testLifecycleRefreshFailurePreservesReturnedClubAndRetryDoesNotRepeatMutation() async {
        var postCount = 0
        var refreshCount = 0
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
            idProvider: { "close-intent-id" }
        )

        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()
        XCTAssertEqual(coordinator.club?.state, ClubState.closed)
        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.failure, .refresh)
        XCTAssertEqual(postCount, 1)

        await coordinator.retry()
        XCTAssertEqual(coordinator.phase, .idle)
        XCTAssertEqual(coordinator.club?.state, ClubState.closed)
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(refreshCount, 2)
    }

    func testLifecycleStaleRefreshCannotOverwriteReturnedClub() async {
        let viewer = makeTestMembership(role: "owner")
        let returned = makeLifecycleTestClub(
            state: .closed,
            viewerMembership: viewer,
            availableActions: [.reopen]
        )
        let staleOpen = makeLifecycleTestClub(
            state: .open,
            viewerMembership: viewer,
            availableActions: [.close]
        )
        let coordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(
                viewerMembership: viewer,
                availableActions: [.close]
            ),
            close: { _ in returned },
            reopen: { _ in returned },
            refresh: { staleOpen },
            idProvider: { "close-intent-id" }
        )

        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()

        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.retryTarget, .fullRefresh)
        XCTAssertEqual(coordinator.club?.state, ClubState.closed)
        XCTAssertEqual(coordinator.club?.availableActions, [.reopen])
    }

    func testLifecycleMutationFencesRefreshStartedBeforePost() async {
        let staleRefreshStarted = expectation(description: "stale refresh started")
        let staleRefreshGate = InvitationAcceptanceGate()
        var refreshCount = 0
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
            close: { _ in returned },
            reopen: { _ in returned },
            refresh: {
                refreshCount += 1
                if refreshCount == 1 {
                    staleRefreshStarted.fulfill()
                    await staleRefreshGate.wait()
                    return self.makeLifecycleTestClub(
                        viewerMembership: viewer,
                        availableActions: [.close]
                    )
                }
                return returned
            },
            idProvider: { "close-intent-id" }
        )

        let staleRefresh = Task { await coordinator.refresh() }
        await fulfillment(of: [staleRefreshStarted], timeout: 1)

        // The close intent replaces the old GET generation while that GET is still
        // suspended. Its response must not be allowed to overwrite the returned Club.
        coordinator.requestCloseConfirmation()
        XCTAssertEqual(coordinator.phase, .confirmingClose)
        await coordinator.confirmClose()
        XCTAssertEqual(coordinator.club?.state, ClubState.closed)

        await staleRefreshGate.open()
        await staleRefresh.value

        XCTAssertEqual(coordinator.club?.state, ClubState.closed)
        XCTAssertEqual(coordinator.phase, .idle)
        XCTAssertEqual(refreshCount, 2)
    }

    func testLifecycleConflictConvergesFromAuthoritativeFetchWithoutSecondPost() async {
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
                throw APIClientError.http(
                    status: 409,
                    code: .known("CLUB_CLOSED"),
                    message: "already closed"
                )
            },
            reopen: { _ in closed },
            fetch: {
                fetchCount += 1
                return closed
            },
            refresh: { closed },
            idProvider: { "close-intent-id" }
        )

        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()

        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(fetchCount, 1)
        XCTAssertEqual(coordinator.club?.state, ClubState.closed)
        XCTAssertEqual(coordinator.phase, .idle)
    }

    func testLifecycleReopenConflictConvergesFromAuthoritativeFetchWithoutSecondPost() async {
        var postCount = 0
        var fetchCount = 0
        let viewer = makeTestMembership(role: "owner")
        let open = makeLifecycleTestClub(
            viewerMembership: viewer,
            availableActions: [.close]
        )
        let coordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(
                state: .closed,
                viewerMembership: viewer,
                availableActions: [.reopen]
            ),
            close: { _ in open },
            reopen: { _ in
                postCount += 1
                throw APIClientError.http(
                    status: 409,
                    code: .known("CLUB_NOT_CLOSED"),
                    message: "already open"
                )
            },
            fetch: {
                fetchCount += 1
                return open
            },
            refresh: { open },
            idProvider: { "reopen-intent-id" }
        )

        await coordinator.reopen()

        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(fetchCount, 1)
        XCTAssertEqual(coordinator.club?.state, .open)
        XCTAssertEqual(coordinator.phase, .idle)
    }

    func testLifecycleForbiddenReloadsActionsAndNotFoundRequiresConfirmedFetch() async {
        var forgotten = 0
        let viewer = makeTestMembership(role: "owner")
        let openWithReopen = makeLifecycleTestClub(
            viewerMembership: viewer,
            availableActions: [.reopen]
        )
        let forbiddenCoordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(
                viewerMembership: viewer,
                availableActions: [.close]
            ),
            close: { _ in
                throw APIClientError.http(status: 403, code: .known("FORBIDDEN"), message: "changed")
            },
            reopen: { _ in openWithReopen },
            fetch: { openWithReopen },
            forgetAndDismiss: { forgotten += 1 },
            idProvider: { "close-intent-id" }
        )
        forbiddenCoordinator.requestCloseConfirmation()
        await forbiddenCoordinator.confirmClose()
        XCTAssertEqual(forbiddenCoordinator.phase, .accessChanged)
        XCTAssertEqual(forbiddenCoordinator.club?.availableActions, [.reopen])
        XCTAssertEqual(forgotten, 0)

        let notFoundCoordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(
                viewerMembership: viewer,
                availableActions: [.close]
            ),
            close: { _ in
                throw APIClientError.http(status: 404, code: .known("NOT_FOUND"), message: "gone")
            },
            reopen: { _ in openWithReopen },
            fetch: {
                throw APIClientError.http(status: 404, code: .known("NOT_FOUND"), message: "gone")
            },
            forgetAndDismiss: { forgotten += 1 },
            idProvider: { "not-found-intent-id" }
        )
        notFoundCoordinator.requestCloseConfirmation()
        await notFoundCoordinator.confirmClose()
        XCTAssertEqual(notFoundCoordinator.phase, .notFound)
        XCTAssertEqual(forgotten, 1)
    }

    func testLifecycleRefreshNotFoundRetiresCachedClubInsteadOfOfferingRetry() async {
        var forgotten = 0
        let coordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(),
            close: { _ in self.makeLifecycleTestClub() },
            reopen: { _ in self.makeLifecycleTestClub() },
            refresh: {
                throw APIClientError.http(
                    status: 404,
                    code: .known("NOT_FOUND"),
                    message: "club is no longer visible"
                )
            },
            forgetAndDismiss: { forgotten += 1 }
        )

        await coordinator.refresh()

        XCTAssertEqual(coordinator.phase, .notFound)
        XCTAssertEqual(coordinator.failure, .notFound)
        XCTAssertEqual(coordinator.retryTarget, .none)
        XCTAssertEqual(forgotten, 1)
    }
}
