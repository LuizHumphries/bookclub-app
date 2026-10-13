import Foundation
import Observation

// MARK: - Transport

enum BookDescriptionFormatter {
    /// Google Books descriptions are plain text for some records and HTML fragments
    /// for others. Convert both to the same readable copy before SwiftUI sees them.
    static func plainText(from rawValue: String?) -> String? {
        guard let rawValue else { return nil }
        let trimmed = rawValue.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return nil }

        let decoded: String
        if let data = trimmed.data(using: .utf8),
           let attributed = try? NSAttributedString(
               data: data,
               options: [
                   .documentType: NSAttributedString.DocumentType.html,
                   .characterEncoding: String.Encoding.utf8.rawValue
               ],
               documentAttributes: nil
           ) {
            decoded = attributed.string
        } else {
            decoded = trimmed.replacingOccurrences(
                of: "<[^>]*>",
                with: "",
                options: .regularExpression
            )
        }

        let paragraphs = decoded
            .replacingOccurrences(of: "\u{00A0}", with: " ")
            .components(separatedBy: .newlines)
            .map { paragraph in
                paragraph
                    .replacingOccurrences(
                        of: "[\\t ]+",
                        with: " ",
                        options: .regularExpression
                    )
                    .trimmingCharacters(in: .whitespacesAndNewlines)
            }
            .filter { !$0.isEmpty }

        let result = paragraphs.joined(separator: "\n\n")
        return result.isEmpty ? nil : result
    }
}

/// One row of `GET /v1/books/search`. The endpoint answers with local catalogue rows and
/// Google Books rows in the same list, told apart by `source`.
///
/// Only the fields the screen draws are decoded; the response carries ISBNs, categories
/// and a description that nothing on this screen shows yet.
struct BookSearchItem: Identifiable, Equatable, Sendable, Decodable {
    /// Present only for rows the API already stores. Google Books rows arrive with
    /// `externalId` and no `id`, so identity falls back to that.
    let bookID: String?
    let source: Source
    let externalId: String?
    let title: String
    let subtitle: String?
    let authors: [String]
    let pageCount: Int?
    let publisher: String
    let coverImageUrl: String?
    let averageRating: Rating?
    let ratingsCount: Int?
    let description: String?
    let publishedDate: String?
    let mainCategory: String?
    let categories: [String]
    let language: String?
    let isbn10: String?
    let isbn13: String?
    /// Bookclub readers' own rating. Absent when nobody has rated the book; the API never
    /// sends a zero-voter value, so presence alone decides whether the element is drawn.
    var communityRating: CommunityRating?
    /// Whether the API already stores this row. Older payloads omit it, which reads as
    /// "unknown", not "stored": community notes are only offered when it is true.
    let existsLocally: Bool?

    enum Source: Equatable, Decodable, Sendable {
        case googleBooks
        case manual
        case unknown(String)

        var rawValue: String {
            switch self {
            case .googleBooks: "google_books"
            case .manual: "manual"
            case let .unknown(value): value
            }
        }

        init(from decoder: any Decoder) throws {
            let rawValue = try decoder.singleValueContainer().decode(String.self)
            switch rawValue {
            case "google_books": self = .googleBooks
            case "manual": self = .manual
            default: self = .unknown(rawValue)
            }
        }
    }

    var id: String { bookID ?? externalId ?? title }

    var readableDescription: String? {
        BookDescriptionFormatter.plainText(from: description)
    }

    var authorLine: String {
        authors.isEmpty ? publisher : authors.joined(separator: ", ")
    }

    func matchesAuthor(_ author: String) -> Bool {
        let expected = Self.normalizedAuthor(author)
        guard !expected.isEmpty else { return false }
        return authors.contains { Self.normalizedAuthor($0) == expected }
    }

    var publishedYear: String? {
        guard let publishedDate, publishedDate.count >= 4 else { return nil }
        return String(publishedDate.prefix(4))
    }

    var isbnLine: String? {
        let values = [isbn13, isbn10].compactMap { $0 }.filter { !$0.isEmpty }
        return values.isEmpty ? nil : values.joined(separator: " / ")
    }

    /// Google serves cover art over http on some rows, which App Transport Security
    /// drops. Upgrading the scheme is the difference between art and a typeset fallback.
    var coverURL: URL? {
        guard let coverImageUrl, !coverImageUrl.isEmpty else { return nil }
        if coverImageUrl.hasPrefix("http://") {
            return URL(string: "https://" + coverImageUrl.dropFirst("http://".count))
        }
        return URL(string: coverImageUrl)
    }

