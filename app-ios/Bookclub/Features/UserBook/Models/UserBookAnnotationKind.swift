import Foundation

/// A Review is the reader's one verdict on a book (2,000 characters, text required). Notes were
/// removed from the product; the wire enum still carries `note` for migrated rows, which read as
/// reviews here. The kind is fixed at creation.
enum UserBookAnnotationKind: String, Decodable, Hashable, Sendable {
    case review

    static let reviewLimit = 2_000

    init(from decoder: any Decoder) throws {
        _ = try decoder.singleValueContainer().decode(String.self)
        self = .review
    }

    var characterLimit: Int { Self.reviewLimit }
}
