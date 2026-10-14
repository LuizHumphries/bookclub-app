import Foundation

/// A note is a short aside (200 characters, may be a bare reaction); a review is the reader's one
/// longer verdict on a book (2,000 characters, text required). The kind is fixed at creation.
/// Older payloads omit it and unknown values read as a note.
enum UserBookAnnotationKind: String, Decodable, Hashable, Sendable {
    case note
    case review

    static let noteLimit = 200
    static let reviewLimit = 2_000

    init(from decoder: any Decoder) throws {
        let raw = try decoder.singleValueContainer().decode(String.self)
        self = Self(rawValue: raw) ?? .note
    }

    var characterLimit: Int {
        switch self {
        case .note: Self.noteLimit
        case .review: Self.reviewLimit
        }
    }
}
