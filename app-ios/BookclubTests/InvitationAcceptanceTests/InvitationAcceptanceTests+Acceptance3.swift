import Foundation
import XCTest
@testable import Bookclub

extension InvitationAcceptanceTests {
    func testAcceptanceFailureProjectionAlwaysHasLocalizedCopyWithoutStableCode() async throws {
        let cases: [(Error, InvitationFailureCategory, Bool)] = [
            (APIClientError.transport(URLError(.timedOut)), .connectivity, true),
            (APIClientError.emptyResponse, .unexpectedResponse, false),
            (APIClientError.decoding(URLError(.cannotDecodeContentData)), .unexpectedResponse, false),
            (APIClientError.invalidResponse, .unexpectedResponse, false),
            (NSError(domain: "BookclubTests", code: 1), .unexpectedResponse, false)
        ]

        for (index, item) in cases.enumerated() {
            let coordinator = AppLinkCoordinator()
            coordinator.stageInvitation(token: validInvitationToken("failure-\(index)"))
            let intentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)
            var requestMutationIDs: [String] = []
            XCTAssertTrue(
                coordinator.acceptCurrentInvitation(
                    expectedIntentID: intentID,
                    accept: { _, mutationID in
                        requestMutationIDs.append(mutationID)
                        throw item.0
                    },
                    reload: {},
                    onRequiresAuthentication: {},
                    onAccepted: { _ in XCTFail("A failure cannot route") }
                )
            )
            await waitForAcceptanceToSettle(coordinator)

            let failure = try XCTUnwrap(coordinator.invitationFailure)
            XCTAssertEqual(failure.category, item.1)
            XCTAssertEqual(
                coordinator.acceptanceState,
                .failed(code: failure.code, retryKeepsMutationID: item.2)
            )
            let englishMessage = invitationFailureMessage(
                failure,
                copy: BookclubCopy(language: .englishUS)
            )
            let portugueseMessage = invitationFailureMessage(
                failure,
                copy: BookclubCopy(language: .portugueseBR)
            )
            XCTAssertFalse(englishMessage.isEmpty)
            XCTAssertFalse(portugueseMessage.isEmpty)

            XCTAssertTrue(
                coordinator.acceptCurrentInvitation(
                    expectedIntentID: intentID,
                    accept: { _, mutationID in
                        requestMutationIDs.append(mutationID)
                        throw item.0
                    },
                    reload: {},
                    onRequiresAuthentication: {},
                    onAccepted: { _ in XCTFail("A failure cannot route") }
                )
            )
            await waitForAcceptanceToSettle(coordinator)
            if item.1 == .connectivity {
                XCTAssertEqual(requestMutationIDs[0], requestMutationIDs[1])
            } else {
                XCTAssertNotEqual(requestMutationIDs[0], requestMutationIDs[1])
            }
        }
    }

    func testTerminalAcceptanceCodesDisableJoinAndDoNotCreateAnotherPost() async throws {
        let terminalCodes = [
            "INVITATION_EXPIRED",
            "TOKEN_EXPIRED",
            "INVITATION_REVOKED",
            "INVITATION_ALREADY_ACCEPTED",
            "INVITATION_NOT_FOUND",
            "INVALID_TOKEN",
            "MEMBERSHIP_ALREADY_EXISTS",
            "CLUB_CAPACITY_REACHED",
            "CLUB_CLOSED",
            "USER_CLUB_LIMIT_REACHED",
            "FORBIDDEN",
            "MEMBERSHIP_NOT_ACTIVE",
            "MEMBERSHIP_NOT_FOUND",
            "NOT_FOUND",
            "BAD_REQUEST",
            "INVALID_BODY",
            "INVALID_PARAMS",
            "UNPROCESSABLE_ENTITY"
        ]

        for code in terminalCodes {
            let coordinator = AppLinkCoordinator()
            coordinator.stageInvitation(token: validInvitationToken("terminal-token"))
            let intentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)
            var postCount = 0
            let failure: (String, String) async throws -> APIClub = { _, _ in
                postCount += 1
                throw APIClientError.http(
                    status: code == "INVITATION_EXPIRED" ? 401 : 400,
                    code: APIErrorCode(rawValue: code),
                    message: "ignored"
                )
            }

            XCTAssertTrue(
                coordinator.acceptCurrentInvitation(
                    expectedIntentID: intentID,
                    accept: failure,
                    reload: {},
                    onRequiresAuthentication: {},
                    onAccepted: { _ in XCTFail("Terminal acceptance cannot route") }
                )
            )
            await waitForAcceptanceToSettle(coordinator)
            XCTAssertEqual(coordinator.acceptanceState, .terminal(code: code))
            XCTAssertTrue(coordinator.invitationFailure?.isTerminal == true)
            XCTAssertFalse(coordinator.canAcceptCurrentInvitation)
            XCTAssertFalse(
                coordinator.acceptCurrentInvitation(
                    expectedIntentID: intentID,
                    accept: failure,
                    reload: {},
                    onRequiresAuthentication: {},
                    onAccepted: { _ in XCTFail("Terminal acceptance cannot retry") }
                )
            )
            XCTAssertEqual(postCount, 1)
        }
    }

    func testInvitationLifecycleHooksRetainRestorePendingAndExplicitlyClearSignOut() {
        let coordinator = AppLinkCoordinator()
        coordinator.stageInvitation(token: validInvitationToken("restore-pending"))
        let intentID = coordinator.pendingInvitationIntentID

        coordinator.sessionDidBecomeAuthenticated()
        XCTAssertEqual(coordinator.pendingInvitationIntentID, intentID)
        XCTAssertEqual(coordinator.acceptanceState, .pending)

        coordinator.explicitSignOut()
        XCTAssertNil(coordinator.pendingInvitationToken)

        let authHandoffToken = validInvitationToken("auth-handoff")
        coordinator.stageInvitation(token: authHandoffToken)
        coordinator.preserveInvitationForAuthentication()
        XCTAssertTrue(coordinator.sessionDidSignOut())
        XCTAssertEqual(coordinator.pendingInvitationToken, authHandoffToken)
        coordinator.sessionDidBecomeAuthenticated()
        XCTAssertEqual(coordinator.pendingInvitationToken, authHandoffToken)
        XCTAssertEqual(coordinator.acceptanceState, .pending)
    }
}
