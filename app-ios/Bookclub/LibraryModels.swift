import CryptoKit
import Foundation
import Observation

// MARK: - Presentation models
//
// What the screens draw. The API keeps a reader's copy of a book (rating, annotations) apart
// from their progress through it (status, page); every screen here wants one thing. The
// join happens once, in the store, and LibraryBook is the result.

private func pageReactionFingerprint(_ content: PageReactionContent?) -> String {
    guard let content, let data = try? JSONEncoder().encode(content) else { return "none" }
    return Data(SHA256.hash(data: data)).map { String(format: "%02x", $0) }.joined()
}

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

/// Keep the confirmed text snapshot and server ID so a refresh cannot make an index
/// point at another annotation, including when two annotations have identical text.
struct BookNoteDeletion: Equatable {
    let index: Int
    let notes: [String]
    let annotationID: String?

    init(index: Int, notes: [String], annotationID: String? = nil) {
        self.index = index
        self.notes = notes
        self.annotationID = annotationID
    }

    func remainingNotes(in currentNotes: [String]) -> [String]? {
        guard currentNotes == notes, currentNotes.indices.contains(index) else { return nil }
        var remaining = currentNotes
        remaining.remove(at: index)
        return remaining
    }
}

enum BookNoteDeletionError: Error {
    case notesChanged
    case unavailable
    /// The reader already has a review for this book; they should edit it instead.
    case reviewAlreadyExists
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
    var noteAnnotations: [APIUserBookAnnotation] { userBook.annotations ?? [] }
    /// A reader may have at most one review per book; it is listed apart from the notes.
    var reviewAnnotation: APIUserBookAnnotation? { noteAnnotations.first { $0.kind == .review } }
    var notes: [String] {
        if let annotations = userBook.annotations {
            return annotations.filter { $0.kind == .note }.compactMap(\.text)
        }
        return userBook.notes ?? []
    }
    var notesLoaded: Bool { userBook.annotations != nil || userBook.notes != nil }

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

    /// All category keys belong to the Book, never to a selected reading record.
    var categoryKeys: Set<String> {
        Set(book.categories.compactMap { category in
            let trimmed = category.trimmingCharacters(in: .whitespacesAndNewlines)
            return trimmed.isEmpty ? nil : libraryNormalizedKey(trimmed)
        })
    }

    func categoryOptions(copy: BookclubCopy) -> [LibraryCategoryOption] {
        let trimmed = book.categories.compactMap { value -> String? in
            let value = value.trimmingCharacters(in: .whitespacesAndNewlines)
            return value.isEmpty ? nil : value
        }
        return LibraryCategoryOption.options(fromRawCategories: trimmed, copy: copy)
    }

    /// The date used by the library date filter. A completed current record uses its
    /// selected completion instant; every other current status uses the UserBook's
    /// creation instant. Older completed passes are deliberately not scanned.
    var selectedLibraryDate: Date? {
        if record?.status == .completed {
            return APITimestamp.parse(record?.completedAt)
        }
        return APITimestamp.parse(userBook.createdAt)
    }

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
        ([userBook.updatedAt] + history.map(\.updatedAt) + [record?.updatedAt].compactMap { $0 })
            .compactMap(APITimestamp.parse)
            .max()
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

struct ClubSummary: Identifiable, Hashable, Sendable {
    let id: String
    let name: String
    let description: String?
    let memberCount: Int
    let bookCount: Int
    let isOwner: Bool
    /// Home may offer the lifecycle action only when the current server projection
    /// identifies an active owner and explicitly advertises `reopen_club`.
    let canReopen: Bool
    /// Nil while a club exists but has not started a book.
    let reading: ClubReading?
    /// Every ClubBook identity plus whether the viewer has participated in its Club
    /// reading. This is intentionally broader than `reading`, which remains the single
    /// focus reading used by Home.
    let bookConnections: [ClubBookConnection]
    let state: ClubState
    /// A restricted Club remains in navigation, but its server-provided identity
    /// must be rendered through localized neutral copy at every summary surface.
    let isRestricted: Bool

    init(
        id: String,
        name: String,
        memberCount: Int,
        isOwner: Bool,
        reading: ClubReading?,
        description: String? = nil,
        bookCount: Int = 0,
        bookConnections: [ClubBookConnection] = [],
        state: ClubState = .open,
        canReopen: Bool = false,
        isRestricted: Bool = false
    ) {
        self.id = id
        self.name = name
        self.description = description
        self.memberCount = memberCount
        self.bookCount = bookCount
        self.isOwner = isOwner
        self.canReopen = state == .closed && isOwner && canReopen
        self.reading = reading
        self.bookConnections = bookConnections
        self.state = state
        self.isRestricted = isRestricted
    }

    func withMemberCount(_ count: Int) -> ClubSummary {
        ClubSummary(
            id: id,
            name: name,
            memberCount: count,
            isOwner: isOwner,
            reading: reading,
            description: description,
            bookCount: bookCount,
            bookConnections: bookConnections,
            state: state,
            canReopen: canReopen,
            isRestricted: isRestricted
        )
    }

    init(apiClub: APIClub) {
        self.init(apiClub: apiClub, memberCount: 0, reading: nil)
    }

