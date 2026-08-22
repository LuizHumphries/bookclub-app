import Foundation
import Observation

// MARK: - Presentation models
//
// What the screens draw. The API keeps a reader's copy of a book (rating, notes) apart
// from their progress through it (status, page); every screen here wants one thing. The
// join happens once, in the store, and `LibraryBook` is the result.

struct BookSummary: Identifiable, Hashable, Sendable {
    let id: String
    let title: String
    let author: String
    /// Google Books supplies these. Nil forever for a book Google has no art for —
    /// `BookclubCover` typesets a fallback.
    let coverURL: URL?
    let pageCount: Int?

    init(id: String, title: String, author: String, coverURL: URL?, pageCount: Int?) {
        self.id = id
        self.title = title
        self.author = author
        self.coverURL = coverURL
        self.pageCount = pageCount
    }

    init(_ book: APIBook) {
        self.init(
            id: book.id,
            title: book.title,
            author: book.authorLine,
            coverURL: book.coverURL,
            pageCount: book.pageCount > 0 ? book.pageCount : nil
        )
    }
}

/// One book on the reader's shelf, with whatever progress it has.
///
/// `record` is nil for a book that was added and never opened. That is a real state, not
/// missing data: the API only creates a reading record when the reader starts reading.
struct LibraryBook: Identifiable, Hashable, Sendable {
    var userBook: APIUserBook
    var record: APIReadingRecord?
    /// All passes returned by the API, including the current one. A completed pass stays
    /// here when a reader starts another pass of the same book.
    var history: [APIReadingRecord] = []

    var id: String { userBook.id }
    var book: APIBook { userBook.book }
    var title: String { book.title }
    var author: String { book.authorLine }
    var coverURL: URL? { book.coverURL }
    var rating: Double? { userBook.rating }
    var notes: [String] { userBook.notes }

    /// The record's snapshot wins: a catalogue correction must not move the finish line
    /// out from under a reader who has been counting towards it.
    var pageCount: Int { record?.pageCount ?? book.pageCount }
    var currentPage: Int { record?.currentPage ?? 0 }
    var status: ReadingStatus? { record?.status }
    var hasStarted: Bool { record != nil }
    /// The API represents a book that has not been opened with no reading record. The
    /// product names that state explicitly so it can be filtered and shown consistently.
    var isWantToRead: Bool { record == nil }
    var isFinished: Bool { record?.status == .completed }

    var previousReadings: [APIReadingRecord] {
        readingRecords.filter { $0.id != record?.id }
    }

    private var readingRecords: [APIReadingRecord] {
        var records = history
        if let record, !records.contains(where: { $0.id == record.id }) {
            records.append(record)
        }
        return records.sorted {
            (APITimestamp.parse($0.updatedAt) ?? .distantPast)
                > (APITimestamp.parse($1.updatedAt) ?? .distantPast)
        }
    }

    /// Clamped, because a corrected page count can leave a record past its own end.
    var fraction: Double {
        guard pageCount > 0 else { return 0 }
        return min(1, max(0, Double(currentPage) / Double(pageCount)))
    }

    /// When this book last moved, for ordering the shelf. Progress is newer news than
    /// the copy itself, so the record wins when there is one.
    var lastActivity: Date? {
        APITimestamp.parse(record?.updatedAt) ?? APITimestamp.parse(userBook.updatedAt)
    }

    /// Ready to be picked up: reading, paused, or never opened. Finished and abandoned
    /// books are done — Home does not offer them back.
    var isOpen: Bool {
        switch status {
        case .none, .reading, .paused, .unknown: true
        case .completed, .abandoned: false
        }
    }
}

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

struct ClubSummary: Identifiable, Hashable, Sendable {
    let id: String
    let name: String
    let description: String?
    let memberCount: Int
    let bookCount: Int
    let isOwner: Bool
    /// Nil while a club exists but has not started a book.
    let reading: ClubReading?
    let state: ClubState

