import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

/// `viewerMembership` in a Club response is a deliberately small projection.
/// It does not contain the `user` or `availableActions` fields returned by the
/// membership-management endpoints. Keep those fields optional on
/// `APIClubMembership` for the other projection, but do not make them part of
/// this response's required shape.
struct APIClubViewerMembershipResponse: Decodable, Hashable, Sendable {
    let id: String
    let role: String
    let state: String
    let joinedAt: String
    let blockedAt: String?
    let createdAt: String
    let updatedAt: String

    private enum CodingKeys: String, CodingKey {
        case id, role, state, joinedAt, blockedAt, createdAt, updatedAt
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        id = try container.decode(String.self, forKey: .id)
        role = try container.decode(String.self, forKey: .role)
        state = try container.decode(String.self, forKey: .state)
        joinedAt = try container.decode(String.self, forKey: .joinedAt)
        // The key is required by OpenAPI even when its value is null. Using
        // `decode(String?.self, forKey:)` rejects omission while accepting null.
        blockedAt = try container.decode(String?.self, forKey: .blockedAt)
        createdAt = try container.decode(String.self, forKey: .createdAt)
        updatedAt = try container.decode(String.self, forKey: .updatedAt)
    }

    func asAPIClubMembership() -> APIClubMembership {
        APIClubMembership(
            id: id,
            role: role,
            state: state,
            joinedAt: joinedAt,
            blockedAt: blockedAt,
            createdAt: createdAt,
            updatedAt: updatedAt,
            user: nil,
            availableActions: nil
        )
    }
}
