import Foundation
import XCTest
@testable import Bookclub

extension ClubOwnershipTests {
    func testOwnershipTransferCandidatesRequireActiveOwnerAndExactOtherAction() {
        let viewer = APIClubMembership(
            id: "viewer-membership",
            role: "owner",
            state: "active",
            joinedAt: "2026-08-24T00:00:00Z",
            blockedAt: nil,
            createdAt: "2026-08-24T00:00:00Z",
            updatedAt: "2026-08-24T00:00:00Z",
            user: APIClubUser(id: "viewer", name: "Owner", avatarPreset: nil),
            availableActions: [.transferOwnership]
        )
        let target = APIClubMembership(
            id: "target-membership",
            role: "member",
            state: "active",
            joinedAt: "2026-08-24T00:00:00Z",
            blockedAt: nil,
            createdAt: "2026-08-24T00:00:00Z",
            updatedAt: "2026-08-24T00:00:00Z",
            user: APIClubUser(id: "target-user", name: "Target Reader", avatarPreset: "book-03"),
            availableActions: [.transferOwnership, .leaveClub]
        )
        let sameOwner = APIClubMembership(
            id: "viewer-membership",
            role: "owner",
            state: "active",
            joinedAt: viewer.joinedAt,
            blockedAt: nil,
            createdAt: viewer.createdAt,
            updatedAt: viewer.updatedAt,
            user: viewer.user,
            availableActions: [.transferOwnership]
        )
        let anotherOwner = APIClubMembership(
            id: "another-owner",
            role: "admin",
            state: "blocked",
            joinedAt: viewer.joinedAt,
            blockedAt: nil,
            createdAt: viewer.createdAt,
            updatedAt: viewer.updatedAt,
            user: APIClubUser(id: "another-owner-user", name: "Another Owner", avatarPreset: nil),
            availableActions: [.transferOwnership]
        )
        let unknownAction = APIClubMembership(
            id: "unknown-action",
            role: "member",
            state: "active",
            joinedAt: viewer.joinedAt,
            blockedAt: nil,
            createdAt: viewer.createdAt,
            updatedAt: viewer.updatedAt,
            user: APIClubUser(id: "unknown-user", name: "Unknown", avatarPreset: nil),
            availableActions: [.unknown("transfer_ownership")]
        )

        let club = makeTestClub(viewerMembership: viewer)
        let candidates = OwnershipTransferCandidateResolver.resolve(
            club: club,
            memberships: [sameOwner, anotherOwner, unknownAction, target]
        )

        XCTAssertEqual(candidates.map(\.id), ["another-owner", "target-membership"])
        XCTAssertEqual(candidates.first?.user?.name, "Another Owner")
        XCTAssertEqual(candidates.first?.role, "admin")
        XCTAssertEqual(candidates.first?.state, "blocked")
        XCTAssertEqual(candidates.last?.user?.name, "Target Reader")
        XCTAssertEqual(candidates.last?.role, "member")
        XCTAssertEqual(candidates.last?.state, "active")

        let inactiveViewer = makeTestClub(
            viewerMembership: APIClubMembership(
                id: viewer.id,
                role: "owner",
                state: "blocked",
                joinedAt: viewer.joinedAt,
                blockedAt: "2026-08-24T00:00:00Z",
                createdAt: viewer.createdAt,
                updatedAt: viewer.updatedAt,
                user: viewer.user,
                availableActions: viewer.availableActions
            )
        )
        XCTAssertTrue(
            OwnershipTransferCandidateResolver.resolve(
                club: inactiveViewer,
                memberships: [target]
            ).isEmpty
        )
    }

