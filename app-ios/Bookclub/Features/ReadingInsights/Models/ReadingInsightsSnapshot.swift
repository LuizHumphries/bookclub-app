import Foundation

struct ReadingInsightsRange: Equatable, Sendable {
    let from: String
    let to: String
}
struct ReadingInsightBook: Decodable, Equatable, Sendable {
    let bookId: String
    let title: String
    let coverImageUrl: String?
    let pageCount: Int
    let rating: Double?
    let finishedOn: String
}
struct ReadingInsightRank: Decodable, Equatable, Sendable { let name: String; let books: Int }
struct ReadingInsightRating: Decodable, Equatable, Sendable { let rating: Double; let count: Int }
struct ReadingInsightMonth: Decodable, Equatable, Sendable { let month: String; let books: Int; let pages: Int }
struct ReadingInsightGoal: Decodable, Equatable, Sendable {
    let year: Int; let targetBooks: Int; let finishedCount: Int; let reached: Bool
}
struct AdvancedStatsSnapshot: Decodable, Equatable, Sendable {
    let timeZone: String
    let from: String
    let to: String
    let booksFinished: Int
    let pagesFinished: Int
    let dnfCount: Int
    let averageDaysToFinish: Double?
    let longestBook: ReadingInsightBook?
    let shortestBook: ReadingInsightBook?
    let genres: [ReadingInsightRank]
    let authors: [ReadingInsightRank]
    let ratingDistribution: [ReadingInsightRating]
    let monthly: [ReadingInsightMonth]
    let goalHistory: [ReadingInsightGoal]
    var range: ReadingInsightsRange { .init(from: from, to: to) }
}
struct RetrospectivaTotals: Decodable, Equatable, Sendable {
    let booksFinished: Int; let pagesFinished: Int; let dnfCount: Int
    let averageDaysToFinish: Double?
    let longestBook: ReadingInsightBook?; let shortestBook: ReadingInsightBook?
}
struct RetrospectivaHeatmapMonth: Decodable, Equatable, Sendable {
    let month: Int; let activeDays: Int; let pagesAdvanced: Int
}
struct RetrospectivaClub: Decodable, Equatable, Sendable { let clubId: String; let name: String; let readings: Int }
struct UnlockedRetrospectivaYears: Decodable, Equatable, Sendable { let years: [Int] }
struct RetrospectivaSnapshot: Decodable, Equatable, Sendable {
    let year: Int; let timeZone: String; let totals: RetrospectivaTotals
    let goal: ReadingInsightGoal?
    let topGenres: [ReadingInsightRank]; let topAuthors: [ReadingInsightRank]
    let bestRatedBook: ReadingInsightBook?; let firstBook: ReadingInsightBook?; let lastBook: ReadingInsightBook?
    let streakRecord: Int; let heatmap: [RetrospectivaHeatmapMonth]; let clubsReadWith: [RetrospectivaClub]
}
enum RetrospectivaStoryPageKind: String, CaseIterable, Identifiable {
    case totals, goal, books, genres, authors, activity, clubs
    var id: String { rawValue }
}