    init(
        apiClub: APIClub,
        memberCount: Int,
        reading: ClubReading?,
        bookCount: Int = 0,
        bookConnections: [ClubBookConnection] = []
    ) {
        self.init(
            id: apiClub.id,
            name: apiClub.name,
            memberCount: memberCount,
            isOwner: apiClub.viewerMembership?.role == "owner",
            reading: reading,
            description: apiClub.description,
            bookCount: bookCount,
            bookConnections: bookConnections,
            state: apiClub.state,
            canReopen: apiClub.viewerMembership?.state == "active"
                && apiClub.canLifecycle(.reopen),
            isRestricted: apiClub.isRestricted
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
    case onTheGo = "on_the_go"
    case wantToRead = "want_to_read"
    case finished
    case all

    var id: String { rawValue }

    /// The one status predicate. The Library list and the Home stat counts both read it,
    /// so a tile can never promise a different number of books than its filter shows.
    func matches(_ entry: LibraryBook) -> Bool {
        switch self {
        case .all: return true
        case .reading: return entry.status == .reading || entry.status == .unknown
        case .paused: return entry.status == .paused
        case .onTheGo: return LibraryFilter.reading.matches(entry) || LibraryFilter.paused.matches(entry)
        case .wantToRead: return entry.isWantToRead
        case .finished: return entry.isFinished
        }
    }
}

enum LibrarySortOption: String, CaseIterable, Hashable, Identifiable, Sendable {
    case latestActivity
    case dateAdded
    case titleAZ
    case titleZA

    var id: String { rawValue }
}

enum LibraryGenreFilter: Hashable, Sendable {
    case all
    case unknown
    /// The value is the normalized category key, not its localized/display label.
    case category(String)
}

struct LibraryCategoryOption: Identifiable, Hashable, Sendable {
    let key: String
    let label: String
    var id: String { key }

    /// The filter's genre list. The key stays the normalized English subject the API
    /// sent, because it is what a saved filter and a book's own categories are matched
    /// on; only the label is localized, and it sorts in the reader's language.
    static func options(
        fromRawCategories categories: [String],
        copy: BookclubCopy
    ) -> [LibraryCategoryOption] {
        let options = Dictionary(grouping: categories, by: libraryNormalizedKey)
            .compactMap { key, values -> LibraryCategoryOption? in
                guard let raw = values.sorted().first else { return nil }
                return LibraryCategoryOption(key: key, label: copy.libraryCategoryLabel(for: raw))
            }
        return options.sorted { left, right in
            left.label == right.label
                ? left.key < right.key
                : left.label.localizedCaseInsensitiveCompare(right.label) == .orderedAscending
        }
    }
}

enum LibraryDateFilter: Hashable, Sendable {
    case all
    case year(Int)
    case custom(start: Date, end: Date)

    var isCustom: Bool {
        if case .custom = self { return true }
        return false
    }

    func matches(_ date: Date?, calendar: Calendar = .current) -> Bool {
        guard case .all = self else {
            guard let date else { return false }
            switch self {
            case .all:
                return true
            case let .year(year):
                return calendar.component(.year, from: date) == year
            case let .custom(start, end):
                let startDay = calendar.startOfDay(for: start)
                let endDay = calendar.startOfDay(for: end)
                guard let exclusiveEnd = calendar.date(byAdding: .day, value: 1, to: endDay) else {
                    return false
                }
                return date >= startDay && date < exclusiveEnd
            }
        }
        return true
    }
}

struct LibraryQuery: Hashable, Sendable {
    var sort: LibrarySortOption = .latestActivity
    var genre: LibraryGenreFilter = .all
    var date: LibraryDateFilter = .all

    /// Sorting changes order only. Genre and date are the filters that can make
    /// an otherwise populated status view have no results.
    var hasContentFilters: Bool {
        genre != .all || date != .all
    }

    var withoutContentFilters: LibraryQuery {
        var query = self
        query.genre = .all
        query.date = .all
        return query
    }

    static func categoryOptions(
        from books: [LibraryBook],
        copy: BookclubCopy
    ) -> [LibraryCategoryOption] {
        let categories = books.flatMap { $0.book.categories.compactMap { value -> String? in
            let trimmed = value.trimmingCharacters(in: .whitespacesAndNewlines)
            return trimmed.isEmpty ? nil : trimmed
        } }
        return LibraryCategoryOption.options(fromRawCategories: categories, copy: copy)
    }

    func applying(to books: [LibraryBook], filter: LibraryFilter, calendar: Calendar = .current) -> [LibraryBook] {
        let filtered = books.filter { entry in
            let statusMatches = filter.matches(entry)

            guard statusMatches else { return false }
            switch genre {
            case .all:
                break
            case .unknown:
                guard entry.categoryKeys.isEmpty else { return false }
            case let .category(key):
                guard entry.categoryKeys.contains(key) else { return false }
            }
            return date.matches(entry.selectedLibraryDate, calendar: calendar)
        }

        return filtered.sorted { lhs, rhs in
            switch sort {
            case .latestActivity:
                return LibraryQuery.compareDates(lhs.lastActivity, rhs.lastActivity, descending: true, ids: (lhs.id, rhs.id))
            case .dateAdded:
                return LibraryQuery.compareDates(
                    APITimestamp.parse(lhs.userBook.createdAt),
                    APITimestamp.parse(rhs.userBook.createdAt),
                    descending: true,
                    ids: (lhs.id, rhs.id)
                )
            case .titleAZ:
                return LibraryQuery.compareText(lhs.title, rhs.title, descending: false, ids: (lhs.id, rhs.id))
            case .titleZA:
                return LibraryQuery.compareText(lhs.title, rhs.title, descending: true, ids: (lhs.id, rhs.id))
            }
        }
    }

    private static func compareDates(_ lhs: Date?, _ rhs: Date?, descending: Bool, ids: (String, String)) -> Bool {
        switch (lhs, rhs) {
        case let (left?, right?):
            if left != right { return descending ? left > right : left < right }
        case (_?, nil): return true
        case (nil, _?): return false
        case (nil, nil): break
        }
        return ids.0 < ids.1
    }

    private static func compareText(_ lhs: String, _ rhs: String, descending: Bool, ids: (String, String)) -> Bool {
        let left = libraryNormalizedKey(lhs)
        let right = libraryNormalizedKey(rhs)
        if left != right { return descending ? left > right : left < right }
        return ids.0 < ids.1
    }
}

private func libraryNormalizedKey(_ value: String) -> String {
    let decomposed = value.decomposedStringWithCompatibilityMapping
    let withoutMarks = decomposed.unicodeScalars.filter { !CharacterSet.nonBaseCharacters.contains($0) }
    return String(String.UnicodeScalarView(withoutMarks))
        .folding(options: [.caseInsensitive], locale: Locale(identifier: "en_US_POSIX"))
        .split(whereSeparator: { $0.isWhitespace })
        .joined(separator: " ")
}

struct ClubJoinFeedback: Equatable, Sendable {
    let clubID: String
    let token: UUID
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
    private enum ClubDetailRefreshResult: Sendable {
        case success(String, ClubSnapshot)
        case failed(String)
        /// The detail request was replaced by a newer mutation's forced refresh. This is
        /// local request supersession, not cancellation of the reconciliation task itself.
        case superseded(String)
        case cancelled(String)
    }

    private enum ClubListRefreshResult: Sendable {
        case success(ClubSummaryFetch)
        case failed
        case cancelled
    }

    private struct AcceptedClubOverlay {
        let summary: ClubSummary
        /// A clubs response that started before the acceptance cannot retire this
        /// overlay, even when that stale response happens to contain the club.
        let minimumReconcileGeneration: UInt64
    }

    private struct AuthoritativeClubOverlay {
        let club: APIClub
        let summary: ClubSummary
        /// A response already in flight when the returned Club was installed is stale,
        /// even when it happens to carry the same Club id.
        let minimumReconcileGeneration: UInt64
    }

    private struct PendingCompletionCorrection {
        let bookID: String
        let oldRecordID: String
        let deletionMutationID: String
        let replacementMutationID: String
        var deletionCompleted: Bool
    }

    var books: [LibraryBook] = []
    var clubs: [ClubSummary] = []
    private(set) var clubJoinFeedback: ClubJoinFeedback?
    var isLoading = false
    /// Set when a load fails, so the shelf can say so instead of looking empty.
    var loadFailed = false
    /// Set when an idempotency record is too old to replay. The shell presents a
    /// refresh action; a fresh user tap is required after the authoritative reload.
    var mutationReconciliationRequired = false
    /// Monotonic signal for Club detail surfaces. It advances after an accepted personal
    /// mutation has been applied locally and its targeted Club reconciliation has settled,
    /// including when a follow-up GET fails.
    private(set) var clubDataRevision: UInt64 = 0
    /// Clubs whose cached detail projections were considered by the last personal mutation.
    /// Views use this alongside `clubDataRevision` so an unrelated Club does not fan out a
    /// second detail or Shared Reading request.
    private(set) var clubDataRefreshClubIDs: Set<String> = []
    /// Cached detail refreshes that failed after a personal mutation. The mutation itself
    /// remains successful; callers can expose a later retry affordance if appropriate.
    private(set) var clubDataRefreshFailures: Set<String> = []

    /// Each affected Club keeps its own refresh revision. A single global revision is
    /// still useful as the observation trigger, but its accompanying Club-ID set can be
    /// coalesced away when two personal mutations settle before SwiftUI evaluates a
    /// view. The per-Club value lets that view tell whether its own projection changed.
    private var nextClubDataRefreshGeneration: UInt64 = 0
    private var clubDataRefreshGenerations: [String: UInt64] = [:]
    private var clubDataRefreshRevisions: [String: UInt64] = [:]
    private var clubDataRefreshFailureStates: [String: Bool] = [:]

    private let service: UserBookService?
    private let clubService: ClubService?
    private var hasLoaded = false
    /// A personal mutation can be accepted while the first shelf load is still in flight
    /// (for example, a book added from Search). The old load is generation-fenced; keep a
    /// one-shot request pending so the initial personal projection still reaches a terminal
    /// state instead of leaving `isInitialLoad` true forever.
    private var initialLoadRecoveryPending = false
    /// Held so two screens asking at once share one load instead of each starting their own.
    private var loadTask: Task<Void, Never>?
    /// Every full or club-only reload receives a monotonically increasing generation
    /// before its first suspension. The same generation fences the list, load phase,
    /// failure flag, loading flag, and detail snapshots. A response from an older
    /// request is never allowed to publish any part of its result.
    private var reloadGeneration: UInt64 = 0
    /// IDs removed by leave/delete. The value is the generation at which the removal
    /// happened; only a later, applicable list response that omits the ID may retire
    /// the tombstone. An explicit rejoin is the other permitted retirement path.
    private var clubRemovalTombstones: [String: UInt64] = [:]
    /// An accepted Club response is stronger than an eventually consistent list. Keep it
    /// until a later list response contains that same ID, then let the list projection win.
    private var acceptedClubOverlays: [String: AcceptedClubOverlay] = [:]
    /// Dictionary iteration is not an ordering contract. This keeps accepted overlays in
    /// the same newest-first order in which they were published.
    private var acceptedClubOverlayOrder: [String] = []
    /// Lifecycle/settings responses remain authoritative until a later Club snapshot
    /// agrees with their state, actions, and closure metadata.
    private var authoritativeClubOverlays: [String: AuthoritativeClubOverlay] = [:]
    private var authoritativeClubOverlayOrder: [String] = []
    /// Command-owned identifiers survive an ambiguous response for the lifetime of the
    /// store. A changed payload gets a different key; an explicit retry of the same
    /// payload reuses the original identifier.
    private var pendingMutationIDs: [String: String] = [:]
    private var pendingCompletionCorrections: [String: PendingCompletionCorrection] = [:]
    private let pendingMutationJournal: (any PendingMutationJournal)?
    private let pendingMutationAccountScope: PendingMutationAccountScope?
    private let initialAccountID: String?

    /// True until the first load lands. `isLoading` alone cannot drive a skeleton: `.task`
    /// runs *after* the first render, so a screen keyed on it paints one frame of "you have
    /// nothing yet" before the skeleton ever appears. A store built without a service —
    /// previews, sample data, tests — has nothing to wait for and is never in this state.
    var isInitialLoad: Bool {
        service != nil && !hasLoaded && (!loadFailed || isLoading)
    }

    init(
        service: UserBookService? = nil,
        clubService: ClubService? = nil,
        books: [LibraryBook] = [],
        clubs: [ClubSummary] = [],
        pendingMutationJournal: (any PendingMutationJournal)? = nil,
        accountID: String? = nil,
        pendingMutationAccountScope: PendingMutationAccountScope? = nil
    ) {
        self.service = service
        self.clubService = clubService
        self.books = books
        self.clubs = clubs
        self.pendingMutationJournal = pendingMutationJournal
        let normalizedAccountID = accountID?.trimmingCharacters(in: .whitespacesAndNewlines)
        self.initialAccountID = normalizedAccountID?.isEmpty == true ? nil : normalizedAccountID
        self.pendingMutationAccountScope = pendingMutationAccountScope ??
            ((pendingMutationJournal != nil || self.initialAccountID != nil)
                ? PendingMutationAccountScope(accountID: self.initialAccountID, journal: pendingMutationJournal)
                : nil)
    }

    // MARK: Reading the shelf

    /// The book Home offers to continue: the one most recently touched that is still
    /// open. If there is no active pass, a want-to-read book keeps the section useful
    /// instead of showing an empty state while the shelf already has a next book.
    var activeReading: LibraryBook? {
        homeReadings.first
    }

    /// The books Home pages through. Keep one live status group together so the counter
    /// describes one kind of current work: all `reading` records when present, otherwise
    /// all paused records, otherwise the existing single next-book fallback.
    var homeReadings: [LibraryBook] {
        let reading = books.filter { $0.status == .reading }
        if !reading.isEmpty { return reading }

        let paused = books.filter { $0.status == .paused }
        if !paused.isEmpty { return paused }

        return books.first(where: \.isWantToRead).map { [$0] } ?? []
    }

    /// The club whose book the reader is behind on, else the first one. Home shows one
    /// club, not a list — the list is the Clubs tab.
    var focusClub: ClubSummary? {
        homeClubs.first
    }

    /// Home keeps the currently behind Club first, then pages through every remaining
    /// Club in the server-provided order. The Clubs tab remains the full collection.
    var homeClubs: [ClubSummary] {
        guard let focus = clubs.first(where: { $0.reading?.isOnPace == false }) ?? clubs.first
        else { return [] }
        return [focus] + clubs.filter { $0.id != focus.id }
    }

    /// Reading now means the record says `reading`. It used to mean "started and not
    /// finished", which put a paused book and an abandoned one in the same list as the
    /// book the reader is actually holding — and the server now pauses records on its
    /// own, whenever a club reading starts on another book, so that list would fill up
    /// with books nobody had touched. An unknown status stays here rather than falling
    /// out of every filter but All: a status this build has never heard of is more
    /// likely to be a live one than a spent one.
    func entries(for filter: LibraryFilter) -> [LibraryBook] {
        entries(for: filter, query: LibraryQuery())
    }

    func entries(
        for filter: LibraryFilter,
        query: LibraryQuery,
        calendar: Calendar = .current
    ) -> [LibraryBook] {
        query.applying(to: books, filter: filter, calendar: calendar)
    }

    /// The first useful view of the library. Prefer live work, then want-to-read, paused,
    /// and finished records; an entirely empty shelf resolves to All so its whole-library
    /// empty state remains honest and does not imply an empty Reading filter.
    var preferredLibraryFilter: LibraryFilter {
        for candidate in [LibraryFilter.reading, .wantToRead, .paused, .finished, .all]
        where !entries(for: candidate).isEmpty {
            return candidate
        }
        return .all
    }

    func book(id: String) -> LibraryBook? {
        books.first { $0.id == id }
    }

    /// The Club connection shown on a personal book screen.
    ///
    /// A Club summary's focus reading is only one book, so it cannot be used as the
    /// eligibility test here. A pending ClubReading is also not a personal connection:
    /// it is the server-owned handoff waiting for `start_new` or `import_existing`.
    /// Only the summary's actual viewer-reading projection can put the Club tape on a
    /// personal book screen.
    func connectedClub(for entry: LibraryBook) -> ClubSummary? {
        for club in clubs {
            guard let connection = club.bookConnections.first(where: {
                $0.matches(entry.book)
            }) else {
                continue
            }

            if connection.hasViewerReading {
                return club
            }
        }

        return nil
    }

    /// Resolves the currently eligible ClubBooks for one catalogue edition. A
    /// list summary can tell us which Clubs contain the edition, but only the
    /// detail snapshot carries the concrete ClubBook ID and active/available
    /// states needed for an audience mutation.
    func annotationAudienceOptions(for book: APIBook) async -> [ClubBookAudienceOption] {
        guard let clubService else { return [] }

        var options: [ClubBookAudienceOption] = []
        for summary in clubs where !summary.isRestricted {
            guard summary.bookConnections.contains(where: { $0.matches(book) }) else {
                continue
            }

            guard let snapshot = try? await clubService.fetchSnapshot(for: summary.id),
                  snapshot.club.state == .open,
                  snapshot.club.viewerMembership?.state == "active",
                  let clubBook = snapshot.books.first(where: {
                      $0.book.id == book.id ||
                          ($0.book.source == book.source &&
                              $0.book.externalId?.isEmpty == false &&
                              $0.book.externalId == book.externalId)
                  }),
                  clubBook.typedState == .available else {
                continue
            }

            options.append(
                ClubBookAudienceOption(
                    clubID: summary.id,
                    clubName: summary.name,
                    clubBookID: clubBook.id,
                    bookID: clubBook.book.id
                )
            )
        }
        return options.sorted {
            $0.clubName.localizedCaseInsensitiveCompare($1.clubName) == .orderedAscending
        }
    }

    /// PageReaction composer eligibility keeps load failures distinct from a successful empty
    /// result. The legacy note picker intentionally fails closed to an array; reaction creation
    /// needs a retry affordance so it never hides Personalized after an unavailable Club request.
    func pageReactionAudienceOptions(for book: APIBook) async throws -> [ClubBookAudienceOption] {
        guard let clubService else { return [] }
        var options: [ClubBookAudienceOption] = []
        for summary in clubs where !summary.isRestricted {
            guard summary.bookConnections.contains(where: { $0.matches(book) }) else { continue }
            let snapshot = try await clubService.fetchSnapshot(for: summary.id)
            guard snapshot.club.state == .open,
                  snapshot.club.viewerMembership?.state == "active" else { continue }
            guard let clubBook = snapshot.books.first(where: {
                $0.book.id == book.id ||
                    ($0.book.source == book.source &&
                        $0.book.externalId?.isEmpty == false &&
                        $0.book.externalId == book.externalId)
            }), clubBook.typedState == .available else { continue }
            options.append(
                ClubBookAudienceOption(
                    clubID: summary.id,
                    clubName: summary.name,
                    clubBookID: clubBook.id,
                    bookID: clubBook.book.id
                )
            )
        }
        return options.sorted {
            $0.clubName.localizedCaseInsensitiveCompare($1.clubName) == .orderedAscending
        }
    }

    /// The latest personal-mutation refresh revision for one Club. Views retain the
    /// value they last applied so a later mutation cannot disappear inside one global
    /// observation update.
    func clubDataRefreshRevision(for clubID: String) -> UInt64 {
        clubDataRefreshRevisions[clubID] ?? 0
    }

    /// Whether the latest targeted Club detail refresh failed. The confirmed personal
    /// mutation and any previous valid Club snapshot remain usable in that case.
    func clubDataRefreshFailed(for clubID: String) -> Bool {
        clubDataRefreshFailureStates[clubID] ?? false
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

        let task = Task { _ = await self.reload() }
        loadTask = task
        await task.value
        loadTask = nil
    }

    @discardableResult
    func reload() async -> Bool {
        guard let service else { return false }
        let generation = beginReload()
        isLoading = true
        defer {
            // An older reload must not turn off the spinner for a newer reload that is
            // still in flight. The newest generation owns all terminal phase updates.
            if generation == reloadGeneration {
                isLoading = false
            }
        }

        // Start the three domains together, then observe each one independently. A bad
        // book/read response must not prevent a successful club response from becoming
        // visible, especially immediately after accepting an invitation.
        async let userBooks = service.listUserBooks()
        async let records = service.listReadingRecords()
        async let clubSummaries = clubService?.fetchClubSummaries()

        var loadedUserBooks: [APIUserBook]?
        var loadedRecords: [APIReadingRecord]?
        var loadedClubFetch: ClubSummaryFetch?
        var didFail = false
        var wasCancelled = false

        do {
            loadedUserBooks = try await userBooks
        } catch is CancellationError {
            wasCancelled = true
        } catch {
            didFail = true
        }

        do {
            loadedRecords = try await records
        } catch is CancellationError {
            wasCancelled = true
        } catch {
            didFail = true
        }

        do {
            loadedClubFetch = try await clubSummaries
        } catch is CancellationError {
            wasCancelled = true
        } catch {
            didFail = true
        }

        guard !wasCancelled, generation == reloadGeneration else { return false }

        if let loadedUserBooks, let loadedRecords {
            let summaries = loadedUserBooks.map { summary in
                var merged = summary
                if merged.annotations == nil,
                   let current = book(id: summary.id)?.userBook {
                    merged.notes = current.notes
                    merged.annotations = current.annotations
                }
                return merged
            }
            books = Self.join(userBooks: summaries, records: loadedRecords)
        }
        if let loadedClubFetch {
            applyClubSnapshot(
                loadedClubFetch.summaries,
                snapshots: loadedClubFetch.snapshots,
                generation: generation
            )
        }
        // These flags are terminal state for this reload, so they are published only
        // after the generation guard above. An old success/error cannot restore an old
        // phase while a newer request is in flight.
        loadFailed = didFail
        hasLoaded = hasLoaded || !didFail
        if !didFail {
            initialLoadRecoveryPending = false
        }
        return !didFail
    }

    /// Refreshes only the club domain. A failed reconciliation deliberately leaves the
    /// current list untouched: an accepted Club response is authoritative and must stay
    /// visible even when the follow-up list request cannot reach the server.
    @discardableResult
    func reloadClubs() async -> Bool {
        guard let clubService else { return false }
        let generation = beginReload()
        isLoading = true
        defer {
            if generation == reloadGeneration {
                isLoading = false
            }
        }

        do {
            let loaded = try await clubService.fetchClubSummaries()
            if generation == reloadGeneration {
                applyClubSnapshot(
                    loaded.summaries,
                    snapshots: loaded.snapshots,
                    generation: generation
                )
            }
            return true
        } catch is CancellationError {
            return false
        } catch {
            return false
        }
    }

    /// Reconciles expired mutation attempts against the complete authenticated projection.
    /// The journal entry is retired only after books, reading records, and Club summaries
    /// all refresh successfully. This leaves the original correction identity available
    /// until the server state has actually been observed.
    @discardableResult
    func reconcileExpiredMutations() async -> Bool {
        let accountID = activeAccountID
        guard let accountID, !accountID.isEmpty else { return false }
        guard await reload(), accountID == activeAccountID else { return false }
        let expired = pendingMutationJournal?.expiredIntents(accountID: accountID) ?? []
        let all = pendingMutationJournal?.allIntents(accountID: accountID) ?? []
        var retiredMutationIDs = Set<String>()
        // An ambiguous DELETE that is absent after the authoritative reload has no
        // destructive work left to replay. Preserve that phase boundary and renew only
        // the replacement on the next explicit Undo tap.
        let latestCorrections = Dictionary(grouping: all.filter {
            $0.operation == "reading.correction.start" && $0.payload != nil
        }, by: \PendingMutationRecovery.target).compactMap { $0.value.last }
        for replacement in latestCorrections {
            guard replacement.phase == .pending || replacement.phase == .retryable || replacement.phase == .expired,
                  let oldRecordID = replacement.payload,
                  let deletion = all.last(where: {
                      $0.operation == "reading.correction.delete" &&
                          $0.target == oldRecordID &&
                          $0.payload == replacement.target
                  }),
                  let book = book(id: replacement.target),
                  !book.history.contains(where: { $0.id == oldRecordID }),
                  book.record?.id != oldRecordID else { continue }
            pendingMutationJournal?.mark(
                mutationID: deletion.mutationID,
                intent: correctionDeletionIntent(bookID: replacement.target, oldRecordID: oldRecordID),
                accountID: accountID,
                phase: .completed
            )
            retiredMutationIDs.insert(deletion.mutationID)
            if let currentRecord = book.record,
               currentRecord.id != oldRecordID,
               currentRecord.status == .reading || currentRecord.status == .paused ||
                   currentRecord.status == .unknown {
                pendingMutationJournal?.mark(
                    mutationID: replacement.mutationID,
                    intent: correctionReplacementIntent(bookID: replacement.target, oldRecordID: oldRecordID),
                    accountID: accountID,
                    phase: .completed
                )
                retiredMutationIDs.insert(replacement.mutationID)
                pendingCompletionCorrections.removeValue(forKey: replacement.target)
            }
        }
        for recovery in expired {
            if recovery.operation == "reading.correction.delete",
               let bookID = recovery.payload,
               let book = book(id: bookID),
               !book.history.contains(where: { $0.id == recovery.target }),
               book.record?.id != recovery.target {
                continue
            }
            pendingMutationJournal?.retireExpired(
                intent: PendingMutationIntentDescriptor(
                    operation: recovery.operation,
                    target: recovery.target,
                    payload: recovery.payload
                ),
                accountID: accountID
            )
            retiredMutationIDs.insert(recovery.mutationID)
        }
        // Keep IDs for non-expired requests that may complete while reconciliation is
        // running. Removing the whole map would make their successful response unable to
        // mark the journal terminal, leaving a later intent attached to the old command.
        pendingMutationIDs = pendingMutationIDs.filter { _, mutationID in
            !retiredMutationIDs.contains(mutationID)
        }
        mutationReconciliationRequired = false
        return true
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
            .sorted { lhs, rhs in
                switch (lhs.lastActivity, rhs.lastActivity) {
                case let (left?, right?):
                    if left != right { return left > right }
                case (_?, nil): return true
                case (nil, _?): return false
                case (nil, nil): break
                }
                return lhs.id < rhs.id
            }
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
    func setPage(_ page: Int, readAt: PartialDate? = nil, for id: String) async throws -> LibraryBook? {
        guard let service, let entry = book(id: id) else { return nil }
        let record: APIReadingRecord
        var acceptedStartGeneration: UInt64? = nil
        if let existing = entry.record {
            record = existing
        } else {
            let startKey = "reading-start:\(id)"
            let started = try await service.startReading(
                userBookId: id,
                mutationID: try mutationID(for: startKey)
            )
            // Install the first phase immediately. If the progress request fails, the
            // next explicit retry has a concrete record and only replays that phase.
            acceptedStartGeneration = acceptPersonalMutationBoundary()
            _ = apply(record: started)
            completeMutation(startKey)
            record = started
        }
        // A different read date is a different command, so it must not replay the old id.
        let progressKey = "reading-progress:\(record.id):\(page)"
            + (readAt.map { ":\($0.wireValue):\($0.precision.rawValue)" } ?? "")
        let updated: APIReadingRecord
        do {
            updated = try await service.setPage(
                recordId: record.id,
                page: page,
                readAt: readAt,
                mutationID: try mutationID(for: progressKey)
            )
        } catch {
            // The start phase may already have been accepted. Reconcile that accepted
            // identity even when the follow-up page command fails, without converting
            // a successful personal mutation into an overall mutation failure.
            if let acceptedStartGeneration {
                await refreshClubProjectionsAfterLibraryMutation(
                    for: record.book,
                    generation: acceptedStartGeneration
                )
            }
            throw error
        }
        completeMutation(progressKey)
        let acceptedGeneration = acceptPersonalMutationBoundary()
        let applied = apply(record: updated)
        await refreshClubProjectionsAfterLibraryMutation(
            for: updated.book,
            generation: acceptedGeneration
        )
        return applied
    }

    @discardableResult
    func startReading(id: String) async throws -> LibraryBook? {
        guard let service, let entry = book(id: id) else { return nil }
        // If completion correction already deleted the old record, finish that exact
        // journaled replacement instead of creating an unrelated new reading pass.
        if hasPendingCompletionCorrection(for: id) {
            return try await correctMistakenCompletion(id: id)
        }
        if let record = entry.record {
            switch record.status {
            case .paused:
                let key = "reading-transition:\(record.id):resume"
                let updated = try await service.transition(
                    recordId: record.id,
                    to: .resume,
                    mutationID: try mutationID(for: key)
                )
                completeMutation(key)
                let acceptedGeneration = acceptPersonalMutationBoundary()
                let applied = apply(record: updated)
                await refreshClubProjectionsAfterLibraryMutation(
                    for: updated.book,
                    generation: acceptedGeneration
                )
                return applied
            case .reading:
                return entry
            case .completed, .abandoned, .unknown:
                break
            }
        }
        // Completed and abandoned records are final. Starting again creates a new pass,
        // preserving the spent record as history instead of sending an invalid transition.
        let key = "reading-start:\(id):\(entry.record?.id ?? "new")"
        let started = try await service.startReading(
            userBookId: id,
            mutationID: try mutationID(for: key)
        )
        completeMutation(key)
        let acceptedGeneration = acceptPersonalMutationBoundary()
        let applied = apply(record: started)
        await refreshClubProjectionsAfterLibraryMutation(
            for: started.book,
            generation: acceptedGeneration
        )
        return applied
    }

    /// Corrects an accidental completion without turning it into reading history.
    ///
    /// Completed records are final in the API, so this cannot use `reset`. Delete runs
    /// first: if it is rejected, the completed reading stays untouched. Once deletion
    /// lands, the local current record is cleared before opening its page-zero replacement
    /// so a failed second request cannot make a retry delete an older, legitimate pass.
    @discardableResult
    func correctMistakenCompletion(id: String) async throws -> LibraryBook? {
        guard let service else { return nil }
        // Recover the journaled correction by book and original record before looking at
        // today's current record. A reload can promote an older legitimate completion;
        // that record must never become the target of the resumed undo.
        if let pending = pendingCompletionCorrections[id], pending.deletionCompleted {
            let accountID = activeAccountID
            let intent = correctionReplacementIntent(bookID: id, oldRecordID: pending.oldRecordID)
            if pendingMutationJournal?.isExpired(intent: intent, accountID: accountID ?? "") == true {
                mutationReconciliationRequired = true
                throw PendingMutationExpiredError(operation: intent.operation, target: intent.target)
            }
            let replacementMutationID = try mutationID(for: intent)
            let started = try await service.startReading(
                userBookId: id,
                mutationID: replacementMutationID
            )
            guard accountID == activeAccountID else { return nil }
            markMutation(
                replacementMutationID,
                intent: intent,
                accountID: accountID,
                phase: .completed
            )
            pendingCompletionCorrections.removeValue(forKey: id)
            let acceptedGeneration = acceptPersonalMutationBoundary()
            let applied = apply(record: started)
            await refreshClubProjectionsAfterLibraryMutation(
                for: started.book,
                generation: acceptedGeneration
            )
            return applied
        }
        if let recovered = recoverableCompletionCorrection(for: id) {
            var correction = recovered.correction
            let deletionIntent = correctionDeletionIntent(bookID: id, oldRecordID: correction.oldRecordID)
            if !correction.deletionCompleted {
                let deletionMutationID = try mutationID(for: deletionIntent)
                try await service.deleteReadingRecord(
                    recordID: correction.oldRecordID,
                    mutationID: deletionMutationID
                )
                guard recovered.accountID == activeAccountID else { return nil }
                let acceptedGeneration = acceptPersonalMutationBoundary()
                correction.deletionCompleted = true
                markMutation(
                    deletionMutationID,
                    intent: deletionIntent,
                    accountID: recovered.accountID,
                    phase: .completed
                )
                if let index = books.firstIndex(where: { $0.id == id }) {
                    books[index].history.removeAll { $0.id == correction.oldRecordID }
                    if books[index].record?.id == correction.oldRecordID {
                        books[index].record = nil
                    }
                }
                if let book = books.first(where: { $0.id == id })?.book {
                    await refreshClubProjectionsAfterLibraryMutation(
                        for: book,
                        generation: acceptedGeneration
                    )
                }
            }
            let replacementIntent = correctionReplacementIntent(bookID: id, oldRecordID: correction.oldRecordID)
            let replacementMutationID = try mutationID(for: replacementIntent)
            let started = try await service.startReading(
                userBookId: id,
                mutationID: replacementMutationID
            )
            guard recovered.accountID == activeAccountID else { return nil }
            markMutation(
                replacementMutationID,
                intent: replacementIntent,
                accountID: recovered.accountID,
                phase: .completed
            )
            pendingCompletionCorrections.removeValue(forKey: id)
            let acceptedGeneration = acceptPersonalMutationBoundary()
            let applied = apply(record: started)
            await refreshClubProjectionsAfterLibraryMutation(
                for: started.book,
                generation: acceptedGeneration
            )
            return applied
        }
        if let accountID = activeAccountID,
           pendingMutationJournal?.expiredIntents(accountID: accountID).contains(where: {
               ($0.operation == "reading.correction.start" && $0.target == id) ||
                   ($0.operation == "reading.correction.delete" && $0.payload == id)
           }) == true {
            mutationReconciliationRequired = true
            throw PendingMutationExpiredError(operation: "reading.correction", target: id)
        }
        guard let entry = book(id: id), let record = entry.record else { return nil }
        guard record.status == .completed else { return entry }

        let accountID = activeAccountID
        let deletionIntent = correctionDeletionIntent(bookID: id, oldRecordID: record.id)
        let replacementIntent = correctionReplacementIntent(bookID: id, oldRecordID: record.id)
        if pendingMutationJournal?.isExpired(intent: deletionIntent, accountID: accountID ?? "") == true {
            mutationReconciliationRequired = true
            throw PendingMutationExpiredError(operation: deletionIntent.operation, target: deletionIntent.target)
        }
        if pendingMutationJournal?.isExpired(intent: replacementIntent, accountID: accountID ?? "") == true {
            mutationReconciliationRequired = true
            throw PendingMutationExpiredError(operation: replacementIntent.operation, target: replacementIntent.target)
        }
        let deletionState = pendingMutationJournal?.latest(
            for: deletionIntent,
            accountID: accountID ?? ""
        )
        let replacementState = pendingMutationJournal?.latest(
            for: replacementIntent,
            accountID: accountID ?? ""
        )
        var pending = pendingCompletionCorrections[id] ?? PendingCompletionCorrection(
            bookID: id,
            oldRecordID: record.id,
            deletionMutationID: deletionState?.mutationID ?? UUID().uuidString,
            replacementMutationID: replacementState?.phase == .pending || replacementState?.phase == .retryable
                ? replacementState?.mutationID ?? UUID().uuidString
                : UUID().uuidString,
            deletionCompleted: deletionState?.phase == .completed
        )
        pendingCompletionCorrections[id] = pending

        // Record both phases before the first request so a process death between
        // DELETE and POST can resume the replacement with its original ID.
        savePendingMutation(
            pending.replacementMutationID,
            intent: replacementIntent,
            accountID: accountID
        )
        if !pending.deletionCompleted {
            savePendingMutation(
                pending.deletionMutationID,
                intent: deletionIntent,
                accountID: accountID
            )
            try await service.deleteReadingRecord(
                recordID: pending.oldRecordID,
                mutationID: pending.deletionMutationID
            )
            guard accountID == activeAccountID else { return nil }
            let acceptedGeneration = acceptPersonalMutationBoundary()
            pending.deletionCompleted = true
            pendingCompletionCorrections[id] = pending
            markMutation(
                pending.deletionMutationID,
                intent: deletionIntent,
                accountID: accountID,
                phase: .completed
            )

            // Re-find by the stable book/record identity after the await. A reload may
            // have reordered the shelf while DELETE was in flight.
            if let index = books.firstIndex(where: { $0.id == pending.bookID }) {
                books[index].history.removeAll { $0.id == pending.oldRecordID }
                if books[index].record?.id == pending.oldRecordID {
                    books[index].record = nil
                }
            }
            if let book = books.first(where: { $0.id == pending.bookID })?.book {
                await refreshClubProjectionsAfterLibraryMutation(
                    for: book,
                    generation: acceptedGeneration
                )
            }
        }

        let started = try await service.startReading(
            userBookId: id,
            mutationID: pending.replacementMutationID
        )
        guard accountID == activeAccountID else { return nil }
        markMutation(
            pending.replacementMutationID,
            intent: replacementIntent,
            accountID: accountID,
            phase: .completed
        )
        pendingCompletionCorrections.removeValue(forKey: id)
        let acceptedGeneration = acceptPersonalMutationBoundary()
        let applied = apply(record: started)
        await refreshClubProjectionsAfterLibraryMutation(
            for: started.book,
            generation: acceptedGeneration
        )
        return applied
    }

    @discardableResult
    func transition(id: String, to transition: ReadingTransition) async throws -> LibraryBook? {
        guard let service, let record = book(id: id)?.record else { return nil }
        let key = "reading-transition:\(record.id):\(transition.rawValue)"
        let updated = try await service.transition(
            recordId: record.id,
            to: transition,
            mutationID: try mutationID(for: key)
        )
        completeMutation(key)
        let acceptedGeneration = acceptPersonalMutationBoundary()
        let applied = apply(
            record: updated,
            removingRecordID: transition == .reset ? record.id : nil
        )
        await refreshClubProjectionsAfterLibraryMutation(
            for: updated.book,
            generation: acceptedGeneration
        )
        return applied
    }

    @discardableResult
    func createClub(
        name: String,
        description: String?,
        image: String? = nil,
        readingMode: ClubReadingMode = .freeChoice,
        sharedReadingDurationDays: Int? = nil,
        lateJoinPolicy: ClubLateJoinPolicy? = nil,
        allowsReadingImport: Bool? = nil
    ) async throws -> ClubSummary? {
        guard let clubService else { return nil }
        let club = try await clubService.createClub(
            name: name,
            description: description,
            image: image,
            readingMode: readingMode,
            sharedReadingDurationDays: sharedReadingDurationDays,
            lateJoinPolicy: lateJoinPolicy,
            allowsReadingImport: allowsReadingImport
        )
        let summary = ClubSummary(apiClub: club, memberCount: 1, reading: nil)
        clubs.removeAll { $0.id == summary.id }
        clubs.insert(summary, at: 0)
        return summary
    }

    @discardableResult
    func acceptClubInvitation(
        token: String,
        clientMutationID: String? = nil
    ) async throws -> APIClub {
        guard let clubService else { throw ClubServiceError.unavailable }
        let club = try await clubService.acceptInvitation(
            token: token,
            clientMutationID: clientMutationID
        )
        // Transport is deliberately pure with respect to the store. The invitation gate
        // must first prove that this response still belongs to the current intent before
        // publishing it locally.
        return club
    }

    /// Publishes the Club returned by an accepted invitation before any follow-up GET.
    /// List-only fields are preserved when this is a replay of an already visible Club;
    /// a new membership starts with the one member we know exists (the accepting user).
    func upsertAcceptedClub(_ club: APIClub) {
        // A successful explicit rejoin is the one response that is allowed to retire a
        // removal tombstone immediately. Old list responses remain fenced by the
        // accepted overlay until a later generation reconciles them.
        clubRemovalTombstones.removeValue(forKey: club.id)
        clubService?.allowSnapshot(for: club.id)
        clubJoinFeedback = ClubJoinFeedback(clubID: club.id, token: UUID())
        let existing = clubs.first { $0.id == club.id }
        let summary = ClubSummary(
            apiClub: club,
            memberCount: existing?.memberCount ?? 1,
            reading: existing?.reading,
            bookCount: existing?.bookCount ?? 0,
            bookConnections: existing?.bookConnections ?? []
        )

        acceptedClubOverlays[club.id] = AcceptedClubOverlay(
            summary: summary,
            // The next list generation is the first response allowed to retire this
            // acceptance. Any request already in flight began before the acceptance.
            minimumReconcileGeneration: reloadGeneration &+ 1
        )
        acceptedClubOverlayOrder.removeAll { $0 == club.id }
        acceptedClubOverlayOrder.insert(club.id, at: 0)

        if let index = clubs.firstIndex(where: { $0.id == club.id }) {
            clubs[index] = summary
        } else {
            clubs.insert(summary, at: 0)
        }
    }

    /// The Clubs tab card shows the active-member count of the cached roster; a member
    /// action elsewhere changes it without a list reload.
    func updateClubMemberCount(id: String, count: Int) {
        guard let index = clubs.firstIndex(where: { $0.id == id }) else { return }
        clubs[index] = clubs[index].withMemberCount(count)
    }

    func consumeClubJoinFeedback(_ feedback: ClubJoinFeedback) {
        guard clubJoinFeedback == feedback else { return }
        clubJoinFeedback = nil
    }

    /// Applies an authoritative Club response from a nested management screen to the
    /// detail/list projection that is already on screen. The invitation coordinator uses
    /// this callback after a state conflict so a closed Club cannot leave the detail screen
    /// advertising the old open capabilities.
    func updateClubProjection(_ club: APIClub) {
        clubService?.applyUpdatedClub(club)
        let existing = clubs.first { $0.id == club.id }
        let summary = ClubSummary(
            apiClub: club,
            memberCount: existing?.memberCount ?? 0,
            reading: existing?.reading,
            bookCount: existing?.bookCount ?? 0,
            bookConnections: existing?.bookConnections ?? []
        )
        if let index = clubs.firstIndex(where: { $0.id == club.id }) {
            clubs[index] = summary
        }

        authoritativeClubOverlays[club.id] = AuthoritativeClubOverlay(
            club: club,
            summary: summary,
            minimumReconcileGeneration: reloadGeneration &+ 1
        )
        authoritativeClubOverlayOrder.removeAll { $0 == club.id }
        authoritativeClubOverlayOrder.insert(club.id, at: 0)

    }

    /// Applies a mutation response to both the list and the service cache. The current
    /// detail content remains in place until its coordinated refresh completes.
    func applyUpdatedClub(_ club: APIClub) {
        updateClubProjection(club)
    }

    func removeClub(id: String) {
        let removalGeneration = beginReload()
        clubRemovalTombstones[id] = removalGeneration
        // Any reload that was in flight now belongs to an older generation and can no
        // longer publish a terminal loading state. The removal itself is the terminal
        // state for the invalidated request.
        isLoading = false
        acceptedClubOverlays.removeValue(forKey: id)
        acceptedClubOverlayOrder.removeAll { $0 == id }
        authoritativeClubOverlays.removeValue(forKey: id)
        authoritativeClubOverlayOrder.removeAll { $0 == id }
        clubs.removeAll { $0.id == id }
        clubService?.forgetSnapshot(for: id)
    }

    private func beginReload() -> UInt64 {
        reloadGeneration &+= 1
        return reloadGeneration
    }

    /// Reserves one token for a reconciliation's affected Clubs. A newer mutation that
    /// touches the same Club replaces the token; an older helper can still finish its
    /// transport work, but it cannot overwrite the newer Club's signal or failure state.
    private func beginClubDataRefresh(for clubIDs: [String]) -> UInt64? {
        guard !clubIDs.isEmpty else { return nil }
        nextClubDataRefreshGeneration &+= 1
        let generation = nextClubDataRefreshGeneration
        for clubID in clubIDs {
            clubDataRefreshGenerations[clubID] = generation
        }
        return generation
    }

    /// Publishes the global trigger and the latest per-Club state. The old sets remain
    /// available for diagnostics and existing callers, while views use the per-Club
    /// revision so an unrelated or coalesced mutation cannot hide this one.
    private func publishClubDataRefresh(
        clubIDs: Set<String>,
        failedClubIDs: Set<String>,
        generation: UInt64?
    ) {
        var publishedClubIDs = Set<String>()
        var publishedFailures = Set<String>()

        for clubID in clubIDs {
            if let generation,
               clubDataRefreshGenerations[clubID] != generation {
                continue
            }

            clubDataRefreshRevisions[clubID, default: 0] &+= 1
            clubDataRefreshFailureStates[clubID] = failedClubIDs.contains(clubID)
            publishedClubIDs.insert(clubID)
            if failedClubIDs.contains(clubID) {
                publishedFailures.insert(clubID)
            }
        }

        // A stale helper must not clear the diagnostic signal published by a newer
        // helper. An empty current set still intentionally clears it for a mutation
        // that had no cached detail projections to signal.
        if generation == nil || clubIDs.isEmpty || !publishedClubIDs.isEmpty {
            clubDataRefreshClubIDs = publishedClubIDs
            clubDataRefreshFailures = publishedFailures
        }
        clubDataRevision &+= 1
    }

    /// Publishes one successful club-list response. A response from an older request is
    /// ignored entirely, so it cannot erase a newer list or an accepted overlay.
    private func applyClubSnapshot(
        _ fetched: [ClubSummary],
        snapshots: [String: ClubSnapshot] = [:],
        generation: UInt64
    ) {
        guard generation == reloadGeneration else { return }

        var summaries: [ClubSummary] = []
        var seenIDs = Set<String>()
        for summary in fetched where seenIDs.insert(summary.id).inserted {
            // A removed club stays absent even when the first eventually-consistent
            // response after removal still contains it. The tombstone is retired only
            // by a later response that confirms absence, not by this filtered result.
            if clubRemovalTombstones[summary.id] != nil { continue }
            summaries.append(summary)
        }

        let fetchedIDs = Set(fetched.map(\.id))
        let retiredTombstoneIDs = clubRemovalTombstones.compactMap { id, removalGeneration in
            if generation > removalGeneration, !fetchedIDs.contains(id) {
                // This response was initiated after the removal and confirms that the
                // server no longer returns the club. It is now safe to forget the tombstone.
                return id
            }
            return nil
        }
        for id in retiredTombstoneIDs {
            clubRemovalTombstones.removeValue(forKey: id)
        }

        var overlaysMissingFromFetch: [ClubSummary] = []
        let overlayIDs = acceptedClubOverlayOrder
        for id in overlayIDs {
            guard let overlay = acceptedClubOverlays[id] else { continue }

            if let index = summaries.firstIndex(where: { $0.id == id }) {
                if generation >= overlay.minimumReconcileGeneration {
                    // This is a later, applicable response. The server projection now
                    // contains the accepted club, so the local overlay can retire.
                    acceptedClubOverlays.removeValue(forKey: id)
                    acceptedClubOverlayOrder.removeAll { $0 == id }
                } else {
                    // The response began before acceptance. It cannot be trusted to
                    // replace the authoritative acceptance, even though it contains X.
                    summaries[index] = overlay.summary
                }
            } else {
                // Eventual consistency: retain X exactly once while the list catches up.
                overlaysMissingFromFetch.append(overlay.summary)
            }
        }

        var lifecycleOverlaysMissingFromFetch: [ClubSummary] = []
        var lifecycleOverlayIDsToKeep = Set<String>()
        let lifecycleOverlayIDs = authoritativeClubOverlayOrder
        for id in lifecycleOverlayIDs {
            guard let overlay = authoritativeClubOverlays[id] else { continue }

            let fetchedSnapshot = snapshots[id]
            let hasConverged = generation >= overlay.minimumReconcileGeneration
                && fetchedSnapshot.map { snapshotMatchesOverlay($0.club, overlay.club) } == true

            if hasConverged {
                authoritativeClubOverlays.removeValue(forKey: id)
                authoritativeClubOverlayOrder.removeAll { $0 == id }
                continue
            }

            lifecycleOverlayIDsToKeep.insert(id)
            if let index = summaries.firstIndex(where: { $0.id == id }) {
                summaries[index] = overlay.summary
            } else {
                lifecycleOverlaysMissingFromFetch.append(overlay.summary)
            }
        }

        // Accepted overlays are newest-first and remain at the front when the list does
        // not contain them yet. Fetched summaries retain their server ordering.
        clubs = lifecycleOverlaysMissingFromFetch + overlaysMissingFromFetch + summaries
        // This is deliberately after the generation and tombstone checks. An old list
        // cannot repopulate ClubService's detail cache after leave/delete.
        let snapshotsToStore = snapshots.filter { id, _ in
            !lifecycleOverlayIDsToKeep.contains(id)
        }
        clubService?.storeSnapshots(snapshotsToStore)
    }

    private func snapshotMatchesOverlay(_ fetched: APIClub, _ overlay: APIClub) -> Bool {
        fetched.state == overlay.state
            && Set(fetched.availableActions) == Set(overlay.availableActions)
            && fetched.closedAt == overlay.closedAt
    }

    @discardableResult
    func setRating(_ rating: Double?, for id: String) async throws -> LibraryBook? {
        guard let service else { return nil }
        let key = "user-book-rating:\(id):\(rating.map { String($0) } ?? "nil")"
        let updated = try await service.updateRating(
            userBookId: id,
            rating: rating,
            mutationID: try mutationID(for: key)
        )
        completeMutation(key)
        let acceptedGeneration = acceptPersonalMutationBoundary()
        let applied = apply(userBook: updated)
        await refreshClubProjectionsAfterLibraryMutation(
            for: updated.book,
            generation: acceptedGeneration
        )
        return applied
    }

    @discardableResult
    func addNote(
        _ text: String,
        kind: UserBookAnnotationKind = .note,
        for id: String,
        audience: UserBookAnnotationAudience = .allClubs,
        sharedWithCommunity: Bool = false
    ) async throws -> LibraryBook? {
        guard let current = book(id: id), current.userBook.annotations != nil, let service else {
            throw BookNoteDeletionError.unavailable
        }
        let trimmed = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty, audience.isValid else { throw BookNoteDeletionError.unavailable }
        if kind == .review, current.reviewAnnotation != nil {
            throw BookNoteDeletionError.reviewAlreadyExists
        }
        // A private note is never shared; the flag is dropped rather than sent and rejected.
        let shares = sharedWithCommunity && audience.visibility != .private
        let key = "user-book-annotation-create:\(id):\(audience.mutationKey):\(shares):\(kind.rawValue):\(trimmed)"
        let annotation: APIUserBookAnnotation
        do {
            annotation = try await service.createAnnotation(
                userBookId: id,
                kind: kind,
                text: trimmed,
                mutationID: try mutationID(for: key),
                audience: audience,
                sharedWithCommunity: shares ? true : nil
            )
        } catch {
            settleFailedMutation(key, error: error)
            throw error
        }
        completeMutation(key)
        let acceptedGeneration = acceptPersonalMutationBoundary()
        let applied = apply(annotation: annotation, for: id)
        if let applied {
            await refreshClubProjectionsAfterLibraryMutation(for: applied.book, generation: acceptedGeneration)
        }
        return applied
    }

    /// Replaces one saved annotation's text. The kind never changes, so the limit is the
    /// annotation's own: 200 for a note, 2,000 for a review.
    @discardableResult
    func updateAnnotationText(
        _ text: String,
        annotationID: String,
        for id: String
    ) async throws -> LibraryBook? {
        guard let current = book(id: id),
              let annotation = current.noteAnnotations.first(where: { $0.annotationId == annotationID }),
              let service else {
            throw BookNoteDeletionError.unavailable
        }
        let trimmed = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty, trimmed.unicodeScalars.count <= annotation.kind.characterLimit else {
            throw BookNoteDeletionError.unavailable
        }
        let key = "user-book-annotation-update:\(id):\(annotationID):text:\(trimmed)"
        let updated: APIUserBookAnnotation
        do {
            updated = try await service.updateAnnotation(
                userBookId: id,
                annotationID: annotationID,
                text: .value(trimmed),
                mutationID: try mutationID(for: key)
            )
        } catch {
            settleFailedMutation(key, error: error)
            throw error
        }
        completeMutation(key)
        let acceptedGeneration = acceptPersonalMutationBoundary()
        let applied = apply(annotation: updated, for: id)
        if let applied {
            await refreshClubProjectionsAfterLibraryMutation(for: applied.book, generation: acceptedGeneration)
        }
        return applied
    }

    /// Loads the complete UserBook-owned PageReaction feed. It is independent of legacy
    /// annotations and reading passes.
    @discardableResult
    func listPageReactions(for id: String) async throws -> [APIPageReaction] {
        guard let service else { throw BookNoteDeletionError.unavailable }
        return try await service.listUserBookReactions(userBookId: id)
    }

    /// Creates one owned PageReaction. The mutation key includes every submitted field so a
    /// retry can reuse the same UUID and an edited draft receives a fresh identity.
    @discardableResult
    func addPageReaction(
        content: PageReactionContent,
        page: Int,
        pageEnd: Int? = nil,
        visibility: PageReactionVisibility,
        clubBookIDs: [String] = [],
        for id: String
    ) async throws -> APIPageReaction {
        guard let service else { throw BookNoteDeletionError.unavailable }
        let key = "user-book-page-reaction-create:\(id):\(page):\(pageEnd.map(String.init) ?? ""):\(visibility.rawValue):\(clubBookIDs.sorted().joined(separator: ",")):\(pageReactionFingerprint(content))"
        let mutationID = try mutationID(for: key)
        do {
            let reaction = try await service.createUserBookPageReaction(
                userBookId: id,
                page: page,
                pageEnd: pageEnd,
                content: content,
                visibility: visibility,
                clubBookIDs: clubBookIDs,
                mutationID: mutationID
            )
            completeMutation(key)
            return reaction
        } catch {
            settleFailedMutation(key, error: error)
            throw error
        }
    }

    @discardableResult
    func addClubPageReaction(
        content: PageReactionContent,
        page: Int,
        pageEnd: Int? = nil,
        visibility: PageReactionVisibility,
        clubBookIDs: [String] = [],
        clubID: String,
        clubBookID: String
    ) async throws -> APIPageReaction {
        guard let clubService else { throw BookNoteDeletionError.unavailable }
        let key = "club-page-reaction-create:\(clubID):\(clubBookID):\(page):\(pageEnd.map(String.init) ?? ""):\(visibility.rawValue):\(clubBookIDs.sorted().joined(separator: ",")):\(pageReactionFingerprint(content))"
        let mutationID = try mutationID(for: key)
        do {
            let reaction = try await clubService.createClubBookPageReaction(
                clubID: clubID,
                clubBookID: clubBookID,
                page: page,
                pageEnd: pageEnd,
                content: content,
                visibility: visibility,
                clubBookIDs: clubBookIDs,
                mutationID: mutationID
            )
            completeMutation(key)
            return reaction
        } catch {
            settleFailedMutation(key, error: error)
            throw error
        }
    }

    /// Updates a Club-scoped PageReaction while retaining the same durable mutation
    /// identity semantics as owner mutations. This is used for the viewer's own Club
    /// row when they hide it from the current Club.
    @discardableResult
    func updateClubPageReaction(
        _ reaction: APIPageReaction,
        content: PageReactionContent? = nil,
        visibility: PageReactionVisibility? = nil,
        clubBookIDs: [String]? = nil,
        clubID: String,
        clubBookID: String
    ) async throws -> APIPageReaction {
        guard let clubService else { throw BookNoteDeletionError.unavailable }
        let key = "club-page-reaction-update:\(clubID):\(clubBookID):\(reaction.reactionId):\(pageReactionFingerprint(content)):\(visibility?.rawValue ?? ""):\(clubBookIDs?.sorted().joined(separator: ",") ?? "")"
        let mutationID = try mutationID(for: key)
        do {
            let updated = try await clubService.updateClubBookPageReaction(
                clubID: clubID,
                clubBookID: clubBookID,
                page: reaction.bookPage,
                reactionID: reaction.reactionId,
                content: content,
                visibility: visibility,
                clubBookIDs: clubBookIDs,
                mutationID: mutationID
            )
            completeMutation(key)
            return updated
        } catch {
            settleFailedMutation(key, error: error)
            throw error
        }
    }

    @discardableResult
    func updatePageReaction(
        _ reaction: APIPageReaction,
        content: PageReactionContent? = nil,
        visibility: PageReactionVisibility? = nil,
        clubBookIDs: [String]? = nil,
        for id: String
    ) async throws -> APIPageReaction {
        guard let service else { throw BookNoteDeletionError.unavailable }
        let key = "user-book-page-reaction-update:\(id):\(reaction.reactionId):\(pageReactionFingerprint(content)):\(visibility?.rawValue ?? ""):\(clubBookIDs?.sorted().joined(separator: ",") ?? "")"
        let mutationID = try mutationID(for: key)
        do {
            let updated = try await service.updateUserBookPageReaction(
                userBookId: id,
                page: reaction.bookPage,
                reactionID: reaction.reactionId,
                content: content,
                visibility: visibility,
                clubBookIDs: clubBookIDs,
                mutationID: mutationID
            )
            completeMutation(key)
            return updated
        } catch {
            settleFailedMutation(key, error: error)
            throw error
        }
    }

    func deletePageReaction(_ reaction: APIPageReaction, for id: String) async throws {
        guard let service else { throw BookNoteDeletionError.unavailable }
        let key = "user-book-page-reaction-delete:\(id):\(reaction.reactionId)"
        let mutationID = try mutationID(for: key)
        do {
            try await service.deleteUserBookPageReaction(
                userBookId: id,
                page: reaction.bookPage,
                reactionID: reaction.reactionId,
                mutationID: mutationID
            )
            completeMutation(key)
        } catch {
            settleFailedMutation(key, error: error)
            throw error
        }
    }

    /// A PageReaction media request is authenticated and starts at the immutable range start.
    func pageReactionMedia(_ reaction: APIPageReaction, for id: String) async throws -> APIResponse<Data> {
        guard let service else { throw BookNoteDeletionError.unavailable }
        return try await service.getUserBookPageReactionMedia(
            userBookId: id,
            page: reaction.bookPage,
            reactionID: reaction.reactionId
        )
    }

    @discardableResult
    func addReaction(
        _ reaction: ReactionKind,
        page: Int? = nil,
        readingRecordID: String? = nil,
        commentary: String? = nil,
        audience: UserBookAnnotationAudience = .private,
        for id: String
    ) async throws -> LibraryBook? {
        guard let current = book(id: id),
              current.userBook.annotations != nil,
              let service,
              audience.isValid else {
            throw BookNoteDeletionError.unavailable
        }

        switch reaction {
        case .unknown:
            throw BookNoteDeletionError.unavailable
        case .excited, .moved, .surprised, .confused, .sad:
            break
        }

        let selectedRecord: APIReadingRecord?
        if let page {
            guard page >= 0, let readingRecordID else {
                throw BookNoteDeletionError.unavailable
            }
            selectedRecord = ([current.record] + current.history)
                .compactMap { $0 }
                .first { $0.id == readingRecordID }
            guard let selectedRecord, page <= selectedRecord.pageCount else {
                throw BookNoteDeletionError.unavailable
            }
        } else {
            selectedRecord = nil
        }

        let normalizedCommentary = commentary?.trimmingCharacters(in: .whitespacesAndNewlines)
        let trimmedCommentary: String?
        if let normalizedCommentary, !normalizedCommentary.isEmpty {
            trimmedCommentary = normalizedCommentary
        } else {
            trimmedCommentary = nil
        }
        let pageKey = page.map(String.init) ?? "whole"
        let recordKey = readingRecordID ?? ""
        let commentaryKey = trimmedCommentary ?? ""
        let key = "user-book-annotation-create:\(id):\(audience.mutationKey)|reaction:\(reaction.rawValue)|page:\(pageKey)|record:\(recordKey)|commentary:\(commentaryKey)"
        let mutationID = try mutationID(for: key)
        let annotation: APIUserBookAnnotation
        do {
            annotation = try await service.createReaction(
                userBookId: id,
                reaction: reaction.rawValue,
                page: page,
                readingRecordID: selectedRecord?.id,
                commentary: trimmedCommentary,
                audience: audience,
                mutationID: mutationID
            )
        } catch {
            settleFailedMutation(key, error: error)
            throw error
        }
        completeMutation(key)
        let acceptedGeneration = acceptPersonalMutationBoundary()
        let applied = apply(annotation: annotation, for: id)
        if let applied {
            await refreshClubProjectionsAfterLibraryMutation(for: applied.book, generation: acceptedGeneration)
        }
        return applied
    }

    /// Replaces one saved note's audience without changing its text. The server
    /// revalidates every selected ClubBook at mutation time, so a stale picker
    /// cannot grant access to a Club the reader can no longer write to.
    @discardableResult
    func updateNoteAudience(
        _ audience: UserBookAnnotationAudience,
        sharedWithCommunity: Bool? = nil,
        annotationID: String,
        for id: String
    ) async throws -> LibraryBook? {
        guard audience.isValid,
              let current = book(id: id),
              current.noteAnnotations.contains(where: { $0.annotationId == annotationID }),
              let service else {
            throw BookNoteDeletionError.unavailable
        }
        // Audience and the anonymous flag travel in one PATCH so a failure cannot leave the
        // privacy choice half applied.
        let sharedKey = sharedWithCommunity.map { ":community:\($0)" } ?? ""
        let key = "user-book-annotation-update:\(id):\(annotationID):\(audience.mutationKey)\(sharedKey)"
        let mutationID = try mutationID(for: key)
        let updated: APIUserBookAnnotation
        do {
            updated = try await service.updateAnnotation(
                userBookId: id,
                annotationID: annotationID,
                text: .omit,
                reaction: .omit,
                mutationID: mutationID,
                audience: audience,
                sharedWithCommunity: sharedWithCommunity
            )
        } catch {
            settleFailedMutation(key, error: error)
            throw error
        }
        completeMutation(key)
        let acceptedGeneration = acceptPersonalMutationBoundary()
        let applied = apply(annotation: updated, for: id)
        if let applied {
            await refreshClubProjectionsAfterLibraryMutation(for: applied.book, generation: acceptedGeneration)
        }
        return applied
    }

    /// Turns "Share with community" on or off for one saved note. Only PATCHes the flag, so
    /// text and audience are untouched. The accepted response replaces the snapshot, which
    /// is what keeps every screen showing the same state.
    @discardableResult
    func setNoteSharedWithCommunity(
        _ shared: Bool,
        annotationID: String,
        for id: String
    ) async throws -> LibraryBook? {
        guard let current = book(id: id),
              let annotation = current.noteAnnotations.first(where: { $0.annotationId == annotationID }),
              annotation.canShareWithCommunity || !shared,
              let service else {
            throw BookNoteDeletionError.unavailable
        }
        let key = "user-book-annotation-share:\(id):\(annotationID):\(shared)"
        let mutationID = try mutationID(for: key)
        let updated: APIUserBookAnnotation
        do {
            updated = try await service.updateAnnotation(
                userBookId: id,
                annotationID: annotationID,
                text: .omit,
                reaction: .omit,
                mutationID: mutationID,
                sharedWithCommunity: shared
            )
        } catch {
            settleFailedMutation(key, error: error)
            throw error
        }
        completeMutation(key)
        let acceptedGeneration = acceptPersonalMutationBoundary()
        let applied = apply(annotation: updated, for: id)
        if let applied {
            await refreshClubProjectionsAfterLibraryMutation(for: applied.book, generation: acceptedGeneration)
        }
        return applied
    }

    /// Removes only an annotation's reaction. Commentary is part of the same
    /// audience-scoped annotation and must survive a reaction deletion, so a
    /// reaction-bearing note is PATCHed with `reaction: null`; reaction-only
    /// annotations can be removed by their stable annotation ID.
    @discardableResult
    func deleteReaction(annotationID: String, for id: String) async throws -> LibraryBook? {
        guard let current = book(id: id),
              let annotation = current.noteAnnotations.first(where: { $0.annotationId == annotationID }),
              let service else {
            throw BookNoteDeletionError.unavailable
        }

        let applied: LibraryBook?
        if let text = annotation.text,
           !text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
            let key = "user-book-annotation-update:\(id):reaction:\(annotationID)"
            let mutationID = try mutationID(for: key)
            let updated: APIUserBookAnnotation
            do {
                updated = try await service.updateAnnotation(
                    userBookId: id,
                    annotationID: annotationID,
                    reaction: .null,
                    mutationID: mutationID
                )
            } catch {
                settleFailedMutation(key, error: error)
                throw error
            }
            completeMutation(key)
            let acceptedGeneration = acceptPersonalMutationBoundary()
            applied = apply(annotation: updated, for: id)
            if let applied {
                await refreshClubProjectionsAfterLibraryMutation(
                    for: applied.book,
                    generation: acceptedGeneration
                )
            }
        } else {
            let key = "user-book-annotation-delete:\(id):\(annotationID)"
            let mutationID = try mutationID(for: key)
            do {
                try await service.deleteAnnotation(
                    userBookId: id,
                    annotationID: annotationID,
                    mutationID: mutationID
                )
            } catch {
                settleFailedMutation(key, error: error)
                throw error
            }
            completeMutation(key)
            let acceptedGeneration = acceptPersonalMutationBoundary()
            applied = apply(
                annotations: current.noteAnnotations.filter { $0.annotationId != annotationID },
                for: id
            )
            if let applied {
                await refreshClubProjectionsAfterLibraryMutation(
                    for: applied.book,
                    generation: acceptedGeneration
                )
            }
        }
        return applied
    }

    /// Computes and applies the contract-safe audience for hiding one annotation
    /// from a ClubBook. The all-clubs audience is converted to explicit selected
    /// Clubs because the API cannot represent "all except this Club". Unknown or
    /// incomplete audiences fail closed rather than guessing.
    @discardableResult
    func hideReactionFromClub(
        annotationID: String,
        clubBookID: String,
        for id: String
    ) async throws -> LibraryBook? {
        guard let current = book(id: id),
              let annotation = current.noteAnnotations.first(where: { $0.annotationId == annotationID }) else {
            throw BookNoteDeletionError.unavailable
        }

        let audience: UserBookAnnotationAudience
        switch annotation.audience.visibility {
        case .club:
            guard annotation.audience.clubBookIDs.contains(clubBookID) else {
                throw BookNoteDeletionError.unavailable
            }
            let remaining = annotation.audience.clubBookIDs.filter { $0 != clubBookID }
            audience = remaining.isEmpty ? .private : .selectedClubs(remaining)
        case .allClubs:
            let options = await annotationAudienceOptions(for: current.book)
            let eligibleIDs = Set(options.map(\.clubBookID))
            guard eligibleIDs.contains(clubBookID) else {
                throw BookNoteDeletionError.unavailable
            }
            let remaining = eligibleIDs.subtracting([clubBookID]).sorted()
            audience = remaining.isEmpty ? .private : .selectedClubs(remaining)
        case .private, .unknown:
            throw BookNoteDeletionError.unavailable
        }

        return try await updateNoteAudience(audience, annotationID: annotationID, for: id)
    }

    /// Compatibility entry point for callers that still provide the visible note array.
    /// New writes create one audience-scoped annotation; a whole-array replacement is never
    /// sent because the annotation API requires stable IDs.
    @discardableResult
    func setNotes(_ notes: [String], for id: String) async throws -> LibraryBook? {
        guard let current = book(id: id), current.notesLoaded else {
            throw BookNoteDeletionError.unavailable
        }
        if notes == current.notes { return current }
        guard notes.count == current.notes.count + 1,
              notes.dropLast() == current.notes else {
            throw BookNoteDeletionError.unavailable
        }
        return try await addNote(notes.last ?? "", for: id)
    }

    func progressHistory(
        recordID: String,
        order: ProgressHistorySort,
        page: Int
    ) async throws -> APIProgressHistory {
        guard let service else { return APIProgressHistory(progressEntries: [], hasMoreProgress: false) }
        return try await service.progressHistory(recordID: recordID, order: order, page: page)
    }

    func loadBookDetails(id: String) async throws {
        guard let snapshot = book(id: id)?.userBook,
              let service else { return }
        let annotations = try await service.listAnnotations(userBookId: id)
        // A concurrent edit or refreshed summary owns the newer projection.
        guard book(id: id)?.userBook.annotations == snapshot.annotations else { return }
        apply(annotations: annotations, for: id)
    }

    func deleteNote(_ deletion: BookNoteDeletion, for id: String) async throws {
        guard let current = book(id: id),
              let annotationID = deletion.annotationID,
              let service else {
            throw BookNoteDeletionError.notesChanged
        }
        // Reviews are not in the notes array, so the note-index check only guards notes.
        let isReview = current.reviewAnnotation?.annotationId == annotationID
        guard isReview || deletion.remainingNotes(in: current.notes) != nil else {
            throw BookNoteDeletionError.notesChanged
        }
        let key = "user-book-annotation-delete:\(id):\(annotationID)"
        try await service.deleteAnnotation(
            userBookId: id,
            annotationID: annotationID,
            mutationID: try mutationID(for: key)
        )
        completeMutation(key)
        let acceptedGeneration = acceptPersonalMutationBoundary()
        let annotations = book(id: id)?.noteAnnotations.filter { $0.annotationId != annotationID } ?? []
        let applied = apply(annotations: annotations, for: id)
        if let applied {
            await refreshClubProjectionsAfterLibraryMutation(for: applied.book, generation: acceptedGeneration)
        }
    }

    func remove(id: String) async throws {
        guard let service else { return }
        let removedBook = book(id: id)?.book
        let key = "user-book-delete:\(id)"
        try await service.removeFromLibrary(userBookId: id, mutationID: try mutationID(for: key))
        completeMutation(key)
        let acceptedGeneration = acceptPersonalMutationBoundary()
        books.removeAll { $0.id == id }
        if let removedBook {
            await refreshClubProjectionsAfterLibraryMutation(
                for: removedBook,
                generation: acceptedGeneration
            )
        }
    }

    func deleteReadingRecord(recordID: String) async throws {
        guard let service else { return }
        guard let index = books.firstIndex(where: { entry in
            entry.record?.id == recordID || entry.history.contains { $0.id == recordID }
        }) else {
            return
        }

        let bookID = books[index].id
        let removedBook = books[index].book
        let key = "reading-delete:\(recordID)"
        try await service.deleteReadingRecord(
            recordID: recordID,
            mutationID: try mutationID(for: key)
        )
        completeMutation(key)
        let acceptedGeneration = acceptPersonalMutationBoundary()

        guard let currentIndex = books.firstIndex(where: { $0.id == bookID }) else { return }
        books[currentIndex].history.removeAll { $0.id == recordID }

        if books[currentIndex].record?.id == recordID {
            books[currentIndex].record = books[currentIndex].history.max {
                (APITimestamp.parse($0.updatedAt) ?? .distantPast)
                    < (APITimestamp.parse($1.updatedAt) ?? .distantPast)
            }
        }
        await refreshClubProjectionsAfterLibraryMutation(
            for: removedBook,
            generation: acceptedGeneration
        )
    }

    /// Confirms a Club-imported completion and installs the server's returned record
    /// across the current shelf and history projection. The intent key keeps the same
    /// mutation ID alive through a transport retry.
    func confirmImportedReadingRecord(recordID: String) async throws {
        guard let service else { return }
        guard let entry = books.first(where: { book in
            book.record?.id == recordID || book.history.contains { $0.id == recordID }
        }) else {
            return
        }

        let key = "reading-confirm-import:\(recordID)"
        let updated = try await service.confirmImportedReadingRecord(
            recordID: recordID,
            mutationID: try mutationID(for: key)
        )
        completeMutation(key)
        let acceptedGeneration = acceptPersonalMutationBoundary()
        _ = apply(record: updated)
        await refreshClubProjectionsAfterLibraryMutation(
            for: entry.book,
            generation: acceptedGeneration
        )
    }

    private func correctionDeletionIntent(
        bookID: String,
        oldRecordID: String
    ) -> PendingMutationIntentDescriptor {
        PendingMutationIntentDescriptor(
            operation: "reading.correction.delete",
            target: oldRecordID,
            payload: bookID
        )
    }

    private func correctionReplacementIntent(
        bookID: String,
        oldRecordID: String
    ) -> PendingMutationIntentDescriptor {
        PendingMutationIntentDescriptor(
            operation: "reading.correction.start",
            target: bookID,
            payload: oldRecordID
        )
    }

    private func recoverableCompletionCorrection(
        for bookID: String
    ) -> (
        correction: PendingCompletionCorrection,
        accountID: String
    )? {
        guard let accountID = activeAccountID else { return nil }
        guard let replacement = pendingMutationJournal?.allIntents(accountID: accountID)
            .last(where: {
                $0.operation == "reading.correction.start" &&
                    $0.target == bookID &&
                    $0.payload != nil
            }),
            replacement.phase == .pending || replacement.phase == .retryable || replacement.phase == .expired,
            let oldRecordID = replacement.payload else {
            return nil
        }
        let deletionIntent = correctionDeletionIntent(bookID: bookID, oldRecordID: oldRecordID)
        guard let deletion = pendingMutationJournal?.latest(for: deletionIntent, accountID: accountID),
              deletion.phase == .pending || deletion.phase == .retryable ||
                  deletion.phase == .completed || deletion.phase == .expired else {
            return nil
        }
        return (
            PendingCompletionCorrection(
                bookID: bookID,
                oldRecordID: oldRecordID,
                deletionMutationID: deletion.mutationID,
                replacementMutationID: replacement.mutationID,
                deletionCompleted: deletion.phase == .completed
            ),
            accountID
        )
    }

    private func savePendingMutation(
        _ mutationID: String,
        intent: PendingMutationIntentDescriptor,
        accountID: String?
    ) {
        pendingMutationJournal?.save(
            mutationID: mutationID,
            intent: intent,
            accountID: accountID ?? "",
            createdAt: Date()
        )
    }

    private func markMutation(
        _ mutationID: String,
        intent: PendingMutationIntentDescriptor,
        accountID: String?,
        phase: PendingMutationPhase
    ) {
        pendingMutationJournal?.mark(
            mutationID: mutationID,
            intent: intent,
            accountID: accountID ?? "",
            phase: phase
        )
    }

    private func mutationID(for key: String) throws -> String {
        let intent = PendingMutationIntentDescriptor.library(key: key)
        if let intent,
           pendingMutationJournal?.isExpired(intent: intent, accountID: activeAccountID ?? "") == true {
            mutationReconciliationRequired = true
            throw PendingMutationExpiredError(operation: intent.operation, target: intent.target)
        }
        if let existing = pendingMutationIDs[key] { return existing }
        let created = intent.flatMap {
            pendingMutationJournal?.mutationID(for: $0, accountID: activeAccountID ?? "")
        } ?? UUID().uuidString
        pendingMutationIDs[key] = created
        if let intent {
            pendingMutationJournal?.save(
                mutationID: created,
                intent: intent,
                accountID: activeAccountID ?? "",
                createdAt: Date()
            )
        }
        return created
    }

    private func mutationID(for intent: PendingMutationIntentDescriptor) throws -> String {
        guard intent.classification == .safe else { return UUID().uuidString }
        let accountID = activeAccountID ?? ""
        if pendingMutationJournal?.isExpired(intent: intent, accountID: accountID) == true {
            mutationReconciliationRequired = true
            throw PendingMutationExpiredError(operation: intent.operation, target: intent.target)
        }
        let key = "descriptor:\(intent.operation):\(intent.target):\(intent.payload ?? "")"
        if let existing = pendingMutationIDs[key] { return existing }
        let created = pendingMutationJournal?.mutationID(for: intent, accountID: accountID) ?? UUID().uuidString
        pendingMutationIDs[key] = created
        pendingMutationJournal?.save(
            mutationID: created,
            intent: intent,
            accountID: accountID,
            createdAt: Date()
        )
        return created
    }

    private func completeMutation(_ key: String) {
        let mutationID = pendingMutationIDs.removeValue(forKey: key)
        guard let intent = PendingMutationIntentDescriptor.library(key: key), let mutationID else { return }
        markMutation(mutationID, intent: intent, accountID: activeAccountID, phase: .completed)
    }

    /// A response-less transport failure has no authoritative outcome, so the same
    /// idempotency key remains available for an explicit retry. HTTP, decoding,
    /// validation, and other deterministic failures abandon the key immediately; a
    /// subsequent tap must get a fresh identifier.
    private func settleFailedMutation(_ key: String, error: Error) {
        guard let mutationID = pendingMutationIDs[key],
              let intent = PendingMutationIntentDescriptor.library(key: key) else {
            return
        }
        let retryable = isAmbiguousMutationError(error)
        markMutation(
            mutationID,
            intent: intent,
            accountID: activeAccountID,
            phase: retryable ? .retryable : .abandoned
        )
        if !retryable {
            pendingMutationIDs.removeValue(forKey: key)
        }
    }

    private func isAmbiguousMutationError(_ error: Error) -> Bool {
        if error is URLError { return true }
        if case APIClientError.transport = error { return true }
        return false
    }

    /// A successful personal response becomes the new local authority before any GET is
    /// started. This fences a reload that began before the mutation, and stops its stale
    /// terminal state from leaving the shelf's loading indicator stuck on.
    private func acceptPersonalMutationBoundary() -> UInt64 {
        if !hasLoaded && isLoading {
            initialLoadRecoveryPending = true
            loadTask?.cancel()
        }
        let generation = beginReload()
        isLoading = false
        return generation
    }

    /// Reissues only the personal collection after a mutation interrupted the first
    /// full load. Clubs were already reconciled by the caller, so fetching their list a
    /// second time here would add latency and could replace a stronger Club response with
    /// an eventually consistent one. The new generation fences any older collection load.
    private func recoverInitialPersonalCollectionIfNeeded() async {
        guard initialLoadRecoveryPending,
              !hasLoaded,
              let service,
              !Task.isCancelled else {
            return
        }

        initialLoadRecoveryPending = false
        let generation = beginReload()
        isLoading = true
        defer {
            if generation == reloadGeneration {
                isLoading = false
            }
        }

        async let userBooks = service.listUserBooks()
        async let records = service.listReadingRecords()

        var loadedUserBooks: [APIUserBook]?
        var loadedRecords: [APIReadingRecord]?
        var didFail = false
        var wasCancelled = false

        do {
            loadedUserBooks = try await userBooks
        } catch is CancellationError {
            wasCancelled = true
        } catch {
            didFail = true
        }

        do {
            loadedRecords = try await records
        } catch is CancellationError {
            wasCancelled = true
        } catch {
            didFail = true
        }

        guard !wasCancelled, generation == reloadGeneration else { return }

        if let loadedUserBooks, let loadedRecords {
            let summaries = loadedUserBooks.map { summary in
                var merged = summary
                if merged.annotations == nil,
                   let current = book(id: summary.id)?.userBook {
                    merged.notes = current.notes
                    merged.annotations = current.annotations
                }
                return merged
            }
            books = Self.join(userBooks: summaries, records: loadedRecords)
        }
        loadFailed = didFail
        hasLoaded = hasLoaded || !didFail
    }

    /// Personal mutations are accepted before this reconciliation starts. Refresh the
    /// list projection for Home/Clubs and force a new detail request for every loaded Club
    /// snapshot containing the same catalogue book. Reconciliation failures stay separate
    /// from the mutation result: the confirmed personal response remains visible and the
    /// previous valid Club snapshot remains in the service cache.
    private func refreshClubProjectionsAfterLibraryMutation(
        for book: APIBook,
        generation: UInt64
    ) async {
        guard let clubService else {
            guard !Task.isCancelled else { return }
            publishClubDataRefresh(
                clubIDs: [],
                failedClubIDs: [],
                generation: nil
            )
            await recoverInitialPersonalCollectionIfNeeded()
            return
        }

        let accountID = activeAccountID
        guard !Task.isCancelled else { return }

        // Capture the affected set before any request can replace or invalidate a cached
        // snapshot. Uncached Clubs still receive the list summary refresh below.
        let loadedSnapshotIDs = clubService.loadedSnapshotIDs(matching: book)
        let clubRefreshGeneration = beginClubDataRefresh(for: loadedSnapshotIDs)
        var refreshedSnapshots: [String: ClubSnapshot] = [:]
        var failedSnapshotIDs = Set<String>()

        // Start the list request with the cached detail requests. A failed Club should not
        // prevent the other cached Clubs, or the list summary, from reconciling, and a slow
        // Club must not add its latency to every other Club in the affected set.
        async let loadedListResult: ClubListRefreshResult = {
            guard !Task.isCancelled else {
                return .cancelled
            }
            do {
                return .success(try await clubService.fetchClubSummaries())
            } catch is CancellationError {
                return .cancelled
            } catch {
                return .failed
            }
        }()

        let detailResults = await withTaskGroup(of: ClubDetailRefreshResult.self) { group in
            for clubID in loadedSnapshotIDs {
                group.addTask {
                    await self.refreshClubSnapshot(
                        for: clubID,
                        accountID: accountID,
                        using: clubService
                    )
                }
            }

            var results: [ClubDetailRefreshResult] = []
            for await result in group {
                results.append(result)
            }
            return results
        }

        let loadedList = await loadedListResult
        guard accountID == activeAccountID, !Task.isCancelled else {
            return
        }

        if case .cancelled = loadedList {
            // Do not turn cancellation of the list request into a partial success. The
            // accepted personal response is already installed locally; the next explicit
            // refresh can retry the Club projection in the current session.
            await recoverInitialPersonalCollectionIfNeeded()
            return
        }

        if detailResults.contains(where: {
            if case .cancelled = $0 { return true }
            return false
        }) {
            // Cancellation is a session or task boundary, not a failed GET. Stop here so
            // a canceled request from the previous session cannot trigger another list
            // request or turn its cached data into a visible refresh failure.
            await recoverInitialPersonalCollectionIfNeeded()
            return
        }

        for result in detailResults {
            switch result {
            case let .success(clubID, snapshot):
                refreshedSnapshots[clubID] = snapshot
            case let .failed(clubID):
                failedSnapshotIDs.insert(clubID)
            case .superseded, .cancelled:
                break
            }
        }

        // Keep list publication generation-fenced. Detail requests store their complete
        // snapshots in ClubService, so a later unrelated reload may still consume the
        // current cache through the signal below without allowing an old list response to
        // replace a newer Club collection.
        if generation == reloadGeneration {
            if case let .success(loadedList) = loadedList {
                applyClubSnapshot(
                    loadedList.summaries,
                    snapshots: loadedList.snapshots,
                    generation: generation
                )
            }

            // Apply the bounded list first, then let successful complete snapshots replace
            // their summaries. This preserves detail-derived tracked pages if list and
            // detail responses cross or the list is eventually consistent.
            for snapshot in refreshedSnapshots.values {
                guard clubRemovalTombstones[snapshot.club.id] == nil,
                      let index = clubs.firstIndex(where: { $0.id == snapshot.club.id }) else {
                    continue
                }
                clubs[index] = snapshot.summary
            }
        }

        // An unrelated reload can make this helper's generation old after its detail GETs
        // have already settled. Publish the current, still-live cache anyway so an open
        // detail view cannot miss an accepted personal mutation. The list remains fenced
        // above, and removed Clubs are filtered out of the signal.
        let signalClubIDs = loadedSnapshotIDs.filter {
            clubRemovalTombstones[$0] == nil && clubService.snapshot(for: $0) != nil
        }
        publishClubDataRefresh(
            clubIDs: Set(signalClubIDs),
            failedClubIDs: failedSnapshotIDs,
            generation: clubRefreshGeneration
        )
        await recoverInitialPersonalCollectionIfNeeded()
    }

    /// Performs one detail reconciliation on the store's actor. Keeping this hop in a
    /// named method avoids an inline `@MainActor` task-group closure that the Swift 6
    /// region-based isolation checker cannot analyze.
    private func refreshClubSnapshot(
        for clubID: String,
        accountID: String?,
        using clubService: ClubService
    ) async -> ClubDetailRefreshResult {
        guard !Task.isCancelled, accountID == activeAccountID else {
            return .cancelled(clubID)
        }
        do {
            guard let refreshed = try await clubService.refreshSnapshot(
                for: clubID,
                force: true
            ) else {
                return .failed(clubID)
            }
            guard !Task.isCancelled, accountID == activeAccountID else {
                return .cancelled(clubID)
            }
            return .success(clubID, refreshed)
        } catch is CancellationError {
            // `refreshSnapshot(force:)` can cancel this child because a newer personal
            // mutation installed a replacement request for the same Club. Let that newer
            // child own the result; only cancellation of this reconciliation task or a
            // session change should stop the helper as a whole.
            if Task.isCancelled || accountID != activeAccountID {
                return .cancelled(clubID)
            }
            return .superseded(clubID)
        } catch {
            return .failed(clubID)
        }
    }

    func clearPendingMutationJournal() {
        pendingMutationIDs.removeAll()
        pendingCompletionCorrections.removeAll()
        pendingMutationJournal?.clear(accountID: activeAccountID ?? "")
    }

    /// Rebinds all in-memory mutation state at the same boundary as the protected journal.
    /// The account scope clears the previous account's persisted entries; this map must also
    /// be cleared so an old response-less request cannot reuse its id for the next account.
    func bindPendingMutationAccount(_ accountID: String?) {
        pendingMutationAccountScope?.bind(accountID)
        pendingMutationIDs.removeAll()
        pendingCompletionCorrections.removeAll()
    }

    func recoverablePendingMutations() -> [PendingMutationRecovery] {
        pendingMutationJournal?.recoverableIntents(accountID: activeAccountID ?? "") ?? []
    }

    /// Keeps Undo reachable after a restart or after DELETE cleared the current record.
    func hasPendingCompletionCorrection(for bookID: String) -> Bool {
        if pendingCompletionCorrections[bookID] != nil { return true }
        return recoverableCompletionCorrection(for: bookID) != nil
    }

    private var activeAccountID: String? {
        pendingMutationAccountScope?.accountID ?? initialAccountID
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
        var accepted = userBook
        if accepted.annotations == nil {
            accepted.annotations = books[index].userBook.annotations
        }
        if accepted.notes == nil {
            accepted.notes = books[index].userBook.notes
        }
        books[index].userBook = accepted
        return books[index]
    }

    @discardableResult
    private func apply(annotations: [APIUserBookAnnotation], for id: String) -> LibraryBook? {
        guard let index = books.firstIndex(where: { $0.id == id }) else { return nil }
        books[index].userBook.annotations = annotations
        books[index].userBook.notes = annotations.filter { $0.kind == .note }.compactMap(\.text)
        return books[index]
    }

    @discardableResult
    private func apply(annotation: APIUserBookAnnotation, for id: String) -> LibraryBook? {
        guard let current = book(id: id) else { return nil }
        var annotations = current.noteAnnotations
        annotations.removeAll { $0.annotationId == annotation.annotationId }
        annotations.append(annotation)
        annotations.sort { $0.createdAt > $1.createdAt }
        return apply(annotations: annotations, for: id)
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