    func testOwnershipTransferRefreshRetainsThenReplacesCandidatesAndClearsVanishedSelection() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(101), role: "owner")
        let target = makeOwnershipMembership(id: contractFixtureUUID(102))
        let club = makeTestClub(viewerMembership: viewer)
        let policy = OwnershipTransferPolicy(
            maxOpenOwnedClubs: 3,
            openOwnedClubs: 1,
            openOwnedClubsAfterTransfer: 0
        )
        let coordinator = ClubOwnershipTransferCoordinator(
            club: club,
            memberships: [target],
            preview: { _, candidateID in
                OwnershipTransferPreview(
                    candidateMembershipID: candidateID,
                    eligible: true,
                    rejectionReason: nil,
                    policy: policy
                )
            }
        )

        let didSelect = await coordinator.select(candidateID: target.id)
        XCTAssertTrue(didSelect)
        XCTAssertTrue(coordinator.canConfirm)

        coordinator.updateSnapshot(club: club, memberships: [], isRefreshing: true)
        XCTAssertEqual(coordinator.candidates.map(\.id), [target.id])
        XCTAssertFalse(coordinator.canSelectCandidates)

        let removed = makeOwnershipMembership(id: target.id, availableActions: [])
        coordinator.updateSnapshot(club: club, memberships: [removed], isRefreshing: false)
        XCTAssertTrue(coordinator.candidates.isEmpty)
        XCTAssertNil(coordinator.selectedCandidate)
        XCTAssertEqual(coordinator.state, .selecting)
    }

    func testOwnershipTransferLatePreviewACannotReplaceSelectedPreviewB() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(103), role: "owner")
        let candidateA = makeOwnershipMembership(id: contractFixtureUUID(104))
        let candidateB = makeOwnershipMembership(id: contractFixtureUUID(105))
        let club = makeTestClub(viewerMembership: viewer)
        let policy = OwnershipTransferPolicy(
            maxOpenOwnedClubs: 3,
            openOwnedClubs: 1,
            openOwnedClubsAfterTransfer: 0
        )
        let gate = OwnershipTransferPreviewGate()
        let coordinator = ClubOwnershipTransferCoordinator(
            club: club,
            memberships: [candidateA, candidateB],
            preview: { _, candidateID in
                await gate.wait(for: candidateID)
            }
        )

        let taskA = Task { await coordinator.select(candidateID: candidateA.id) }
        await gate.waitUntilStarted(candidateA.id)
        let taskB = Task { await coordinator.select(candidateID: candidateB.id) }
        await gate.waitUntilStarted(candidateB.id)

        await gate.resolve(
            candidateB.id,
            OwnershipTransferPreview(
                candidateMembershipID: candidateB.id,
                eligible: true,
                rejectionReason: nil,
                policy: policy
            )
        )
        _ = await taskB.value

        await gate.resolve(
            candidateA.id,
            OwnershipTransferPreview(
                candidateMembershipID: candidateA.id,
                eligible: true,
                rejectionReason: nil,
                policy: policy
            )
        )
        _ = await taskA.value

        guard case let .eligible(candidate, _) = coordinator.state else {
            return XCTFail("candidate B should remain the applied preview")
        }
        XCTAssertEqual(candidate.id, candidateB.id)
    }

    func testOwnershipTransferIneligibleNilAndUnknownReasonsNeverEnableConfirm() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(106), role: "owner")
        let target = makeOwnershipMembership(id: contractFixtureUUID(107))
        let club = makeTestClub(viewerMembership: viewer)
        let policy = OwnershipTransferPolicy(
            maxOpenOwnedClubs: 3,
            openOwnedClubs: 1,
            openOwnedClubsAfterTransfer: 0
        )
        let coordinator = ClubOwnershipTransferCoordinator(
            club: club,
            memberships: [target],
            preview: { _, candidateID in
                OwnershipTransferPreview(
                    candidateMembershipID: candidateID,
                    eligible: false,
                    rejectionReason: nil,
                    policy: policy
                )
            }
        )

        let didSelect = await coordinator.select(candidateID: target.id)
        XCTAssertTrue(didSelect)
        guard case let .ineligible(candidate, reason, returnedPolicy) = coordinator.state else {
            return XCTFail("false eligibility must stay ineligible")
        }
        XCTAssertEqual(candidate.id, target.id)
        XCTAssertNil(reason)
        XCTAssertEqual(returnedPolicy, policy)
        XCTAssertFalse(coordinator.canConfirm)

        let unknownCoordinator = ClubOwnershipTransferCoordinator(
            club: club,
            memberships: [target],
            preview: { _, candidateID in
                OwnershipTransferPreview(
                    candidateMembershipID: candidateID,
                    eligible: false,
                    rejectionReason: .unknown("NEW_SERVER_REASON"),
                    policy: policy
                )
            }
        )

        let didSelectUnknown = await unknownCoordinator.select(candidateID: target.id)
        XCTAssertTrue(didSelectUnknown)
        guard case let .ineligible(_, reason, _) = unknownCoordinator.state else {
            return XCTFail("unknown rejection should remain an ineligible preview")
        }
        XCTAssertEqual(reason, .unknown("NEW_SERVER_REASON"))
        XCTAssertFalse(unknownCoordinator.canConfirm)
    }

    func testOwnershipTransferPreviewCandidateMismatchNeverBecomesEligible() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(110), role: "owner")
        let target = makeOwnershipMembership(id: contractFixtureUUID(111))
        let club = makeTestClub(viewerMembership: viewer)
        let policy = OwnershipTransferPolicy(
            maxOpenOwnedClubs: 3,
            openOwnedClubs: 1,
            openOwnedClubsAfterTransfer: 0
        )
        let mismatchCoordinator = ClubOwnershipTransferCoordinator(
            club: club,
            memberships: [target],
            preview: { _, _ in
                OwnershipTransferPreview(
                    candidateMembershipID: "different-candidate",
                    eligible: true,
                    rejectionReason: nil,
                    policy: policy
                )
            }
        )

        let didSelectMismatch = await mismatchCoordinator.select(candidateID: target.id)
        XCTAssertFalse(didSelectMismatch)
        XCTAssertEqual(mismatchCoordinator.state, .selecting)
        XCTAssertFalse(mismatchCoordinator.canConfirm)
    }

    func testOwnershipTransferCreatesMutationIDOnlyAtConfirmAndIgnoresDuplicateConfirm() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(120), role: "owner")
        let candidate = makeOwnershipMembership(id: contractFixtureUUID(121))
        let initialClub = makeTestClub(viewerMembership: viewer, availableActions: [.close])
        let returnedPrevious = makeOwnershipMembership(
            id: viewer.id,
            role: "member",
            availableActions: [.leaveClub]
        )
        let returnedNew = makeOwnershipMembership(
            id: candidate.id,
            role: "owner",
            availableActions: [.leaveClub]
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
        let authoritative = makeOwnershipSnapshot(
            club: returnedClub,
            memberships: [returnedPrevious, returnedNew]
        )
        var idCalls = 0
        var commitCalls = 0
        var postedIDs: [String] = []
        let coordinator = ClubOwnershipTransferCoordinator(
            snapshot: makeOwnershipSnapshot(
                club: initialClub,
                memberships: [viewer, candidate]
            ),
            preview: { _, candidateID in
                self.makeOwnershipPreview(candidateID: candidateID)
            },
            commit: { _, _, mutationID in
                commitCalls += 1
                postedIDs.append(mutationID)
                return result
            },
            fullRefresh: {
                authoritative
            },
            idProvider: {
                idCalls += 1
                return "mutation-120"
            }
        )

        let didSelect = await coordinator.select(candidateID: candidate.id)
        XCTAssertTrue(didSelect)
        XCTAssertTrue(coordinator.requestConfirmation())
        XCTAssertEqual(idCalls, 0)
        XCTAssertNil(coordinator.pendingMutationID)

        let didConfirm = await coordinator.confirm()
        XCTAssertTrue(didConfirm)
        XCTAssertEqual(idCalls, 1)
        XCTAssertEqual(commitCalls, 1)
        XCTAssertEqual(postedIDs, ["mutation-120"])
        XCTAssertEqual(coordinator.state, .succeeded)
        let duplicateConfirm = await coordinator.confirm()
        XCTAssertFalse(duplicateConfirm)
        XCTAssertEqual(commitCalls, 1)
    }
}
