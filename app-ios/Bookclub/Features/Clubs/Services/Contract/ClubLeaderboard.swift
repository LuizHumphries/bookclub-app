import Foundation

struct APIClubLeaderboardEntry: Decodable, Hashable, Sendable, Identifiable {
    let rank: Int
    let membershipID: String
    let user: APIClubUser
    let trackedPages: Int
    let activeDays: Int
    let currentStreak: Int
    let longestStreak: Int
    let completedBooks: Int

    var id: String { membershipID }

    private enum CodingKeys: String, CodingKey {
        case rank, membershipID = "membershipId", user, trackedPages, activeDays
        case currentStreak, longestStreak, completedBooks
    }
}

struct APIClubLeaderboard: Decodable, Hashable, Sendable {
    let metric: String
    let entries: [APIClubLeaderboardEntry]
}
