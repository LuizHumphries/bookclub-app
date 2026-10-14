import Foundation
import Observation

struct ReadingCalendarBook: Decodable, Hashable, Sendable {
    let bookId: String
    let title: String
    let coverUrl: String?
}
