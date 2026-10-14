import SwiftUI

struct BookclubCompletionStats: Equatable {
    let pagesRead: Int
    let durationDays: Int?
    let dayStreak: Int?

    init(pagesRead: Int, durationDays: Int?, dayStreak: Int? = nil) {
        self.pagesRead = max(0, pagesRead)
        self.durationDays = durationDays
        self.dayStreak = dayStreak
    }

    init(entry: LibraryBook, dayStreak: Int? = nil) {
        pagesRead = max(0, entry.currentPage)
        if let duration = entry.record?.elapsedDuration {
            durationDays = max(1, Int(duration / (24 * 60 * 60)))
        } else {
            durationDays = nil
        }
        self.dayStreak = dayStreak
    }
}
