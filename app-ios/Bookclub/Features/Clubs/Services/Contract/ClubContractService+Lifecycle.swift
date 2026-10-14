import Foundation

extension ClubContractService {
    func closeClub(clubID: String, clientMutationId: String) async throws -> APIClub {
        let safeClubID = try Self.pathComponent(clubID)
        return try await mutateClub(
            path: "v1/clubs/\(safeClubID)/close",
            clientMutationId: clientMutationId
        )
    }

    func reopenClub(clubID: String, clientMutationId: String) async throws -> APIClub {
        let safeClubID = try Self.pathComponent(clubID)
        return try await mutateClub(
            path: "v1/clubs/\(safeClubID)/reopen",
            clientMutationId: clientMutationId
        )
    }

    func previewOwnershipTransfer(
        clubID: String,
        candidateMembershipID: String
    ) async throws -> OwnershipTransferPreview {
        let safeClubID = try Self.pathComponent(clubID)
        let safeMembershipID = try Self.pathComponent(candidateMembershipID)
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/ownership-transfer/preview",
            body: ContractOwnershipPreviewRequest(candidateMembershipId: safeMembershipID),
            response: OwnershipTransferPreview.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    func transferOwnership(
        clubID: String,
        candidateMembershipID: String,
        mutationID: String
    ) async throws -> OwnershipTransferResult {
        let safeClubID = try Self.pathComponent(clubID)
        let safeMembershipID = try Self.pathComponent(candidateMembershipID)
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/ownership-transfer",
            body: ContractOwnershipTransferRequest(
                candidateMembershipId: safeMembershipID,
                clientMutationId: mutationID
            ),
            response: OwnershipTransferResult.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    /// Operation-ID-shaped aliases retained for callers that still use the
    /// transport contract spelling. Both routes share the same strict domain
    /// boundary above.
    func previewClubOwnershipTransfer(
        clubID: String,
        candidateMembershipID: String
    ) async throws -> OwnershipTransferPreview {
        try await previewOwnershipTransfer(
            clubID: clubID,
            candidateMembershipID: candidateMembershipID
        )
    }

    func transferClubOwnership(
        clubID: String,
        candidateMembershipID: String,
        clientMutationId: String
    ) async throws -> OwnershipTransferResult {
        try await transferOwnership(
            clubID: clubID,
            candidateMembershipID: candidateMembershipID,
            mutationID: clientMutationId
        )
    }

    func leaveClub(clubID: String, clientMutationId: String) async throws {
        let safeClubID = try Self.pathComponent(clubID)
        let result = try await client.postResponse(
            path: "v1/clubs/\(safeClubID)/leave",
            body: ContractMutationRequest(clientMutationId: clientMutationId),
            authenticated: true
        )
        // `leaveClub` is the contract's strict empty success. A 200/201 with an
        // accidentally decoded or synthesized body is not a successful departure.
        guard result.response.statusCode == 204, result.data.isEmpty else {
            throw APIClientError.invalidResponse
        }
    }

    func archiveClubBook(
        clubID: String,
        clubBookID: String,
        clientMutationId: String
    ) async throws -> APIClubBook {
        let safeClubID = try Self.pathComponent(clubID)
        let safeBookID = try Self.pathComponent(clubBookID)
        return try await mutateClubBook(
            path: "v1/clubs/\(safeClubID)/club-books/\(safeBookID)/archive",
            clientMutationId: clientMutationId
        )
    }

    func unarchiveClubBook(
        clubID: String,
        clubBookID: String,
        clientMutationId: String
    ) async throws -> APIClubBook {
        let safeClubID = try Self.pathComponent(clubID)
        let safeBookID = try Self.pathComponent(clubBookID)
        return try await mutateClubBook(
            path: "v1/clubs/\(safeClubID)/club-books/\(safeBookID)/unarchive",
            clientMutationId: clientMutationId
        )
    }

    func deleteClubBook(
        clubID: String,
        clubBookID: String,
        clientMutationId: String
    ) async throws {
        let safeClubID = try Self.pathComponent(clubID)
        let safeBookID = try Self.pathComponent(clubBookID)
        let result = try await client.deleteResponse(
            path: "v1/clubs/\(safeClubID)/club-books/\(safeBookID)",
            body: ContractMutationRequest(clientMutationId: clientMutationId),
            authenticated: true
        )
        guard result.response.statusCode == 204, result.data.isEmpty else {
            throw APIClientError.invalidResponse
        }
    }
}
