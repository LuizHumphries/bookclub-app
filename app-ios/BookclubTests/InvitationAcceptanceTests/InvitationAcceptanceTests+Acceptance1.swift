import Foundation
import XCTest
@testable import Bookclub

extension InvitationAcceptanceTests {
    func testAppDeepLinkAcceptsBothSupportedFamiliesAndAuthLinks() {
        let linkBaseURL = URL(string: "https://links.example.com")!

        XCTAssertEqual(
            AppDeepLink(
                url: URL(string: "bookclub://auth/verify-email?token=verify-token")!,
                allowedHTTPSBaseURL: linkBaseURL
            ),
            .verifyEmail(token: "verify-token")
        )
        XCTAssertEqual(
            AppDeepLink(
                url: URL(string: "https://links.example.com/password-reset?token=reset-token")!,
                allowedHTTPSBaseURL: linkBaseURL
            ),
            .passwordReset(token: "reset-token")
        )
        XCTAssertEqual(
            AppDeepLink(
                url: URL(string: "https://links.example.com/verify-email?token=verify-token")!,
                allowedHTTPSBaseURL: linkBaseURL
            ),
            .verifyEmail(token: "verify-token")
        )
        XCTAssertEqual(
            AppDeepLink(
                url: URL(string: "https://links.example.com/auth/verify-email?token=verify-token")!,
                allowedHTTPSBaseURL: linkBaseURL
            ),
            .verifyEmail(token: "verify-token")
        )
        XCTAssertEqual(
            AppDeepLink(
                url: URL(string: "bookclub://invite?token=invite-token-aaaaaaaaaaaaaaaaaaaa")!,
                allowedHTTPSBaseURL: linkBaseURL
            ),
            .clubInvitation(token: "invite-token-aaaaaaaaaaaaaaaaaaaa")
        )
        XCTAssertNil(
            AppDeepLink(
                url: URL(string: "https://attacker.example/auth/verify-email?token=verify-token")!,
                allowedHTTPSBaseURL: linkBaseURL
            )
        )
    }

    func testAppDeepLinkRejectsHostileInvitationLinksAndUnrelatedQueries() {
        let linkBaseURL = URL(string: "https://trusted.example")!
        let rejected = [
            "http://trusted.example/invite?token=secret",
            "ftp://trusted.example/invite?token=secret",
            "bookclubx://invite?token=secret",
            "https://evil.example/invite?token=secret",
            "https://trusted.example/invite/extra?token=secret",
            "https://trusted.example/invite?token=",
            "https://trusted.example/invite?token=one&token=two",
            "https://trusted.example/invite?token=secret&source=mail",
            "https://trusted.example:8443/invite?token=secret",
            "https://trusted.example/invite?source=mail&token=secret",
            "https://trusted.example/invite?token=secret#fragment",
            "bookclub://other?token=secret",
            "bookclub://invite/path?token=secret",
            "bookclub://invite:8443?token=secret",
            "bookclub://invite?token=secret&source=mail",
            "bookclub://invite?token=%20",
            "https://trusted.example/invite?token=secret%2Fextra",
            "bookclub://invite?token=secret%3Fextra"
        ]

        for rawURL in rejected {
            XCTAssertNil(
                AppDeepLink(
                    url: URL(string: rawURL)!,
                    allowedHTTPSBaseURL: linkBaseURL
                )
            )
        }
    }

    func testAppDeepLinkMatchesConfiguredPortExactly() {
        let configured = URL(string: "https://trusted.example:8443")!

        XCTAssertEqual(
            AppDeepLink(
                url: URL(string: "https://trusted.example:8443/invite?token=invite-token-aaaaaaaaaaaaaaaaaaaa")!,
                allowedHTTPSBaseURL: configured
            ),
            .clubInvitation(token: "invite-token-aaaaaaaaaaaaaaaaaaaa")
        )
        XCTAssertNil(
            AppDeepLink(
                url: URL(string: "https://trusted.example/invite?token=invite-token-aaaaaaaaaaaaaaaaaaaa")!,
                allowedHTTPSBaseURL: configured
            )
        )
    }

    func testAppDeepLinkRejectsMissingToken() {
        XCTAssertNil(
            AppDeepLink(
                url: URL(string: "bookclub://auth/verify-email")!,
                allowedHTTPSBaseURL: URL(string: "https://trusted.example")!
            )
        )
    }

