import Foundation
import Observation

struct ReadingCalendarResponse: Decodable, Hashable, Sendable {
    let days: [ReadingCalendarDay]
}
