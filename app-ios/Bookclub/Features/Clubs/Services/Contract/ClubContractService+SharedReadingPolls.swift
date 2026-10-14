import Foundation

extension ClubContractService {
    func listSharedReadingPolls(clubID: String) async throws -> [APISharedReadingPoll] {
        let safeClubID = try Self.pathComponent(clubID)
        var page = 1
        var polls: [APISharedReadingPoll] = []
        while true {
            let response = try await client.get(
                path: "v1/clubs/\(safeClubID)/shared-reading-polls",
                query: [
                    URLQueryItem(name: "page", value: String(page)),
                    URLQueryItem(name: "limit", value: "100")
                ],
                response: APISharedReadingPollsPage.self,
                authenticated: true
            )
            guard response.response.statusCode == 200 else {
                throw APIClientError.invalidResponse
            }
            polls.append(contentsOf: response.value.polls)
            guard response.value.hasNextPage else { break }
            page += 1
        }
        return polls
    }

    func getSharedReadingPoll(
        clubID: String,
        pollID: String
    ) async throws -> APISharedReadingPoll {
        let safeClubID = try Self.pathComponent(clubID)
        let safePollID = try Self.pathComponent(pollID)
        let response = try await client.get(
            path: "v1/clubs/\(safeClubID)/shared-reading-polls/\(safePollID)",
            response: APISharedReadingPoll.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    func createSharedReadingPoll(
        clubID: String,
        clubBookIDs: [String],
        clientMutationID: String
    ) async throws -> APISharedReadingPoll {
        guard (2...4).contains(clubBookIDs.count),
              Set(clubBookIDs).count == clubBookIDs.count else {
            throw APIClientError.invalidResponse
        }

        let safeClubID = try Self.pathComponent(clubID)
        let safeBookIDs = try clubBookIDs.map(Self.pathComponent)
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/shared-reading-polls",
            body: SharedReadingPollCreateRequest(
                clubBookIds: safeBookIDs,
                clientMutationId: clientMutationID
            ),
            response: APISharedReadingPoll.self,
            authenticated: true
        )
        guard response.response.statusCode == 201 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    func castSharedReadingPollVote(
        clubID: String,
        pollID: String,
        clubBookID: String,
        clientMutationID: String
    ) async throws -> APISharedReadingPoll {
        let safeClubID = try Self.pathComponent(clubID)
        let safePollID = try Self.pathComponent(pollID)
        let safeBookID = try Self.pathComponent(clubBookID)
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/shared-reading-polls/\(safePollID)/vote",
            body: SharedReadingPollVoteRequest(
                clubBookId: safeBookID,
                clientMutationId: clientMutationID
            ),
            response: APISharedReadingPoll.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    func cancelSharedReadingPoll(
        clubID: String,
        pollID: String,
        clientMutationID: String
    ) async throws {
        let safeClubID = try Self.pathComponent(clubID)
        let safePollID = try Self.pathComponent(pollID)
        let response = try await client.postResponse(
            path: "v1/clubs/\(safeClubID)/shared-reading-polls/\(safePollID)/cancel",
            body: ContractMutationRequest(clientMutationId: clientMutationID),
            authenticated: true
        )
        guard response.response.statusCode == 204, response.data.isEmpty else {
            throw APIClientError.invalidResponse
        }
    }
}
