import Foundation

/// A Page Reaction is text with at most one emoji, or a single emoji on its own. The wire shape
/// is `{kind:"text",text,emoji?}` or `{kind:"emoji",emoji}`; the whole reaction is capped at
/// `PageReactionLimit.characters` characters (text plus emoji).
enum PageReactionContent: Codable, Hashable, Sendable {
    case text(String, emoji: String?)
    case emoji(String)

    private enum CodingKeys: String, CodingKey {
        case kind, text, emoji
    }

    init(from decoder: any Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        switch try container.decode(String.self, forKey: .kind) {
        case "text":
            self = .text(
                try container.decode(String.self, forKey: .text),
                emoji: try container.decodeIfPresent(String.self, forKey: .emoji)
            )
        case "emoji":
            self = .emoji(try container.decode(String.self, forKey: .emoji))
        default:
            throw DecodingError.dataCorruptedError(
                forKey: .kind,
                in: container,
                debugDescription: "Unknown PageReaction content kind"
            )
        }
    }

    func encode(to encoder: any Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        switch self {
        case let .text(value, emoji):
            try container.encode("text", forKey: .kind)
            try container.encode(value, forKey: .text)
            try container.encodeIfPresent(emoji, forKey: .emoji)
        case let .emoji(value):
            try container.encode("emoji", forKey: .kind)
            try container.encode(value, forKey: .emoji)
        }
    }

    /// The text part, when there is one.
    var bodyText: String? {
        if case let .text(value, _) = self { value } else { nil }
    }

    /// The single emoji, whether it stands alone or accompanies text.
    var attachedEmoji: String? {
        switch self {
        case let .text(_, emoji): emoji
        case let .emoji(value): value
        }
    }
}
