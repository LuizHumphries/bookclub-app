import Foundation

/// Where a club is in the book it is reading together.
struct ClubReading: Hashable, Sendable {
    let book: BookSummary
    /// The page the club is aiming at by the current checkpoint.
    let targetPage: Int
    /// The reader's own page in the club's book.
    let readerPage: Int
    /// Club members whose latest open reading is this book.
    let readerCount: Int

    init(
        book: BookSummary,
        targetPage: Int,
        readerPage: Int,
        readerCount: Int = 1
    ) {
        self.book = book
        self.targetPage = targetPage
        self.readerPage = readerPage
        self.readerCount = max(1, readerCount)
    }

    var fraction: Double {
        guard targetPage > 0 else { return 0 }
        return min(1, max(0, Double(readerPage) / Double(targetPage)))
    }

    var isOnPace: Bool { readerPage >= targetPage }
}

/// One book that can connect a personal library entry back to a Club.
///
/// `ClubSummary.reading` deliberately carries only the viewer's latest open reading for
/// the Home card. A book screen needs a different answer: every ClubBook the viewer has
/// participated in, including one whose private ReadingRecord is now paused. Catalogue
/// identity wins, with the provider identity as the fallback used everywhere else that
/// joins a ClubBook to the library.
struct ClubBookConnection: Hashable, Sendable {
    let bookID: String
    let externalID: String?
    let hasViewerReading: Bool

    func matches(_ book: APIBook) -> Bool {
        if bookID == book.id { return true }
        guard let externalID, !externalID.isEmpty else { return false }
        return externalID == book.externalId
    }
}

/// A concrete ClubBook target that can be selected for an annotation. The API
/// list summary deliberately omits this ID, so the store resolves these from
/// authoritative Club snapshots before presenting the checklist.
struct ClubBookAudienceOption: Identifiable, Hashable, Sendable {
    let clubID: String
    let clubName: String
    let clubBookID: String
    let bookID: String

    var id: String { clubBookID }
}