    init(
        id: String,
        name: String,
        memberCount: Int,
        isOwner: Bool,
        reading: ClubReading?,
        description: String? = nil,
        bookCount: Int = 0,
        state: ClubState = .open
    ) {
        self.id = id
        self.name = name
        self.description = description
        self.memberCount = memberCount
        self.bookCount = bookCount
        self.isOwner = isOwner
        self.reading = reading
        self.state = state
    }

    init(apiClub: APIClub) {
        self.init(apiClub: apiClub, memberCount: 0, reading: nil)
    }

    init(apiClub: APIClub, memberCount: Int, reading: ClubReading?, bookCount: Int = 0) {
        self.init(
            id: apiClub.id,
            name: apiClub.name,
            memberCount: memberCount,
            isOwner: apiClub.viewerMembership?.role == "owner",
            reading: reading,
            description: apiClub.description,
            bookCount: bookCount,
            state: apiClub.state
        )
    }
}

/// The library filter. Want-to-read is the API's no-record state: adding a UserBook puts it
/// here until the reader opens a first reading record.
///
/// The case order is the chip order, and it is the order a book moves through: not opened
/// yet is behind the two live states because a reader comes here to find what they were
/// already reading.
enum LibraryFilter: String, CaseIterable, Hashable, Identifiable, Sendable {
    case reading
    case paused
    case wantToRead = "want_to_read"
    case finished
    case all

    var id: String { rawValue }
}

// MARK: - Store

/// The single seam between the product screens and the API.
///
/// Books are loaded from two endpoints and joined by `userBookId`. Mutations go through
/// here too, and each one writes the server's answer back into `books` — so a page bump
/// on the book screen moves the Home card and the shelf without either of them
/// refetching.
///
/// Clubs and books share one session-owned store so a club created from its screen is
/// immediately visible on Home and in the Clubs tab.
@MainActor
@Observable
final class LibraryStore {
    var books: [LibraryBook] = []
    var clubs: [ClubSummary] = []
    var isLoading = false
    /// Set when a load fails, so the shelf can say so instead of looking empty.
    var loadFailed = false

    private let service: UserBookService?
    private let clubService: ClubService?
    private var hasLoaded = false
    /// Held so two screens asking at once share one load instead of each starting their own.
    private var loadTask: Task<Void, Never>?

    /// True until the first load lands. `isLoading` alone cannot drive a skeleton: `.task`
    /// runs *after* the first render, so a screen keyed on it paints one frame of "you have
    /// nothing yet" before the skeleton ever appears. A store built without a service —
    /// previews, sample data, tests — has nothing to wait for and is never in this state.
    var isInitialLoad: Bool { service != nil && !hasLoaded && !loadFailed }

    init(
        service: UserBookService? = nil,
        clubService: ClubService? = nil,
        books: [LibraryBook] = [],
        clubs: [ClubSummary] = []
    ) {
        self.service = service
        self.clubService = clubService
        self.books = books
        self.clubs = clubs
    }

    // MARK: Reading the shelf

    /// The book Home offers to continue: the one most recently touched that is still
    /// open. If there is no active pass, a want-to-read book keeps the section useful
    /// instead of showing an empty state while the shelf already has a next book.
    var activeReading: LibraryBook? {
        books.first { $0.status == .reading }
            ?? books.first { $0.status == .paused }
            ?? books.first(where: \.isWantToRead)
    }

    /// The club whose book the reader is behind on, else the first one. Home shows one
    /// club, not a list — the list is the Clubs tab.
    var focusClub: ClubSummary? {
        clubs.first { $0.reading?.isOnPace == false } ?? clubs.first
    }

    /// Reading now means the record says `reading`. It used to mean "started and not
    /// finished", which put a paused book and an abandoned one in the same list as the
    /// book the reader is actually holding — and the server now pauses records on its
    /// own, whenever a club reading starts on another book, so that list would fill up
    /// with books nobody had touched. An unknown status stays here rather than falling
    /// out of every filter but All: a status this build has never heard of is more
    /// likely to be a live one than a spent one.
    func entries(for filter: LibraryFilter) -> [LibraryBook] {
        switch filter {
        case .all: books
        case .reading:
            books.filter { $0.status == .reading || $0.status == .unknown }
        case .paused: books.filter { $0.status == .paused }
        case .wantToRead: books.filter(\.isWantToRead)
        case .finished: books.filter(\.isFinished)
        }
    }

