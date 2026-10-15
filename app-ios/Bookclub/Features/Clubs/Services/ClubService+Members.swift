import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

extension ClubService {
    func promoteMembership(clubID: String, membershipID: String) async throws -> APIClubMembership {
        try await changeMembership(
            clubID: clubID,
            membershipID: membershipID,
            action: .promote
        )
    }

    func demoteMembership(clubID: String, membershipID: String) async throws -> APIClubMembership {
        try await changeMembership(
            clubID: clubID,
            membershipID: membershipID,
            action: .demote
        )
    }

    /// Blocking keeps the seat. The server withdraws the member's open club readings and
    /// closes any invite they sent, then hands back the same membership with `state`
    /// flipped — which is why this returns a row and `removeMembership` does not.
    func blockMembership(clubID: String, membershipID: String) async throws -> APIClubMembership {
        try await changeMembership(
            clubID: clubID,
            membershipID: membershipID,
            action: .block
        )
    }

    func unblockMembership(clubID: String, membershipID: String) async throws -> APIClubMembership {
        try await changeMembership(
            clubID: clubID,
            membershipID: membershipID,
            action: .unblock
        )
    }

    func removeMembership(clubID: String, membershipID: String) async throws {
        try await command("membership:remove:\(clubID):\(membershipID)") {
            _ = try await client.post(
                path: "v1/clubs/\(clubID)/memberships/\(membershipID)/remove",
                body: ClubCommandRequest(clientMutationId: UUID().uuidString),
                authenticated: true
            )
        }
    }

    func changeMembership(
        clubID: String,
        membershipID: String,
        action: MembershipAction
    ) async throws -> APIClubMembership {
        try await command("membership:\(action.rawValue):\(clubID):\(membershipID)") {
            try await client.post(
                path: "v1/clubs/\(clubID)/memberships/\(membershipID)/\(action.rawValue)",
                body: ClubCommandRequest(clientMutationId: UUID().uuidString),
                response: APIClubMembership.self,
                authenticated: true
            ).value
        }
    }
}
