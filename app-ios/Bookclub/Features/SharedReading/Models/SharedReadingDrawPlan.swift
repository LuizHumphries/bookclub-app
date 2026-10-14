import SwiftUI
import UIKit

/// The draw commits to a local winner before moving. Its final carousel slot always
/// contains that winner; animation never decides the book or starts a server round.
struct SharedReadingDrawPlan: Equatable {
    let bookIDs: [String]
    let landingIndex: Int

    init?(bookIDs: [String], winnerID: String) {
        guard let winnerIndex = bookIDs.firstIndex(of: winnerID) else { return nil }
        self.bookIDs = bookIDs
        landingIndex = bookIDs.count == 1 ? 0 : bookIDs.count * 4 + winnerIndex
    }

    func bookID(at index: Int) -> String {
        bookIDs[((index % bookIDs.count) + bookIDs.count) % bookIDs.count]
    }

    var winnerID: String { bookID(at: landingIndex) }
}