    /// The first useful view of the library. Reading is the reader's primary place,
    /// but opening an empty filter is a dead end when another part of the library is
    /// ready to be picked up.
    var preferredLibraryFilter: LibraryFilter {
        for candidate in [LibraryFilter.reading, .paused, .wantToRead, .finished, .all]
        where !entries(for: candidate).isEmpty {
            return candidate
        }
        return .reading
    }

    func book(id: String) -> LibraryBook? {
        books.first { $0.id == id }
    }

    // MARK: Loading

    /// Loads once per session. Screens can call this in `.task` without coordinating.
    ///
    /// `hasLoaded` is only set when a load *succeeds*, so it cannot guard re-entry on its
    /// own: a tab switch mid-flight would start a second full fan-out. Callers arriving
    /// while one is running wait on it instead.
    func loadIfNeeded() async {
        guard !hasLoaded else { return }

        if let loadTask {
            await loadTask.value
            return
        }

        let task = Task { await self.reload() }
        loadTask = task
        await task.value
        loadTask = nil
    }

    func reload() async {
        guard let service else { return }
        isLoading = true

        do {
            // Three independent reads — none waits on another. The clubs call used to start
            // only after both book GETs had landed, which put its own fan-out entirely
            // behind them instead of alongside.
            async let userBooks = service.listUserBooks()
            async let records = service.listReadingRecords()
            async let clubSummaries = clubService?.listClubSummaries()

            books = Self.join(userBooks: try await userBooks, records: try await records)
            clubs = try await clubSummaries ?? []
            loadFailed = false
            hasLoaded = true
        } catch is CancellationError {
            // Leaving the screen is not a failure.
        } catch {
            loadFailed = true
        }

        isLoading = false
    }

    /// The newest record drives the current card; older records remain available for the
    /// book screen's reading history.
    private static func join(
        userBooks: [APIUserBook],
        records: [APIReadingRecord]
    ) -> [LibraryBook] {
        var grouped: [String: [APIReadingRecord]] = [:]
        for record in records {
            grouped[record.userBookId, default: []].append(record)
        }

        return userBooks
            .map { userBook in
                let history = (grouped[userBook.id] ?? []).sorted {
                    (APITimestamp.parse($0.updatedAt) ?? .distantPast)
                        > (APITimestamp.parse($1.updatedAt) ?? .distantPast)
                }
                return LibraryBook(
                    userBook: userBook,
                    record: history.first,
                    history: history
                )
            }
            .sorted { ($0.lastActivity ?? .distantPast) > ($1.lastActivity ?? .distantPast) }
    }

    // MARK: Writing

    /// Puts a freshly added book at the top of the shelf and hands it back, so the
    /// caller can open it. A new UserBook has no reading record yet, so this is the
    /// want-to-read state until the reader starts a first pass.
    @discardableResult
    func insert(_ userBook: APIUserBook) -> LibraryBook {
        let entry = LibraryBook(userBook: userBook, record: nil)
        if let index = books.firstIndex(where: { $0.id == entry.id }) {
            books[index].userBook = userBook
            return books[index]
        }
        books.insert(entry, at: 0)
        return entry
    }

    /// Starts the book if it was never opened, then moves it to `page`. The two-step is
    /// the API's shape: a page belongs to a reading record, and an unopened book has none.
    @discardableResult
    func setPage(_ page: Int, for id: String) async throws -> LibraryBook? {
        guard let service, let entry = book(id: id) else { return nil }
        let record: APIReadingRecord
        if let existing = entry.record {
            record = existing
        } else {
            record = try await service.startReading(userBookId: id)
        }
        return apply(record: try await service.setPage(recordId: record.id, page: page))
    }

