import SwiftUI
import UIKit

enum SharedReadingPollSelection {
    /// The versioned poll contract accepts at most four options. Preview exactly the
    /// same stable shortlist that will be submitted, without a second selection form.
    static func candidates(from books: [APIClubBook]) -> [APIClubBook] {
        var seen = Set<String>()
        return Array(books.filter { $0.state == "available" && seen.insert($0.id).inserted }.prefix(4))
    }
}
