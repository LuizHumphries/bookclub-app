import Foundation

/// Where the reader is in one pass through a book.
enum ReadingStatus: String, Hashable, Sendable {
    case reading
    case paused
    case completed
    case abandoned
    /// A status this build does not know. The server may grow one; a shelf that fails to
    /// decode because of it would be a worse outcome than a row with no badge.
    case unknown
}

extension ReadingStatus: Decodable {
    init(from decoder: any Decoder) throws {
        let raw = try decoder.singleValueContainer().decode(String.self)
        self = ReadingStatus(rawValue: raw) ?? .unknown
    }
}
