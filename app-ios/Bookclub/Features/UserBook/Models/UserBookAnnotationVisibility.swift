import Foundation

/// The audience is an explicit part of an annotation mutation. `all_clubs` is
/// intentionally represented without IDs: the server resolves every eligible
/// ClubBook for this edition at read time, so joining a new Club is enough to
/// make an existing note visible there.
enum UserBookAnnotationVisibility: Hashable, Sendable {
    case allClubs
    case `private`
    case club
    case unknown(String)

    init(rawValue: String) {
        switch rawValue {
        case "all_clubs": self = .allClubs
        case "private": self = .private
        case "club": self = .club
        default: self = .unknown(rawValue)
        }
    }

    var rawValue: String {
        switch self {
        case .allClubs: "all_clubs"
        case .private: "private"
        case .club: "club"
        case let .unknown(value): value
        }
    }
}