    @discardableResult
    func startReading(id: String) async throws -> LibraryBook? {
        guard let service, let entry = book(id: id) else { return nil }
        if let record = entry.record {
            switch record.status {
            case .paused:
                return apply(record: try await service.transition(recordId: record.id, to: .resume))
            case .reading:
                return entry
            case .completed:
                // A mistaken completion is reversible without opening a second pass.
                return try await transition(id: id, to: .reset)
            case .abandoned, .unknown:
                break
            }
        }
        // Abandoned is the one immutable lifecycle state. Starting again is a new pass,
        // while a completed pass uses reset above and keeps its history.
        return apply(record: try await service.startReading(userBookId: id))
    }

    @discardableResult
    func transition(id: String, to transition: ReadingTransition) async throws -> LibraryBook? {
        guard let service, let record = book(id: id)?.record else { return nil }
        let updated = try await service.transition(recordId: record.id, to: transition)
        let shouldKeepCompletedHistory = transition == .reset && record.status == .completed
        return apply(
            record: updated,
            removingRecordID: shouldKeepCompletedHistory ? nil : (transition == .reset ? record.id : nil)
        )
    }

    @discardableResult
    func createClub(
        name: String,
        description: String?,
        image: String? = nil,
        importCountingPolicy: ClubImportCountingPolicy? = nil,
        importedReadingPointPolicy: ClubImportedReadingPointPolicy? = nil
    ) async throws -> ClubSummary? {
        guard let clubService else { return nil }
        var club = try await clubService.createClub(name: name, description: description, image: image)
        if importCountingPolicy != nil || importedReadingPointPolicy != nil {
            club = try await clubService.updateClub(
                id: club.id,
                importCountingPolicy: importCountingPolicy,
                importedReadingPointPolicy: importedReadingPointPolicy
            )
        }
        let summary = ClubSummary(apiClub: club, memberCount: 1, reading: nil)
        clubs.removeAll { $0.id == summary.id }
        clubs.insert(summary, at: 0)
        return summary
    }

    @discardableResult
    func acceptClubInvitation(token: String) async throws -> APIClubMembership {
        guard let clubService else { throw ClubServiceError.unavailable }
        let membership = try await clubService.acceptInvitation(token: token)
        await reload()
        return membership
    }

    func removeClub(id: String) {
        clubs.removeAll { $0.id == id }
    }

    @discardableResult
    func setRating(_ rating: Double?, for id: String) async throws -> LibraryBook? {
        guard let service else { return nil }
        return apply(userBook: try await service.updateRating(userBookId: id, rating: rating))
    }

    @discardableResult
    func setNotes(_ notes: [String], for id: String) async throws -> LibraryBook? {
        guard let service else { return nil }
        return apply(userBook: try await service.updateNotes(userBookId: id, notes: notes))
    }

    func remove(id: String) async throws {
        guard let service else { return }
        try await service.removeFromLibrary(userBookId: id)
        books.removeAll { $0.id == id }
    }

    func deleteReadingRecord(recordID: String) async throws {
        guard let service else { return }
        guard let index = books.firstIndex(where: { entry in
            entry.record?.id == recordID || entry.history.contains { $0.id == recordID }
        }) else {
            return
        }

        try await service.deleteReadingRecord(recordID: recordID)
        books[index].history.removeAll { $0.id == recordID }

        if books[index].record?.id == recordID {
            books[index].record = books[index].history.max {
                (APITimestamp.parse($0.updatedAt) ?? .distantPast)
                    < (APITimestamp.parse($1.updatedAt) ?? .distantPast)
            }
        }
    }

    /// The server's answer is the truth. Nothing here is optimistic: a page that did not
    /// land must not look like it did.
    @discardableResult
    private func apply(
        record: APIReadingRecord,
        removingRecordID: String? = nil
    ) -> LibraryBook? {
        guard let index = books.firstIndex(where: { $0.id == record.userBookId }) else {
            return nil
        }
        books[index].history.removeAll { item in
            item.id == record.id || (removingRecordID.map { item.id == $0 } ?? false)
        }
        books[index].history.append(record)
        books[index].record = record
        promote(index)
        return books.first { $0.id == record.userBookId }
    }

