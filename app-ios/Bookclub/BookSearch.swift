import Foundation
import Observation

// MARK: - Transport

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

    enum Source: String, Decodable, Sendable {
        case googleBooks = "google_books"
        case manual
    }

    var id: String { bookID ?? externalId ?? title }

    var authorLine: String {
        authors.isEmpty ? publisher : authors.joined(separator: ", ")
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

    private static let debounce: Duration = .seconds(1)

    var canLoadMore: Bool { hasNextPage && !isSearching && !isLoadingMore }

    init(service: BookSearchService? = nil) {
        self.service = service
    }

    /// Every keystroke restarts a one-second timer, so a reader typing a title makes one
    /// request instead of one per letter — the external provider is metered. Enter still
    /// submits immediately.
    func termChanged(language: AppLanguage) {
        let trimmed = term.trimmingCharacters(in: .whitespacesAndNewlines)

        searchTask?.cancel()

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
            await run(query: trimmed, language: language)
        }
    }

    /// The keyboard's search key skips the timer.
    func submit(language: AppLanguage) {
        let trimmed = term.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return }

        searchTask?.cancel()
        searchTask = Task { await run(query: trimmed, language: language) }
    }

    func loadMore(language: AppLanguage) {
        guard canLoadMore, let service, !submittedTerm.isEmpty else { return }
        let copy = BookclubCopy(language: language)
        let nextPage = page + 1

        isLoadingMore = true
        errorMessage = nil

        Task {
            defer { isLoadingMore = false }
            do {
                let result = try await service.search(query: submittedTerm, page: nextPage)
                // A term the reader has since changed must not get its second page
                // appended to a different search's results.
                guard submittedTerm.isEmpty == false else { return }
                results.append(contentsOf: result.items)
                page = result.page
                hasNextPage = result.hasNextPage
            } catch {
                errorMessage = message(for: error, copy: copy)
            }
        }
    }

    func add(_ item: BookSearchItem, language: AppLanguage) {
        let copy = BookclubCopy(language: language)
        guard let service, let externalId = item.externalId, item.isAddable else {
            addErrorMessage = copy.searchAddFailed
            return
        }

        addingID = item.id
        addErrorMessage = nil

        Task {
            defer { addingID = nil }
            do {
                // A fresh id per attempt: the server answers 409 to a repeated one.
                let added = try await service.addToLibrary(
                    externalId: externalId,
                    mutationID: UUID().uuidString
                )
                addedIDs.insert(item.id)
                addedBook = added
            } catch {
                addErrorMessage = message(for: error, copy: copy)
            }
        }
    }

    private func run(query: String, language: AppLanguage) async {
        let copy = BookclubCopy(language: language)
        guard let service else {
            submittedTerm = query
            results = []
            errorMessage = copy.searchFailed
            return
        }

        isSearching = true
        errorMessage = nil
        defer { isSearching = false }

        do {
            let result = try await service.search(query: query, page: 1)
            guard !Task.isCancelled else { return }
            submittedTerm = query
            results = result.items
            page = result.page
            hasNextPage = result.hasNextPage
        } catch is CancellationError {
            return
        } catch {
            guard !Task.isCancelled else { return }
            submittedTerm = query
            results = []
            hasNextPage = false
            errorMessage = message(for: error, copy: copy)
        }
    }

    /// Only two failures are worth their own sentence: the provider being down, and a
    /// book Google lists without a page count — which the reader can neither add nor fix.
    private func message(for error: any Error, copy: BookclubCopy) -> String {
        guard let code = (error as? APIClientError)?.errorCode?.rawValue else {
            return copy.searchFailed
        }

        switch code {
        case "BAD_GATEWAY":
            return copy.searchProviderDown
        case "PAGE_COUNT_EXCEEDED", "UNPROCESSABLE_ENTITY":
            return copy.searchNoPageCount
        default:
            return copy.searchFailed
        }
    }
}
