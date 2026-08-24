import Foundation
import XCTest
@testable import Bookclub

private struct ContractErrorProbeBody: Encodable {
    let clientMutationId: String
}

@MainActor
final class BookclubContractTests: XCTestCase {
    private let mutationID = "mutation-fixture-1"

    func testCreateClubInvitationEncodesMutationAndDecodesFixture() async throws {
        let service = try makeService(status: 201, data: Self.issuedInvitationFixture) { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/clubs/00000000-0000-4000-8000-000000000001/invitations")
            XCTAssertEqual(try Self.body(request)["clientMutationId"] as? String, self.mutationID)
        }

        let issued = try await service.createClubInvitation(
            clubID: "00000000-0000-4000-8000-000000000001",
            clientMutationId: mutationID
        )

        XCTAssertEqual(issued.invitation.typedStatus, .open)
        XCTAssertEqual(issued.shareUrl?.absoluteString, "https://example.com/invite")
    }

    func testListClubInvitationsDecodesFixtureWithoutToken() async throws {
        let service = try makeService(status: 200, data: Self.invitationListFixture) { request in
            XCTAssertEqual(request.httpMethod, "GET")
            XCTAssertEqual(request.url?.path, "/v1/clubs/00000000-0000-4000-8000-000000000001/invitations")
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-for-contract-tests"
            )
            XCTAssertNil(request.httpBody)
        }

        let invitations = try await service.listClubInvitations(clubID: "00000000-0000-4000-8000-000000000001")