    /// `POST /v1/user-books` only accepts a Google Books id. A manual row — one someone
    /// typed into the catalogue by hand — cannot be added through it.
    var isAddable: Bool {
        source == .googleBooks && !(externalId ?? "").isEmpty
    }

    private static func normalizedAuthor(_ author: String) -> String {
        author
            .folding(
                options: [.caseInsensitive, .diacriticInsensitive],
                locale: Locale(identifier: "en_US_POSIX")
            )
            .unicodeScalars
            .filter(CharacterSet.alphanumerics.contains)
            .map(String.init)
            .joined()
    }

    /// The API sends this as a number for its own rows and as a string for Google's.
    struct Rating: Hashable, Sendable, Decodable {
        let value: Double

        init(from decoder: any Decoder) throws {
            let container = try decoder.singleValueContainer()
            if let number = try? container.decode(Double.self) {
                value = number
            } else if let text = try? container.decode(String.self), let parsed = Double(text) {
                value = parsed
            } else {
                throw DecodingError.typeMismatch(
                    Double.self,
                    .init(codingPath: decoder.codingPath, debugDescription: "Rating was neither number nor numeric string")
                )
            }
        }
    }

    private enum CodingKeys: String, CodingKey {
        case bookID = "id"
        case source
        case externalId
        case title
        case subtitle
        case authors
        case pageCount
        case publisher
        case coverImageUrl
        case averageRating
        case ratingsCount
        case description
        case publishedDate
        case mainCategory
        case categories
        case language
        case isbn10
        case isbn13
        case communityRating
        case existsLocally
    }

    init(from decoder: any Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        bookID = try container.decodeIfPresent(String.self, forKey: .bookID)
        source = try container.decode(Source.self, forKey: .source)
        externalId = try container.decodeIfPresent(String.self, forKey: .externalId)
        title = try container.decode(String.self, forKey: .title)
        subtitle = try container.decodeIfPresent(String.self, forKey: .subtitle)
        authors = try container.decodeIfPresent([String].self, forKey: .authors) ?? []
        pageCount = try container.decodeIfPresent(Int.self, forKey: .pageCount)
        publisher = try container.decodeIfPresent(String.self, forKey: .publisher) ?? ""
        coverImageUrl = try container.decodeIfPresent(String.self, forKey: .coverImageUrl)
        averageRating = try container.decodeIfPresent(Rating.self, forKey: .averageRating)
        ratingsCount = try container.decodeIfPresent(Int.self, forKey: .ratingsCount)
        description = try container.decodeIfPresent(String.self, forKey: .description)
        publishedDate = try container.decodeIfPresent(String.self, forKey: .publishedDate)
        mainCategory = try container.decodeIfPresent(String.self, forKey: .mainCategory)
        categories = try container.decodeIfPresent([String].self, forKey: .categories) ?? []
        language = try container.decodeIfPresent(String.self, forKey: .language)
        isbn10 = try container.decodeIfPresent(String.self, forKey: .isbn10)
        isbn13 = try container.decodeIfPresent(String.self, forKey: .isbn13)
        communityRating = try container.decodeIfPresent(CommunityRating.self, forKey: .communityRating)
        existsLocally = try container.decodeIfPresent(Bool.self, forKey: .existsLocally)
    }

    /// Same row with another community rating, used when a fresher read of the book
    /// supersedes what a cached search page said.
    func replacingCommunityRating(_ rating: CommunityRating?) -> BookSearchItem {
        var copy = self
        copy.communityRating = rating
        return copy
    }
}

/// `{ average, count }` from the API: the mean of Bookclub readers' ratings (0 to 5, half
/// steps) and how many readers gave one. `count` is at least 1 whenever this exists.
struct CommunityRating: Equatable, Hashable, Sendable, Decodable {
    let average: Double
    let count: Int

    init(average: Double, count: Int) {
        self.average = average
        self.count = count
    }

    init(from decoder: any Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        let average = try container.decode(Double.self, forKey: .average)
        let count = try container.decode(Int.self, forKey: .count)
        guard (0...5).contains(average), count >= 1 else {
            throw DecodingError.dataCorrupted(
                .init(codingPath: decoder.codingPath, debugDescription: "Community rating out of range")
            )
        }
        self.average = average
        self.count = count
    }

    private enum CodingKeys: String, CodingKey { case average, count }
}

// MARK: - Community notes

