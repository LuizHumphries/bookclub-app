import Foundation
import Observation

/// The streak summary from `GET /v1/reading-stats`. Only the streak fields are read.
struct ReadingStreakStats: Decodable, Equatable, Sendable {
    let timeZone: String?
    let asOfDate: String?
    let currentStreak: Int
    let longestStreak: Int
    let flameTier: FlameTier

    init(
        timeZone: String? = nil,
        asOfDate: String? = nil,
        currentStreak: Int,
        longestStreak: Int = 0,
        flameTier: FlameTier = .none
    ) {
        self.timeZone = timeZone
        self.asOfDate = asOfDate
        self.currentStreak = currentStreak
        self.longestStreak = longestStreak
        self.flameTier = flameTier
    }

    private enum CodingKeys: String, CodingKey {
        case timeZone, asOfDate, currentStreak, longestStreak, flameTier
    }

    init(from decoder: any Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        self.init(
            timeZone: try container.decodeIfPresent(String.self, forKey: .timeZone),
            asOfDate: try container.decodeIfPresent(String.self, forKey: .asOfDate),
            currentStreak: try container.decode(Int.self, forKey: .currentStreak),
            longestStreak: try container.decodeIfPresent(Int.self, forKey: .longestStreak) ?? 0,
            // The tier is an additive field, so an older API simply has no tier.
            flameTier: try container.decodeIfPresent(FlameTier.self, forKey: .flameTier) ?? .none
        )
    }
}
