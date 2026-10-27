import Foundation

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
    var goalBooks: [ReadingGoalPlannedBook]? = nil
    var finishedBooks: ReadingGoalBookPage<ReadingGoalFinishedBook>
    var plannedBooks: ReadingGoalBookPage<ReadingGoalPlannedBook>

    var hasGoal: Bool { targetBooks != nil }
    var isReached: Bool { reachedAt != nil }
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

struct PutReadingGoalRequest: Encodable, Equatable, Sendable {
    /// 1…500 sets a new target; an unchanged legacy target above 500 is accepted; 0 removes it.
    let targetBooks: Int
    var selectedBookIds: [String]? = nil
}
