import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

extension ClubService {
    func createInvitation(
        clubID: String,
        clientMutationID: String? = nil
    ) async throws -> APIIssuedClubInvitation {
        let mutationID = clientMutationID ?? UUID().uuidString
        return try await command("createInvitation:\(clubID):\(mutationID)") {
            let response = try await client.post(
                path: "v1/clubs/\(clubID)/invitations",
                body: ClubInvitationRequest(clientMutationId: mutationID),
                response: APIIssuedClubInvitation.self,
                authenticated: true
            )
            guard response.response.statusCode == 200 || response.response.statusCode == 201 else {
                throw APIClientError.invalidResponse
            }
            return response.value
        }
    }

    func listInvitations(clubID: String) async throws -> [APIClubInvitation] {
        try await contractService.listClubInvitations(clubID: clubID)
    }

    /// One user intent owns one mutation ID. The command key is deliberately scoped to
    /// both club and invitation, so two different clubs can revoke independently while
    /// a second tap for the same row is suppressed until the first command settles.
    func revokeInvitation(
        clubID: String,
        invitationID: String,
        clientMutationID: String
    ) async throws -> APIClubInvitation {
        try await command("revokeInvitation:\(clubID):\(invitationID)") {
            try await self.contractService.revokeClubInvitation(
                clubID: clubID,
                invitationID: invitationID,
                clientMutationId: clientMutationID
            )
        }
    }

    func acceptInvitation(
        token: String,
        clientMutationID: String? = nil
    ) async throws -> APIClub {
        let token = token.trimmingCharacters(in: .whitespacesAndNewlines)
        guard InvitationTokenPolicy.isValid(token) else {
            throw ClubServiceError.emptyInvitationToken
        }

        let mutationID = clientMutationID ?? UUID().uuidString
        return try await acceptCommand {
            try await command("acceptInvitation:\(mutationID)") {
                let response = try await client.post(
                    path: "v1/club-invitations/\(token)/accept",
                    body: ClubCommandRequest(clientMutationId: mutationID),
                    response: APIClubSuccessResponse.self,
                    authenticated: true
                )
                guard response.response.statusCode == 200 || response.response.statusCode == 201 else {
                    throw APIClientError.invalidResponse
                }
                return try await self.hydrateClubImage(response.value.asAPIClub())
            }
        }
    }
}
