import Foundation
import Observation

struct ReadingCalendarDay: Decodable, Hashable, Sendable {
    let date: String
    let books: [ReadingCalendarBook]
    let moreCount: Int
    /// Pages advanced that day (API `pagesAdvanced`, integer >= 0).
    let pagesAdvanced: Int

    /// Books read on the day, including the ones beyond the three the API lists.
    var bookCount: Int { max(books.count + moreCount, 1) }
}
