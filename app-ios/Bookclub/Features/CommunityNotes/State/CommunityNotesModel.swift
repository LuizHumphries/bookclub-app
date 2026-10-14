import Foundation
import Observation

/// Anonymous "Notes from readers" for one book: the first page feeds the inline preview, and
/// the "See more notes" sheet pages through them five at a time.
///
/// Every request is tagged with the generation that started it. A reload, or a response for
/// any other page than the one last requested, is dropped, so a slow load can never overwrite
/// a newer one. A 404 is terminal: the book is gone, so nothing already shown for it is kept.
@MainActor
@Observable
final class CommunityNotesModel {
    enum Phase: Equatable {
        case idle
        case loading
        case loaded
        case failed
        /// The book no longer exists for this reader. Not retryable.
        case notFound
    }

    static let pageSize = 5
    /// The notes endpoint rejects `page` above 1,000, so the pager never advertises more.
    static let maxPage = 1000

    let bookID: String
    /// Page one, for the inline preview.
    private(set) var notes: [CommunityNote] = []
    private(set) var phase: Phase = .idle
    private(set) var hasNextPage = false
    /// Every shared note for the book; nil when an older API does not send it.
    private(set) var total: Int?
    /// What the sheet shows, with its own page so paging never disturbs the preview.
    private(set) var sheetNotes: [CommunityNote] = []
    private(set) var sheetPage = 1
    private(set) var sheetHasNextPage = false
    private(set) var isLoadingSheet = false
    private(set) var sheetFailed = false

    @ObservationIgnored private let fetch: @MainActor (String, Int, Int) async throws -> CommunityNotesPage
    @ObservationIgnored private var generation = UUID()
    @ObservationIgnored private var sheetGeneration = UUID()

    init(
        bookID: String,
        fetch: @escaping @MainActor (String, Int, Int) async throws -> CommunityNotesPage
    ) {
        self.bookID = bookID
        self.fetch = fetch
    }

    /// Pages of five. Without a total only the next page is known, so the count grows one at a time.
    var sheetPageCount: Int {
        if let total { return min(Self.maxPage, max(1, (total + Self.pageSize - 1) / Self.pageSize)) }
        return sheetHasNextPage ? min(sheetPage + 1, Self.maxPage) : sheetPage
    }

    /// Starts over from page one. Safe to call again: the older request is ignored.
    func reload() async {
        let token = UUID()
        generation = token
        isLoadingSheet = false
        sheetFailed = false
        phase = .loading
        do {
            let page = try await fetch(bookID, 1, Self.pageSize)
            guard token == generation else { return }
            notes = Self.unique(page.items)
            hasNextPage = page.hasNextPage
            total = page.total
            sheetNotes = notes
            sheetPage = 1
            sheetHasNextPage = page.hasNextPage
            phase = .loaded
        } catch {
            guard token == generation else { return }
            settle(error, isFirstPage: true)
        }
    }

    /// Shows one page in the sheet; the page that was showing stays until the new one arrives.
    func showSheetPage(_ requested: Int) async {
        guard phase == .loaded, !isLoadingSheet, requested >= 1, requested <= sheetPageCount else { return }
        let token = generation
        let sheetToken = sheetGeneration
        isLoadingSheet = true
        sheetFailed = false
        do {
            let page = try await fetch(bookID, requested, Self.pageSize)
            guard token == generation, sheetToken == sheetGeneration else { return }
            isLoadingSheet = false
            sheetNotes = Self.unique(page.items)
            sheetHasNextPage = page.hasNextPage
            total = page.total ?? total
            // A smaller total (notes unshared meanwhile) must not leave "Page 3 of 1".
            sheetPage = total == nil ? page.page : max(1, min(page.page, sheetPageCount))
        } catch {
            guard token == generation, sheetToken == sheetGeneration else { return }
            isLoadingSheet = false
            settle(error, isFirstPage: false)
        }
    }

    /// Opening the sheet always starts on page one, which the preview already holds.
    func resetSheet() {
        // A page still in flight from the last time the sheet was open must not land on this one.
        sheetGeneration = UUID()
        isLoadingSheet = false
        sheetNotes = notes
        sheetPage = 1
        sheetHasNextPage = hasNextPage
        sheetFailed = false
    }

    private func settle(_ error: any Error, isFirstPage: Bool) {
        if error is CancellationError { phase = notes.isEmpty ? .idle : .loaded; return }
        if let client = error as? APIClientError, client.errorCode?.rawValue == "NOT_FOUND" {
            notes = []
            sheetNotes = []
            hasNextPage = false
            sheetHasNextPage = false
            phase = .notFound
            return
        }
        if isFirstPage {
            notes = []
            sheetNotes = []
            hasNextPage = false
            sheetHasNextPage = false
            phase = .failed
        } else {
            sheetFailed = true
        }
    }

    private static func unique(_ items: [CommunityNote]) -> [CommunityNote] {
        var seen = Set<String>()
        return items.filter { seen.insert($0.noteID).inserted }
    }
}

// MARK: - View
