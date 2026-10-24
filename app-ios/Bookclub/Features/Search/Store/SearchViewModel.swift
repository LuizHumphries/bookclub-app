import Foundation
import Observation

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
                    source: item.source.rawValue,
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
