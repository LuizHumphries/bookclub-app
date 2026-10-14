import Foundation
import XCTest
@testable import Bookclub

extension ClubTransportTests {
    func testSharedReadingStartActionIsAvailableForFutureScheduledRound() {
        let future = makeSharedReadingRound(
            state: .scheduled,
            startsAt: "2099-09-08T12:00:01Z"
        )

        XCTAssertTrue(sharedReadingRoundCanStart(future))
        XCTAssertFalse(sharedReadingRoundCanStart(makeSharedReadingRound(state: .active)))
    }

    func testCreateSharedReadingRoundSendsTheContractRequestAndRequires201() async throws {
        let service = try makeAuthService()
        let contractService = ClubContractService(client: service.apiClient)
        try service.apiClient.tokenStore.save("session-token-1")
        defer { MockURLProtocol.requestHandler = nil }

        let clubID = contractFixtureUUID(1)
        let clubBookID = contractFixtureUUID(2)
        let roundID = contractFixtureUUID(3)
        let mutationID = "shared-round-stable-1"
        let responseJSON = Data(
            #"{"id":"\#(roundID)","clubId":"\#(clubID)","clubBookId":"\#(clubBookID)","state":"scheduled","startsAt":"2026-09-02T18:00:00Z","deadlineAt":"2026-10-02T18:00:00Z","durationDays":30,"lateJoinPolicySnapshot":"join_current","startedAt":null,"finalizedAt":null,"readings":[]}"#.utf8
        )
        var responseStatus = 201

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(
                request.url?.path,
                "/v1/clubs/\(clubID)/shared-reading-rounds"
            )
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-1"
            )

            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(
                JSONSerialization.jsonObject(with: body) as? [String: Any]
            )
            XCTAssertEqual(json["clubBookId"] as? String, clubBookID)
            XCTAssertEqual(json["startsAt"] as? String, "2026-09-02T18:00:00Z")
            XCTAssertEqual(json["durationDays"] as? Int, 30)
            XCTAssertEqual(json["clientMutationId"] as? String, mutationID)

