import Foundation

extension ClubContractService {
    func clubLeaderboard(clubID: String, metric: String = "tracked_pages") async throws -> APIClubLeaderboard {
        let safeClubID = try Self.pathComponent(clubID)
        let response = try await client.get(
            path: "v1/clubs/\(safeClubID)/leaderboard",
            query: [URLQueryItem(name: "metric", value: metric)],
            response: APIClubLeaderboard.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else { throw APIClientError.invalidResponse }
        return response.value
    }

    /// Loads the original Club image through the authenticated Membership boundary.
    func clubImage(clubID: String, revision: String? = nil) async throws -> APIClubImageResponse {
        let safeClubID = try Self.pathComponent(clubID)
        let response = try await client.get(
            path: "v1/clubs/\(safeClubID)/image",
            query: revision.map { [URLQueryItem(name: "v", value: $0)] } ?? [],
            response: APIClubImageResponse.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else { throw APIClientError.invalidResponse }
        return response.value
    }

    func submitSafetyReport(
        target: SafetyReportTarget,
        reason: SafetyReportReason,
        explanation: String? = nil,
        clientMutationID: String
    ) async throws -> APISafetyReportReceipt {
        let normalizedExplanation = explanation?.trimmingCharacters(in: .whitespacesAndNewlines)
        guard normalizedExplanation == nil || normalizedExplanation!.count <= 1000 else {
            throw APIClientError.invalidResponse
        }
        let response = try await client.post(
            path: "v1/safety/reports",
            body: SafetyReportRequest(
                target: target,
                reason: reason,
                explanation: normalizedExplanation?.isEmpty == true ? nil : normalizedExplanation,
                clientMutationId: clientMutationID
            ),
            response: APISafetyReportReceipt.self,
            authenticated: true
        )
        guard response.response.statusCode == 201 else { throw APIClientError.invalidResponse }
        return response.value
    }

    func safetyReport(reportID: String) async throws -> APISafetyReportReceipt {
        let safeReportID = try Self.pathComponent(reportID)
        let response = try await client.get(
            path: "v1/safety/reports/\(safeReportID)",
            response: APISafetyReportReceipt.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else { throw APIClientError.invalidResponse }
        return response.value
    }

    func createClubInvitation(
        clubID: String,
        clientMutationId: String
    ) async throws -> APIIssuedClubInvitation {
        let safeClubID = try Self.pathComponent(clubID)
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/invitations",
            body: ContractMutationRequest(clientMutationId: clientMutationId),
            response: APIIssuedClubInvitation.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 || response.response.statusCode == 201 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    func listClubInvitations(clubID: String) async throws -> [APIClubInvitation] {
        let safeClubID = try Self.pathComponent(clubID)
        var page = 1
        var invitations: [APIClubInvitation] = []
        while true {
            let response = try await client.get(
                path: "v1/clubs/\(safeClubID)/invitations",
                query: [
                    URLQueryItem(name: "page", value: String(page)),
                    URLQueryItem(name: "limit", value: "100")
                ],
                response: APIClubInvitationsPage.self,
                authenticated: true
            )
            guard response.response.statusCode == 200 else {
                throw APIClientError.invalidResponse
            }
            invitations.append(contentsOf: response.value.invitations)
            guard response.value.hasNextPage else { break }
            page += 1
        }
        return invitations
    }

    func acceptClubInvitation(
        token: String,
        clientMutationId: String
    ) async throws -> APIClub {
        let response = try await client.post(
            path: "v1/club-invitations/\(token)/accept",
            body: ContractMutationRequest(clientMutationId: clientMutationId),
            response: APIClubSuccessResponse.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 || response.response.statusCode == 201 else {
            throw APIClientError.invalidResponse
        }
        return response.value.asAPIClub()
    }

    func revokeClubInvitation(
        clubID: String,
        invitationID: String,
        clientMutationId: String
    ) async throws -> APIClubInvitation {
        let safeClubID = try Self.pathComponent(clubID)
        let safeInvitationID = try Self.pathComponent(invitationID)
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/invitations/\(safeInvitationID)/revoke",
            body: ContractMutationRequest(clientMutationId: clientMutationId),
            response: APIClubInvitation.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    /// Club, invitation, membership, book and reading identifiers are UUIDs in the
    /// contract. Validate the exact hyphenated UUID spelling before constructing a path;
    /// URL escaping is not a substitute for contract validation because an escaped local
    /// identifier is still an invalid resource identifier.
    static func pathComponent(_ value: String) throws -> String {
        let bytes = Array(value.utf8)
        let hyphenPositions: Set<Int> = [8, 13, 18, 23]
        let isAllZeroException = value == "00000000-0000-0000-0000-000000000000"
        let isAllFException = value == "ffffffff-ffff-ffff-ffff-ffffffffffff"
        guard bytes.count == 36,
              bytes.enumerated().allSatisfy({ index, byte in
                  if hyphenPositions.contains(index) { return byte == 45 }
                  return (byte >= 48 && byte <= 57)
                      || (byte >= 65 && byte <= 70)
                      || (byte >= 97 && byte <= 102)
              }),
              (isAllZeroException
                  || isAllFException
                  || (bytes[14] >= 49 && bytes[14] <= 56
                      && [56, 57, 65, 66, 97, 98].contains(bytes[19]))),
              UUID(uuidString: value) != nil else {
            throw APIClientError.invalidIdentifier
        }
        return value
    }

    static func stableUnique(_ values: [String]) -> [String] {
        var seen = Set<String>()
        return values.filter { seen.insert($0).inserted }
    }
}
