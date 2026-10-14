import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct APIClubInvitation: Decodable, Hashable, Sendable, Identifiable {
    let id: String
    let clubId: String
    let creatorMembershipId: String
    let acceptedMembershipId: String?
    let expiresAt: String
    let closedAt: String?
    let closeReason: String?
    let createdAt: String
    let status: String

    private enum CodingKeys: String, CodingKey {
        case id, clubId, creatorMembershipId, acceptedMembershipId
        case expiresAt, closedAt, closeReason, createdAt, status
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        id = try container.decode(String.self, forKey: .id)
        clubId = try container.decode(String.self, forKey: .clubId)
        creatorMembershipId = try container.decode(String.self, forKey: .creatorMembershipId)
        acceptedMembershipId = try container.decode(String?.self, forKey: .acceptedMembershipId)
        expiresAt = try container.decode(String.self, forKey: .expiresAt)
        closedAt = try container.decode(String?.self, forKey: .closedAt)
        closeReason = try container.decode(String?.self, forKey: .closeReason)
        createdAt = try container.decode(String.self, forKey: .createdAt)
        status = try container.decode(String.self, forKey: .status)
    }
}

struct APIIssuedClubInvitation: Decodable, Hashable, Sendable {
    let invitation: APIClubInvitation
    let token: String
    let shareUrl: URL?

    private enum CodingKeys: String, CodingKey {
        case invitation, token, shareUrl
    }

    init(invitation: APIClubInvitation, token: String, shareUrl: URL?) {
        self.invitation = invitation
        self.token = token
        self.shareUrl = shareUrl
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        invitation = try container.decode(APIClubInvitation.self, forKey: .invitation)
        token = try container.decode(String.self, forKey: .token)
        // `decode(URL?.self, forKey:)` distinguishes the required nullable key from
        // an omitted key: `null` is the supported fallback, while a malformed envelope
        // remains a decoding error instead of silently becoming a token-only invite.
        shareUrl = try container.decode(URL?.self, forKey: .shareUrl)
    }
}
