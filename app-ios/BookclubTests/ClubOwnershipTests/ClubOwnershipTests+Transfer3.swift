import Foundation
import XCTest
@testable import Bookclub

extension ClubOwnershipTests {
    func testOwnershipTransferSemanticRecoveryClearsSelectionWhenActionDisappears() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(198), role: "owner")
        let candidate = makeOwnershipMembership(id: contractFixtureUUID(199))
        let authoritativeCandidate = makeOwnershipMembership(
            id: candidate.id,
            availableActions: []
        )
        let snapshot = makeOwnershipSnapshot(
            club: makeTestClub(viewerMembership: viewer),
            memberships: [viewer, authoritativeCandidate]
        )
        var postCount = 0
        var refreshCount = 0
        let coordinator = ClubOwnershipTransferCoordinator(
            snapshot: makeOwnershipSnapshot(
                club: makeTestClub(viewerMembership: viewer),
                memberships: [viewer, candidate]
            ),
            preview: { _, candidateID in
                self.makeOwnershipPreview(candidateID: candidateID)
            },
            commit: { _, _, _ in
                postCount += 1
                throw APIClientError.http(
                    status: 409,
                    code: APIErrorCode(rawValue: "MEMBERSHIP_ROLE_CONFLICT"),
                    message: "role changed"
                )
            },
            fullRefresh: {
                refreshCount += 1
                return snapshot
            },
            idProvider: { "mutation-action-removed" }
        )

        let didSelect = await coordinator.select(candidateID: candidate.id)
        XCTAssertTrue(didSelect)
        XCTAssertTrue(coordinator.requestConfirmation())
        let didConfirm = await coordinator.confirm()
        XCTAssertFalse(didConfirm)
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(refreshCount, 1)
        XCTAssertEqual(coordinator.state, .selecting)
        XCTAssertEqual(coordinator.retryTarget, .none)
        XCTAssertNil(coordinator.selectedCandidate)
        let didRetry = await coordinator.retry()
        XCTAssertFalse(didRetry)
        XCTAssertEqual(postCount, 1)

    }

    func testOwnershipTransferForbiddenDismissesWhenAuthoritativeViewerLosesOwnership() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(200), role: "owner")
        let candidate = makeOwnershipMembership(id: contractFixtureUUID(201))
        let initialClub = makeTestClub(viewerMembership: viewer)
        let refreshedViewer = makeOwnershipMembership(id: viewer.id, role: "member")
        let refreshedCandidate = makeOwnershipMembership(
            id: candidate.id,
            role: "owner",
            availableActions: [.leaveClub]
        )
        let authoritative = makeOwnershipSnapshot(
            club: makeTestClub(viewerMembership: refreshedViewer),
            memberships: [refreshedViewer, refreshedCandidate]
        )
        var postCount = 0
        var refreshCount = 0
        var dismissCount = 0
        let coordinator = ClubOwnershipTransferCoordinator(
            snapshot: makeOwnershipSnapshot(
                club: initialClub,
                memberships: [viewer, candidate]
            ),
            preview: { _, candidateID in
                self.makeOwnershipPreview(candidateID: candidateID)
            },
            commit: { _, _, _ in
                postCount += 1
                throw APIClientError.http(
                    status: 403,
                    code: APIErrorCode(rawValue: "FORBIDDEN"),
                    message: "forbidden"
                )
            },
            fullRefresh: {
                refreshCount += 1
                return authoritative
            },
            dismissFlow: {
                dismissCount += 1
            },
            idProvider: { "mutation-forbidden" }
        )

        let didSelectForbidden = await coordinator.select(candidateID: candidate.id)
        XCTAssertTrue(didSelectForbidden)
        XCTAssertTrue(coordinator.requestConfirmation())
        let didConfirmForbidden = await coordinator.confirm()
        XCTAssertFalse(didConfirmForbidden)
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(refreshCount, 1)
        XCTAssertEqual(dismissCount, 1)
        XCTAssertEqual(coordinator.state, .dismissed)
        XCTAssertNil(coordinator.selectedCandidate)
        let didRetryForbidden = await coordinator.retry()
        XCTAssertFalse(didRetryForbidden)
    }

    func testOwnershipTransferForbiddenWithAuthorityRemainingRequiresFreshPreview() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(202), role: "owner")
        let candidate = makeOwnershipMembership(id: contractFixtureUUID(203))
        let club = makeTestClub(viewerMembership: viewer)
        let removedCandidate = makeOwnershipMembership(
            id: candidate.id,
            availableActions: []
        )
        let authoritative = makeOwnershipSnapshot(
            club: club,
            memberships: [viewer, removedCandidate]
        )
        var dismissCount = 0
        var refreshCount = 0
        let coordinator = ClubOwnershipTransferCoordinator(
            snapshot: makeOwnershipSnapshot(
                club: club,
                memberships: [viewer, candidate]
            ),
            preview: { _, candidateID in
                self.makeOwnershipPreview(candidateID: candidateID)
            },
            commit: { _, _, _ in
                throw APIClientError.http(
                    status: 403,
                    code: APIErrorCode(rawValue: "FORBIDDEN"),
                    message: "forbidden"
                )
            },
            fullRefresh: {
                refreshCount += 1
                return authoritative
            },
            dismissFlow: {
                dismissCount += 1
            },
            idProvider: { "mutation-forbidden-owner" }
        )

        let didSelectForbiddenOwner = await coordinator.select(candidateID: candidate.id)
        XCTAssertTrue(didSelectForbiddenOwner)
        XCTAssertTrue(coordinator.requestConfirmation())
        let didConfirmForbiddenOwner = await coordinator.confirm()
        XCTAssertFalse(didConfirmForbiddenOwner)
        XCTAssertEqual(refreshCount, 1)
        XCTAssertEqual(dismissCount, 0)
        XCTAssertEqual(coordinator.state, .selecting)
        XCTAssertEqual(coordinator.retryTarget, .none)
        XCTAssertNil(coordinator.selectedCandidate)
    }

    func testOwnershipTransferIdempotencyKeyReusedStaysTerminalUntilAuthoritativeRefresh() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(204), role: "owner")
        let candidate = makeOwnershipMembership(id: contractFixtureUUID(205))
        let snapshot = makeOwnershipSnapshot(
            club: makeTestClub(viewerMembership: viewer),
            memberships: [viewer, candidate]
        )
        var postCount = 0
        var refreshCount = 0
        var idCount = 0
        let coordinator = ClubOwnershipTransferCoordinator(
            snapshot: snapshot,
            preview: { _, candidateID in
                self.makeOwnershipPreview(candidateID: candidateID)
            },
            commit: { _, _, _ in
                postCount += 1
                throw APIClientError.http(
                    status: 409,
                    code: APIErrorCode(rawValue: "IDEMPOTENCY_KEY_REUSED"),
                    message: "same key"
                )
            },
            fullRefresh: {
                refreshCount += 1
                return snapshot
            },
            idProvider: {
                idCount += 1
                return "mutation-reused"
            }
        )

        let didSelectIdempotency = await coordinator.select(candidateID: candidate.id)
        XCTAssertTrue(didSelectIdempotency)
        XCTAssertTrue(coordinator.requestConfirmation())
        let didConfirmIdempotency = await coordinator.confirm()
        XCTAssertFalse(didConfirmIdempotency)
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(refreshCount, 0)
        XCTAssertEqual(idCount, 1)
        XCTAssertEqual(coordinator.failure, .semantic(code: "IDEMPOTENCY_KEY_REUSED"))
        XCTAssertEqual(coordinator.retryTarget, .none)
        let didRetryIdempotency = await coordinator.retry()
        XCTAssertFalse(didRetryIdempotency)
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(idCount, 1)

        let repeatedSelection = await coordinator.select(candidateID: candidate.id)
        XCTAssertFalse(repeatedSelection)
        let didRefreshIdempotency = await coordinator.refresh()
        XCTAssertTrue(didRefreshIdempotency)
        XCTAssertEqual(refreshCount, 1)

        let selectedAfterRefresh = await coordinator.select(candidateID: candidate.id)
        XCTAssertTrue(selectedAfterRefresh)
        XCTAssertTrue(coordinator.requestConfirmation())
        let didConfirmAfterRefresh = await coordinator.confirm()
        XCTAssertFalse(didConfirmAfterRefresh)
        XCTAssertEqual(postCount, 2)
        XCTAssertEqual(idCount, 2)
    }

    func testOwnershipTransferSemanticRecoveryRefreshFailureRetriesOnlyGET() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(206), role: "owner")
        let candidate = makeOwnershipMembership(id: contractFixtureUUID(207))
        let snapshot = makeOwnershipSnapshot(
            club: makeTestClub(viewerMembership: viewer),
            memberships: [viewer, candidate]
        )
        var postCount = 0
        var refreshCount = 0
        let coordinator = ClubOwnershipTransferCoordinator(
            snapshot: snapshot,
            preview: { _, candidateID in
                self.makeOwnershipPreview(candidateID: candidateID)
            },
            commit: { _, _, _ in
                postCount += 1
                throw APIClientError.http(
                    status: 422,
                    code: APIErrorCode(rawValue: "USER_CLUB_LIMIT_REACHED"),
                    message: "limit"
                )
            },
            fullRefresh: {
                refreshCount += 1
                if refreshCount == 1 { throw URLError(.timedOut) }
                return snapshot
            },
            idProvider: { "mutation-recovery" }
        )

        let didSelectRecovery = await coordinator.select(candidateID: candidate.id)
        XCTAssertTrue(didSelectRecovery)
        XCTAssertTrue(coordinator.requestConfirmation())
        let didConfirmRecovery = await coordinator.confirm()
        XCTAssertFalse(didConfirmRecovery)
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(refreshCount, 1)
        XCTAssertEqual(coordinator.retryTarget, .fullRefresh)

        let didRetryRecovery = await coordinator.retry()
        XCTAssertFalse(didRetryRecovery)
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(refreshCount, 2)
        XCTAssertEqual(coordinator.retryTarget, .freshPreview)
    }

    func testOwnershipTransferCapabilityRendersTransferOnlyMenuFromServerCandidates() {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(300), role: "owner")
        let target = makeOwnershipMembership(
            id: contractFixtureUUID(301),
            role: "admin",
            state: "blocked",
            availableActions: [.transferOwnership]
        )
        let club = makeTestClub(viewerMembership: viewer, availableActions: [])

        let capability = ClubDetailSurfaceCapabilities.resolve(
            club: club,
            memberships: [viewer, target]
        )

        XCTAssertTrue(capability.canTransferOwnership)
        XCTAssertTrue(capability.hasRenderableMenuAction)

        let refreshing = ClubDetailSurfaceCapabilities.resolve(
            club: club,
            memberships: [viewer, target],
            isRefreshing: true
        )
        XCTAssertTrue(refreshing.canTransferOwnership)
        XCTAssertTrue(refreshing.hasRenderableMenuAction)
        XCTAssertTrue(refreshing.isRefreshing)
        XCTAssertTrue(refreshing.canManageInvitations)
        XCTAssertFalse(refreshing.allowsMutation(true))
        XCTAssertTrue(capability.allowsMutation(true))
    }

    func testOwnershipTransferCapabilityFailsClosedForNonOwnerOrMissingTarget() {
        let memberViewer = makeOwnershipMembership(id: contractFixtureUUID(302), role: "member")
        let target = makeOwnershipMembership(id: contractFixtureUUID(303))
        let nonOwner = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: memberViewer),
            memberships: [memberViewer, target]
        )
        XCTAssertFalse(nonOwner.canTransferOwnership)
        XCTAssertFalse(nonOwner.hasRenderableMenuAction)

        let owner = makeOwnershipMembership(id: contractFixtureUUID(304), role: "owner")
        let noTarget = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: owner),
            memberships: [owner]
        )
        XCTAssertFalse(noTarget.canTransferOwnership)
    }

    func testOwnershipTransferAuthoritativeRefreshDisablesSelectionAndDismissal() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(305), role: "owner")
        let target = makeOwnershipMembership(id: contractFixtureUUID(306))
        let snapshot = makeOwnershipSnapshot(
            club: makeTestClub(viewerMembership: viewer),
            memberships: [viewer, target]
        )
        let getStarted = expectation(description: "authoritative GET started")
        let releaseGET = expectation(description: "authoritative GET released")
        let coordinator = ClubOwnershipTransferCoordinator(
            snapshot: snapshot,
            preview: { _, candidateID in
                self.makeOwnershipPreview(candidateID: candidateID)
            },
            fullRefresh: {
                getStarted.fulfill()
                await self.fulfillment(of: [releaseGET], timeout: 1)
                return snapshot
            }
        )

        let refreshTask = Task { await coordinator.refresh() }
        await fulfillment(of: [getStarted], timeout: 1)
        XCTAssertFalse(coordinator.canSelectCandidates)
        XCTAssertFalse(coordinator.canDismiss)
        let selectedDuringRefresh = await coordinator.select(candidateID: target.id)
        XCTAssertFalse(selectedDuringRefresh)
        XCTAssertFalse(coordinator.dismiss())

        releaseGET.fulfill()
        let didRefresh = await refreshTask.value
        XCTAssertTrue(didRefresh)
        XCTAssertTrue(coordinator.canSelectCandidates)
        XCTAssertTrue(coordinator.canDismiss)
    }
}
