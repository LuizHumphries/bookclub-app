import Foundation
import Observation
import SwiftUI

/// A ClubBook state is a contract value, not a Boolean. Unknown future states stay
/// readable and fail closed for every mutation.
enum ClubBookState: Hashable, Sendable, Codable {
    case available
    case archived
    case pastRead
    case unknown(String)

    init(rawValue: String) {
        switch rawValue {
        case "available": self = .available
        case "archived": self = .archived
        case "past_read": self = .pastRead
        default: self = .unknown(rawValue)
        }
    }

    var rawValue: String {
        switch self {
        case .available: return "available"
        case .archived: return "archived"
        case .pastRead: return "past_read"
        case let .unknown(raw): return raw
        }
    }

    init(from decoder: Decoder) throws {
        self.init(rawValue: try decoder.singleValueContainer().decode(String.self))
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.singleValueContainer()
        try container.encode(rawValue)
    }

    var isKnown: Bool {
        switch self {
        case .available, .archived, .pastRead: return true
        case .unknown: return false
        }
    }
}

extension APIClubBook {
    var typedState: ClubBookState { ClubBookState(rawValue: state) }
    /// Alias kept for callers that use domain language rather than transport names.
    var clubBookState: ClubBookState { typedState }
}
