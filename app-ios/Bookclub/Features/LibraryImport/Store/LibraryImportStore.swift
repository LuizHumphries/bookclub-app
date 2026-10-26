import Foundation
import Observation

@MainActor @Observable
final class LibraryImportStore {
    nonisolated static let maximumFileBytes = 4 * 1024 * 1024
    private(set) var snapshot: LibraryImportSnapshot?
    private(set) var rows: [LibraryImportRow] = []
    private(set) var hasNextPage = false
    private(set) var isUploading = false
    private(set) var isRefreshing = false
    private(set) var isLoadingRows = false
    private(set) var workingRowID: String?
    private(set) var error: String?
    private(set) var rowsFailed = false
    private(set) var results: [BookSearchItem] = []
    private(set) var isSearching = false
    private(set) var searchFailed = false
    private(set) var canRetryUpload = false
    @ObservationIgnored private let service: any LibraryImportServing
    @ObservationIgnored private let session: () -> String?
    @ObservationIgnored private let accountID: () -> String?
    @ObservationIgnored private let defaults: UserDefaults
    @ObservationIgnored private let search: (String) async throws -> [BookSearchItem]
    @ObservationIgnored private let onLibraryChanged: () async -> Bool
    @ObservationIgnored private let onPerkRejected: () async -> Void
    @ObservationIgnored private var generation = 0
    @ObservationIgnored private var rowsGeneration = 0
    @ObservationIgnored private var searchGeneration = 0
    @ObservationIgnored private var picker: (id: UUID, scope: String)?
    @ObservationIgnored private var selectedBytes: Data?
    @ObservationIgnored private var reconciledImportedRows = 0
    @ObservationIgnored private var nextPage = 1
    @ObservationIgnored private var isVisible = false
    @ObservationIgnored private var polling: Task<Void, Never>?