/// One anonymous note on a book. There is deliberately no author, avatar or club here:
/// the API does not send them and the screen must not invent them. `text` is nil when the
/// note is restricted, which the screen shows as a neutral placeholder.
struct CommunityNote: Equatable, Identifiable, Sendable, Decodable {
    let noteID: String
    let text: String?
    let restricted: Bool
    let createdAt: String
    let updatedAt: String
    /// Notes and reviews share one list, newest first; the kind only drives a label.
    let kind: UserBookAnnotationKind

    var id: String { noteID }

    init(
        noteID: String,
        text: String?,
        restricted: Bool,
        createdAt: String,
        updatedAt: String,
        kind: UserBookAnnotationKind = .note
    ) {
        self.noteID = noteID
        self.text = text
        self.restricted = restricted
        self.createdAt = createdAt
        self.updatedAt = updatedAt
        self.kind = kind
    }

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        noteID = try c.decode(String.self, forKey: .noteID)
        text = try c.decodeIfPresent(String.self, forKey: .text)
        restricted = try c.decode(Bool.self, forKey: .restricted)
        createdAt = try c.decode(String.self, forKey: .createdAt)
        updatedAt = try c.decode(String.self, forKey: .updatedAt)
        kind = try c.decodeIfPresent(UserBookAnnotationKind.self, forKey: .kind) ?? .note
    }

    private enum CodingKeys: String, CodingKey {
        case noteID = "noteId", text, restricted, createdAt, updatedAt, kind
    }
}

struct CommunityNotesPage: Equatable, Sendable, Decodable {
    let page: Int
    let limit: Int
    let hasNextPage: Bool
    /// Every shared note for the book. Optional so an older API still decodes.
    let total: Int?
    let items: [CommunityNote]

    init(page: Int, limit: Int, hasNextPage: Bool, total: Int? = nil, items: [CommunityNote]) {
        self.page = page
        self.limit = limit
        self.hasNextPage = hasNextPage
        self.total = total
        self.items = items
    }
}

struct BookSearchPage: Equatable, Sendable, Decodable {
    let items: [BookSearchItem]
    let page: Int
    let hasNextPage: Bool
}

private struct AddUserBookRequest: Encodable {
    let source = "google_books"
    let externalId: String
    /// The server rejects a repeat of this value, so it is the reader's protection
    /// against a double tap landing two copies of the same book.
    let clientMutationId: String
}

/// Books search and "add to my library". Both endpoints are bearer-only, and the API —
/// never the app — holds the Google Books credentials.
@MainActor
final class BookSearchService {
    private let client: APIClient

    init(client: APIClient) {
        self.client = client
    }

    /// `limit` is capped at 40 by the contract; 20 is one comfortable screenful.
    func search(query: String, page: Int, limit: Int = 20) async throws -> BookSearchPage {
        try await client.get(
            path: "v1/books/search",
            query: [
                URLQueryItem(name: "query", value: query),
                URLQueryItem(name: "page", value: String(page)),
                URLQueryItem(name: "limit", value: String(limit))
            ],
            response: BookSearchPage.self,
            authenticated: true
        ).value
    }

    func communityNotes(
        bookID: String,
        page: Int,
        limit: Int = 20,
        kind: UserBookAnnotationKind? = nil
    ) async throws -> CommunityNotesPage {
        let safeID = bookID.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed.subtracting(CharacterSet(charactersIn: "/"))) ?? bookID
        return try await client.get(
            path: "v1/books/\(safeID)/community-notes",
            query: [
                URLQueryItem(name: "page", value: String(page)),
                URLQueryItem(name: "limit", value: String(limit))
            ] + (kind.map { [URLQueryItem(name: "kind", value: $0.rawValue)] } ?? []),
            cachePolicy: .reloadIgnoringLocalCacheData,
            response: CommunityNotesPage.self,
            authenticated: true
        ).value
    }

    /// `200` means the reader already had it, `201` that it was just created. Both answer
    /// with the user-book, which is what the shelf and the book screen need.
    func addToLibrary(externalId: String, mutationID: String) async throws -> APIUserBook {
        try await client.post(
            path: "v1/user-books",
            body: AddUserBookRequest(externalId: externalId, clientMutationId: mutationID),
            response: APIUserBook.self,
            authenticated: true
        ).value
    }
}

// MARK: - Screen state

@MainActor
@Observable
final class SearchViewModel {
    @ObservationIgnored private let service: BookSearchService?
    @ObservationIgnored private let libraryStore: LibraryStore?

