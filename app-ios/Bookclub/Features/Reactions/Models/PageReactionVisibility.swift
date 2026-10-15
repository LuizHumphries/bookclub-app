import Foundation

/// PageReaction is separate from the legacy annotation projection. Its content is a tagged
/// union so a free text/emoji/media value can never be silently coerced into an old mood.
enum PageReactionVisibility: String, Codable, Hashable, Sendable {
    case allClubs = "all_clubs"
    case `private`
    case club
}