    init(service: any LibraryImportServing, session: @escaping () -> String?, accountID: @escaping () -> String?,
         defaults: UserDefaults = .standard, search: @escaping (String) async throws -> [BookSearchItem],
         onLibraryChanged: @escaping () async -> Bool = { true }, onPerkRejected: @escaping () async -> Void = {}) {
        self.service = service; self.session = session; self.accountID = accountID; self.defaults = defaults
        self.search = search; self.onLibraryChanged = onLibraryChanged; self.onPerkRejected = onPerkRejected
    }
    /// Captured before presenting the system picker, even when its callback arrives after a new login.
    func beginFileSelection() -> UUID? {
        guard let scope = session(), !isUploading, !isRefreshing, workingRowID == nil else { return nil }
        selectedBytes = nil; canRetryUpload = false; error = nil
        let id = UUID(); picker = (id, scope); return id
    }
    func cancelFileSelection(attempt: UUID?) {
        guard picker?.id == attempt else { return }
        picker = nil; selectedBytes = nil; canRetryUpload = false
    }
    func readSelectedFile(_ url: URL, attempt: UUID) async {
        guard let captured = picker, captured.id == attempt, captured.scope == session() else { return }
        let data: Data
        do {
            data = try await Task.detached {
                let accessed = url.startAccessingSecurityScopedResource()
                defer { if accessed { url.stopAccessingSecurityScopedResource() } }
                let handle = try FileHandle(forReadingFrom: url)
                defer { try? handle.close() }
                return try handle.read(upToCount: Self.maximumFileBytes + 1) ?? Data()
            }.value
        } catch {
            guard picker?.id == attempt, captured.scope == session() else { return }
            self.error = "file_read"; picker = nil; return
        }
        guard !Task.isCancelled, picker?.id == attempt, captured.scope == session() else { return }
        picker = nil
        guard data.count <= Self.maximumFileBytes else { error = "file_size"; return }
        selectedBytes = data
        await retryUpload()
    }
    /// An ambiguous 503 has no import ID. Only an explicit retry reuses these exact bytes.
    func retryUpload() async {
        guard !isUploading, workingRowID == nil, let data = selectedBytes, let scope = session() else { return }
        generation += 1; let token = generation
        isUploading = true; isRefreshing = false; error = nil; canRetryUpload = false
        defer { if generation == token { isUploading = false } }
        do {
            let value = try await service.upload(data: data)
            guard current(scope, token) else { return }
            selectedBytes = nil; canRetryUpload = false
            await accept(value, scope: scope, token: token)
            if current(scope, token) { await loadRows(reset: true); restartPolling() }
        } catch is CancellationError {} catch {
            guard current(scope, token) else { return }
            if case APIClientError.http(let status, _, _) = error, (400...499).contains(status) {
                selectedBytes = nil; canRetryUpload = false; self.error = "file_invalid"
            } else {
                self.error = "upload"; canRetryUpload = selectedBytes != nil
            }
            await handlePerk(error)
        }
    }
    func setVisible(_ visible: Bool) {
        isVisible = visible
        if visible { restartPolling() } else { polling?.cancel(); polling = nil; clearSearch() }
    }
    func restore() async {
        if snapshot != nil { await refresh(); return }
        guard let account = accountID(), let id = defaults.string(forKey: persistenceKey(account)) else { return }
        await refresh(id: id)
    }
    func refresh(id: String? = nil) async {
        guard !isUploading, workingRowID == nil, let id = id ?? snapshot?.id, let scope = session() else { return }
        generation += 1; let token = generation
        isRefreshing = true; error = nil
        defer { if generation == token { isRefreshing = false } }
        do {
            let value = try await service.getImport(id: id)
            guard current(scope, token) else { return }
            await accept(value, scope: scope, token: token)
            guard current(scope, token) else { return }
            if value.unmatchedRows > 0 { await loadRows(reset: true) }
            if current(scope, token) { restartPolling() }
        } catch is CancellationError {} catch {
            guard current(scope, token) else { return }
            self.error = "status"
            if case APIClientError.http(let status, _, _) = error, status == 404, let account = accountID() {
                defaults.removeObject(forKey: persistenceKey(account)); snapshot = nil; rows = []
                rowsGeneration += 1; nextPage = 1; hasNextPage = false; isLoadingRows = false; rowsFailed = false
                clearSearch()
            }
            await handlePerk(error)
        }
    }
    func loadRows(reset: Bool) async {
        guard let id = snapshot?.id, let scope = session() else { return }
        if reset { rowsGeneration += 1; nextPage = 1 }
        else if isLoadingRows || !hasNextPage { return }
        let token = rowsGeneration; let page = nextPage
        isLoadingRows = true; rowsFailed = false
        defer { if rowsGeneration == token { isLoadingRows = false } }
        do {
            let value = try await service.rows(id: id, page: page)
            guard !Task.isCancelled, session() == scope, rowsGeneration == token, snapshot?.id == id else { return }
            if reset { rows = value.items } else {
                let existing = Set(rows.map(\.id)); rows += value.items.filter { !existing.contains($0.id) }
            }
            hasNextPage = value.hasNextPage; nextPage = value.page + 1
        } catch is CancellationError {} catch {
            guard session() == scope, rowsGeneration == token else { return }
            rowsFailed = true; await handlePerk(error)
        }
    }
    func updateRow(_ row: LibraryImportRow, item: BookSearchItem? = nil) async {
        guard !isUploading, !isRefreshing, workingRowID == nil, rows.contains(where: { $0.id == row.id }), let id = snapshot?.id, let scope = session(), item == nil || item?.isAddable == true else { return }
        generation += 1; let token = generation
        rowsGeneration += 1; isLoadingRows = false
        workingRowID = row.id; error = nil
        defer { if session() == scope { workingRowID = nil; restartPolling() } }
        do {
            let value = try await service.updateRow(importID: id, rowID: row.id, action: item.map(LibraryImportRowAction.resolve) ?? .skip)
            guard current(scope, token) else { return }
            await accept(value, scope: scope, token: token)
            guard current(scope, token) else { return }
            await loadRows(reset: true)
        } catch is CancellationError {} catch {
            guard current(scope, token) else { return }
            self.error = "resolve"
            await handlePerk(error)
            if current(scope, token) { workingRowID = nil; await refresh(); await loadRows(reset: true) }
        }
    }
    func searchEditions(_ query: String) async {
        guard let scope = session() else { return }
        searchGeneration += 1; let token = searchGeneration
        isSearching = true; searchFailed = false; results = []
        defer { if searchGeneration == token { isSearching = false } }
        do {
            try await Task.sleep(for: .milliseconds(300))
            guard !Task.isCancelled, session() == scope, searchGeneration == token else { return }
            let values = try await search(query)
            guard !Task.isCancelled, session() == scope, searchGeneration == token else { return }
            results = values.filter(\.isAddable)
        } catch is CancellationError {} catch {
            guard session() == scope, searchGeneration == token else { return }
            results = []; searchFailed = true
        }
    }
    func clearSearch() { searchGeneration += 1; results = []; searchFailed = false; isSearching = false }
    func clearForSessionLoss() {
        generation += 1; rowsGeneration += 1; clearSearch(); polling?.cancel(); polling = nil
        snapshot = nil; rows = []; selectedBytes = nil; picker = nil; isVisible = false
        isUploading = false; isRefreshing = false; isLoadingRows = false; workingRowID = nil
        hasNextPage = false; error = nil; rowsFailed = false; canRetryUpload = false; reconciledImportedRows = 0
    }
    private func current(_ scope: String, _ token: Int) -> Bool { !Task.isCancelled && session() == scope && generation == token }
    static func removeRecoveryID(accountID: String, defaults: UserDefaults = .standard) {
        defaults.removeObject(forKey: "bookclub.library-import.last-id.\(accountID)")
    }
    private func persistenceKey(_ account: String) -> String { "bookclub.library-import.last-id.\(account)" }
    private func accept(_ value: LibraryImportSnapshot, scope: String, token: Int) async {
        guard current(scope, token) else { return }
        if snapshot?.id != value.id {
            rowsGeneration += 1; rows = []; hasNextPage = false; nextPage = 1; isLoadingRows = false
            reconciledImportedRows = 0; clearSearch()
        }
        snapshot = value
        if let account = accountID() { defaults.set(value.id, forKey: persistenceKey(account)) }
        if value.unmatchedRows == 0 { rowsGeneration += 1; rows = []; hasNextPage = false; isLoadingRows = false }
        if value.importedRows > reconciledImportedRows {
            let refreshed = await onLibraryChanged()
            guard current(scope, token), snapshot?.id == value.id else { return }
            if refreshed { reconciledImportedRows = value.importedRows } else { error = "reconcile" }
        }
    }
    private func handlePerk(_ error: Error) async {
        if (error as? APIClientError)?.errorCode?.rawValue == "PERK_REQUIRED" { selectedBytes = nil; canRetryUpload = false; await onPerkRejected() }
    }
    private func restartPolling() {
        polling?.cancel(); polling = nil
        guard isVisible, snapshot?.isProcessing == true, let scope = session() else { return }
        polling = Task { [weak self] in
            while !Task.isCancelled {
                do { try await Task.sleep(for: .seconds(2)) } catch { return }
                guard let self, self.isVisible, self.session() == scope, self.snapshot?.isProcessing == true else { return }
                if !self.isRefreshing, self.workingRowID == nil { await self.refresh() }
            }
        }
    }
}