        XCTAssertEqual(invitations.map(\.typedStatus), [.open])
    }

    func testAcceptClubInvitationEncodesMutationAndDecodesClub() async throws {
        let service = try makeService(status: 201, data: Self.clubFixture) { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/club-invitations/fixture/accept")
            XCTAssertEqual(try Self.body(request)["clientMutationId"] as? String, self.mutationID)
        }

        let club = try await service.acceptClubInvitation(
            token: "fixture",
            clientMutationId: mutationID
        )

        XCTAssertEqual(club.id, "00000000-0000-4000-8000-000000000001")
        XCTAssertTrue(club.can(.close))
    }

    func testRevokeClubInvitationEncodesMutationAndDecodesStatus() async throws {
        let service = try makeService(status: 200, data: Self.closedInvitationFixture) { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/clubs/00000000-0000-4000-8000-000000000001/invitations/00000000-0000-4000-8000-000000000002/revoke")
            XCTAssertEqual(try Self.body(request)["clientMutationId"] as? String, self.mutationID)
        }

        let invitation = try await service.revokeClubInvitation(
            clubID: "00000000-0000-4000-8000-000000000001",
            invitationID: "00000000-0000-4000-8000-000000000002",
            clientMutationId: mutationID
        )

        XCTAssertEqual(invitation.typedStatus, .revoked)
    }

    func testContractPathRejectsNonUUIDClubAndInvitationBeforeNetwork() async throws {
        let service = try makeService(status: 200, data: Self.invitationListFixture) { _ in
            XCTFail("Invalid contract identifiers must not create a request.")
        }

        for invalid in ["club-1", "", "../../club", "00000000-0000-4000-8000-00000000000é"] {
            do {
                _ = try await service.listClubInvitations(clubID: invalid)
                XCTFail("Expected invalid UUID to fail: \(invalid)")
            } catch APIClientError.invalidIdentifier {
                // Expected: validation happens before URL construction/network.
            }
        }

        do {
            _ = try await service.revokeClubInvitation(
                clubID: "00000000-0000-4000-8000-000000000001",
                invitationID: "invitation-1",
                clientMutationId: mutationID
            )
            XCTFail("Expected the invitation UUID validator to fail.")
        } catch APIClientError.invalidIdentifier {
            // Expected.
        }
    }

    func testContractPathAcceptsUppercaseUUIDAndBuildsTheExpectedResourcePath() async throws {
        let uppercaseClubID = "00000000-0000-4000-8000-0000000000AB"
        let service = try makeService(status: 200, data: Self.invitationListFixture) { request in
            XCTAssertEqual(request.url?.path, "/v1/clubs/\(uppercaseClubID)/invitations")
        }

        let invitations = try await service.listClubInvitations(clubID: uppercaseClubID)

        XCTAssertEqual(invitations.count, 1)
    }

    func testContractPathMatchesUUIDVersionVariantAndPublishedExceptionsExactly() async throws {
        let accepted = [
            "ABCDEFAB-CDEF-4ABC-8DEF-ABCDEFABCDEF",
            "00000000-0000-0000-0000-000000000000",
            "ffffffff-ffff-ffff-ffff-ffffffffffff"
        ]
        for identifier in accepted {
            let service = try makeService(status: 200, data: Data(#"[]"#.utf8)) { request in
                XCTAssertEqual(request.url?.path, "/v1/clubs/\(identifier)/invitations")
            }
            let invitations = try await service.listClubInvitations(clubID: identifier)
            XCTAssertTrue(invitations.isEmpty)
        }

        let rejected = [
            // The first generic UUID branch allows versions 1 through 8 only.
            "00000000-0000-0000-8000-000000000001",
            "00000000-0000-9000-8000-000000000001",
            // The variant nibble must be 8, 9, A or B (case-insensitive).
            "00000000-0000-4000-0000-000000000001",
            "00000000-0000-4000-7000-000000000001",
            // The published all-F exception is lowercase-only in the contract pattern.
            "FFFFFFFF-FFFF-FFFF-FFFF-FFFFFFFFFFFF"
        ]
        for identifier in rejected {
            let service = try makeService(status: 200, data: Data(#"[]"#.utf8)) { _ in
                XCTFail("A UUID rejected by the contract pattern must not reach the network.")
            }
            do {
                _ = try await service.listClubInvitations(clubID: identifier)
                XCTFail("Expected contract UUID validation to reject \(identifier).")
            } catch APIClientError.invalidIdentifier {
                // Expected: version, variant or exception case is not contract-valid.
            }
        }
        MockURLProtocol.requestHandler = nil
    }

    func testCloseClubEncodesMutationAndDecodesClub() async throws {
        let service = try makeService(status: 200, data: Self.clubFixture) { request in
            try Self.assertClubMutation(request, path: "/v1/clubs/00000000-0000-4000-8000-000000000001/close", mutationID: self.mutationID)
        }

        let club = try await service.closeClub(clubID: "00000000-0000-4000-8000-000000000001", clientMutationId: mutationID)

        XCTAssertEqual(club.id, "00000000-0000-4000-8000-000000000001")
    }

    func testReopenClubEncodesMutationAndDecodesClub() async throws {
        let service = try makeService(status: 200, data: Self.clubFixture) { request in
            try Self.assertClubMutation(request, path: "/v1/clubs/00000000-0000-4000-8000-000000000001/reopen", mutationID: self.mutationID)
        }

        let club = try await service.reopenClub(clubID: "00000000-0000-4000-8000-000000000001", clientMutationId: mutationID)

        XCTAssertEqual(club.id, "00000000-0000-4000-8000-000000000001")
    }

    func testClubServiceLifecycleUsesDistinctCommandGatesAndReturnedClubs() async throws {
        let clubID = "00000000-0000-4000-8000-000000000001"
        var paths: [String] = []
        let service = try makeClubService(response: { request in
            paths.append(request.url?.path ?? "")
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-for-contract-tests"
            )
            let body = try Self.body(request)
            XCTAssertEqual(body["clientMutationId"] as? String, request.url?.path.contains("/close") == true
                ? "close-command"
                : "reopen-command")
            return request.url?.path.contains("/close") == true
                ? (try XCTUnwrap(HTTPURLResponse(url: try XCTUnwrap(request.url), statusCode: 200, httpVersion: nil, headerFields: nil)), Self.closedClubFixture)
                : (try XCTUnwrap(HTTPURLResponse(url: try XCTUnwrap(request.url), statusCode: 200, httpVersion: nil, headerFields: nil)), Self.clubFixture)
        })

        let closed = try await service.closeClub(id: clubID, mutationID: "close-command")
        let reopened = try await service.reopenClub(id: clubID, mutationID: "reopen-command")

        XCTAssertEqual(paths, ["/v1/clubs/\(clubID)/close", "/v1/clubs/\(clubID)/reopen"])
        XCTAssertEqual(closed.state, ClubState.closed)
        XCTAssertEqual(closed.closedAt, "2026-08-24T12:00:00Z")
        XCTAssertEqual(reopened.state, ClubState.open)
        XCTAssertNil(reopened.closedAt)
    }

    func testClubServiceLifecycleRejectsNon200MutationResponse() async throws {
        let service = try makeClubService(status: 201, data: Self.closedClubFixture) { request in
            try Self.assertClubMutation(
                request,
                path: "/v1/clubs/00000000-0000-4000-8000-000000000001/close",
                mutationID: "close-command"
            )
        }

        do {
            _ = try await service.closeClub(
                id: "00000000-0000-4000-8000-000000000001",
                mutationID: "close-command"
            )
            XCTFail("Lifecycle mutations must accept only the contract's 200 response.")
        } catch APIClientError.invalidResponse {
            // Expected: the adapter refuses a success body with the wrong status.
        }
    }

    func testPreviewClubOwnershipTransferEncodesCandidateAndDecodesFixture() async throws {
        let service = try makeService(status: 200, data: Self.transferPreviewFixture) { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/clubs/00000000-0000-4000-8000-000000000001/ownership-transfer/preview")
            XCTAssertEqual(try Self.body(request)["candidateMembershipId"] as? String, "00000000-0000-4000-8000-000000000004")
        }

        let preview = try await service.previewClubOwnershipTransfer(
            clubID: "00000000-0000-4000-8000-000000000001",
            candidateMembershipID: "00000000-0000-4000-8000-000000000004"
        )

        XCTAssertTrue(preview.eligible)
        XCTAssertEqual(preview.candidateMembershipId, "00000000-0000-4000-8000-000000000004")
    }

    func testTransferClubOwnershipEncodesBothRequestFieldsAndDecodesFixture() async throws {
        let service = try makeService(status: 200, data: Self.transferResultFixture) { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/clubs/00000000-0000-4000-8000-000000000001/ownership-transfer")
            let body = try Self.body(request)
            XCTAssertEqual(body["candidateMembershipId"] as? String, "00000000-0000-4000-8000-000000000004")
            XCTAssertEqual(body["clientMutationId"] as? String, self.mutationID)
        }

        let result = try await service.transferClubOwnership(
            clubID: "00000000-0000-4000-8000-000000000001",
            candidateMembershipID: "00000000-0000-4000-8000-000000000004",
            clientMutationId: mutationID
        )

        XCTAssertEqual(result.newOwnerMembership.id, "00000000-0000-4000-8000-000000000004")
        XCTAssertEqual(result.previousOwnerMembership.user?.id, "00000000-0000-4000-8000-000000000007")
        XCTAssertEqual(result.newOwnerMembership.user?.id, "00000000-0000-4000-8000-000000000008")
        XCTAssertEqual(result.previousOwnerMembership.typedAvailableActions, [.leaveClub])
        XCTAssertEqual(result.newOwnerMembership.typedAvailableActions, [.transferOwnership])
    }

    func testLeaveClubEncodesMutationAndAcceptsEmpty204() async throws {
        let service = try makeService(status: 204, data: Data()) { request in
            try Self.assertClubMutation(request, path: "/v1/clubs/00000000-0000-4000-8000-000000000001/leave", mutationID: self.mutationID)
        }

        try await service.leaveClub(clubID: "00000000-0000-4000-8000-000000000001", clientMutationId: mutationID)
    }

    func testArchiveClubBookEncodesMutationAndDecodesFixture() async throws {
        let service = try makeService(status: 200, data: Self.clubBookFixture) { request in
            try Self.assertClubMutation(
                request,
                path: "/v1/clubs/00000000-0000-4000-8000-000000000001/club-books/00000000-0000-4000-8000-000000000005/archive",
                mutationID: self.mutationID
            )
        }

        let book = try await service.archiveClubBook(
            clubID: "00000000-0000-4000-8000-000000000001",
            clubBookID: "00000000-0000-4000-8000-000000000005",
            clientMutationId: mutationID
        )

        XCTAssertEqual(book.state, "archived")
    }

    func testUnarchiveClubBookEncodesMutationAndDecodesFixture() async throws {
        let service = try makeService(status: 200, data: Self.clubBookFixture) { request in
            try Self.assertClubMutation(
                request,
                path: "/v1/clubs/00000000-0000-4000-8000-000000000001/club-books/00000000-0000-4000-8000-000000000005/unarchive",
                mutationID: self.mutationID
            )
        }

        let book = try await service.unarchiveClubBook(
            clubID: "00000000-0000-4000-8000-000000000001",
            clubBookID: "00000000-0000-4000-8000-000000000005",
            clientMutationId: mutationID
        )

        XCTAssertEqual(book.state, "archived")
    }

    func testDeleteClubBookEncodesMutationAndAcceptsEmpty204() async throws {
        let service = try makeService(status: 204, data: Data()) { request in
            try Self.assertClubMutation(
                request,
                path: "/v1/clubs/00000000-0000-4000-8000-000000000001/club-books/00000000-0000-4000-8000-000000000005",
                method: "DELETE",
                mutationID: self.mutationID
            )
        }

        try await service.deleteClubBook(
            clubID: "00000000-0000-4000-8000-000000000001",
            clubBookID: "00000000-0000-4000-8000-000000000005",
            clientMutationId: mutationID
        )
    }

    func testWithdrawClubReadingEncodesMutationAndDecodesOutcome() async throws {
        let service = try makeService(status: 200, data: Self.readingFixture) { request in
            try Self.assertClubMutation(
                request,
                path: "/v1/clubs/00000000-0000-4000-8000-000000000001/readings/00000000-0000-4000-8000-000000000006/withdraw",
                mutationID: self.mutationID
            )
        }

        let reading = try await service.withdrawClubReading(
            clubID: "00000000-0000-4000-8000-000000000001",
            readingID: "00000000-0000-4000-8000-000000000006",
            clientMutationId: mutationID
        )

        XCTAssertEqual(reading.typedOutcome, .withdrawn)
    }

    func testUnknownContractValuesSurviveDecodingAndHelpersUseTypedActions() throws {
        let club = try JSONDecoder()
            .decode(APIClubSuccessResponse.self, from: Self.clubWithUnknownActionFixture)
            .asAPIClub()
        let membership = try JSONDecoder().decode(APIClubMembership.self, from: Self.membershipWithUnknownActionFixture)
        let invitation = try JSONDecoder().decode(APIClubInvitation.self, from: Self.invitationWithUnknownStatusFixture)
        let reading = try JSONDecoder().decode(APIClubReading.self, from: Self.readingWithUnknownOutcomeFixture)

        XCTAssertEqual(club.typedAvailableActions, [.unknown("future_club_action")])
        XCTAssertFalse(club.can(.delete))
        XCTAssertEqual(membership.typedAvailableActions, [.unknown("future_membership_action")])
        XCTAssertFalse(membership.can(.remove))
        XCTAssertEqual(invitation.typedStatus, .unknown("future_status"))
        XCTAssertEqual(invitation.typedCloseReason, .unknown("future_close_reason"))
        XCTAssertEqual(reading.typedOutcome, .unknown("future_outcome"))

        let encodedAction = try JSONEncoder().encode(ClubAction.unknown("future_club_action"))
        XCTAssertEqual(String(data: encodedAction, encoding: .utf8), "\"future_club_action\"")
    }

    func testAPIClientPreservesUnknownErrorCodeFromTheStandardEnvelope() async throws {
        let configuration = URLSessionConfiguration.ephemeral
        configuration.protocolClasses = [MockURLProtocol.self]
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-for-error-test")
        let client = APIClient(
            baseURL: URL(string: "https://example.com")!,
            session: URLSession(configuration: configuration),
            tokenStore: tokenStore
        )

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.value(forHTTPHeaderField: "Accept"), "application/json")
            XCTAssertEqual(request.value(forHTTPHeaderField: "Content-Type"), "application/json")
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-for-error-test"
            )
            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 409,
                    httpVersion: nil,
                    headerFields: nil
                )),
                Data(#"{"code":"FUTURE_CODE","message":"diagnostic text"}"#.utf8)
            )
        }

        do {
            _ = try await client.post(
                path: "v1/future-operation",
                body: ContractErrorProbeBody(clientMutationId: mutationID),
                authenticated: true
            )
            XCTFail("The non-success response should throw.")
        } catch let error as APIClientError {
            XCTAssertEqual(error.errorCode, .unknown("FUTURE_CODE"))
            XCTAssertEqual(error.serverMessage, "diagnostic text")
        }

        MockURLProtocol.requestHandler = nil
    }

    private func makeService(
        status: Int,
        data: Data,
        validate: @escaping (URLRequest) throws -> Void
    ) throws -> ClubContractService {
        let configuration = URLSessionConfiguration.ephemeral
        configuration.protocolClasses = [MockURLProtocol.self]
        MockURLProtocol.requestHandler = { request in
            try validate(request)
            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: status,
                    httpVersion: nil,
                    headerFields: nil
                )),
                data
            )
        }

        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-for-contract-tests")
        return ClubContractService(
            client: APIClient(
                baseURL: URL(string: "https://example.com")!,
                session: URLSession(configuration: configuration),
                tokenStore: tokenStore
            )
        )
    }

    private func makeClubService(
        status: Int = 200,
        data: Data? = nil,
        validate: @escaping (URLRequest) throws -> Void = { _ in }
    ) throws -> ClubService {
        let configuration = URLSessionConfiguration.ephemeral
        configuration.protocolClasses = [MockURLProtocol.self]
        MockURLProtocol.requestHandler = { request in
            try validate(request)
            let response = try XCTUnwrap(HTTPURLResponse(
                url: try XCTUnwrap(request.url),
                statusCode: status,
                httpVersion: nil,
                headerFields: nil
            ))
            return (response, data ?? Self.clubFixture)
        }

        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-for-contract-tests")
        return ClubService(
            client: APIClient(
                baseURL: URL(string: "https://example.com")!,
                session: URLSession(configuration: configuration),
                tokenStore: tokenStore
            )
        )
    }

    private func makeClubService(
        response: @escaping (URLRequest) throws -> (HTTPURLResponse, Data)
    ) throws -> ClubService {
        let configuration = URLSessionConfiguration.ephemeral
        configuration.protocolClasses = [MockURLProtocol.self]
        MockURLProtocol.requestHandler = response

        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-for-contract-tests")
        return ClubService(
            client: APIClient(
                baseURL: URL(string: "https://example.com")!,
                session: URLSession(configuration: configuration),
                tokenStore: tokenStore
            )
        )
    }

    private static func body(_ request: URLRequest) throws -> [String: Any] {
        let data = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
        return try XCTUnwrap(JSONSerialization.jsonObject(with: data) as? [String: Any])
    }

    private static func assertClubMutation(
        _ request: URLRequest,
        path: String,
        method: String = "POST",
        mutationID: String
    ) throws {
        XCTAssertEqual(request.httpMethod, method)
        XCTAssertEqual(request.url?.path, path)
        XCTAssertEqual(try body(request)["clientMutationId"] as? String, mutationID)
    }

    private static let issuedInvitationFixture = Data(#"""
        {
        "invitation":{"id":"00000000-0000-4000-8000-000000000002","clubId":"00000000-0000-4000-8000-000000000001","creatorMembershipId":"00000000-0000-4000-8000-000000000003","acceptedMembershipId":null,"expiresAt":"2026-08-30T00:00:00Z","closedAt":null,"closeReason":null,"createdAt":"2026-08-23T00:00:00Z","status":"open"},
        "token":"fixture","shareUrl":"https://example.com/invite"
        }
        """#.utf8)

    private static let invitationListFixture = Data(#"""
        [
        {"id":"00000000-0000-4000-8000-000000000002","clubId":"00000000-0000-4000-8000-000000000001","creatorMembershipId":"00000000-0000-4000-8000-000000000003","acceptedMembershipId":null,"expiresAt":"2026-08-30T00:00:00Z","closedAt":null,"closeReason":null,"createdAt":"2026-08-23T00:00:00Z","status":"open"}
        ]
        """#.utf8)

    private static let closedInvitationFixture = Data(#"""
        {
        "id":"00000000-0000-4000-8000-000000000002","clubId":"00000000-0000-4000-8000-000000000001","creatorMembershipId":"00000000-0000-4000-8000-000000000003","acceptedMembershipId":null,"expiresAt":"2026-08-30T00:00:00Z","closedAt":"2026-08-24T00:00:00Z","closeReason":"revoked","createdAt":"2026-08-23T00:00:00Z","status":"revoked"
        }
        """#.utf8)

    private static let clubFixture = Data(#"""
        {
        "id":"00000000-0000-4000-8000-000000000001","name":"Readers","description":null,"image":null,"state":"open","importCountingPolicy":"after_import","importedReadingPointPolicy":"not_eligible","closedAt":null,"createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-23T00:00:00Z","viewerMembership":{"id":"00000000-0000-4000-8000-000000000003","role":"owner","state":"active","joinedAt":"2026-08-23T00:00:00Z","blockedAt":null,"createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-23T00:00:00Z"},"availableActions":["close_club"]
        }
        """#.utf8)

    private static let closedClubFixture = Data(#"""
        {
        "id":"00000000-0000-4000-8000-000000000001","name":"Readers","description":null,"image":null,"state":"closed","importCountingPolicy":"after_import","importedReadingPointPolicy":"not_eligible","closedAt":"2026-08-24T12:00:00Z","createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-24T12:00:00Z","viewerMembership":{"id":"00000000-0000-4000-8000-000000000003","role":"owner","state":"active","joinedAt":"2026-08-23T00:00:00Z","blockedAt":null,"createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-24T12:00:00Z"},"availableActions":["reopen_club"]
        }
        """#.utf8)

    private static let transferPreviewFixture = Data(#"""
        {
        "candidateMembershipId":"00000000-0000-4000-8000-000000000004","eligible":true,"rejectionReason":null,"policy":{"maxOpenOwnedClubs":5,"openOwnedClubs":1,"openOwnedClubsAfterTransfer":0}
        }
        """#.utf8)

    private static let transferResultFixture = Data(#"""
        {
        "club":{
            "id":"00000000-0000-4000-8000-000000000001","name":"Readers","description":null,"image":null,"state":"open","importCountingPolicy":"after_import","importedReadingPointPolicy":"not_eligible","closedAt":null,"createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-23T00:00:00Z","viewerMembership":{"id":"00000000-0000-4000-8000-000000000003","role":"member","state":"active","joinedAt":"2026-08-23T00:00:00Z","blockedAt":null,"createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-23T00:00:00Z"},"availableActions":["leave_club"]
        },
        "previousOwnerMembership":{"id":"00000000-0000-4000-8000-000000000003","role":"member","state":"active","joinedAt":"2026-08-23T00:00:00Z","blockedAt":null,"createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-23T00:00:00Z","user":{"id":"00000000-0000-4000-8000-000000000007","name":"Previous owner","image":null},"availableActions":["leave_club"]},
        "newOwnerMembership":{"id":"00000000-0000-4000-8000-000000000004","role":"owner","state":"active","joinedAt":"2026-08-23T00:00:00Z","createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-23T00:00:00Z","user":{"id":"00000000-0000-4000-8000-000000000008","name":"New owner","image":null},"availableActions":["transfer_ownership"]}
        }
        """#.utf8)

    private static let clubBookFixture = Data(#"""
        {
        "id":"00000000-0000-4000-8000-000000000005","clubId":"00000000-0000-4000-8000-000000000001","state":"archived","registeredAt":"2026-08-23T00:00:00Z","archivedAt":null,"createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-23T00:00:00Z","book":{"id":"00000000-0000-4000-8000-000000000005","source":"google_books","externalId":"external-1","title":"A book","subtitle":null,"description":null,"authors":["An author"],"pageCount":100,"publisher":"Publisher","publishedDate":null,"mainCategory":null,"categories":[],"isbn10":null,"isbn13":null,"coverImageUrl":null,"language":null,"averageRating":null,"ratingsCount":null,"createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-23T00:00:00Z"}
        }
        """#.utf8)

    private static let readingFixture = Data(#"""
        {
        "id":"00000000-0000-4000-8000-000000000006","clubMembershipId":"00000000-0000-4000-8000-000000000003","clubBookId":"00000000-0000-4000-8000-000000000005","recordSelection":"start_new","importCountingPolicySnapshot":"after_import","pointEligible":false,"trackedPages":42,"outcome":"withdrawn","startedAt":"2026-08-23T00:00:00Z","resolvedAt":"2026-08-24T00:00:00Z"
        }
        """#.utf8)

    private static let clubWithUnknownActionFixture = Data(#"""
        {
        "id":"00000000-0000-4000-8000-000000000001","name":"Readers","description":null,"image":null,"state":"open","importCountingPolicy":"after_import","importedReadingPointPolicy":"not_eligible","closedAt":null,"createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-23T00:00:00Z","viewerMembership":{"id":"00000000-0000-4000-8000-000000000003","role":"member","state":"active","joinedAt":"2026-08-23T00:00:00Z","blockedAt":null,"createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-23T00:00:00Z"},"availableActions":["future_club_action"]
        }
        """#.utf8)

    private static let membershipWithUnknownActionFixture = Data(#"""
        {
        "id":"00000000-0000-4000-8000-000000000003","role":"member","state":"active","createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-23T00:00:00Z","availableActions":["future_membership_action"]
        }
        """#.utf8)

    private static let invitationWithUnknownStatusFixture = Data(#"""
        {
        "id":"00000000-0000-4000-8000-000000000002","clubId":"00000000-0000-4000-8000-000000000001","creatorMembershipId":"00000000-0000-4000-8000-000000000003","acceptedMembershipId":null,"expiresAt":"2026-08-30T00:00:00Z","closedAt":null,"closeReason":"future_close_reason","createdAt":"2026-08-23T00:00:00Z","status":"future_status"
        }
        """#.utf8)

    private static let readingWithUnknownOutcomeFixture = Data(#"""
        {
        "id":"00000000-0000-4000-8000-000000000006","clubMembershipId":"00000000-0000-4000-8000-000000000003","clubBookId":"00000000-0000-4000-8000-000000000005","outcome":"future_outcome"
        }
        """#.utf8)
}
