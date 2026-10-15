import Foundation
import XCTest
@testable import Bookclub

extension InvitationAcceptanceTests {
    func testInvitationAcceptanceRetainsMutationOnlyForTransportAndRenewsAfterDeterministicFailure() async throws {
        let coordinator = AppLinkCoordinator()
        coordinator.stageInvitation(token: validInvitationToken("retry-policy"))
        let intentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)
        var mutationIDs: [String] = []

        let transportFailure: (String, String) async throws -> APIClub = { _, mutationID in
            mutationIDs.append(mutationID)
            throw APIClientError.transport(URLError(.timedOut))
        }
        XCTAssertTrue(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: intentID,
                accept: transportFailure,
                reload: {},
                onRequiresAuthentication: {},
                onAccepted: { _ in XCTFail("Transport failure cannot succeed") }
            )
        )
        await waitForAcceptanceToSettle(coordinator)

        let transportMutationID = try XCTUnwrap(coordinator.pendingClientMutationID)
        XCTAssertEqual(coordinator.acceptanceState, .failed(code: nil, retryKeepsMutationID: true))

        let deterministicFailure: (String, String) async throws -> APIClub = { _, mutationID in
            mutationIDs.append(mutationID)
            throw APIClientError.http(
                status: 410,
                code: APIErrorCode(rawValue: "INVITATION_EXPIRED"),
                message: "expired"
            )
        }
        XCTAssertTrue(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: intentID,
                accept: deterministicFailure,
                reload: {},
                onRequiresAuthentication: {},
                onAccepted: { _ in XCTFail("Expired invitation cannot succeed") }
            )
        )
        await waitForAcceptanceToSettle(coordinator)

        XCTAssertEqual(mutationIDs, [transportMutationID, transportMutationID])
        XCTAssertNil(coordinator.pendingClientMutationID)
        XCTAssertEqual(
            coordinator.acceptanceState,
            .terminal(code: "INVITATION_EXPIRED")
        )
        XCTAssertTrue(coordinator.invitationFailure?.isTerminal == true)
        XCTAssertEqual(coordinator.invitationFailure?.category, .deterministic)
        XCTAssertFalse(coordinator.canAcceptCurrentInvitation)

        let replacementFailure: (String, String) async throws -> APIClub = { _, mutationID in
            mutationIDs.append(mutationID)
            throw APIClientError.decoding(URLError(.cannotDecodeContentData))
        }
        XCTAssertFalse(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: intentID,
                accept: replacementFailure,
                reload: {},
                onRequiresAuthentication: {},
                onAccepted: { _ in XCTFail("Decoding failure cannot succeed") }
            )
        )
        await waitForAcceptanceToSettle(coordinator)

        XCTAssertEqual(mutationIDs.count, 2)
        XCTAssertNil(coordinator.pendingClientMutationID)
    }

    func testManualInvitationUsesRootCoordinatorAcrossUnauthorizedHandoffAndLogin() async throws {
        let coordinator = AppLinkCoordinator()
        coordinator.beginManualPresentation()
        let manualToken = validInvitationToken("manual-token")
        let adopted = try XCTUnwrap(coordinator.adoptManualInvitation(token: manualToken))
        let intentID = adopted.id
        let mutationID = try XCTUnwrap(adopted.clientMutationID)
        var requestMutationIDs: [String] = []
        var handoffs = 0
        var routedClubID: String?
        var navigation = AppShellNavigationState()
        var attempt = 0

        let accept: (String, String) async throws -> APIClub = { token, requestID in
            XCTAssertEqual(token, manualToken)
            requestMutationIDs.append(requestID)
            attempt += 1
            if attempt == 1 {
                throw APIClientError.http(
                    status: 401,
                    code: APIErrorCode(rawValue: "UNAUTHORIZED"),
                    message: "expired"
                )
            }
            return self.makeTestClub(id: "club-manual")
        }

        XCTAssertTrue(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: intentID,
                accept: accept,
                reload: {},
                onRequiresAuthentication: {
                    handoffs += 1
                    coordinator.preserveInvitationForAuthentication()
                    coordinator.releaseManualPresentationForAuthentication()
                    XCTAssertTrue(coordinator.sessionDidSignOut())
                },
                onAccepted: {
                    routedClubID = $0.id
                    navigation.navigate(.club($0.id))
                }
            )
        )
        await waitForAcceptanceToSettle(coordinator)

        XCTAssertEqual(coordinator.acceptanceState, .awaitingAuthentication)
        XCTAssertEqual(coordinator.pendingInvitationToken, manualToken)
        XCTAssertEqual(coordinator.pendingClientMutationID, mutationID)
        XCTAssertEqual(handoffs, 1)
        XCTAssertFalse(coordinator.cancelInvitation())

        // This is the production login/restore boundary. No setter or clear shortcut is
        // used; the same in-memory intent becomes pending again for an explicit Join.
        coordinator.sessionDidBecomeAuthenticated()
        XCTAssertEqual(coordinator.pendingInvitationIntentID, intentID)
        XCTAssertEqual(coordinator.pendingClientMutationID, mutationID)
        XCTAssertEqual(coordinator.acceptanceState, .pending)

        XCTAssertTrue(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: intentID,
                accept: accept,
                reload: {},
                onRequiresAuthentication: { XCTFail("The one handoff must not loop") },
                onAccepted: {
                    routedClubID = $0.id
                    navigation.navigate(.club($0.id))
                }
            )
        )
        await waitForAcceptanceToSettle(coordinator)

        XCTAssertEqual(requestMutationIDs, [mutationID, mutationID])
        XCTAssertEqual(routedClubID, "club-manual")
        XCTAssertEqual(navigation.selectedTab, .clubs)
        XCTAssertEqual(navigation.path, [.club("club-manual")])
        XCTAssertNil(coordinator.pendingInvitationToken)
        XCTAssertEqual(coordinator.activeAcceptCount, 0)
    }

    func testManualInvitationRejectsContractInvalidTokensBeforeIntentOrPost() async throws {
        let service = try makeAuthService()
        let clubService = ClubService(client: service.apiClient)
        try service.apiClient.tokenStore.save("session-token-1")
        let coordinator = AppLinkCoordinator()
        let tooShort = String(repeating: "a", count: InvitationTokenPolicy.minimumLength - 1)
        let tooLong = String(repeating: "a", count: InvitationTokenPolicy.maximumLength + 1)
        let forbiddenCharacter = String(repeating: "a", count: InvitationTokenPolicy.minimumLength - 1) + "!"
        let invalidTokens = [tooShort, tooLong, forbiddenCharacter]
        var postCount = 0

        MockURLProtocol.requestHandler = { request in
            postCount += 1
            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 500,
                    httpVersion: nil,
                    headerFields: nil
                )),
                Data()
            )
        }

        for token in invalidTokens {
            XCTAssertNil(InvitationTokenPolicy.normalizedManualValue(token))
            XCTAssertNil(coordinator.adoptManualInvitation(token: token))
            do {
                _ = try await clubService.acceptInvitation(
                    token: token,
                    clientMutationID: "must-not-be-created"
                )
                XCTFail("An invalid token must not be sent to the API.")
            } catch ClubServiceError.emptyInvitationToken {
                // The same production validation rejects before intent or UUID creation.
            }
        }

        XCTAssertNil(coordinator.pendingInvitationIntentID)
        XCTAssertNil(coordinator.pendingClientMutationID)
        XCTAssertEqual(coordinator.activeAcceptCount, 0)
        XCTAssertEqual(postCount, 0)
        XCTAssertEqual(
            BookclubCopy(language: .englishUS).clubEnterFailed(code: "INVALID_TOKEN"),
            "This invite link is invalid. Ask for a new one."
        )
        XCTAssertEqual(
            BookclubCopy(language: .portugueseBR).clubEnterFailed(code: "INVALID_TOKEN"),
            "Este link de convite é inválido. Peça um novo."
        )
        MockURLProtocol.requestHandler = nil
    }

    func testAcceptanceGateStaysOccupiedThroughReloadAndDropsObsoleteRoute() async throws {
        let coordinator = AppLinkCoordinator()
        let firstReloadToken = validInvitationToken("first-reload")
        let secondReloadToken = validInvitationToken("second-reload")
        coordinator.stageInvitation(token: firstReloadToken)
        let firstIntentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)
        let reloadStarted = expectation(description: "reload started")
        let reloadGate = InvitationAcceptanceGate()
        var routedClubIDs: [String] = []

        XCTAssertTrue(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: firstIntentID,
                accept: { _, _ in self.makeTestClub(id: "club-first") },
                reload: {
                    reloadStarted.fulfill()
                    await reloadGate.wait()
                },
                onRequiresAuthentication: {},
                onAccepted: { routedClubIDs.append($0.id) }
            )
        )
        await fulfillment(of: [reloadStarted], timeout: 1)

        XCTAssertTrue(coordinator.isAccepting)
        XCTAssertFalse(coordinator.cancelInvitation())
        XCTAssertFalse(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: firstIntentID,
                accept: { _, _ in self.makeTestClub(id: "club-duplicate") },
                reload: {},
                onRequiresAuthentication: {},
                onAccepted: { _ in XCTFail("A second acceptance cannot start during reload") }
            )
        )

        // A new link can replace the visible intent while A is in its post-success work.
        // A's callback must not clear or route B when the reload gate opens.
        coordinator.stageInvitation(token: secondReloadToken)
        await reloadGate.open()
        await waitForAcceptanceToSettle(coordinator)

        XCTAssertEqual(coordinator.pendingInvitationToken, secondReloadToken)
        XCTAssertEqual(coordinator.acceptanceState, .pending)
        XCTAssertEqual(routedClubIDs, [])
        XCTAssertEqual(coordinator.activeAcceptCount, 0)
        XCTAssertEqual(coordinator.maxConcurrentAccepts, 1)
    }

    func testIssueCoordinatorReleasesCancellationForSameMutationReplay() async throws {
        let coordinator = InvitationIssueCoordinator()
        let firstMutationID = try XCTUnwrap(coordinator.reserve())
        XCTAssertNil(coordinator.reserve())
        XCTAssertTrue(coordinator.isCreating)
        XCTAssertFalse(coordinator.canDismiss)

        let requestStarted = expectation(description: "issue request started")
        let requestGate = InvitationAcceptanceGate()
        var mutationIDs: [String] = []
        var concurrent = 0
        var maxConcurrent = 0

        let request = Task {
            try? await coordinator.execute { mutationID in
                mutationIDs.append(mutationID)
                concurrent += 1
                maxConcurrent = max(maxConcurrent, concurrent)
                requestStarted.fulfill()
                await requestGate.wait()
                concurrent -= 1
                return "issued"
            }
        }
        await fulfillment(of: [requestStarted], timeout: 1)

        XCTAssertTrue(coordinator.isCreating)
        XCTAssertNil(coordinator.reserve())
        await requestGate.open()
        _ = await request.value

        XCTAssertEqual(mutationIDs, [firstMutationID])
        XCTAssertEqual(maxConcurrent, 1)
        XCTAssertFalse(coordinator.isCreating)
        XCTAssertTrue(coordinator.canDismiss)
        XCTAssertNil(coordinator.clientMutationID)

        let cancellationMutationID = try XCTUnwrap(coordinator.reserve())
        do {
            _ = try await coordinator.execute { _ in
                throw CancellationError()
            }
            XCTFail("Cancellation should be propagated")
        } catch is CancellationError {
            // The awaited operation has settled, so Cancel/Create are safe again while
            // the same mutation ID remains available for replay.
        }
        XCTAssertEqual(coordinator.clientMutationID, cancellationMutationID)
        XCTAssertFalse(coordinator.isCreating)
        XCTAssertTrue(coordinator.canDismiss)

        var replayIDs: [String] = []
        let replayMutationID = try XCTUnwrap(coordinator.reserve())
        XCTAssertEqual(replayMutationID, cancellationMutationID)
        _ = try await coordinator.execute { mutationID in
            replayIDs.append(mutationID)
            return "replayed"
        }
        XCTAssertEqual(replayIDs, [cancellationMutationID])
        XCTAssertFalse(coordinator.isCreating)
        XCTAssertNil(coordinator.clientMutationID)
    }
}
