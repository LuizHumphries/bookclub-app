import Foundation

enum PageReactionContent: Codable, Hashable, Sendable {
    case text(String)
    case emoji(String)
    case image(dataURL: String, altText: String, caption: String?)
    case gif(dataURL: String, altText: String, caption: String?)

    private enum CodingKeys: String, CodingKey {
        case kind, text, emoji, dataUrl, mediaUrl, mimeType, byteSize, altText
    }

    init(from decoder: any Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        switch try container.decode(String.self, forKey: .kind) {
        case "text": self = .text(try container.decode(String.self, forKey: .text))
        case "emoji": self = .emoji(try container.decode(String.self, forKey: .emoji))
        case "image":
            self = .image(
                // Requests use dataUrl; responses deliberately return a protected
                // mediaUrl. Decode both into the same presentation value so a
                // response can never be mistaken for an upload payload.
                dataURL: try container.decodeIfPresent(String.self, forKey: .mediaUrl)
                    ?? (try container.decodeIfPresent(String.self, forKey: .dataUrl)) ?? "",
                altText: try container.decode(String.self, forKey: .altText),
                caption: try container.decodeIfPresent(String.self, forKey: .text)
            )
        case "gif":
            self = .gif(
                dataURL: try container.decodeIfPresent(String.self, forKey: .mediaUrl)
                    ?? (try container.decodeIfPresent(String.self, forKey: .dataUrl)) ?? "",
                altText: try container.decode(String.self, forKey: .altText),
                caption: try container.decodeIfPresent(String.self, forKey: .text)
            )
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
        case let .text(value):
            try container.encode("text", forKey: .kind)
            try container.encode(value, forKey: .text)
        case let .emoji(value):
            try container.encode("emoji", forKey: .kind)
            try container.encode(value, forKey: .emoji)
        case let .image(dataURL, altText, caption):
            try encodeMedia(kind: "image", dataURL: dataURL, altText: altText, caption: caption, into: &container)
        case let .gif(dataURL, altText, caption):
            try encodeMedia(kind: "gif", dataURL: dataURL, altText: altText, caption: caption, into: &container)
        }
    }

    private func encodeMedia(
        kind: String,
        dataURL: String,
        altText: String,
        caption: String?,
        into container: inout KeyedEncodingContainer<CodingKeys>
    ) throws {
        try container.encode(kind, forKey: .kind)
        try container.encode(dataURL, forKey: .dataUrl)
        try container.encode(altText, forKey: .altText)
        try container.encodeIfPresent(caption, forKey: .text)
    }

    var caption: String? {
        switch self {
        case .image(_, _, let value), .gif(_, _, let value): value
        default: nil
        }
    }
}