            return (
                try Self.emptyResponse(for: request, status: responseStatus),
                responseJSON
            )
        }

        let round = try await contractService.createSharedReadingRound(
            clubID: clubID,
            clubBookID: clubBookID,
            startsAt: "2026-09-02T18:00:00Z",
            durationDays: 30,
            clientMutationID: mutationID
        )
        XCTAssertEqual(round.id, roundID)
        XCTAssertEqual(round.state, .scheduled)

        responseStatus = 200
        do {
            _ = try await contractService.createSharedReadingRound(
                clubID: clubID,
                clubBookID: clubBookID,
                startsAt: "2026-09-02T18:00:00Z",
                durationDays: 30,
                clientMutationID: mutationID
            )
            XCTFail("A Shared Reading create response must use the documented 201 status.")
        } catch APIClientError.invalidResponse {
            // Expected: a valid body with the wrong success status still violates the contract.
        }
    }

    func testStartSharedReadingRoundSendsExistingIDAndPreservesScheduledError() async throws {
        let service = try makeAuthService()
        let contractService = ClubContractService(client: service.apiClient)
        try service.apiClient.tokenStore.save("session-token-1")
        defer { MockURLProtocol.requestHandler = nil }

        let clubID = contractFixtureUUID(1)
        let roundID = contractFixtureUUID(2)
        let mutationID = "shared-round-start-1"
        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(
                request.url?.path,
                "/v1/clubs/\(clubID)/shared-reading-rounds/\(roundID)/start"
            )
            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            XCTAssertEqual(
                try JSONSerialization.jsonObject(with: body) as? [String: String],
                ["clientMutationId": mutationID]
            )
            return (
                try Self.emptyResponse(for: request, status: 409),
                Data(#"{"code":"SHARED_READING_ROUND_SCHEDULED","message":"The Shared Reading Round is scheduled to start later."}"#.utf8)
            )
        }

        do {
            _ = try await contractService.startSharedReadingRound(
                clubID: clubID,
                roundID: roundID,
                clientMutationID: mutationID
            )
            XCTFail("A scheduled-round rejection must be surfaced to the caller.")
        } catch let error as APIClientError {
            XCTAssertEqual(error.errorCode?.rawValue, "SHARED_READING_ROUND_SCHEDULED")
            XCTAssertEqual(error.serverMessage, "The Shared Reading Round is scheduled to start later.")
        }
    }

    func testSharedReadingPollTransportMatchesTheVersionedContract() async throws {
        let service = try makeAuthService()
        let contractService = ClubContractService(client: service.apiClient)
        try service.apiClient.tokenStore.save("session-token-1")
        defer { MockURLProtocol.requestHandler = nil }

        let clubID = contractFixtureUUID(1)
        let pollID = contractFixtureUUID(2)
        let firstBookID = contractFixtureUUID(3)
        let secondBookID = contractFixtureUUID(4)
        let pollJSON = Data(
            #"{"id":"\#(pollID)","clubId":"\#(clubID)","state":"open","selectedClubBookId":null,"options":[{"clubBookId":"\#(firstBookID)","voteCount":1},{"clubBookId":"\#(secondBookID)","voteCount":0}],"totalVotes":1,"viewerVoteClubBookId":"\#(firstBookID)","createdAt":"2026-09-01T18:00:00Z","closedAt":null}"#.utf8
        )

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-1"
            )

            switch (request.httpMethod, request.url?.path) {
            case ("GET", "/v1/clubs/\(clubID)/shared-reading-polls"):
                XCTAssertEqual(request.url?.query, "page=1&limit=100")
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data(#"{"page":1,"limit":100,"hasNextPage":false,"polls":[\#(String(decoding: pollJSON, as: UTF8.self))]}"#.utf8)
                )

            case ("POST", "/v1/clubs/\(clubID)/shared-reading-polls"):
                let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
                let json = try XCTUnwrap(
                    JSONSerialization.jsonObject(with: body) as? [String: Any]
                )
                XCTAssertEqual(json["clubBookIds"] as? [String], [firstBookID, secondBookID])
                XCTAssertEqual(json["clientMutationId"] as? String, "poll-create-1")
                return (try Self.emptyResponse(for: request, status: 201), pollJSON)

            case ("POST", "/v1/clubs/\(clubID)/shared-reading-polls/\(pollID)/vote"):
                let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
                let json = try XCTUnwrap(
                    JSONSerialization.jsonObject(with: body) as? [String: Any]
                )
                XCTAssertEqual(json["clubBookId"] as? String, firstBookID)
                XCTAssertEqual(json["clientMutationId"] as? String, "poll-vote-1")
                return (try Self.emptyResponse(for: request, status: 200), pollJSON)

            case ("POST", "/v1/clubs/\(clubID)/shared-reading-polls/\(pollID)/cancel"):
                let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
                let json = try XCTUnwrap(
                    JSONSerialization.jsonObject(with: body) as? [String: String]
                )
                XCTAssertEqual(json["clientMutationId"], "poll-cancel-1")
                return (try Self.emptyResponse(for: request, status: 204), Data())

            default:
                XCTFail("Unexpected Shared Reading poll request: \(request.httpMethod ?? "nil") \(request.url?.path ?? "nil")")
                throw URLError(.badURL)
            }
        }

        let listed = try await contractService.listSharedReadingPolls(clubID: clubID)
        XCTAssertEqual(listed.map(\.id), [pollID])

        let created = try await contractService.createSharedReadingPoll(
            clubID: clubID,
            clubBookIDs: [firstBookID, secondBookID],
            clientMutationID: "poll-create-1"
        )
        XCTAssertEqual(created.id, pollID)

        let voted = try await contractService.castSharedReadingPollVote(
            clubID: clubID,
            pollID: pollID,
            clubBookID: firstBookID,
            clientMutationID: "poll-vote-1"
        )
        XCTAssertEqual(voted.viewerVoteClubBookId, firstBookID)

        try await contractService.cancelSharedReadingPoll(
            clubID: clubID,
            pollID: pollID,
            clientMutationID: "poll-cancel-1"
        )
    }

    func testSharedReadingPollCreateRejectsDuplicateOptionsBeforeNetworking() async throws {
        let service = try makeAuthService()
        let contractService = ClubContractService(client: service.apiClient)
        let bookID = contractFixtureUUID(3)
        MockURLProtocol.requestHandler = { _ in
            XCTFail("An invalid poll must never reach the network.")
            throw URLError(.badServerResponse)
        }
        defer { MockURLProtocol.requestHandler = nil }

        do {
            _ = try await contractService.createSharedReadingPoll(
                clubID: contractFixtureUUID(1),
                clubBookIDs: [bookID, bookID],
                clientMutationID: "poll-invalid-1"
            )
            XCTFail("Duplicate poll options must be rejected.")
        } catch APIClientError.invalidResponse {
            // The contract requires 2–4 distinct ClubBook ids.
        }
    }
}
