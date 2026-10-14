import Foundation
import SwiftUI

// MARK: - Reaction domain

/// The contract's reaction vocabulary. Unknown values remain readable and stable when
/// the API grows, instead of making the entire annotation projection fail to decode.
enum ReactionKind: Hashable, Sendable, Identifiable, CaseIterable, Codable {
    case excited
    case moved
    case surprised
    case confused
    case sad
    case unknown(String)

    static var allCases: [ReactionKind] {
        [.excited, .moved, .surprised, .confused, .sad]
    }

    init(from decoder: Decoder) throws {
        self.init(rawValue: try decoder.singleValueContainer().decode(String.self))
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.singleValueContainer()
        try container.encode(rawValue)
    }

    init(rawValue: String) {
        switch rawValue {
        case "excited": self = .excited
        case "moved": self = .moved
        case "surprised": self = .surprised
        case "confused": self = .confused
        case "sad": self = .sad
        default: self = .unknown(rawValue)
        }
    }

    var rawValue: String {
        switch self {
        case .excited: "excited"
        case .moved: "moved"
        case .surprised: "surprised"
        case .confused: "confused"
        case .sad: "sad"
        case let .unknown(raw): raw
        }
    }

    var id: String { rawValue }

    var symbolName: String {
        switch self {
        case .excited: "sparkles"
        case .moved: "heart.fill"
        case .surprised: "burst.fill"
        case .confused: "questionmark.circle"
        case .sad: "cloud.rain"
        case .unknown: "quote.bubble"
        }
    }

    var accent: BookclubAccent {
        switch self {
        case .excited: .amber
        case .moved: .clay
        case .surprised: .sunset
        case .confused: .lagoon
        case .sad: .cobalt
        case .unknown: .cobalt
        }
    }

    func displayName(copy: BookclubCopy) -> String {
        switch self {
        case .excited: copy.reactionExcited
        case .moved: copy.reactionMoved
        case .surprised: copy.reactionSurprised
        case .confused: copy.reactionConfused
        case .sad: copy.reactionSad
        case .unknown: copy.reactionUnknown
        }
    }
}
