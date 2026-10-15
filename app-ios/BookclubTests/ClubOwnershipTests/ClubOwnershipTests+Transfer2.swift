import Foundation
import XCTest
@testable import Bookclub

extension ClubOwnershipTests {
    func testOwnershipTransferConnectivityRetryReusesMutationAndBlocksSelection() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(122), role: "owner")
        let candidate = makeOwnershipMembership(id: contractFixtureUUID(123))
        let initialClub = makeTestClub(viewerMembership: viewer)
        let returnedPrevious = makeOwnershipMembership(id: viewer.id, role: "member")
        let returnedNew = makeOwnershipMembership(id: candidate.id, role: "owner")
        let returnedClub = makeTestClub(viewerMembership: returnedPrevious)
        let result = OwnershipTransferResult(
            club: returnedClub,
            previousOwnerMembership: returnedPrevious,
            newOwnerMembership: returnedNew
        )
        let authoritative = makeOwnershipSnapshot(
            club: returnedClub,
            memberships: [returnedPrevious, returnedNew]
        )
        var attempts = 0
        var postedCandidates: [String] = []
        var postedIDs: [String] = []
        var idCalls = 0
        let coordinator = ClubOwnershipTransferCoordinator(
            snapshot: makeOwnershipSnapshot(
                club: initialClub,
                memberships: [viewer, candidate]
            ),
            preview: { _, candidateID in
                self.makeOwnershipPreview(candidateID: candidateID)
            },
            commit: { _, candidateID, mutationID in
                attempts += 1
                postedCandidates.append(candidateID)
                postedIDs.append(mutationID)
                if attempts == 1 { throw URLError(.timedOut) }
                return result
            },
            fullRefresh: {
                authoritative
            },
            idProvider: {
                idCalls += 1
                return "mutation-122"
            }
        )

        let didSelect = await coordinator.select(candidateID: candidate.id)
        XCTAssertTrue(didSelect)
        XCTAssertTrue(coordinator.requestConfirmation())
        let didConfirm = await coordinator.confirm()
        XCTAssertFalse(didConfirm)
        XCTAssertEqual(coordinator.failure, .connectivity)
        XCTAssertEqual(coordinator.retryTarget, .mutation)
        XCTAssertFalse(coordinator.canSelectCandidates)
        XCTAssertFalse(coordinator.canDismiss)
        let duplicateSelection = await coordinator.select(candidateID: candidate.id)
        XCTAssertFalse(duplicateSelection)

        let didRetry = await coordinator.retry()
        XCTAssertTrue(didRetry)
        XCTAssertEqual(idCalls, 1)
        XCTAssertEqual(postedCandidates, [candidate.id, candidate.id])
        XCTAssertEqual(postedIDs, ["mutation-122", "mutation-122"])
        XCTAssertEqual(coordinator.state, .succeeded)
    }

    func testOwnershipTransferValidCommitOrdersAtomicAcceptedRefreshAndPreservesActions() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(124), role: "owner")
        let candidate = makeOwnershipMembership(id: contractFixtureUUID(125))
        let initialClub = makeTestClub(viewerMembership: viewer, availableActions: [.close])
        let returnedPrevious = makeOwnershipMembership(
            id: viewer.id,
            role: "member",
            availableActions: [.leaveClub]
        )
        let returnedNew = makeOwnershipMembership(
            id: candidate.id,
            role: "owner",
            availableActions: [.transferOwnership]
        )
        let returnedClub = makeTestClub(
            viewerMembership: returnedPrevious,
            availableActions: [.reopen]
        )
        let result = OwnershipTransferResult(
            club: returnedClub,
            previousOwnerMembership: returnedPrevious,
            newOwnerMembership: returnedNew
        )
        let refreshedPrevious = makeOwnershipMembership(
            id: viewer.id,
            role: "member",
            availableActions: [.leaveClub, .remove]
        )
        let refreshedNew = makeOwnershipMembership(
            id: candidate.id,
            role: "owner",
            availableActions: [.transferOwnership, .leaveClub]
        )
        let refreshedClub = makeTestClub(
            viewerMembership: refreshedPrevious,
            availableActions: [.edit]
        )
        let authoritative = makeOwnershipSnapshot(
            club: refreshedClub,
            memberships: [refreshedPrevious, refreshedNew]
        )
        var events: [String] = []
        var installed: [ClubSnapshot] = []
        let coordinator = ClubOwnershipTransferCoordinator(
            snapshot: makeOwnershipSnapshot(
                club: initialClub,
                memberships: [viewer, candidate]
            ),
            preview: { _, candidateID in
                self.makeOwnershipPreview(candidateID: candidateID)
            },
            commit: { _, _, _ in
                events.append("POST")
                return result
            },
            fullRefresh: {
                events.append("GET")
                return authoritative
            },
            atomicInstall: { snapshot in
                events.append(installed.isEmpty ? "atomic-returned" : "atomic-refreshed")
                installed.append(snapshot)
            },
            acceptedCommit: {
                events.append("accepted")
            },
            dismissFlow: {
                events.append("dismiss")
            },
            announce: {
                events.append("announce")
            },
            idProvider: { "mutation-124" }
        )

        let didSelect = await coordinator.select(candidateID: candidate.id)
        XCTAssertTrue(didSelect)
        XCTAssertTrue(coordinator.requestConfirmation())
        let didConfirm = await coordinator.confirm()
        XCTAssertTrue(didConfirm)
        XCTAssertEqual(
            events,
            ["POST", "atomic-returned", "accepted", "GET", "atomic-refreshed", "dismiss", "announce"]
        )
        XCTAssertEqual(installed.count, 2)
        XCTAssertEqual(installed[0].club.availableActions, returnedClub.availableActions)
        XCTAssertEqual(installed[0].memberships[0].availableActions, returnedPrevious.availableActions)
        XCTAssertEqual(installed[0].memberships[1].availableActions, returnedNew.availableActions)
        XCTAssertEqual(installed[1].club.availableActions, refreshedClub.availableActions)
        XCTAssertEqual(installed[1].memberships[0].availableActions, refreshedPrevious.availableActions)
        XCTAssertEqual(installed[1].memberships[1].availableActions, refreshedNew.availableActions)
    }

    func testOwnershipTransferInvalidReturnedResultNeverInstallsItAndRefreshesWithoutAnnouncement() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(126), role: "owner")
        let candidate = makeOwnershipMembership(id: contractFixtureUUID(127))
        let initialClub = makeTestClub(viewerMembership: viewer)
        let returnedPrevious = makeOwnershipMembership(id: viewer.id, role: "member")
        let returnedNew = makeOwnershipMembership(id: candidate.id, role: "owner")
        let returnedClub = makeTestClub(viewerMembership: returnedPrevious, availableActions: [.close])
        let authoritative = makeOwnershipSnapshot(
            club: makeTestClub(viewerMembership: returnedPrevious, availableActions: [.reopen]),
            memberships: [returnedPrevious, returnedNew]
        )
        let wrongPrevious = makeOwnershipMembership(
            id: contractFixtureUUID(128),
            role: "member"
        )
        let invalidResults = [
            OwnershipTransferResult(
                club: returnedClub,
                previousOwnerMembership: wrongPrevious,
                newOwnerMembership: returnedNew
            ),
            OwnershipTransferResult(
                club: returnedClub,
                previousOwnerMembership: makeOwnershipMembership(id: viewer.id, role: "owner"),
                newOwnerMembership: returnedNew
            )
        ]

        for invalidResult in invalidResults {
            var installs: [ClubSnapshot] = []
            var postCount = 0
            var refreshCount = 0
            var acceptedCount = 0
            var dismissCount = 0
            var announceCount = 0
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
                    return invalidResult
                },
                fullRefresh: {
                    refreshCount += 1
                    return authoritative
                },
                atomicInstall: { installs.append($0) },
                acceptedCommit: { acceptedCount += 1 },
                dismissFlow: { dismissCount += 1 },
                announce: { announceCount += 1 },
                idProvider: { "mutation-invalid" }
            )

            let didSelectInvalid = await coordinator.select(candidateID: candidate.id)
            XCTAssertTrue(didSelectInvalid)
            XCTAssertTrue(coordinator.requestConfirmation())
            let didConfirmInvalid = await coordinator.confirm()
            XCTAssertFalse(didConfirmInvalid)
            XCTAssertEqual(postCount, 1)
            XCTAssertEqual(refreshCount, 1)
            XCTAssertEqual(installs.count, 1)
            XCTAssertEqual(installs.first?.club.availableActions, authoritative.club.availableActions)
            XCTAssertEqual(acceptedCount, 0)
            XCTAssertEqual(dismissCount, 0)
            XCTAssertEqual(announceCount, 0)
        }
    }

    func testOwnershipTransferRefreshFailureRetriesOnlyGETAfterReturnedInstall() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(129), role: "owner")
        let candidate = makeOwnershipMembership(id: contractFixtureUUID(130))
        let initialClub = makeTestClub(viewerMembership: viewer)
        let returnedPrevious = makeOwnershipMembership(id: viewer.id, role: "member")
        let returnedNew = makeOwnershipMembership(id: candidate.id, role: "owner")
        let returnedClub = makeTestClub(viewerMembership: returnedPrevious)
        let result = OwnershipTransferResult(
            club: returnedClub,
            previousOwnerMembership: returnedPrevious,
            newOwnerMembership: returnedNew
        )
        let authoritative = makeOwnershipSnapshot(
            club: makeTestClub(viewerMembership: returnedPrevious, availableActions: [.edit]),
            memberships: [returnedPrevious, returnedNew]
        )
        var postCount = 0
        var refreshCount = 0
        var installs: [ClubSnapshot] = []
        var dismissCount = 0
        var announceCount = 0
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
                return result
            },
            fullRefresh: {
                refreshCount += 1
                if refreshCount == 1 { throw URLError(.timedOut) }
                return authoritative
            },
            atomicInstall: { installs.append($0) },
            dismissFlow: { dismissCount += 1 },
            announce: { announceCount += 1 },
            idProvider: { "mutation-129" }
        )

        let didSelectRefresh = await coordinator.select(candidateID: candidate.id)
        XCTAssertTrue(didSelectRefresh)
        XCTAssertTrue(coordinator.requestConfirmation())
        let didConfirmRefresh = await coordinator.confirm()
        XCTAssertFalse(didConfirmRefresh)
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(refreshCount, 1)
        XCTAssertEqual(installs.count, 1)
        XCTAssertEqual(coordinator.retryTarget, .fullRefresh)

        let didRetryRefresh = await coordinator.retry()
        XCTAssertTrue(didRetryRefresh)
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(refreshCount, 2)
        XCTAssertEqual(installs.count, 2)
        XCTAssertEqual(dismissCount, 1)
        XCTAssertEqual(announceCount, 1)
    }

    func testOwnershipTransferSemanticFamiliesRefreshWithoutRepostAndRequireFreshPreview() async {
        let clearSelectionCodes = ["MEMBERSHIP_NOT_FOUND", "MEMBERSHIP_NOT_ACTIVE"]
        let freshPreviewCodes = [
            "USER_CLUB_LIMIT_REACHED",
            "MEMBERSHIP_ROLE_CONFLICT",
            "OWNERSHIP_TRANSFER_REQUIRED",
            "CLUB_OWNERSHIP_TRANSFER_REQUIRED",
            "CLUB_CLOSED",
            "NEW_SERVER_CODE"
        ]

        for (offset, code) in (clearSelectionCodes + freshPreviewCodes).enumerated() {
            let viewer = makeOwnershipMembership(
                id: contractFixtureUUID(140 + offset),
                role: "owner"
            )
            let candidate = makeOwnershipMembership(id: contractFixtureUUID(180 + offset))
            let initialClub = makeTestClub(viewerMembership: viewer)
            let authoritative = makeOwnershipSnapshot(
                club: initialClub,
                memberships: [viewer, candidate]
            )
            var previewCount = 0
            var postCount = 0
            var refreshCount = 0
            var idCount = 0
            let coordinator = ClubOwnershipTransferCoordinator(
                snapshot: makeOwnershipSnapshot(
                    club: initialClub,
                    memberships: [viewer, candidate]
                ),
                preview: { _, candidateID in
                    previewCount += 1
                    return self.makeOwnershipPreview(candidateID: candidateID)
                },
                commit: { _, _, _ in
                    postCount += 1
                    throw APIClientError.http(
                        status: 422,
                        code: APIErrorCode(rawValue: code),
                        message: code
                    )
                },
                fullRefresh: {
                    refreshCount += 1
                    return authoritative
                },
                idProvider: {
                    idCount += 1
                    return "mutation-(code)"
                }
            )

            let didSelect = await coordinator.select(candidateID: candidate.id)
            XCTAssertTrue(didSelect)
            XCTAssertTrue(coordinator.requestConfirmation())
            let didCommit = await coordinator.confirm()
            XCTAssertFalse(didCommit)
            XCTAssertEqual(previewCount, 1, code)
            XCTAssertEqual(postCount, 1, code)
            XCTAssertEqual(refreshCount, 1, code)
            XCTAssertEqual(idCount, 1, code)
            XCTAssertNil(coordinator.selectedCandidate, code)

            if clearSelectionCodes.contains(code) {
                XCTAssertEqual(coordinator.state, .selecting, code)
                XCTAssertEqual(coordinator.retryTarget, .none, code)
                let retried = await coordinator.retry()
                XCTAssertFalse(retried, code)
                XCTAssertEqual(previewCount, 1, code)
            } else {
                XCTAssertEqual(coordinator.retryTarget, .freshPreview, code)
                let retried = await coordinator.retry()
                XCTAssertTrue(retried, code)
                XCTAssertEqual(previewCount, 2, code)
                XCTAssertEqual(postCount, 1, code)
                XCTAssertEqual(idCount, 1, code)
            }
        }
    }
}
