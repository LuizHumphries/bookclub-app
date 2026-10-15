import Foundation

struct APIProgressEntry: Decodable, Identifiable, Hashable, Sendable {
    let id: String
    let page: Int
    let recordedAt: String
    let readAt: String?
    let readAtPrecision: String

    var readDate: PartialDate? {
        guard let readAt, let precision = DatePrecision(rawValue: readAtPrecision) else { return nil }
        return PartialDate(wire: readAt, precision: precision)
    }
}

/// The Progress Entries of a Reading Record. The record's own fields are not needed here.
struct APIProgressHistory: Decodable, Sendable {
    let progressEntries: [APIProgressEntry]
    let hasMoreProgress: Bool
}

// MARK: - Requests
