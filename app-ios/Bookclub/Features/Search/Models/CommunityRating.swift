import Foundation
import Observation

/// `{ average, count }` from the API: the mean of Bookclub readers' ratings (0 to 5, half
/// steps) and how many readers gave one. `count` is at least 1 whenever this exists.
struct CommunityRating: Equatable, Hashable, Sendable, Decodable {
    let average: Double
    let count: Int

    init(average: Double, count: Int) {
        self.average = average
        self.count = count
    }

    init(from decoder: any Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        let average = try container.decode(Double.self, forKey: .average)
        let count = try container.decode(Int.self, forKey: .count)
        guard (0...5).contains(average), count >= 1 else {
            throw DecodingError.dataCorrupted(
                .init(codingPath: decoder.codingPath, debugDescription: "Community rating out of range")
            )
        }
        self.average = average
        self.count = count
    }

    private enum CodingKeys: String, CodingKey { case average, count }
}

// MARK: - Community notes