    var term = ""
    /// What the visible results are answers to. Kept apart from `term` so the "nothing
    /// for X" line names the search that ran, not what is half-typed in the field.
    var submittedTerm = ""
    var results: [BookSearchItem] = []
    var isSearching = false
    var isLoadingMore = false
    var errorMessage: String?

    var addedIDs: Set<String> = []
    var addingID: String?
    var addErrorMessage: String?
    /// The book the reader just added. The shell watches this and opens the book —
    /// adding is a decision, and the screen that follows it is the book itself.
    var addedBook: APIUserBook?

    @ObservationIgnored private var page = 1
    @ObservationIgnored private var hasNextPage = false
    @ObservationIgnored private var searchTask: Task<Void, Never>?

    private static let debounce: Duration = .milliseconds(400)

    /// Search pages carry community ratings, which change whenever any reader rates. A
    /// page is therefore only reusable for a short while; after that the term is fetched
    /// again instead of showing a stale average or voter count.
    nonisolated static let cachedPageLifetime: TimeInterval = 60

    private struct CachedPage {
        let page: BookSearchPage
        let storedAt: Date
    }

    @ObservationIgnored private var cachedPages: [String: [Int: CachedPage]] = [:]
    @ObservationIgnored private let now: @Sendable () -> Date
    @ObservationIgnored private var searchGeneration = UUID()
    @ObservationIgnored private var pendingAddMutationIDs: [String: String] = [:]
    @ObservationIgnored private let pendingMutationJournal: (any PendingMutationJournal)?
    @ObservationIgnored private let pendingMutationAccountScope: PendingMutationAccountScope?
    @ObservationIgnored private let initialAccountID: String?

    var canLoadMore: Bool { hasNextPage && !isSearching && !isLoadingMore }

    init(
        service: BookSearchService? = nil,
        libraryStore: LibraryStore? = nil,
        pendingMutationJournal: (any PendingMutationJournal)? = nil,
        accountID: String? = nil,
        pendingMutationAccountScope: PendingMutationAccountScope? = nil,
        now: @escaping @Sendable () -> Date = { Date() }
    ) {
        self.now = now
        self.service = service
        self.libraryStore = libraryStore
        self.pendingMutationJournal = pendingMutationJournal
        let normalizedAccountID = accountID?.trimmingCharacters(in: .whitespacesAndNewlines)
        self.initialAccountID = normalizedAccountID?.isEmpty == true ? nil : normalizedAccountID
        self.pendingMutationAccountScope = pendingMutationAccountScope ??
            ((pendingMutationJournal != nil || self.initialAccountID != nil)
                ? PendingMutationAccountScope(accountID: self.initialAccountID, journal: pendingMutationJournal)
                : nil)
    }

    private func cachedPage(_ query: String, _ page: Int) -> BookSearchPage? {
        guard let entry = cachedPages[query]?[page] else { return nil }
        guard now().timeIntervalSince(entry.storedAt) < Self.cachedPageLifetime else {
            cachedPages[query]?[page] = nil
            return nil
        }
        return entry.page
    }

    private func storePage(_ result: BookSearchPage, query: String, page: Int) {
        cachedPages[query, default: [:]][page] = CachedPage(page: result, storedAt: now())
    }

    func item(withID id: String) -> BookSearchItem? {
        results.first { $0.id == id }
    }

    func makeSecondarySearchModel() -> SearchViewModel {
        SearchViewModel(
            service: service,
            libraryStore: libraryStore,
            pendingMutationJournal: pendingMutationJournal,
            accountID: initialAccountID,
            pendingMutationAccountScope: pendingMutationAccountScope,
            now: now
        )
    }

    func searchImmediately(for query: String, language: AppLanguage) {
        term = query
        submit(language: language)
    }

    /// Search results can be a different projection of the same catalogue row the
    /// library already owns. Read the live store here instead of relying only on the
    /// result that was just added, so a reload cannot make the Add action reappear.
    func isAdded(_ item: BookSearchItem) -> Bool {
        if addedIDs.contains(item.id) {
            return true
        }

        return libraryStore?.books.contains { entry in
            if let bookID = item.bookID,
               bookID == entry.book.id {
                return true
            }

            guard let externalID = item.externalId,
                  !externalID.isEmpty,
                  let libraryExternalID = entry.book.externalId,
                  !libraryExternalID.isEmpty else {
                return false
            }
            return externalID == libraryExternalID
        } ?? false
    }

