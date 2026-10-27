import Foundation

enum ReadingGoalSelection {
    static let limit = 500

    static func adding(_ bookID: String, to selected: Set<String>) -> [String]? {
        let updated = selected.union([bookID])
        return updated.count <= limit ? updated.sorted() : nil
    }
}

/// The goal view from `GET`/`PUT /v1/reading-goals/{year}`: facts for one calendar year.
/// `targetBooks` is nil when no goal is set for that year.
struct ReadingGoalSnapshot: Decodable, Equatable, Sendable {
    let year: Int
    let targetBooks: Int?
    let finishedCount: Int
    let pace: ReadingGoalPace?
    /// An instant; shown only as a month and year, never as a countdown or award.
    let reachedAt: String?
    let plannedAndFinished: Int
    var goalBooks: [ReadingGoalBook]? = nil
    var finishedBooks: ReadingGoalBookPage<ReadingGoalFinishedBook>
    var plannedBooks: ReadingGoalBookPage<ReadingGoalPlannedBook>

    var hasGoal: Bool { targetBooks != nil }
    var isReached: Bool { targetBooks.map { $0 > 0 && finishedCount >= $0 } ?? false }
}

/// Expected and actual books as plain numbers. There is no "behind" flag on purpose.
struct ReadingGoalPace: Decodable, Equatable, Sendable {
    let expectedBooks: Double
    let actualBooks: Int
    let asOf: String

    /// Whole books ahead of the even pace; negative when the reader has read fewer than
    /// the pace expects. The sign is for the sentence only, never for styling.
    var difference: Int { Int((Double(actualBooks) - expectedBooks).rounded(.down)) }
}

struct ReadingGoalBookPage<Item: Decodable & Equatable & Sendable>: Decodable, Equatable, Sendable {
    var items: [Item]
    let page: Int
    let limit: Int
    var hasNextPage: Bool
}

struct ReadingGoalFinishedBook: Decodable, Equatable, Sendable, Identifiable {
    let readingRecordId: String
    let userBookId: String
    let bookId: String
    let title: String
    let coverImageUrl: String?

    var id: String { readingRecordId }
    var coverURL: URL? { coverImageUrl.flatMap(URL.init(string:)) }
}

struct ReadingGoalPlannedBook: Decodable, Equatable, Sendable, Identifiable {
    let userBookId: String
    let bookId: String
    let title: String
    let coverImageUrl: String?

    var id: String { userBookId }
    var coverURL: URL? { coverImageUrl.flatMap(URL.init(string:)) }
}

/// One selected book and whether it was finished during this goal's year.
struct ReadingGoalBook: Decodable, Equatable, Sendable, Identifiable {
    let userBookId: String
    let bookId: String
    let title: String
    let coverImageUrl: String?
    let finishedInGoalYear: Bool

    var id: String { userBookId }
    var coverURL: URL? { coverImageUrl.flatMap(URL.init(string:)) }
}

struct PutReadingGoalRequest: Encodable, Equatable, Sendable {
    /// Legacy compatibility field; selection determines the actual total.
    let targetBooks: Int?
    var selectedBookIds: [String]? = nil
}
