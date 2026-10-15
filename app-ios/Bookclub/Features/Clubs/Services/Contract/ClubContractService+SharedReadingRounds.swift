import Foundation

extension ClubContractService {
    func listSharedReadingRounds(clubID: String) async throws -> [APISharedReadingRound] {
        let safeClubID = try Self.pathComponent(clubID)
        var page = 1
        var rounds: [APISharedReadingRound] = []
        while true {
            let response = try await client.get(
                path: "v1/clubs/\(safeClubID)/shared-reading-rounds",
                query: [
                    URLQueryItem(name: "page", value: String(page)),
                    URLQueryItem(name: "limit", value: "100")
                ],
                response: APISharedReadingRoundsPage.self,
                authenticated: true
            )
            guard response.response.statusCode == 200 else {
                throw APIClientError.invalidResponse
            }
            rounds.append(contentsOf: response.value.rounds)
            guard response.value.hasNextPage else { break }
            page += 1
        }
        return rounds
    }

    func createSharedReadingRound(
        clubID: String,
        clubBookID: String,
        startsAt: String? = nil,
        durationDays: Int? = nil,
        clientMutationID: String
    ) async throws -> APISharedReadingRound {
        let safeClubID = try Self.pathComponent(clubID)
        let safeBookID = try Self.pathComponent(clubBookID)
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/shared-reading-rounds",
            body: SharedReadingRoundRequest(
                clubBookId: safeBookID,
                startsAt: startsAt,
                durationDays: durationDays,
                clientMutationId: clientMutationID
            ),
            response: APISharedReadingRound.self,
            authenticated: true
        )
        guard response.response.statusCode == 201 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    func patchSharedReadingRound(
        clubID: String,
        roundID: String,
        clubBookID: String? = nil,
        startsAt: String? = nil,
        durationDays: Int? = nil,
        clientMutationID: String
    ) async throws -> APISharedReadingRound {
        let safeClubID = try Self.pathComponent(clubID)
        let safeRoundID = try Self.pathComponent(roundID)
        let safeBookID = try clubBookID.map(Self.pathComponent)
        let response = try await client.patch(
            path: "v1/clubs/\(safeClubID)/shared-reading-rounds/\(safeRoundID)",
            body: SharedReadingRoundPatchRequest(
                clubBookId: safeBookID,
                startsAt: startsAt,
                durationDays: durationDays,
                clientMutationId: clientMutationID
            ),
            response: APISharedReadingRound.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    private func mutateSharedReadingRound(
        clubID: String,
        roundID: String,
        action: SharedReadingRoundAction,
        clientMutationID: String
    ) async throws -> APISharedReadingRound {
        let safeClubID = try Self.pathComponent(clubID)
        let safeRoundID = try Self.pathComponent(roundID)
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/shared-reading-rounds/\(safeRoundID)/\(action.rawValue)",
            body: ContractMutationRequest(clientMutationId: clientMutationID),
            response: APISharedReadingRound.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    func startSharedReadingRound(
        clubID: String,
        roundID: String,
        clientMutationID: String
    ) async throws -> APISharedReadingRound {
        try await mutateSharedReadingRound(
            clubID: clubID,
            roundID: roundID,
            action: .start,
            clientMutationID: clientMutationID
        )
    }

    func cancelSharedReadingRound(
        clubID: String,
        roundID: String,
        clientMutationID: String
    ) async throws {
        let safeClubID = try Self.pathComponent(clubID)
        let safeRoundID = try Self.pathComponent(roundID)
        let response = try await client.postResponse(
            path: "v1/clubs/\(safeClubID)/shared-reading-rounds/\(safeRoundID)/cancel",
            body: ContractMutationRequest(clientMutationId: clientMutationID),
            authenticated: true
        )
        guard response.response.statusCode == 204, response.data.isEmpty else {
            throw APIClientError.invalidResponse
        }
    }

    func finalizeSharedReadingRound(
        clubID: String,
        roundID: String,
        clientMutationID: String
    ) async throws -> APISharedReadingRound {
        try await mutateSharedReadingRound(
            clubID: clubID,
            roundID: roundID,
            action: .finalize,
            clientMutationID: clientMutationID
        )
    }

    func extendSharedReadingRound(
        clubID: String,
        roundID: String,
        days: Int,
        clientMutationID: String
    ) async throws -> APISharedReadingRound {
        let safeClubID = try Self.pathComponent(clubID)
        let safeRoundID = try Self.pathComponent(roundID)
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/shared-reading-rounds/\(safeRoundID)/extend",
            body: SharedReadingExtendRequest(
                days: days,
                clientMutationId: clientMutationID
            ),
            response: APISharedReadingRound.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }
}
