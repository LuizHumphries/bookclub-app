import XCTest
@testable import Bookclub

@MainActor final class LibraryImportStoreTests: XCTestCase {
    func testPickerAttemptCannotUploadAfterAccountReplacementAndOriginalIsIntact() async throws {
        let service = ImportFixture(); var scope: String? = "a:1"
        let store = makeStore(service, session: { scope })
        let url = try file(Data("Title,Author\nSynthetic,Reader".utf8)); defer { try? FileManager.default.removeItem(at: url) }
        let before = try Data(contentsOf: url)
        let attempt = try XCTUnwrap(store.beginFileSelection())
        scope = "b:2"; store.clearForSessionLoss()
        await store.readSelectedFile(url, attempt: attempt)
        XCTAssertTrue(service.uploads.isEmpty)
        XCTAssertEqual(try Data(contentsOf: url), before)
    }
    func testAmbiguousUploadOnlyExplicitlyRetriesIdenticalBytesAndClearsOnAcceptance() async throws {
        let service = ImportFixture(); service.failUpload = true
        let store = makeStore(service)
        let bytes = Data("Title,Author\nSynthetic,Reader".utf8)
        let url = try file(bytes); defer { try? FileManager.default.removeItem(at: url) }
        await store.readSelectedFile(url, attempt: try XCTUnwrap(store.beginFileSelection()))
        XCTAssertEqual(service.uploads, [bytes]); XCTAssertTrue(store.canRetryUpload)
        service.failUpload = false; await store.retryUpload()
        XCTAssertEqual(service.uploads, [bytes, bytes]); XCTAssertFalse(store.canRetryUpload)
        await store.retryUpload(); XCTAssertEqual(service.uploads.count, 2)
        XCTAssertEqual(try Data(contentsOf: url), bytes)
    }
    func testReadStopsAtLimitAndNoUploadForOversizedFile() async throws {
        let service = ImportFixture(); let store = makeStore(service)
        let url = try file(Data(repeating: 65, count: LibraryImportStore.maximumFileBytes + 1))
        defer { try? FileManager.default.removeItem(at: url) }
        await store.readSelectedFile(url, attempt: try XCTUnwrap(store.beginFileSelection()))
        XCTAssertEqual(store.error, "file_size"); XCTAssertTrue(service.uploads.isEmpty)
    }
    func testRejectedCSVDiscardsBytesInsteadOfOfferingAmbiguousRetry() async throws {
        let service = ImportFixture()
        service.uploadFailure = .http(status: 400, code: .init(rawValue: "BAD_REQUEST"), message: "invalid file")
        let store = makeStore(service)
        let url = try file(Data("Title\nSynthetic".utf8)); defer { try? FileManager.default.removeItem(at: url) }
        await store.readSelectedFile(url, attempt: try XCTUnwrap(store.beginFileSelection()))
        XCTAssertEqual(store.error, "file_invalid")
        XCTAssertFalse(store.canRetryUpload)
        await store.retryUpload()
        XCTAssertEqual(service.uploads.count, 1)
    }
    func testPartialImportedCountRefreshesAndEveryActionReloadsShrinkingPageOne() async throws {
        let service = ImportFixture(); var refreshed = 0
        let store = makeStore(service, onChanged: { refreshed += 1; return true })
        await store.refresh(id: "job")
        XCTAssertEqual(refreshed, 1, "needs_review may already contain imported books")
        await store.loadRows(reset: false)
        XCTAssertEqual(service.requestedPages, [1, 2])
        XCTAssertEqual(store.rows.map(\.id), ["row1", "row2"])
        service.value = service.snapshot(imported: 2, unmatched: 1)
        await store.updateRow(try XCTUnwrap(store.rows.first))
        XCTAssertEqual(service.requestedPages.last, 1)
        XCTAssertEqual(refreshed, 2)
        XCTAssertNil(store.workingRowID)
        XCTAssertEqual(store.snapshot?.status, "needs_review")
    }
    func testSessionSwitchDuringUploadCannotPublishOrPersistOldJob() async throws {
        let service = ImportFixture(); var scope: String? = "a:1"
        let store = makeStore(service, session: { scope })
        service.onUpload = { scope = "b:2"; store.clearForSessionLoss() }
        let url = try file(Data("Title\nSynthetic".utf8)); defer { try? FileManager.default.removeItem(at: url) }
        await store.readSelectedFile(url, attempt: try XCTUnwrap(store.beginFileSelection()))
        XCTAssertNil(store.snapshot); XCTAssertFalse(store.canRetryUpload)
    }
    func testOldRowActionCannotSupersedeHeldUploadOrRefresh() async throws {
        let service = ImportFixture(); let store = makeStore(service)
        await store.refresh(id: "job")
        let row = try XCTUnwrap(store.rows.first)
        service.holdUpload = true
        let url = try file(Data("Title\nSynthetic".utf8)); defer { try? FileManager.default.removeItem(at: url) }
        let attempt = try XCTUnwrap(store.beginFileSelection())
        let upload = Task { await store.readSelectedFile(url, attempt: attempt) }
        await wait { service.heldUpload != nil }
        await store.updateRow(row)
        XCTAssertEqual(service.updates, 0)
        service.heldUpload?.resume(returning: service.value); await upload.value
        XCTAssertFalse(store.isUploading)
        service.holdGet = true
        let refresh = Task { await store.refresh() }
        await wait { service.heldGet != nil }
        await store.updateRow(row)
        XCTAssertEqual(service.updates, 0)
        service.heldGet?.resume(returning: service.value); await refresh.value
        XCTAssertFalse(store.isRefreshing)
    }
    func testNewJobClearsOldRowsEvenWhenNewRowsFail() async throws {
        let service = ImportFixture(); let store = makeStore(service)
        await store.refresh(id: "job")
        XCTAssertFalse(store.rows.isEmpty)
        service.value = service.snapshot(imported: 1, unmatched: 2, id: "new-job")
        service.failRows = true
        await store.refresh(id: "new-job")
        XCTAssertEqual(store.snapshot?.id, "new-job")
        XCTAssertTrue(store.rows.isEmpty); XCTAssertFalse(store.hasNextPage)
        XCTAssertTrue(store.rowsFailed)
    }
    func testSameImportedCountRetriesFailedCanonicalLibraryRefresh() async {
        let service = ImportFixture(); var attempts = 0
        let store = makeStore(service, onChanged: { attempts += 1; return attempts > 1 })
        await store.refresh(id: "job")
        XCTAssertEqual(store.error, "reconcile")
        await store.refresh()
        XCTAssertEqual(attempts, 2)
        XCTAssertNil(store.error)
        await store.refresh()
        XCTAssertEqual(attempts, 2, "A reconciled unchanged snapshot does not repeatedly reload the library")
    }
    func testMissingOwnerJobClearsPagingAndRejectsLateRowsAndSearch() async throws {
        let service = ImportFixture()
        var heldSearch: CheckedContinuation<[BookSearchItem], Error>?
        let store = makeStore(service, search: { _ in
            try await withCheckedThrowingContinuation { heldSearch = $0 }
        })
        await store.refresh(id: "job")
        let oldRow = try XCTUnwrap(store.rows.first)
        XCTAssertTrue(store.hasNextPage)
        service.holdRows = true
        let rows = Task { await store.loadRows(reset: false) }
        await wait { service.heldRows != nil }
        let search = Task { await store.searchEditions("old title") }
        await wait { heldSearch != nil }
        service.holdGet = true
        let refresh = Task { await store.refresh() }
        await wait { service.heldGet != nil }
        service.heldGet?.resume(throwing: APIClientError.http(status: 404, code: .init(rawValue: "NOT_FOUND"), message: "missing"))
        service.heldGet = nil
        await refresh.value
        XCTAssertNil(store.snapshot)
        XCTAssertTrue(store.rows.isEmpty)
        XCTAssertFalse(store.hasNextPage)
        XCTAssertFalse(store.isLoadingRows)
        XCTAssertFalse(store.rowsFailed)
        XCTAssertFalse(store.canRetryUpload)
        XCTAssertTrue(store.results.isEmpty)
        XCTAssertFalse(store.isSearching)
        XCTAssertFalse(store.searchFailed)
        service.heldRows?.resume(returning: .init(items: [oldRow], page: 2, limit: 20, hasNextPage: true))
        service.heldRows = nil
        heldSearch?.resume(throwing: URLError(.notConnectedToInternet))
        heldSearch = nil
        await rows.value; await search.value
        XCTAssertTrue(store.rows.isEmpty)
        XCTAssertFalse(store.hasNextPage)
        XCTAssertFalse(store.isLoadingRows)
        XCTAssertFalse(store.searchFailed)
        XCTAssertFalse(store.isSearching)
        // A removed recovery ID must not silently restore the missing job.
        let gets = service.gets
        service.holdGet = false
        await store.restore()
        XCTAssertEqual(service.gets, gets)
    }
    func testVisibleProcessingPollsAndBackgroundCancelsFurtherRequests() async throws {
        let service = ImportFixture(); let store = makeStore(service)
        service.value = .init(id: "job", source: "goodreads", status: "processing", totalRows: 3, processedRows: 1,
            importedRows: 0, skippedRows: 0, unmatchedRows: 0, failureCode: nil, createdAt: "2026-10-25T00:00:00Z", completedAt: nil)
        store.setVisible(true); await store.refresh(id: "job")
        try await Task.sleep(for: .milliseconds(2300))
        XCTAssertGreaterThan(service.gets, 1)
        store.setVisible(false)
        let count = service.gets
        try await Task.sleep(for: .milliseconds(2300))
        XCTAssertEqual(service.gets, count)
        store.clearForSessionLoss()
    }
    private func wait(_ condition: () -> Bool) async {
        let deadline = ContinuousClock.now + .seconds(2)
        while !condition(), ContinuousClock.now < deadline { await Task.yield() }
        XCTAssertTrue(condition())
    }
    private func makeStore(_ service: ImportFixture, session: @escaping () -> String? = { "a:1" }, onChanged: @escaping () async -> Bool = { true }, search: @escaping (String) async throws -> [BookSearchItem] = { _ in [] }) -> LibraryImportStore {
        let name = "LibraryImportStoreTests.\(UUID().uuidString)"
        let defaults = UserDefaults(suiteName: name)!; defaults.removePersistentDomain(forName: name)
        addTeardownBlock { defaults.removePersistentDomain(forName: name) }
        return .init(service: service, session: session, accountID: { "a" }, defaults: defaults,
                     search: search, onLibraryChanged: onChanged)
    }
    private func file(_ bytes: Data) throws -> URL {
        let url = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString + ".csv")
        try bytes.write(to: url); return url
    }
}
@MainActor private final class ImportFixture: LibraryImportServing {
    var uploadFailure: APIClientError?
    var uploads: [Data] = []; var failUpload = false; var onUpload: () -> Void = {}; var requestedPages: [Int] = []
    var holdUpload = false; var heldUpload: CheckedContinuation<LibraryImportSnapshot, Error>?
    var holdGet = false; var heldGet: CheckedContinuation<LibraryImportSnapshot, Error>?
    var holdRows = false; var heldRows: CheckedContinuation<LibraryImportRowsPage, Error>?
    var failRows = false; var updates = 0; var gets = 0
    lazy var value = snapshot(imported: 1, unmatched: 2)
    func snapshot(imported: Int, unmatched: Int, id: String = "job") -> LibraryImportSnapshot {
        .init(id: id, source: "goodreads", status: "needs_review", totalRows: 3, processedRows: 3,
            importedRows: imported, skippedRows: 0, unmatchedRows: unmatched, failureCode: nil, createdAt: "2026-10-25T00:00:00Z", completedAt: nil)
    }
    func upload(data: Data) async throws -> LibraryImportSnapshot {
        uploads.append(data); onUpload()
        if let uploadFailure { throw uploadFailure }
        if failUpload { throw APIClientError.http(status: 503, code: .init(rawValue: "SERVICE_UNAVAILABLE"), message: "retry") }
        if holdUpload { return try await withCheckedThrowingContinuation { heldUpload = $0 } }
        return value
    }
    func getImport(id: String) async throws -> LibraryImportSnapshot {
        gets += 1
        if holdGet { return try await withCheckedThrowingContinuation { heldGet = $0 } }
        return value
    }
    func rows(id: String, page: Int) async throws -> LibraryImportRowsPage {
        requestedPages.append(page)
        if failRows { throw URLError(.notConnectedToInternet) }
        if holdRows { return try await withCheckedThrowingContinuation { heldRows = $0 } }
        return .init(items: [.init(id: "row\(page)", rowNumber: page, title: "Synthetic", author: "Reader",
            isbn13: nil, isbn10: nil, rating: 0, shelf: "read", reason: "no_match")], page: page, limit: 20, hasNextPage: page == 1)
    }
    func updateRow(importID: String, rowID: String, action: LibraryImportRowAction) async throws -> LibraryImportSnapshot { updates += 1; return value }
}