    func testPendingInvitationCoordinatorReplacesDeduplicatesAndClearsInMemory() {
        let coordinator = AppLinkCoordinator()

        coordinator.stageInvitation(token: validInvitationToken("first-token"))
        XCTAssertEqual(coordinator.pendingInvitationToken, validInvitationToken("first-token"))
        let firstIntentID = coordinator.pendingInvitationIntentID
        XCTAssertNotNil(firstIntentID)

        coordinator.stageInvitation(token: validInvitationToken("first-token"))
        XCTAssertEqual(coordinator.pendingInvitationToken, validInvitationToken("first-token"))
        XCTAssertEqual(coordinator.pendingInvitationIntentID, firstIntentID)

        coordinator.stageInvitation(token: validInvitationToken("second-token"))
        XCTAssertEqual(coordinator.pendingInvitationToken, validInvitationToken("second-token"))
        XCTAssertNotEqual(coordinator.pendingInvitationIntentID, firstIntentID)

        coordinator.explicitSignOut()
        XCTAssertNil(coordinator.pendingInvitationToken)
        XCTAssertNil(coordinator.pendingInvitationIntentID)

        coordinator.stageInvitation(token: validInvitationToken("first-token"))
        XCTAssertNotEqual(coordinator.pendingInvitationIntentID, firstIntentID)
    }

    func testPendingInvitationCoordinatorPreservesOnlyOneAuthenticationBoundary() {
        let coordinator = AppLinkCoordinator()
        coordinator.stageInvitation(token: validInvitationToken("pending-token"))
        coordinator.preserveInvitationForAuthentication()

        XCTAssertTrue(coordinator.sessionDidSignOut())
        XCTAssertEqual(coordinator.pendingInvitationToken, validInvitationToken("pending-token"))
        coordinator.sessionDidBecomeAuthenticated()
        XCTAssertEqual(coordinator.pendingInvitationToken, validInvitationToken("pending-token"))

        coordinator.explicitSignOut()
        XCTAssertNil(coordinator.pendingInvitationToken)
    }

    func testInvitationSheetDismissClearsRetryableFailureButNotReplacement() async throws {
        let coordinator = AppLinkCoordinator()
        let token = validInvitationToken("dismiss-retry")
        coordinator.stageInvitation(token: token)
        let intentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)

