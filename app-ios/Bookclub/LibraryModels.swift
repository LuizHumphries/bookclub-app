import Foundation
import Observation

// MARK: - Presentation models
//
// What the screens draw. These are deliberately *not* the transport types: the API
// returns UserBook, ReadingRecord and Club separately, and every screen here wants one
// flattened thing. Mapping belongs in the store, not in a view.

struct BookSummary: Identifiable, Hashable, Sendable {
    let id: String
    let title: String
    let author: String
    /// Google Books supplies these. Nil until a book is searched for, and nil forever
    /// for a book Google has no art for — `BookclubCover` typesets a fallback.
    let coverURL: URL?
    let pageCount: Int?
}

/// A book being read right now, with the page the reader stopped on.
struct ActiveReading: Identifiable, Hashable, Sendable {
    let id: String
    let book: BookSummary
    let currentPage: Int
    let pageCount: Int
    let lastReadAt: Date?

    /// Clamped, because a corrected page count can leave a record past its own end.
    var fraction: Double {
        guard pageCount > 0 else { return 0 }
        return min(1, max(0, Double(currentPage) / Double(pageCount)))
    }

    var pagesLeft: Int { max(0, pageCount - currentPage) }
}

/// Where a club is in the book it is reading together.
struct ClubReading: Hashable, Sendable {
    let book: BookSummary
    /// The page the club is aiming at by the current checkpoint.
    let targetPage: Int
    /// The reader's own page in the club's book.
    let readerPage: Int

    var fraction: Double {
        guard targetPage > 0 else { return 0 }
        return min(1, max(0, Double(readerPage) / Double(targetPage)))
    }

    var isOnPace: Bool { readerPage >= targetPage }
}

struct ClubSummary: Identifiable, Hashable, Sendable {
    let id: String
    let name: String
    let memberCount: Int
    let isOwner: Bool
    /// Nil while a club exists but has not started a book.
    let reading: ClubReading?
}

/// The library filter. These mirror ReadingRecord status rather than inventing shelves
/// the backend cannot store — there is no "want to read" state in the API.
enum LibraryFilter: String, CaseIterable, Identifiable, Sendable {
    case reading
    case finished
    case all

    var id: String { rawValue }
}

struct LibraryEntry: Identifiable, Hashable, Sendable {
    let id: String
    let book: BookSummary
    let isFinished: Bool
    /// Nil for a book in the library that was never opened.
    let progress: Double?
}

// MARK: - Store

/// The single seam between the product screens and the API.
///
/// Every list starts empty and stays empty: `listUserBooks`, `listReadingRecords` and
/// `listClubs` are not called yet. When they are, they land here and no view changes —
/// each screen already draws both the populated and the empty case.
@MainActor
@Observable
final class LibraryStore {
    var activeReading: ActiveReading?
    var clubs: [ClubSummary] = []
    var library: [LibraryEntry] = []
    var isLoading = false

    init(
        activeReading: ActiveReading? = nil,
        clubs: [ClubSummary] = [],
        library: [LibraryEntry] = []
    ) {
        self.activeReading = activeReading
        self.clubs = clubs
        self.library = library
    }

    /// The club whose book the reader is behind on, else the first one. Home shows one
    /// club, not a list — the list is the Clubs tab.
    var focusClub: ClubSummary? {
        clubs.first { $0.reading?.isOnPace == false } ?? clubs.first
    }

    func entries(for filter: LibraryFilter) -> [LibraryEntry] {
        switch filter {
        case .all: return library
        case .reading: return library.filter { !$0.isFinished }
        case .finished: return library.filter(\.isFinished)
        }
    }

    #if DEBUG
    /// Sample content for design work. Launch with `BOOKCLUB_SAMPLE_DATA=1` to render
    /// the populated states — the only way to review them before the endpoints are
    /// wired. Compiled out of release entirely.
    static var launchOverride: LibraryStore? {
        guard ProcessInfo.processInfo.environment["BOOKCLUB_SAMPLE_DATA"] == "1" else {
            return nil
        }
        return sample
    }

    static var sample: LibraryStore {
        // Only one cover URL, and one that was checked by eye: the rest fall back to the
        // typeset cover, which is what every book shows until search supplies art.
        let orgulho = BookSummary(
            id: "1", title: "Orgulho e preconceito", author: "Jane Austen",
            coverURL: URL(string: "https://books.google.com/books/content"
                + "?printsec=frontcover&img=1&zoom=3&id=s1gVAAAAYAAJ"),
            pageCount: 424
        )
        let dorian = BookSummary(
            id: "2", title: "O retrato de Dorian Gray", author: "Oscar Wilde",
            coverURL: nil, pageCount: 288
        )
        let frankenstein = BookSummary(
            id: "3", title: "Frankenstein", author: "Mary Shelley",
            coverURL: nil, pageCount: 280
        )
        return LibraryStore(
            activeReading: ActiveReading(
                id: "r1", book: orgulho, currentPage: 132, pageCount: 424,
                lastReadAt: Date(timeIntervalSinceReferenceDate: 782_000_000)
            ),
            clubs: [
                ClubSummary(
                    id: "c1", name: "Clássicos às quintas", memberCount: 7, isOwner: true,
                    reading: ClubReading(book: dorian, targetPage: 180, readerPage: 96)
                ),
                ClubSummary(id: "c2", name: "Turma da tarde", memberCount: 4, isOwner: false, reading: nil)
            ],
            library: [
                LibraryEntry(id: "l1", book: orgulho, isFinished: false, progress: 132.0 / 424),
                LibraryEntry(id: "l2", book: dorian, isFinished: false, progress: 96.0 / 288),
                LibraryEntry(id: "l3", book: frankenstein, isFinished: true, progress: 1)
            ]
        )
    }
    #endif
}
