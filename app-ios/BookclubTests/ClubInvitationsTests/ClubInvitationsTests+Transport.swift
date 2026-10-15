import Foundation
import XCTest
@testable import Bookclub

extension ClubInvitationsTests {
    func testCreateInvitationReusesMutationIDAfterConnectivityRetry() async throws {
        let service = try makeAuthService()
        let clubService = ClubService(client: service.apiClient)
        try service.apiClient.tokenStore.save("session-token-1")
        let mutationID = "issue-stable-1"
        let responseJSON = Data(#"{"invitation":{"id":"00000000-0000-4000-8000-000000000001","clubId":"00000000-0000-4000-8000-000000000002","creatorMembershipId":"00000000-0000-4000-8000-000000000003","acceptedMembershipId":null,"expiresAt":"2026-08-30T00:00:00Z","closedAt":null,"closeReason":null,"createdAt":"2026-08-23T00:00:00Z","status":"open"},"token":"invite-token-aaaaaaaaaaaaaaaaaaaa","shareUrl":null}"#.utf8)
        var requestCount = 0

        MockURLProtocol.requestHandler = { request in
            requestCount += 1
            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: String])
            XCTAssertEqual(json["clientMutationId"], mutationID)
            if requestCount == 1 {
                throw URLError(.timedOut)
            }
            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 201,
                    httpVersion: nil,
                    headerFields: nil
                )),
                responseJSON
            )
        }

        do {
            _ = try await clubService.createInvitation(
                clubID: "club-1",
                clientMutationID: mutationID
            )
            XCTFail("The first simulated connectivity attempt must fail.")
        } catch APIClientError.transport {
            // The caller retains the intent ID for the retry.
        }

        let issued = try await clubService.createInvitation(
            clubID: "club-1",
            clientMutationID: mutationID
        )
        XCTAssertEqual(issued.token, "invite-token-aaaaaaaaaaaaaaaaaaaa")
        XCTAssertEqual(requestCount, 2)
        MockURLProtocol.requestHandler = nil
    }

    func testAcceptInvitationReusesMutationIDAfterConnectivityRetry() async throws {
        let service = try makeAuthService()
        let clubService = ClubService(client: service.apiClient)
        try service.apiClient.tokenStore.save("session-token-1")
        let mutationID = "accept-stable-1"
        let clubJSON = Data(#"{"id":"club-1","name":"Thursday readers","description":null,"image":null,"state":"open","allowsReadingImport":true,"closedAt":null,"createdAt":"2026-08-19T00:00:00Z","updatedAt":"2026-08-20T00:00:00Z","viewerMembership":{"id":"membership-2","role":"member","state":"active","joinedAt":"2026-08-20T00:00:00Z","blockedAt":null,"createdAt":"2026-08-20T00:00:00Z","updatedAt":"2026-08-20T00:00:00Z"},"availableActions":[]}"#.utf8)
        var requestCount = 0

        MockURLProtocol.requestHandler = { request in
            requestCount += 1
            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: String])
            XCTAssertEqual(json["clientMutationId"], mutationID)
            if requestCount == 1 {
                throw URLError(.timedOut)
            }
            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: nil
                )),
                clubJSON
            )
        }

        do {
            _ = try await clubService.acceptInvitation(
                token: "invite-token-aaaaaaaaaaaaaaaaaaaa",
                clientMutationID: mutationID
            )
            XCTFail("The first simulated connectivity attempt must fail.")
        } catch APIClientError.transport {
            // The caller retains the intent ID for the retry.
        }

        let club = try await clubService.acceptInvitation(
            token: "invite-token-aaaaaaaaaaaaaaaaaaaa",
            clientMutationID: mutationID
        )
        XCTAssertEqual(club.id, "club-1")
        XCTAssertEqual(requestCount, 2)
        MockURLProtocol.requestHandler = nil
    }

    func testClubServiceInvitationOperationsUseRealTransportAndSuppressDuplicatePost() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-invitation-management")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let service = ClubService(client: authService.apiClient)
        let clubID = "00000000-0000-4000-8000-000000000001"
        let invitationID = "00000000-0000-4000-8000-000000000002"
        let listBody = Data(#"{"page":1,"limit":100,"hasNextPage":false,"invitations":[]}"#.utf8)
        let revokedBody = Data(#"{"id":"00000000-0000-4000-8000-000000000002","clubId":"00000000-0000-4000-8000-000000000001","creatorMembershipId":"00000000-0000-4000-8000-000000000003","acceptedMembershipId":null,"expiresAt":"2026-08-30T00:00:00Z","closedAt":"2026-08-24T01:00:00Z","closeReason":"revoked","createdAt":"2026-08-23T00:00:00Z","status":"revoked"}"#.utf8)
        let postStarted = expectation(description: "real revoke POST started")
        let postGate = InvitationAcceptanceGate()
        var requests: [URLRequest] = []

        MockURLProtocol.asyncRequestHandler = { request in
            requests.append(request)
            switch (request.httpMethod, request.url?.path) {
            case ("GET", "/v1/clubs/\(clubID)/invitations"):
                return (try Self.emptyResponse(for: request, status: 200), listBody)
            case ("POST", "/v1/clubs/\(clubID)/invitations/\(invitationID)/revoke"):
                postStarted.fulfill()
                await postGate.wait()
                return (try Self.emptyResponse(for: request, status: 200), revokedBody)
            default:
                XCTFail("Unexpected ClubService request: \(request.url?.path ?? "missing")")
                throw URLError(.badServerResponse)
            }
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        let listed = try await service.listInvitations(clubID: clubID)
        XCTAssertTrue(listed.isEmpty)
        let first = Task {
            try await service.revokeInvitation(
                clubID: clubID,
                invitationID: invitationID,
                clientMutationID: "00000000-0000-4000-8000-000000000004"
            )
        }
        await fulfillment(of: [postStarted], timeout: 1)
        let duplicate = Task {
            try? await service.revokeInvitation(
                clubID: clubID,
                invitationID: invitationID,
                clientMutationID: "00000000-0000-4000-8000-000000000005"
            )
        }
        let duplicateResult = await duplicate.value
        XCTAssertNil(duplicateResult)
        await postGate.open()
        let returned = try await first.value

        XCTAssertEqual(returned.typedStatus, .revoked)
        XCTAssertEqual(requests.count, 2)
        XCTAssertEqual(requests[0].httpMethod, "GET")
        XCTAssertEqual(requests[0].url?.path, "/v1/clubs/\(clubID)/invitations")
        XCTAssertNil(MockURLProtocol.bodyData(for: requests[0]))
        XCTAssertEqual(requests[1].httpMethod, "POST")
        XCTAssertEqual(
            requests[1].url?.path,
            "/v1/clubs/\(clubID)/invitations/\(invitationID)/revoke"
        )
        XCTAssertEqual(requests[0].value(forHTTPHeaderField: "Authorization"), "Bearer session-token-invitation-management")
        XCTAssertEqual(requests[1].value(forHTTPHeaderField: "Authorization"), "Bearer session-token-invitation-management")
        let body = try XCTUnwrap(MockURLProtocol.bodyData(for: requests[1]))
        let object = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
        XCTAssertEqual(object["clientMutationId"] as? String, "00000000-0000-4000-8000-000000000004")
    }
}