    @discardableResult
    private func apply(userBook: APIUserBook) -> LibraryBook? {
        guard let index = books.firstIndex(where: { $0.id == userBook.id }) else { return nil }
        books[index].userBook = userBook
        return books[index]
    }

    /// Touching a book makes it the most recent one. Re-sorting the whole shelf would
    /// reorder rows the reader is looking at.
    private func promote(_ index: Int) {
        guard index > 0 else { return }
        books.insert(books.remove(at: index), at: 0)
    }
}

#if DEBUG
extension LibraryStore {
    /// Sample content for design work. Launch with `BOOKCLUB_SAMPLE_DATA=1` to render
    /// the populated states without a signed-in session. Compiled out of release.
    static var launchOverride: LibraryStore? {
        guard ProcessInfo.processInfo.environment["BOOKCLUB_SAMPLE_DATA"] == "1" else {
            return nil
        }
        return sample
    }

    static var sample: LibraryStore {
        // One real cover URL, checked by eye. The rest fall back to the typeset cover,
        // which is what a book with no art shows anyway.
        let orgulho = debugBook(
            id: "b1", title: "Orgulho e preconceito", author: "Jane Austen", pages: 424,
            cover: "https://books.google.com/books/content"
                + "?printsec=frontcover&img=1&zoom=3&id=s1gVAAAAYAAJ"
        )
        let dorian = debugBook(
            id: "b2", title: "O retrato de Dorian Gray", author: "Oscar Wilde", pages: 288
        )
        let frankenstein = debugBook(
            id: "b3", title: "Frankenstein", author: "Mary Shelley", pages: 280
        )
        let bailarina = debugBook(
            id: "b4", title: "A bailarina e o mar", author: "Clarice Lispector", pages: 192
        )

        return LibraryStore(
            books: [
                debugEntry(
                    id: "u1", book: orgulho, page: 132, status: .reading, rating: 4,
                    notes: ["Elizabeth diz o que pensa e isso muda tudo.", "Cap. 34 relido duas vezes."]
                ),
                debugEntry(id: "u2", book: dorian, page: 96, status: .reading),
                debugEntry(id: "u3", book: frankenstein, page: 280, status: .completed, rating: 5),
                debugEntry(id: "u4", book: bailarina, page: 0, status: nil)
            ],
            clubs: [
                ClubSummary(
                    id: "c1", name: "Clássicos às quintas", memberCount: 7, isOwner: true,
                    reading: ClubReading(
                        book: BookSummary(dorian), targetPage: 180, readerPage: 96, readerCount: 3
                    ),
                    description: "Um capítulo por quinta-feira.", bookCount: 4
                ),
                ClubSummary(id: "c2", name: "Turma da tarde", memberCount: 4, isOwner: false, reading: nil)
            ]
        )
    }

    private static let debugTimestamp = "2026-08-16T19:30:00Z"

    private static func debugBook(
        id: String,
        title: String,
        author: String,
        pages: Int,
        cover: String? = nil
    ) -> APIBook {
        APIBook(
            id: id, source: "google_books", externalId: id, title: title, subtitle: nil,
            description: nil, authors: [author], pageCount: pages, publisher: "Companhia",
            publishedDate: "1913", mainCategory: nil, categories: [], coverImageUrl: cover,
            language: "pt", averageRating: nil, ratingsCount: nil
        )
    }

    private static func debugEntry(
        id: String,
        book: APIBook,
        page: Int,
        status: ReadingStatus?,
        rating: Double? = nil,
        notes: [String] = []
    ) -> LibraryBook {
        LibraryBook(
            userBook: APIUserBook(
                id: id, origin: "personal", rating: rating, notes: notes,
                createdAt: debugTimestamp, updatedAt: debugTimestamp, book: book
            ),
            record: status.map { status in
                APIReadingRecord(
                    id: "r-" + id, userBookId: id, status: status, currentPage: page,
                    totalPagesSnapshot: book.pageCount, startedAt: debugTimestamp,
                    completedAt: status == .completed ? debugTimestamp : nil,
                    updatedAt: debugTimestamp, book: book
                )
            }
        )
    }
}
#endif
