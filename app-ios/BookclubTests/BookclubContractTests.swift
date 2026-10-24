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

    func testListClubInvitationsFetchesEveryPageWithContractLimit() async throws {
        let clubID = "00000000-0000-4000-8000-000000000001"
        let firstPage = Data(#"{"page":1,"limit":100,"hasNextPage":true,"invitations":[{"id":"00000000-0000-4000-8000-000000000002","clubId":"00000000-0000-4000-8000-000000000001","creatorMembershipId":"00000000-0000-4000-8000-000000000003","acceptedMembershipId":null,"expiresAt":"2026-08-30T00:00:00Z","closedAt":null,"closeReason":null,"createdAt":"2026-08-23T00:00:00Z","status":"open"}]}"#.utf8)
        let secondPage = Data(#"{"page":2,"limit":100,"hasNextPage":false,"invitations":[{"id":"00000000-0000-4000-8000-000000000004","clubId":"00000000-0000-4000-8000-000000000001","creatorMembershipId":"00000000-0000-4000-8000-000000000003","acceptedMembershipId":null,"expiresAt":"2026-08-31T00:00:00Z","closedAt":null,"closeReason":null,"createdAt":"2026-08-24T00:00:00Z","status":"open"}]}"#.utf8)
        let service = try makeService { request in
            XCTAssertEqual(request.url?.query, "page=1&limit=100")
            return (200, firstPage)
        } next: { request in
            XCTAssertEqual(request.url?.query, "page=2&limit=100")
            return (200, secondPage)
        }

        let invitations = try await service.listClubInvitations(clubID: clubID)

        XCTAssertEqual(invitations.map(\.id), [
            "00000000-0000-4000-8000-000000000002",
            "00000000-0000-4000-8000-000000000004"
        ])
    }

    func testListSharedReadingPollsFetchesEveryPageWithContractLimit() async throws {
        let clubID = "00000000-0000-4000-8000-000000000001"
        let firstPoll = #"{"id":"00000000-0000-4000-8000-000000000002","clubId":"00000000-0000-4000-8000-000000000001","state":"open","selectedClubBookId":null,"options":[],"totalVotes":0,"viewerVoteClubBookId":null,"createdAt":"2026-08-23T00:00:00Z","closedAt":null}"#
        let secondPoll = #"{"id":"00000000-0000-4000-8000-000000000004","clubId":"00000000-0000-4000-8000-000000000001","state":"closed","selectedClubBookId":null,"options":[],"totalVotes":0,"viewerVoteClubBookId":null,"createdAt":"2026-08-24T00:00:00Z","closedAt":"2026-08-25T00:00:00Z"}"#
        let service = try makeService { request in
            XCTAssertEqual(request.url?.path, "/v1/clubs/\(clubID)/shared-reading-polls")
            XCTAssertEqual(request.url?.query, "page=1&limit=100")
            return (200, Data(#"{"page":1,"limit":100,"hasNextPage":true,"polls":[\#(firstPoll)]}"#.utf8))
        } next: { request in
            XCTAssertEqual(request.url?.query, "page=2&limit=100")
            return (200, Data(#"{"page":2,"limit":100,"hasNextPage":false,"polls":[\#(secondPoll)]}"#.utf8))
        }

        let polls = try await service.listSharedReadingPolls(clubID: clubID)

        XCTAssertEqual(polls.map(\.id), [
            "00000000-0000-4000-8000-000000000002",
            "00000000-0000-4000-8000-000000000004"
        ])
    }

    func testListSharedReadingRoundsFetchesEveryPageWithContractLimit() async throws {
        let clubID = "00000000-0000-4000-8000-000000000001"
        let firstRound = #"{"id":"00000000-0000-4000-8000-000000000002","clubId":"00000000-0000-4000-8000-000000000001","clubBookId":"00000000-0000-4000-8000-000000000003","state":"scheduled","startsAt":"2026-08-23T00:00:00Z","deadlineAt":"2026-09-23T00:00:00Z","durationDays":30,"lateJoinPolicySnapshot":"join_current","startedAt":null,"finalizedAt":null,"readings":[]}"#
        let secondRound = #"{"id":"00000000-0000-4000-8000-000000000004","clubId":"00000000-0000-4000-8000-000000000001","clubBookId":"00000000-0000-4000-8000-000000000003","state":"active","startsAt":"2026-08-24T00:00:00Z","deadlineAt":"2026-09-24T00:00:00Z","durationDays":30,"lateJoinPolicySnapshot":"join_current","startedAt":"2026-08-24T00:00:00Z","finalizedAt":null,"readings":[]}"#
        let service = try makeService { request in
            XCTAssertEqual(request.url?.path, "/v1/clubs/\(clubID)/shared-reading-rounds")
            XCTAssertEqual(request.url?.query, "page=1&limit=100")
            return (200, Data(#"{"page":1,"limit":100,"hasNextPage":true,"rounds":[\#(firstRound)]}"#.utf8))
        } next: { request in
            XCTAssertEqual(request.url?.query, "page=2&limit=100")
            return (200, Data(#"{"page":2,"limit":100,"hasNextPage":false,"rounds":[\#(secondRound)]}"#.utf8))
        }

        let rounds = try await service.listSharedReadingRounds(clubID: clubID)

        XCTAssertEqual(rounds.map(\.id), [
            "00000000-0000-4000-8000-000000000002",
            "00000000-0000-4000-8000-000000000004"
        ])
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

    func testClubImageUsesAuthenticatedVersionedPathAndPreservesReference() async throws {
        let original = "data:image/png;base64,iVBORw0KGgo="
        let service = try makeService(status: 200, data: Data(#"{"image":"data:image/png;base64,iVBORw0KGgo="}"#.utf8)) { request in
            XCTAssertEqual(request.httpMethod, "GET")
            XCTAssertEqual(
                request.url?.path,
                "/v1/clubs/00000000-0000-4000-8000-000000000001/image"
            )
            XCTAssertEqual(request.url?.query, "v=2026-08-23T00:00:00Z")
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-for-contract-tests"
            )
            XCTAssertNil(request.httpBody)
        }

        let response = try await service.clubImage(
            clubID: "00000000-0000-4000-8000-000000000001",
            revision: "2026-08-23T00:00:00Z"
        )

        XCTAssertEqual(response.image, original)
    }

    func testInvitationIssueAndAcceptanceReject202DespiteValidResponseBodies() async throws {
        defer { MockURLProtocol.requestHandler = nil }

        let issueService = try makeService(status: 202, data: Self.issuedInvitationFixture) { request in
            try Self.assertClubMutation(
                request,
                path: "/v1/clubs/00000000-0000-4000-8000-000000000001/invitations",
                mutationID: self.mutationID
            )
        }
        do {
            _ = try await issueService.createClubInvitation(
                clubID: "00000000-0000-4000-8000-000000000001",
                clientMutationId: mutationID
            )
            XCTFail("Invitation issue must accept only the documented 200 or 201 response.")
        } catch APIClientError.invalidResponse {
            // Expected: 202 is not a contract success for this mutation.
        }

        let acceptService = try makeService(status: 202, data: Self.clubFixture) { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/club-invitations/fixture/accept")
            XCTAssertEqual(try Self.body(request)["clientMutationId"] as? String, self.mutationID)
        }
        do {
            _ = try await acceptService.acceptClubInvitation(
                token: "fixture",
                clientMutationId: mutationID
            )
            XCTFail("Invitation acceptance must accept only the documented 200 or 201 response.")
        } catch APIClientError.invalidResponse {
            // Expected: 202 is not a contract success for this mutation.
        }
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
            let service = try makeService(status: 200, data: Data(#"{"page":1,"limit":100,"hasNextPage":false,"invitations":[]}"#.utf8)) { request in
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
            let service = try makeService(status: 200, data: Data(#"{"page":1,"limit":100,"hasNextPage":false,"invitations":[]}"#.utf8)) { _ in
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

    func testLeaveClubPostsStrictMutationWithBearerAnd204WithoutDecoding() async throws {
        let service = try makeService(status: 204, data: Data()) { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(
                request.url?.path,
                "/v1/clubs/00000000-0000-4000-8000-000000000001/leave"
            )
            XCTAssertEqual(request.value(forHTTPHeaderField: "Accept"), "application/json")
            XCTAssertEqual(request.value(forHTTPHeaderField: "Content-Type"), "application/json")
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-for-contract-tests"
            )
            let body = try Self.body(request)
            XCTAssertEqual(Set(body.keys), Set(["clientMutationId"]))
            XCTAssertEqual(body["clientMutationId"] as? String, self.mutationID)
        }

        try await service.leaveClub(
            clubID: "00000000-0000-4000-8000-000000000001",
            clientMutationId: mutationID
        )
    }

    func testLeaveClubRejectsAnyResponseOtherThan204() async throws {
        let service = try makeService(status: 200, data: Data()) { request in
            try Self.assertClubMutation(
                request,
                path: "/v1/clubs/00000000-0000-4000-8000-000000000001/leave",
                mutationID: self.mutationID
            )
        }

        do {
            try await service.leaveClub(
                clubID: "00000000-0000-4000-8000-000000000001",
                clientMutationId: mutationID
            )
            XCTFail("Leave must accept only the documented 204 response.")
        } catch APIClientError.invalidResponse {
            // Expected: an empty 200 is not the leave contract.
        }
    }

    func testLeaveClubRejectsA204WithAResponseBody() async throws {
        let service = try makeService(status: 204, data: Data(#"{"unexpected":true}"#.utf8)) { request in
            try Self.assertClubMutation(
                request,
                path: "/v1/clubs/00000000-0000-4000-8000-000000000001/leave",
                mutationID: self.mutationID
            )
        }

        do {
            try await service.leaveClub(
                clubID: "00000000-0000-4000-8000-000000000001",
                clientMutationId: mutationID
            )
            XCTFail("Leave 204 must have an empty body.")
        } catch APIClientError.invalidResponse {
            // Expected: the contract requires an empty 204 response.
        }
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
            XCTAssertEqual(request.value(forHTTPHeaderField: "Accept"), "application/json")
            XCTAssertEqual(request.value(forHTTPHeaderField: "Content-Type"), "application/json")
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-for-contract-tests"
            )
            let body = try Self.body(request)
            XCTAssertEqual(Set(body.keys), Set(["candidateMembershipId"]))
            XCTAssertEqual(body["candidateMembershipId"] as? String, "00000000-0000-4000-8000-000000000004")
            XCTAssertNil(body["clientMutationId"])
        }

        let preview = try await service.previewOwnershipTransfer(
            clubID: "00000000-0000-4000-8000-000000000001",
            candidateMembershipID: "00000000-0000-4000-8000-000000000004"
        )

        XCTAssertTrue(preview.eligible)
        XCTAssertEqual(preview.candidateMembershipID, "00000000-0000-4000-8000-000000000004")
        XCTAssertNil(preview.rejectionReason)
        XCTAssertEqual(preview.policy.maxOpenOwnedClubs, 5)
        XCTAssertEqual(preview.policy.openOwnedClubs, 1)
        XCTAssertEqual(preview.policy.openOwnedClubsAfterTransfer, 0)
    }

    func testTransferClubOwnershipEncodesBothRequestFieldsAndDecodesFixture() async throws {
        let service = try makeService(status: 200, data: Self.transferResultFixture) { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/clubs/00000000-0000-4000-8000-000000000001/ownership-transfer")
            XCTAssertEqual(request.value(forHTTPHeaderField: "Accept"), "application/json")
            XCTAssertEqual(request.value(forHTTPHeaderField: "Content-Type"), "application/json")
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-for-contract-tests"
            )
            let body = try Self.body(request)
            XCTAssertEqual(Set(body.keys), Set(["candidateMembershipId", "clientMutationId"]))
            XCTAssertEqual(body["candidateMembershipId"] as? String, "00000000-0000-4000-8000-000000000004")
            XCTAssertEqual(body["clientMutationId"] as? String, self.mutationID)
        }

        let result = try await service.transferOwnership(
            clubID: "00000000-0000-4000-8000-000000000001",
            candidateMembershipID: "00000000-0000-4000-8000-000000000004",
            mutationID: mutationID
        )

        XCTAssertEqual(result.club.typedAvailableActions, [.close])
        XCTAssertEqual(result.newOwnerMembership.id, "00000000-0000-4000-8000-000000000004")
        XCTAssertEqual(result.previousOwnerMembership.user?.id, "00000000-0000-4000-8000-000000000007")
        XCTAssertEqual(result.newOwnerMembership.user?.id, "00000000-0000-4000-8000-000000000008")
        XCTAssertEqual(result.previousOwnerMembership.typedAvailableActions, [.leaveClub])
        XCTAssertEqual(result.newOwnerMembership.typedAvailableActions, [.transferOwnership])
    }

    func testOwnershipTransferPreviewDecodesEveryKnownAndUnknownRejection() throws {
        let expected: [(String, OwnershipTransferRejectionReason)] = [
            ("MEMBERSHIP_NOT_FOUND", .membershipNotFound),
            ("MEMBERSHIP_NOT_ACTIVE", .membershipNotActive),
            ("MEMBERSHIP_ROLE_CONFLICT", .membershipRoleConflict),
            ("USER_CLUB_LIMIT_REACHED", .userClubLimitReached),
            ("FUTURE_OWNERSHIP_REASON", .unknown("FUTURE_OWNERSHIP_REASON"))
        ]

        for (rawReason, typedReason) in expected {
            let preview = try JSONDecoder().decode(
                OwnershipTransferPreview.self,
                from: Self.ownershipPreviewFixture(
                    eligible: false,
                    rejectionReason: rawReason
                )
            )

            XCTAssertEqual(preview.rejectionReason, typedReason, "Unexpected reason for \(rawReason).")
            XCTAssertEqual(preview.candidateMembershipID, "00000000-0000-4000-8000-000000000004")
        }
    }

    func testOwnershipTransferPreviewRequiresNullableRejectionKeyAndValidPolicy() throws {
        let eligible = try JSONDecoder().decode(
            OwnershipTransferPreview.self,
            from: Self.ownershipPreviewFixture(eligible: true, rejectionReason: nil)
        )
        XCTAssertTrue(eligible.eligible)
        XCTAssertNil(eligible.rejectionReason)

        XCTAssertThrowsError(
            try JSONDecoder().decode(
                OwnershipTransferPreview.self,
                from: Self.ownershipPreviewFixture(eligible: true, rejectionReason: nil, includeRejectionReason: false)
            )
        )

        var missingPolicy = try XCTUnwrap(
            JSONSerialization.jsonObject(
                with: Self.ownershipPreviewFixture(eligible: true, rejectionReason: nil)
            ) as? [String: Any]
        )
        missingPolicy.removeValue(forKey: "policy")
        XCTAssertThrowsError(
            try JSONDecoder().decode(
                OwnershipTransferPreview.self,
                from: JSONSerialization.data(withJSONObject: missingPolicy)
            )
        )
    }

    func testOwnershipTransferOperationsAcceptOnlyContract200() async throws {
        let previewService = try makeService(status: 201, data: Self.transferPreviewFixture) { _ in }
        do {
            _ = try await previewService.previewOwnershipTransfer(
                clubID: "00000000-0000-4000-8000-000000000001",
                candidateMembershipID: "00000000-0000-4000-8000-000000000004"
            )
            XCTFail("Ownership preview must accept only HTTP 200.")
        } catch APIClientError.invalidResponse {
            // Expected: 201 is not documented for this read-only operation.
        }

        let transferService = try makeService(status: 201, data: Self.transferResultFixture) { _ in }
        do {
            _ = try await transferService.transferOwnership(
                clubID: "00000000-0000-4000-8000-000000000001",
                candidateMembershipID: "00000000-0000-4000-8000-000000000004",
                mutationID: mutationID
            )
            XCTFail("Ownership transfer must accept only HTTP 200.")
        } catch APIClientError.invalidResponse {
            // Expected: replay and first execution both use the documented 200.
        }
    }

    func testClubServicePreviewIsNotCooledDownAndTransferGatesClubCandidate() async throws {
        var requests: [URLRequest] = []
        let service = try makeClubService(response: { request in
            requests.append(request)
            let data = request.url?.path.hasSuffix("/preview") == true
                ? Self.transferPreviewFixture
                : Self.transferResultFixture
            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: nil
                )),
                data
            )
        })

        _ = try await service.previewOwnershipTransfer(
            clubID: "00000000-0000-4000-8000-000000000001",
            candidateMembershipID: "00000000-0000-4000-8000-000000000004"
        )
        _ = try await service.previewOwnershipTransfer(
            clubID: "00000000-0000-4000-8000-000000000001",
            candidateMembershipID: "00000000-0000-4000-8000-000000000005"
        )
        _ = try await service.transferOwnership(
            clubID: "00000000-0000-4000-8000-000000000001",
            candidateMembershipID: "00000000-0000-4000-8000-000000000004",
            mutationID: mutationID
        )

        do {
            _ = try await service.transferOwnership(
                clubID: "00000000-0000-4000-8000-000000000001",
                candidateMembershipID: "00000000-0000-4000-8000-000000000004",
                mutationID: "different-intent-id"
            )
            XCTFail("A duplicate Club/candidate transfer must be suppressed during cooldown.")
        } catch is CancellationError {
            // Expected: duplicate suppression is scoped to the same candidate.
        }

        XCTAssertEqual(requests.count, 3)
        XCTAssertEqual(requests.map { $0.url?.path }, [
            "/v1/clubs/00000000-0000-4000-8000-000000000001/ownership-transfer/preview",
            "/v1/clubs/00000000-0000-4000-8000-000000000001/ownership-transfer/preview",
            "/v1/clubs/00000000-0000-4000-8000-000000000001/ownership-transfer"
        ])
    }

    func testOwnershipTransferResultRejectsMissingRequiredMembershipSchema() async throws {
        let object = try XCTUnwrap(
            JSONSerialization.jsonObject(with: Self.transferResultFixture) as? [String: Any]
        )
        var malformed = object
        var newOwner = try XCTUnwrap(malformed["newOwnerMembership"] as? [String: Any])
        newOwner.removeValue(forKey: "blockedAt")
        malformed["newOwnerMembership"] = newOwner
        let malformedData = try JSONSerialization.data(withJSONObject: malformed)
        let service = try makeService(status: 200, data: malformedData) { _ in }

        do {
            _ = try await service.transferOwnership(
                clubID: "00000000-0000-4000-8000-000000000001",
                candidateMembershipID: "00000000-0000-4000-8000-000000000004",
                mutationID: mutationID
            )
            XCTFail("A missing required nullable key must fail closed.")
        } catch APIClientError.decoding {
            // Expected: the OpenAPI response requires `blockedAt`, even when null.
        }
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

    func testCreatePastReadClubBookAcceptsCreationAndReplayStatusesWithTheSameMutationPayload() async throws {
        var mutationIDs: [String] = []
        let service = try makeService { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(
                request.url?.path,
                "/v1/clubs/00000000-0000-4000-8000-000000000001/past-reads"
            )
            let body = try Self.body(request)
            XCTAssertEqual(Set(body.keys), Set(["source", "externalId", "memberCompletion", "clientMutationId"]))
            XCTAssertEqual(body["source"] as? String, "open_library")
            XCTAssertEqual(body["externalId"] as? String, "external-replay")
            let memberCompletion = try XCTUnwrap(body["memberCompletion"] as? [String: Any])
            XCTAssertEqual(memberCompletion["selection"] as? String, "all_read")
            XCTAssertNil(body["readOn"])
            XCTAssertNil(body["rereadMembershipIds"])
            mutationIDs.append(try XCTUnwrap(body["clientMutationId"] as? String))
            return (201, Self.pastReadClubBookFixture)
        } next: { request in
            XCTAssertEqual(request.url?.path, "/v1/clubs/00000000-0000-4000-8000-000000000001/past-reads")
            let body = try Self.body(request)
            mutationIDs.append(try XCTUnwrap(body["clientMutationId"] as? String))
            return (200, Self.pastReadClubBookFixture)
        }
        defer { MockURLProtocol.requestHandler = nil }

        let created = try await service.createPastReadClubBook(
            clubID: "00000000-0000-4000-8000-000000000001",
            source: "open_library",
            externalID: "external-replay",
            clientMutationId: mutationID
        )
        let replayed = try await service.createPastReadClubBook(
            clubID: "00000000-0000-4000-8000-000000000001",
            source: "open_library",
            externalID: "external-replay",
            clientMutationId: mutationID
        )

        XCTAssertEqual(created.typedState, .pastRead)
        XCTAssertEqual(replayed.id, created.id)
        XCTAssertEqual(mutationIDs, [mutationID, mutationID])
    }

    func testCreatePastReadClubBookEncodesSomeNotReadDateAndRereadMembers() async throws {
        let notReadID = "00000000-0000-4000-8000-000000000003"
        let rereadID = "00000000-0000-4000-8000-000000000004"
        let service = try makeService(status: 201, data: Self.pastReadClubBookFixture) { request in
            let body = try Self.body(request)
            XCTAssertEqual(Set(body.keys), Set([
                "source", "externalId", "readOn", "readOnPrecision", "memberCompletion",
                "rereadMembershipIds", "clientMutationId"
            ]))
            XCTAssertEqual(body["readOn"] as? String, "2026-08-25")
            XCTAssertEqual(body["readOnPrecision"] as? String, "day")
            XCTAssertEqual(body["rereadMembershipIds"] as? [String], [rereadID])
            let completion = try XCTUnwrap(body["memberCompletion"] as? [String: Any])
            XCTAssertEqual(completion["selection"] as? String, "some_not_read")
            XCTAssertEqual(completion["notReadMembershipIds"] as? [String], [notReadID])
        }

        _ = try await service.createPastReadClubBook(
            clubID: "00000000-0000-4000-8000-000000000001",
            source: "google_books",
            externalID: "external-replay",
            memberCompletion: "some_not_read",
            notReadMembershipIds: [notReadID],
            readOn: PartialDate(year: 2026, month: 8, day: 25, precision: .day),
            rereadMembershipIds: [rereadID],
            clientMutationId: mutationID
        )
    }

    func testCreatePastReadClubBookSendsTheFirstDayOfAMonthOrYearWithItsPrecision() async throws {
        for (readOn, wire, precision) in [
            (PartialDate(year: 2026, month: 3, day: 17, precision: .month), "2026-03-01", "month"),
            (PartialDate(year: 2024, month: 7, day: 9, precision: .year), "2024-01-01", "year"),
        ] {
            let service = try makeService(status: 201, data: Self.pastReadClubBookFixture) { request in
                let body = try Self.body(request)
                XCTAssertEqual(body["readOn"] as? String, wire)
                XCTAssertEqual(body["readOnPrecision"] as? String, precision)
            }
            _ = try await service.createPastReadClubBook(
                clubID: "00000000-0000-4000-8000-000000000001",
                source: "google_books",
                externalID: "external-replay",
                readOn: readOn,
                clientMutationId: mutationID
            )
        }
    }

    func testPastReadReviewsFetchEveryPageAndResolveWithMutationID() async throws {
        let clubID = "00000000-0000-4000-8000-000000000001"
        let firstPage = Data(
            (#"{"page":1,"limit":100,"hasNextPage":true,"reviews":["# + String(decoding: Self.pastReadReviewFixture, as: UTF8.self) + #"]}"#).utf8
        )
        let secondPage = Data(#"{"page":2,"limit":100,"hasNextPage":false,"reviews":[]}"#.utf8)
        let service = try makeService { request in
            XCTAssertEqual(request.httpMethod, "GET")
            XCTAssertEqual(request.url?.path, "/v1/clubs/\(clubID)/past-read-reviews")
            XCTAssertEqual(request.url?.query, "page=1&limit=100")
            return (200, firstPage)
        } next: { request in
            XCTAssertEqual(request.url?.query, "page=2&limit=100")
            return (200, secondPage)
        }

        let reviews = try await service.listPastReadReviews(clubID: clubID)
        XCTAssertEqual(reviews.count, 1)
        XCTAssertTrue(reviews[0].pendingReview)
        XCTAssertEqual(reviews[0].readOn, "2026-08-25")

        let resolving = try makeService(status: 200, data: Self.pastReadReviewResolvedFixture) { request in
            try Self.assertClubMutation(
                request,
                path: "/v1/clubs/\(clubID)/past-read-reviews/00000000-0000-4000-8000-000000000005",
                mutationID: self.mutationID
            )
            XCTAssertEqual(try Self.body(request)["outcome"] as? String, "read")
        }
        let resolved = try await resolving.resolvePastReadReview(
            clubID: clubID,
            clubBookID: "00000000-0000-4000-8000-000000000005",
            outcome: "read",
            clientMutationId: mutationID
        )
        XCTAssertFalse(resolved.pendingReview)
    }

    func testPastReadCreateRetryReplaysTheSameMutationIDAfterTransportFailure() async throws {
        var mutationIDs: [String] = []
        let service = try makeService(
            { request in
                mutationIDs.append(try XCTUnwrap(try Self.body(request)["clientMutationId"] as? String))
                throw URLError(.notConnectedToInternet)
            },
            next: { request in
                mutationIDs.append(try XCTUnwrap(try Self.body(request)["clientMutationId"] as? String))
                return (201, Self.pastReadClubBookFixture)
            }
        )
        defer { MockURLProtocol.requestHandler = nil }

        do {
            _ = try await service.createPastReadClubBook(
                clubID: "00000000-0000-4000-8000-000000000001",
                source: "google_books",
                externalID: "external-replay",
                clientMutationId: mutationID
            )
            XCTFail("The first request should expose a transport error to the command owner.")
        } catch APIClientError.transport {
            // The caller owns the retry and deliberately reuses mutationID.
        }
        _ = try await service.createPastReadClubBook(
            clubID: "00000000-0000-4000-8000-000000000001",
            source: "google_books",
            externalID: "external-replay",
            clientMutationId: mutationID
        )
        XCTAssertEqual(mutationIDs, [mutationID, mutationID])
    }

    func testConfirmImportedReadingRecordEncodesMutationID() async throws {
        let service = try makeUserBookService { request in
            try Self.assertClubMutation(
                request,
                path: "/v1/reading-records/00000000-0000-4000-8000-000000000006/confirm-import",
                mutationID: self.mutationID
            )
        }

        let record = try await service.confirmImportedReadingRecord(
            recordID: "00000000-0000-4000-8000-000000000006",
            mutationID: mutationID
        )
        XCTAssertFalse(record.confirmationPending)
        XCTAssertEqual(record.entryMode, "imported")
    }

    func testFinishClubBookEncodesMutationAndAcceptsOnlyDocumented200() async throws {
        let service = try makeService(status: 200, data: Self.pastReadClubBookFixture) { request in
            try Self.assertClubMutation(
                request,
                path: "/v1/clubs/00000000-0000-4000-8000-000000000001/club-books/00000000-0000-4000-8000-000000000005/finish",
                mutationID: self.mutationID
            )
        }
        let finished = try await service.finishClubBook(
            clubID: "00000000-0000-4000-8000-000000000001",
            clubBookID: "00000000-0000-4000-8000-000000000005",
            clientMutationId: mutationID
        )
        XCTAssertEqual(finished.typedState, .pastRead)

        let wrongStatus = try makeService(status: 201, data: Self.pastReadClubBookFixture) { request in
            try Self.assertClubMutation(
                request,
                path: "/v1/clubs/00000000-0000-4000-8000-000000000001/club-books/00000000-0000-4000-8000-000000000005/finish",
                mutationID: self.mutationID
            )
        }
        do {
            _ = try await wrongStatus.finishClubBook(
                clubID: "00000000-0000-4000-8000-000000000001",
                clubBookID: "00000000-0000-4000-8000-000000000005",
                clientMutationId: mutationID
            )
            XCTFail("Finish must accept only the documented 200 response.")
        } catch APIClientError.invalidResponse {}
    }

    func testExtendClubBookGraceEncodesMutationAndAcceptsOnlyDocumented200() async throws {
        let service = try makeService(status: 200, data: Self.graceClubBookFixture) { request in
            try Self.assertClubMutation(
                request,
                path: "/v1/clubs/00000000-0000-4000-8000-000000000001/club-books/00000000-0000-4000-8000-000000000005/grace",
                mutationID: self.mutationID
            )
        }
        let extended = try await service.extendClubBookGrace(
            clubID: "00000000-0000-4000-8000-000000000001",
            clubBookID: "00000000-0000-4000-8000-000000000005",
            clientMutationId: mutationID
        )
        XCTAssertEqual(extended.typedState, .available)
        XCTAssertEqual(extended.shelfGraceEndsAt, "2026-09-01T00:00:00Z")

        let wrongStatus = try makeService(status: 201, data: Self.graceClubBookFixture) { request in
            try Self.assertClubMutation(
                request,
                path: "/v1/clubs/00000000-0000-4000-8000-000000000001/club-books/00000000-0000-4000-8000-000000000005/grace",
                mutationID: self.mutationID
            )
        }
        do {
            _ = try await wrongStatus.extendClubBookGrace(
                clubID: "00000000-0000-4000-8000-000000000001",
                clubBookID: "00000000-0000-4000-8000-000000000005",
                clientMutationId: mutationID
            )
            XCTFail("Grace must accept only the documented 200 response.")
        } catch APIClientError.invalidResponse {}
    }

    func testClubBookCollectionPreservesPastReadProjectionAndFullAvailableCapacity() async throws {
        let service = try makeClubService(
            status: 200,
            data: Data(#"""
            {
                "page":1,"limit":100,"hasNextPage":false,
                "clubBooks":[\#(String(decoding: Self.pastReadClubBookFixture, as: UTF8.self))],
                "policy":{"maxAvailableClubBooks":4,"availableClubBooks":4}
            }
            """#.utf8)
        )
        defer { MockURLProtocol.requestHandler = nil }

        let result = try await service.clubBooksResult(
            clubID: "00000000-0000-4000-8000-000000000001"
        )

        XCTAssertEqual(result.clubBooks.map(\.typedState), [.pastRead])
        XCTAssertEqual(result.clubBooks.first?.pastReadAt, "2026-08-25T00:00:00Z")
        XCTAssertNil(result.clubBooks.first?.archivedAt)
        XCTAssertTrue(result.policy?.isAtCapacity == true)
        XCTAssertEqual(result.policy?.maxAvailableClubBooks, 4)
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

    func testClubBookMutationsRequireTheirExactSuccessStatuses() async throws {
        let archive = try makeService(status: 201, data: Self.clubBookFixture) { request in
            try Self.assertClubMutation(
                request,
                path: "/v1/clubs/00000000-0000-4000-8000-000000000001/club-books/00000000-0000-4000-8000-000000000005/archive",
                mutationID: self.mutationID
            )
        }
        do {
            _ = try await archive.archiveClubBook(
                clubID: "00000000-0000-4000-8000-000000000001",
                clubBookID: "00000000-0000-4000-8000-000000000005",
                clientMutationId: mutationID
            )
            XCTFail("Archive must accept only 200.")
        } catch APIClientError.invalidResponse {}

        let unarchive = try makeService(status: 204, data: Self.clubBookFixture) { request in
            try Self.assertClubMutation(
                request,
                path: "/v1/clubs/00000000-0000-4000-8000-000000000001/club-books/00000000-0000-4000-8000-000000000005/unarchive",
                mutationID: self.mutationID
            )
        }
        do {
            _ = try await unarchive.unarchiveClubBook(
                clubID: "00000000-0000-4000-8000-000000000001",
                clubBookID: "00000000-0000-4000-8000-000000000005",
                clientMutationId: mutationID
            )
            XCTFail("Unarchive must accept only 200.")
        } catch APIClientError.invalidResponse {}

        let delete = try makeService(status: 200, data: Self.clubBookFixture) { request in
            try Self.assertClubMutation(
                request,
                path: "/v1/clubs/00000000-0000-4000-8000-000000000001/club-books/00000000-0000-4000-8000-000000000005",
                method: "DELETE",
                mutationID: self.mutationID
            )
        }
        do {
            try await delete.deleteClubBook(
                clubID: "00000000-0000-4000-8000-000000000001",
                clubBookID: "00000000-0000-4000-8000-000000000005",
                clientMutationId: mutationID
            )
            XCTFail("Delete must accept only 204.")
        } catch APIClientError.invalidResponse {}
    }

    func testDeleteClubBookRejectsA204WithAResponseBody() async throws {
        let service = try makeService(status: 204, data: Data(#"{"unexpected":true}"#.utf8)) { request in
            try Self.assertClubMutation(
                request,
                path: "/v1/clubs/00000000-0000-4000-8000-000000000001/club-books/00000000-0000-4000-8000-000000000005",
                method: "DELETE",
                mutationID: self.mutationID
            )
        }

        do {
            try await service.deleteClubBook(
                clubID: "00000000-0000-4000-8000-000000000001",
                clubBookID: "00000000-0000-4000-8000-000000000005",
                clientMutationId: mutationID
            )
            XCTFail("Delete 204 must have an empty body.")
        } catch APIClientError.invalidResponse {}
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

    func testBadgeSeenEncodesMutationPathAndDecodesReceipt() async throws {
        let configuration = URLSessionConfiguration.ephemeral
        configuration.protocolClasses = [MockURLProtocol.self]
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-for-contract-tests")
        let client = APIClient(
            baseURL: URL(string: "https://example.com")!,
            session: URLSession(configuration: configuration),
            tokenStore: tokenStore
        )
        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/badges/first_book_added/seen")
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-for-contract-tests"
            )
            XCTAssertEqual(try Self.body(request)["clientMutationId"] as? String, self.mutationID)
            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: nil
                )),
                Data(#"{"id":"first_book_added","seenAt":"2026-09-02T00:00:00Z"}"#.utf8)
            )
        }
        defer { MockURLProtocol.requestHandler = nil }

        let receipt = try await BadgeService(client: client).markBadgeSeen(
            id: "first_book_added",
            clientMutationID: mutationID
        )

        XCTAssertEqual(receipt.id, "first_book_added")
        XCTAssertEqual(receipt.seenAt, "2026-09-02T00:00:00Z")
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

    private func makeService(
        _ first: @escaping (URLRequest) throws -> (Int, Data),
        next: @escaping (URLRequest) throws -> (Int, Data)
    ) throws -> ClubContractService {
        let configuration = URLSessionConfiguration.ephemeral
        configuration.protocolClasses = [MockURLProtocol.self]
        var requestCount = 0
        MockURLProtocol.requestHandler = { request in
            requestCount += 1
            let result = try requestCount == 1 ? first(request) : next(request)
            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: result.0,
                    httpVersion: nil,
                    headerFields: nil
                )),
                result.1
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

    private func makeUserBookService(
        validate: @escaping (URLRequest) throws -> Void
    ) throws -> UserBookService {
        let configuration = URLSessionConfiguration.ephemeral
        configuration.protocolClasses = [MockURLProtocol.self]
        MockURLProtocol.requestHandler = { request in
            try validate(request)
            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: nil
                )),
                Self.confirmedImportedReadingRecordFixture
            )
        }

        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-for-contract-tests")
        return UserBookService(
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
        XCTAssertEqual(request.value(forHTTPHeaderField: "Content-Type"), "application/json")
        XCTAssertEqual(try body(request)["clientMutationId"] as? String, mutationID)
    }

    private static let issuedInvitationFixture = Data(#"""
        {
        "invitation":{"id":"00000000-0000-4000-8000-000000000002","clubId":"00000000-0000-4000-8000-000000000001","creatorMembershipId":"00000000-0000-4000-8000-000000000003","acceptedMembershipId":null,"expiresAt":"2026-08-30T00:00:00Z","closedAt":null,"closeReason":null,"createdAt":"2026-08-23T00:00:00Z","status":"open"},
        "token":"fixture","shareUrl":"https://example.com/invite"
        }
        """#.utf8)

    private static let invitationListFixture = Data(#"""
        {
        "page":1,"limit":100,"hasNextPage":false,"invitations":[
        {"id":"00000000-0000-4000-8000-000000000002","clubId":"00000000-0000-4000-8000-000000000001","creatorMembershipId":"00000000-0000-4000-8000-000000000003","acceptedMembershipId":null,"expiresAt":"2026-08-30T00:00:00Z","closedAt":null,"closeReason":null,"createdAt":"2026-08-23T00:00:00Z","status":"open"}
        ]}
        """#.utf8)

    private static let closedInvitationFixture = Data(#"""
        {
        "id":"00000000-0000-4000-8000-000000000002","clubId":"00000000-0000-4000-8000-000000000001","creatorMembershipId":"00000000-0000-4000-8000-000000000003","acceptedMembershipId":null,"expiresAt":"2026-08-30T00:00:00Z","closedAt":"2026-08-24T00:00:00Z","closeReason":"revoked","createdAt":"2026-08-23T00:00:00Z","status":"revoked"
        }
        """#.utf8)

    private static let clubFixture = Data(#"""
        {
        "id":"00000000-0000-4000-8000-000000000001","name":"Readers","description":null,"image":null,"state":"open","allowsReadingImport":true,"closedAt":null,"createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-23T00:00:00Z","viewerMembership":{"id":"00000000-0000-4000-8000-000000000003","role":"owner","state":"active","joinedAt":"2026-08-23T00:00:00Z","blockedAt":null,"createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-23T00:00:00Z"},"availableActions":["close_club"]
        }
        """#.utf8)

    private static let closedClubFixture = Data(#"""
        {
        "id":"00000000-0000-4000-8000-000000000001","name":"Readers","description":null,"image":null,"state":"closed","allowsReadingImport":true,"closedAt":"2026-08-24T12:00:00Z","createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-24T12:00:00Z","viewerMembership":{"id":"00000000-0000-4000-8000-000000000003","role":"owner","state":"active","joinedAt":"2026-08-23T00:00:00Z","blockedAt":null,"createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-24T12:00:00Z"},"availableActions":["reopen_club"]
        }
        """#.utf8)

    private static let transferPreviewFixture = Data(#"""
        {
        "candidateMembershipId":"00000000-0000-4000-8000-000000000004","eligible":true,"rejectionReason":null,"policy":{"maxOpenOwnedClubs":5,"openOwnedClubs":1,"openOwnedClubsAfterTransfer":0}
        }
        """#.utf8)

    private static func ownershipPreviewFixture(
        eligible: Bool,
        rejectionReason: String?,
        includeRejectionReason: Bool = true,
        policy: [String: Any] = [
            "maxOpenOwnedClubs": 5,
            "openOwnedClubs": 1,
            "openOwnedClubsAfterTransfer": 0
        ]
    ) throws -> Data {
        var payload: [String: Any] = [
            "candidateMembershipId": "00000000-0000-4000-8000-000000000004",
            "eligible": eligible,
            "policy": policy
        ]
        if includeRejectionReason {
            payload["rejectionReason"] = rejectionReason ?? NSNull()
        }
        return try JSONSerialization.data(withJSONObject: payload)
    }

    private static let transferResultFixture = Data(#"""
        {
        "club":{
            "id":"00000000-0000-4000-8000-000000000001","name":"Readers","description":null,"image":null,"state":"open","allowsReadingImport":true,"closedAt":null,"createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-23T00:00:00Z","viewerMembership":{"id":"00000000-0000-4000-8000-000000000003","role":"member","state":"active","joinedAt":"2026-08-23T00:00:00Z","blockedAt":null,"createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-23T00:00:00Z"},"availableActions":["close_club"]
        },
        "previousOwnerMembership":{"id":"00000000-0000-4000-8000-000000000003","role":"member","state":"active","joinedAt":"2026-08-23T00:00:00Z","blockedAt":null,"createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-23T00:00:00Z","user":{"id":"00000000-0000-4000-8000-000000000007","name":"Previous owner","image":null},"availableActions":["leave_club"]},
        "newOwnerMembership":{"id":"00000000-0000-4000-8000-000000000004","role":"owner","state":"active","joinedAt":"2026-08-23T00:00:00Z","blockedAt":null,"createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-23T00:00:00Z","user":{"id":"00000000-0000-4000-8000-000000000008","name":"New owner","image":null},"availableActions":["transfer_ownership"]}
        }
        """#.utf8)

    private static let clubBookFixture = Data(#"""
        {
        "id":"00000000-0000-4000-8000-000000000005","clubId":"00000000-0000-4000-8000-000000000001","state":"archived","registeredAt":"2026-08-23T00:00:00Z","archivedAt":null,"createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-23T00:00:00Z","book":{"id":"00000000-0000-4000-8000-000000000005","source":"google_books","externalId":"external-1","title":"A book","subtitle":null,"description":null,"authors":["An author"],"pageCount":100,"publisher":"Publisher","publishedDate":null,"mainCategory":null,"categories":[],"isbn10":null,"isbn13":null,"coverImageUrl":null,"language":null,"averageRating":null,"ratingsCount":null,"createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-23T00:00:00Z"}
        }
        """#.utf8)

    private static let pastReadClubBookFixture = Data(#"""
        {
        "id":"00000000-0000-4000-8000-000000000005","clubId":"00000000-0000-4000-8000-000000000001","state":"past_read","registeredAt":"2026-08-23T00:00:00Z","archivedAt":null,"pastReadAt":"2026-08-25T00:00:00Z","shelfGraceEndsAt":null,"createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-25T00:00:00Z","book":{"id":"00000000-0000-4000-8000-000000000005","source":"google_books","externalId":"external-replay","title":"A book","subtitle":null,"description":null,"authors":["An author"],"pageCount":100,"publisher":"Publisher","publishedDate":null,"mainCategory":null,"categories":[],"isbn10":null,"isbn13":null,"coverImageUrl":null,"language":null,"averageRating":null,"ratingsCount":null,"createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-23T00:00:00Z"}
        }
        """#.utf8)

    private static let pastReadReviewFixture = Data(#"""
        {
        "clubBookId":"00000000-0000-4000-8000-000000000005","membershipId":"00000000-0000-4000-8000-000000000003","outcome":"read","pendingReview":true,"readingRecordId":"00000000-0000-4000-8000-000000000006","readOn":"2026-08-25","pastReadAt":"2026-08-25T00:00:00Z",
        "book":{"id":"00000000-0000-4000-8000-000000000005","source":"google_books","externalId":"external-replay","title":"A book","subtitle":null,"description":null,"authors":["An author"],"pageCount":100,"publisher":"Publisher","publishedDate":null,"mainCategory":null,"categories":[],"isbn10":null,"isbn13":null,"coverImageUrl":null,"language":null,"averageRating":null,"ratingsCount":null,"createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-25T00:00:00Z"}
        }
        """#.utf8)

    private static let pastReadReviewResolvedFixture = Data(#"""
        {
        "clubBookId":"00000000-0000-4000-8000-000000000005","membershipId":"00000000-0000-4000-8000-000000000003","outcome":"read","pendingReview":false,"readingRecordId":"00000000-0000-4000-8000-000000000006","readOn":"2026-08-25","pastReadAt":"2026-08-25T00:00:00Z",
        "book":{"id":"00000000-0000-4000-8000-000000000005","source":"google_books","externalId":"external-replay","title":"A book","subtitle":null,"description":null,"authors":["An author"],"pageCount":100,"publisher":"Publisher","publishedDate":null,"mainCategory":null,"categories":[],"isbn10":null,"isbn13":null,"coverImageUrl":null,"language":null,"averageRating":null,"ratingsCount":null,"createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-25T00:00:00Z"}
        }
        """#.utf8)

    private static let confirmedImportedReadingRecordFixture = Data(#"""
        {
        "id":"00000000-0000-4000-8000-000000000006","userBookId":"00000000-0000-4000-8000-000000000005","entryMode":"imported","origin":"club_past_read","status":"completed","currentPage":100,"totalPagesSnapshot":100,"startedAt":null,"pausedAt":null,"completedAt":"2026-08-25T00:00:00Z","abandonedAt":null,"declaredCompletionDate":"2026-08-25","confirmationPending":false,"createdAt":"2026-08-25T00:00:00Z","updatedAt":"2026-08-25T00:00:00Z",
        "book":{"id":"00000000-0000-4000-8000-000000000005","source":"google_books","externalId":"external-replay","title":"A book","subtitle":null,"description":null,"authors":["An author"],"pageCount":100,"publisher":"Publisher","publishedDate":null,"mainCategory":null,"categories":[],"isbn10":null,"isbn13":null,"coverImageUrl":null,"language":null,"averageRating":null,"ratingsCount":null,"createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-25T00:00:00Z"}
        }
        """#.utf8)

    private static let graceClubBookFixture = Data(#"""
        {
        "id":"00000000-0000-4000-8000-000000000005","clubId":"00000000-0000-4000-8000-000000000001","state":"available","registeredAt":"2026-08-23T00:00:00Z","archivedAt":null,"pastReadAt":null,"shelfGraceEndsAt":"2026-09-01T00:00:00Z","createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-25T00:00:00Z","book":{"id":"00000000-0000-4000-8000-000000000005","source":"google_books","externalId":"external-replay","title":"A book","subtitle":null,"description":null,"authors":["An author"],"pageCount":100,"publisher":"Publisher","publishedDate":null,"mainCategory":null,"categories":[],"isbn10":null,"isbn13":null,"coverImageUrl":null,"language":null,"averageRating":null,"ratingsCount":null,"createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-23T00:00:00Z"}
        }
        """#.utf8)

    private static let readingFixture = Data(#"""
        {
        "id":"00000000-0000-4000-8000-000000000006","clubMembershipId":"00000000-0000-4000-8000-000000000003","clubBookId":"00000000-0000-4000-8000-000000000005","trackedPages":42,"outcome":"withdrawn","startedAt":"2026-08-23T00:00:00Z","resolvedAt":"2026-08-24T00:00:00Z"
        }
        """#.utf8)

    private static let clubWithUnknownActionFixture = Data(#"""
        {
        "id":"00000000-0000-4000-8000-000000000001","name":"Readers","description":null,"image":null,"state":"open","allowsReadingImport":true,"closedAt":null,"createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-23T00:00:00Z","viewerMembership":{"id":"00000000-0000-4000-8000-000000000003","role":"member","state":"active","joinedAt":"2026-08-23T00:00:00Z","blockedAt":null,"createdAt":"2026-08-23T00:00:00Z","updatedAt":"2026-08-23T00:00:00Z"},"availableActions":["future_club_action"]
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