        XCTAssertTrue(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: intentID,
                accept: { _, _ in
                    throw APIClientError.transport(URLError(.timedOut))
                },
                reload: {},
                onRequiresAuthentication: {},
                onAccepted: { _ in XCTFail("A transport failure cannot accept") }
            )
        )
        await waitForAcceptanceToSettle(coordinator)

        XCTAssertEqual(coordinator.acceptanceState, .failed(code: nil, retryKeepsMutationID: true))
        XCTAssertTrue(coordinator.handleInvitationSheetDismiss(expectedIntentID: intentID))
        XCTAssertNil(coordinator.pendingInvitationToken)
        XCTAssertFalse(coordinator.shouldPresentRootInvitation)

        coordinator.stageInvitation(token: validInvitationToken("dismiss-a"))
        let firstIntentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)
        coordinator.stageInvitation(token: validInvitationToken("dismiss-b"))
        let secondIntentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)

        XCTAssertFalse(coordinator.handleInvitationSheetDismiss(expectedIntentID: firstIntentID))
        XCTAssertEqual(coordinator.pendingInvitationIntentID, secondIntentID)
        XCTAssertEqual(coordinator.pendingInvitationToken, validInvitationToken("dismiss-b"))
    }

    func testInvitationSheetDismissPreservesAuthenticationHandoffAndCancelStillClears() throws {
        let coordinator = AppLinkCoordinator()
        let token = validInvitationToken("dismiss-auth")
        coordinator.stageInvitation(token: token)
        let intentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)

        coordinator.preserveInvitationForAuthentication()
        XCTAssertFalse(coordinator.handleInvitationSheetDismiss(expectedIntentID: intentID))
        XCTAssertEqual(coordinator.pendingInvitationToken, token)
        XCTAssertEqual(coordinator.acceptanceState, .awaitingAuthentication)

        coordinator.sessionDidBecomeAuthenticated()
        XCTAssertEqual(coordinator.acceptanceState, .pending)
        XCTAssertTrue(coordinator.cancelInvitation())
        XCTAssertNil(coordinator.pendingInvitationToken)
    }

    func testInvitationAcceptanceCoordinatorSerializesRequestsAndDropsStaleCallbacks() async throws {
        let coordinator = AppLinkCoordinator()
        let firstToken = validInvitationToken("first")
        let secondToken = validInvitationToken("second")
        coordinator.stageInvitation(token: firstToken)
        let firstIntentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)
        let firstRequestStarted = expectation(description: "first accept started")
        let firstRequestGate = InvitationAcceptanceGate()
        var requestedTokens: [String] = []
        var acceptedClubIDs: [String] = []
        var authenticationHandoffs = 0
        var reloadCount = 0

        let accept: (String, String) async throws -> APIClub = { token, _ in
            requestedTokens.append(token)
            if token == firstToken {
                firstRequestStarted.fulfill()
                await firstRequestGate.wait()
                throw APIClientError.http(
                    status: 401,
                    code: APIErrorCode(rawValue: "UNAUTHORIZED"),
                    message: "expired"
                )
            }
            return self.makeTestClub(id: "club-second")
        }

        XCTAssertTrue(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: firstIntentID,
                accept: accept,
                reload: { reloadCount += 1 },
                onRequiresAuthentication: { authenticationHandoffs += 1 },
                onAccepted: { acceptedClubIDs.append($0.id) }
            )
        )
        await fulfillment(of: [firstRequestStarted], timeout: 1)

        coordinator.stageInvitation(token: secondToken)
        let secondIntentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)
        XCTAssertNotEqual(firstIntentID, secondIntentID)
        XCTAssertFalse(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: secondIntentID,
                accept: accept,
                reload: { reloadCount += 1 },
                onRequiresAuthentication: { authenticationHandoffs += 1 },
                onAccepted: { acceptedClubIDs.append($0.id) }
            )
        )

        await firstRequestGate.open()
        await waitForAcceptanceToSettle(coordinator)

        // A's 401 was stale: it did not expire the session, report an error on B, or
        // route to a club. B is still the one pending action and the gate is free.
        XCTAssertEqual(authenticationHandoffs, 0)
        XCTAssertEqual(acceptedClubIDs, [])
        XCTAssertEqual(reloadCount, 0)
        XCTAssertEqual(coordinator.pendingInvitationToken, secondToken)
        XCTAssertEqual(coordinator.acceptanceState, .pending)
        XCTAssertEqual(coordinator.maxConcurrentAccepts, 1)

        let secondAccepted = expectation(description: "second accept routed")
        XCTAssertTrue(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: secondIntentID,
                accept: accept,
                reload: { reloadCount += 1 },
                onRequiresAuthentication: { authenticationHandoffs += 1 },
                onAccepted: {
                    acceptedClubIDs.append($0.id)
                    secondAccepted.fulfill()
                }
            )
        )
        await fulfillment(of: [secondAccepted], timeout: 1)
        await waitForAcceptanceToSettle(coordinator)

        XCTAssertEqual(requestedTokens, [firstToken, secondToken])
        XCTAssertEqual(acceptedClubIDs, ["club-second"])
        XCTAssertEqual(reloadCount, 1)
        XCTAssertNil(coordinator.pendingInvitationToken)
        XCTAssertEqual(coordinator.activeAcceptCount, 0)
    }

    func testInvitationAcceptanceUsesOneAuthenticationHandoffAndKeepsIntentOwnership() async throws {
        let coordinator = AppLinkCoordinator()
        let authToken = validInvitationToken("auth-required")
        coordinator.stageInvitation(token: authToken)
        let intentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)
        var mutationIDs: [String] = []
        var handoffs = 0

        let unauthorized: (String, String) async throws -> APIClub = { _, mutationID in
            mutationIDs.append(mutationID)
            throw APIClientError.http(
                status: 401,
                code: APIErrorCode(rawValue: "UNAUTHORIZED"),
                message: "expired"
            )
        }

        XCTAssertTrue(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: intentID,
                accept: unauthorized,
                reload: {},
                onRequiresAuthentication: {
                    handoffs += 1
                    coordinator.preserveInvitationForAuthentication()
                },
                onAccepted: { _ in XCTFail("Unauthorized acceptance cannot succeed") }
            )
        )
        await waitForAcceptanceToSettle(coordinator)

        XCTAssertEqual(handoffs, 1)
        XCTAssertTrue(coordinator.authenticationHandoffAlreadyAttempted)
        XCTAssertEqual(coordinator.acceptanceState, .awaitingAuthentication)
        let firstMutationID = try XCTUnwrap(coordinator.pendingClientMutationID)
        XCTAssertEqual(firstMutationID, intentID.uuidString)
        XCTAssertFalse(coordinator.cancelInvitation())
        XCTAssertEqual(coordinator.pendingInvitationToken, authToken)

        XCTAssertTrue(coordinator.sessionDidSignOut())
        coordinator.sessionDidBecomeAuthenticated()
        XCTAssertEqual(coordinator.acceptanceState, .pending)
        XCTAssertTrue(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: intentID,
                accept: unauthorized,
                reload: {},
                onRequiresAuthentication: { handoffs += 1 },
                onAccepted: { _ in XCTFail("Unauthorized acceptance cannot succeed") }
            )
        )
        await waitForAcceptanceToSettle(coordinator)

        XCTAssertEqual(handoffs, 1)
        XCTAssertEqual(mutationIDs, [firstMutationID, firstMutationID])
        XCTAssertEqual(coordinator.acceptanceState, .terminal(code: "UNAUTHORIZED_AFTER_HANDOFF"))
        XCTAssertNil(coordinator.pendingClientMutationID)
        XCTAssertEqual(coordinator.pendingInvitationToken, authToken)
        XCTAssertFalse(coordinator.canAcceptCurrentInvitation)
        XCTAssertFalse(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: intentID,
                accept: unauthorized,
                reload: {},
                onRequiresAuthentication: { XCTFail("A second unauthorized result is terminal") },
                onAccepted: { _ in XCTFail("A terminal invitation cannot route") }
            )
        )
        XCTAssertEqual(mutationIDs, [firstMutationID, firstMutationID])
    }
}
