import Foundation
import Observation
import SwiftUI
import UIKit

struct APIClubUser: Decodable, Hashable, Sendable {
    let id: String
    let name: String?
    let avatarPreset: String?
    /// The server may omit this for older projections. A restricted profile keeps
    /// its roster identity while shared content is withheld.
    let isRestricted: Bool
    var avatarID: String { isRestricted ? "" : id }

    init(id: String, name: String?, avatarPreset: String?, isRestricted: Bool = false) {
        self.id = id
        self.name = isRestricted ? nil : name
        self.avatarPreset = isRestricted ? nil : avatarPreset
        self.isRestricted = isRestricted
    }

    private enum CodingKeys: String, CodingKey { case id, name, avatarPreset, isRestricted }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        id = try container.decode(String.self, forKey: .id)
        let decodedName = try container.decodeIfPresent(String.self, forKey: .name)
        let decodedPreset = try container.decodeIfPresent(String.self, forKey: .avatarPreset)
        let restricted = try container.decodeIfPresent(Bool.self, forKey: .isRestricted) ?? false
        // A masking response must retire the old public identity from every fresh
        // projection. Views can then use localized placeholders without accidentally
        // retaining a name or avatar that the server just withheld.
        name = restricted ? nil : decodedName
        avatarPreset = restricted ? nil : decodedPreset
        isRestricted = restricted
    }
}

struct APIClubMembership: Decodable, Hashable, Sendable, Identifiable {
    let id: String
    let role: String
    let state: String
    let joinedAt: String?
    let blockedAt: String?
    let createdAt: String
    let updatedAt: String
    let user: APIClubUser?
    let availableActions: [MembershipAction]?
}
