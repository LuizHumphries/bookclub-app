import Foundation
import XCTest
@testable import Bookclub

extension ClubLifecycleTests {
    func testLifecycleIdempotencyAndUnknownFailuresNeverGenerateAnotherID() async {
        var generated = 0
        var ids: [String] = []
        var refreshCount = 0
        let viewer = makeTestMembership(role: "owner")
        let coordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(
                viewerMembership: viewer,
                availableActions: [.close]
            ),
            close: { id in
                ids.append(id)
                throw APIClientError.http(
                    status: 409,
                    code: .known("IDEMPOTENCY_KEY_REUSED"),
                    message: "implementation failure"
                )
            },
            reopen: { _ in
                self.makeLifecycleTestClub(
                    viewerMembership: viewer,
                    availableActions: [.close]
                )
            },
            refresh: {
                refreshCount += 1
                return self.makeLifecycleTestClub(
                    viewerMembership: viewer,
                    availableActions: [.close]
                )
            },
            idProvider: {
                generated += 1
                return "stable-intent-id"
            }
        )
        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()
        await coordinator.retry()

        XCTAssertEqual(generated, 1)
        XCTAssertEqual(ids, ["stable-intent-id"])
        XCTAssertEqual(refreshCount, 1)
        XCTAssertEqual(coordinator.retryTarget, .none)
        XCTAssertEqual(coordinator.phase, .idle)
    }

    func testDepartedClubReconcilesAuthoritativeRejoinAndInvitationCreatesNewIntent() {
        let clubID = "00000000-0000-4000-8000-000000000001"
        var navigation = AppShellNavigationState()
        navigation.navigate(.club(clubID))
        navigation.path.append(.clubBook(club: clubID, book: contractFixtureUUID(2)))
        navigation.path.append(.clubInvitations(clubID))

        navigation.markClubDeparted(clubID)

        XCTAssertTrue(navigation.path.isEmpty)
        navigation.navigate(.club(clubID))
        XCTAssertTrue(navigation.path.isEmpty)

        navigation.reconcilePublishedClubs([])
        navigation.navigate(.club(clubID))
        XCTAssertTrue(navigation.path.isEmpty)

        navigation.reconcilePublishedClubs([
            ClubSummary(
                id: clubID,
                name: "Thursday readers",
                memberCount: 1,
                isOwner: false,
                reading: nil
            )
        ])
        navigation.navigate(.club(clubID))
        XCTAssertEqual(navigation.path, [.club(clubID)])

        navigation.markClubDeparted(clubID)
        navigation.allowClubInvitation(clubID)
        navigation.navigate(.club(clubID))
        XCTAssertEqual(navigation.path, [.club(clubID)])
    }
}
