import Foundation

struct APIPageReaction: Decodable, Hashable, Sendable, Identifiable {
    let reactionId: String
    let ownerUserBookId: String?
    let bookPage: Int
    let bookPageEnd: Int?
    let content: PageReactionContent?
    let visibility: PageReactionVisibility
    let clubBookIds: [String]
    let author: APIPageReactionAuthor?
    let createdAt: String
    let updatedAt: String
    let contentRestricted: Bool
    let profileRestricted: Bool

    var id: String { reactionId }
    var isRange: Bool { bookPageEnd != nil && bookPageEnd != bookPage }

    private enum CodingKeys: String, CodingKey {
        case reactionId, ownerUserBookId, bookPage, bookPageEnd, content, visibility, clubBookIds
        case author, createdAt, updatedAt, contentRestricted, profileRestricted
    }

    init(from decoder: any Decoder) throws {
        let values = try decoder.container(keyedBy: CodingKeys.self)
        reactionId = try values.decode(String.self, forKey: .reactionId)
        ownerUserBookId = try values.decodeIfPresent(String.self, forKey: .ownerUserBookId)
        bookPage = try values.decode(Int.self, forKey: .bookPage)
        bookPageEnd = try values.decodeIfPresent(Int.self, forKey: .bookPageEnd)
        content = try values.decodeIfPresent(PageReactionContent.self, forKey: .content)
        visibility = try values.decode(PageReactionVisibility.self, forKey: .visibility)
        clubBookIds = try values.decodeIfPresent([String].self, forKey: .clubBookIds) ?? []
        author = try values.decodeIfPresent(APIPageReactionAuthor.self, forKey: .author)
        createdAt = try values.decode(String.self, forKey: .createdAt)
        updatedAt = try values.decode(String.self, forKey: .updatedAt)
        contentRestricted = try values.decodeIfPresent(Bool.self, forKey: .contentRestricted) ?? false
        profileRestricted = try values.decodeIfPresent(Bool.self, forKey: .profileRestricted) ?? false
    }
}

struct APIPageReactionAuthor: Decodable, Hashable, Sendable {
    let membershipId: String
    let profile: APIPageReactionProfile?
}

struct APIPageReactionProfile: Decodable, Hashable, Sendable {
    let userId: String
    let displayName: String
    /// Preset avatar key; `nil` falls back to initials. The wire `image` is always null and ignored.
    let avatarPreset: String?
}