    func isAdding(_ item: BookSearchItem) -> Bool {
        addingID == item.id
    }

    var isAddingAny: Bool {
        addingID != nil || addedBook != nil
    }

    /// AppShell calls this after inserting the server response into LibraryStore.
    /// Keeping the handoff in the global busy state prevents a second completion from
    /// overwriting the single `addedBook` slot.
    @discardableResult
    func consumeAddedBook() -> APIUserBook? {
        guard let addedBook else { return nil }
        self.addedBook = nil
        addingID = nil
        if libraryStore != nil {
            addedIDs.remove(addedBook.book.id)
            if let externalID = addedBook.book.externalId {
                addedIDs.remove(externalID)
            }
        }
        return addedBook
    }

    func clearPendingMutationJournal() {
        pendingAddMutationIDs.removeAll()
        pendingMutationJournal?.clear(accountID: activeAccountID ?? "")
    }

    /// Keeps the in-memory retry map in lockstep with the shared account scope.
    func bindPendingMutationAccount(_ accountID: String?) {
        pendingMutationAccountScope?.bind(accountID)
        pendingAddMutationIDs.removeAll()
    }

    func recoverablePendingMutations() -> [PendingMutationRecovery] {
        pendingMutationJournal?.recoverableIntents(accountID: activeAccountID ?? "") ?? []
    }

    /// Every keystroke restarts a one-second timer, so a reader typing a title makes one
    /// request instead of one per letter — the external provider is metered. Enter still
    /// submits immediately.
    func termChanged(language: AppLanguage) {
        let trimmed = term.trimmingCharacters(in: .whitespacesAndNewlines)

        searchTask?.cancel()
        let generation = UUID()
        searchGeneration = generation

        guard trimmed.count >= 2 else {
            submittedTerm = ""
            results = []
            errorMessage = nil
            isSearching = false
            return
        }

        searchTask = Task {
            try? await Task.sleep(for: Self.debounce)
            guard !Task.isCancelled else { return }
            await run(query: trimmed, language: language, generation: generation)
        }
    }

    /// The keyboard's search key skips the timer.
    func submit(language: AppLanguage) {
        let trimmed = term.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return }

        searchTask?.cancel()
        let generation = UUID()
        searchGeneration = generation
        searchTask = Task { await run(query: trimmed, language: language, generation: generation) }
    }

    func loadMore(language: AppLanguage) {
        guard canLoadMore, let service, !submittedTerm.isEmpty else { return }
        let copy = BookclubCopy(language: language)
        let nextPage = page + 1
        let query = submittedTerm
        let generation = searchGeneration

        isLoadingMore = true
        errorMessage = nil

        Task {
            defer {
                if generation == searchGeneration {
                    isLoadingMore = false
                }
            }
            do {
                let result: BookSearchPage
                if let cached = cachedPage(query, nextPage) {
                    result = cached
                } else {
                    result = try await service.search(query: query, page: nextPage)
                    storePage(result, query: query, page: nextPage)
                }
                // A term the reader has since changed must not get its second page
                // appended to a different search's results.
                guard generation == searchGeneration, submittedTerm == query else { return }
                results.append(contentsOf: result.items)
                page = result.page
                hasNextPage = result.hasNextPage
            } catch {
                guard generation == searchGeneration, submittedTerm == query else { return }
                errorMessage = message(for: error, copy: copy)
            }
        }
    }

    func add(_ item: BookSearchItem, language: AppLanguage) {
        let copy = BookclubCopy(language: language)
        guard !isAdded(item) else {
            addErrorMessage = nil
            return
        }

        guard let service, let externalId = item.externalId, item.isAddable else {
            addErrorMessage = copy.searchAddFailed
            return
        }

        // `addedBook` is one hand-off consumed by AppShell. Serialize adds so a second
        // row cannot overwrite that hand-off while the first result is still pending.
        guard addingID == nil, addedBook == nil else { return }
        addingID = item.id
        addErrorMessage = nil
        let accountID = activeAccountID
        let intent = PendingMutationIntentDescriptor.searchAdd(itemID: item.id, externalID: externalId)
        if pendingMutationJournal?.isExpired(intent: intent, accountID: accountID ?? "") == true {
            addingID = nil
            libraryStore?.mutationReconciliationRequired = true
            addErrorMessage = copy.searchAddFailed
            return
        }
        let mutationID = pendingAddMutationIDs[item.id]
            ?? pendingMutationJournal?.mutationID(for: intent, accountID: accountID ?? "")
            ?? UUID().uuidString
        pendingAddMutationIDs[item.id] = mutationID
        pendingMutationJournal?.save(
            mutationID: mutationID,
            intent: intent,
            accountID: accountID ?? "",
            createdAt: Date()
        )

        Task {
            defer {
                if addingID == item.id {
                    addingID = nil
                }
            }
            do {
                let added = try await service.addToLibrary(
                    externalId: externalId,
                    mutationID: mutationID
                )
                guard accountID == activeAccountID else { return }
                addedIDs.insert(item.id)
                pendingAddMutationIDs.removeValue(forKey: item.id)
                pendingMutationJournal?.mark(
                    mutationID: mutationID,
                    intent: intent,
                    accountID: accountID ?? "",
                    phase: .completed
                )
                addedBook = added
            } catch {
                guard accountID == activeAccountID else { return }
                addErrorMessage = message(for: error, copy: copy, fallback: copy.searchAddFailed)
            }
        }
    }

    /// The shared LibraryStore retires the protected journal entries after its complete
    /// reload. Clear this model's in-memory IDs so a fresh tap cannot reuse a retired ID.
    func clearPendingMutationMemoryAfterReconciliation() {
        pendingAddMutationIDs.removeAll()
    }

    private func run(query: String, language: AppLanguage, generation: UUID) async {
        let copy = BookclubCopy(language: language)
        guard let service else {
            guard generation == searchGeneration else { return }
            submittedTerm = query
            results = []
            errorMessage = copy.searchFailed
            return
        }

        if let cached = cachedPage(query, 1) {
            guard generation == searchGeneration else { return }
            submittedTerm = query
            results = cached.items
            page = cached.page
            hasNextPage = cached.hasNextPage
            isSearching = false
            return
        }

        guard generation == searchGeneration else { return }
        isSearching = true
        errorMessage = nil
        defer {
            if generation == searchGeneration {
                isSearching = false
            }
        }

        do {
            let result = try await service.search(query: query, page: 1)
            guard !Task.isCancelled, generation == searchGeneration else { return }
            storePage(result, query: query, page: 1)
            submittedTerm = query
            results = result.items
            page = result.page
            hasNextPage = result.hasNextPage
        } catch is CancellationError {
            return
        } catch {
            guard !Task.isCancelled else { return }
            guard generation == searchGeneration else { return }
            submittedTerm = query
            results = []
            hasNextPage = false
            errorMessage = message(for: error, copy: copy)
        }
    }

    /// Resolve stable API codes through the shared bilingual catalog while retaining the
    /// operation-specific fallback for missing codes and transport failures.
    private func message(
        for error: any Error,
        copy: BookclubCopy,
        fallback: String? = nil
    ) -> String {
        guard let code = (error as? APIClientError)?.errorCode?.rawValue else {
            return fallback ?? copy.searchFailed
        }

        switch code {
        case "BAD_GATEWAY":
            return copy.searchProviderDown
        case "BOOK_PROVIDER_UNAVAILABLE":
            return copy.searchProviderDown
        case "BOOK_EDITION_UNAVAILABLE":
            return copy.searchEditionUnavailable
        case "PAGE_COUNT_EXCEEDED":
            return copy.apiErrorPageCountExceeded
        case "UNPROCESSABLE_ENTITY":
            return copy.searchNoPageCount
        case "BOOK_METADATA_INVALID":
            return copy.searchMetadataInvalid
        default:
            return copy.apiErrorMessage(
                code: code,
                fallback: fallback ?? copy.searchFailed
            )
        }
    }

    private var activeAccountID: String? {
        pendingMutationAccountScope?.accountID ?? initialAccountID
    }
}

extension BookSearchItem {
    /// A library book shown on the shared book-details page. The row is already stored, so
    /// the community notes and the "added" state resolve from its id.
    init(book: APIBook) {
        bookID = book.id
        source = book.source == "manual" ? .manual : .googleBooks
        externalId = book.externalId
        title = book.title
        subtitle = book.subtitle
        authors = book.authors
        pageCount = book.pageCount > 0 ? book.pageCount : nil
        publisher = book.publisher
        coverImageUrl = book.coverImageUrl
        averageRating = book.averageRating
        ratingsCount = book.ratingsCount
        description = book.description
        publishedDate = book.publishedDate
        mainCategory = book.mainCategory
        categories = book.categories
        language = book.language
        isbn10 = book.isbn10
        isbn13 = book.isbn13
        communityRating = book.communityRating
        existsLocally = true
    }
}
