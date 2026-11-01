import XCTest
@testable import Bookclub

@MainActor
final class ReadingGoalStoreTests: XCTestCase {
    private let today = CalendarDay(year: 2026, month: 10, day: 25)

    func testDraftSelectionAllowsReplacementButNotA501stBook() {
        var draft = Set((0..<500).map(String.init))
        XCTAssertNil(ReadingGoalSelection.adding("new", to: draft))
        XCTAssertEqual(ReadingGoalSelection.adding("0", to: draft)?.count, 500)
        draft.remove("0")
        let replacement = ReadingGoalSelection.adding("new", to: draft)
        XCTAssertEqual(replacement?.count, 500)
        XCTAssertTrue(replacement?.contains("new") == true)
        XCTAssertFalse(replacement?.contains("0") == true)
    }

    func testAddingABookPreservesLatestSelectionAndDoesNotDuplicate() async {
        let service = SelectionGoalService(ids: ["existing"])
        let store = ReadingGoalStore(service: service, today: { self.today })
        let added = await store.addBook("new", year: 2026)
        XCTAssertTrue(added)
        XCTAssertEqual(service.ids, ["existing", "new"])
        XCTAssertEqual(service.putCount, 1)
        let addedAgain = await store.addBook("new", year: 2026)
        XCTAssertTrue(addedAgain)
        XCTAssertEqual(service.putCount, 1)
        XCTAssertEqual(store.currentView?.goalBooks?.count, 2)
    }

    func testAddingDoesNotOverwriteWhenLatestGoalCannotBeLoaded() async {
        let service = SelectionGoalService(ids: ["existing"])
        service.failGet = true
        let store = ReadingGoalStore(service: service, today: { self.today })
        let added = await store.addBook("new", year: 2026)
        XCTAssertFalse(added)
        XCTAssertTrue(store.saveFailed)
        XCTAssertEqual(service.putCount, 0)
        XCTAssertEqual(service.ids, ["existing"])
    }

    func testAddingDoesNotOverwriteAnUnrecognisedExistingSelection() async {
        let service = SelectionGoalService(ids: ["existing"])
        service.omitSelection = true
        let store = ReadingGoalStore(service: service, today: { self.today })
        let added = await store.addBook("new", year: 2026)
        XCTAssertFalse(added)
        XCTAssertTrue(store.saveFailed)
        XCTAssertEqual(service.putCount, 0)
    }

    func testHomeFailureOnlyAppearsWhenNothingLoadedYet() async {
        let service = StubGoalService()
        service.failGet = true
        let store = ReadingGoalStore(service: service, today: { self.today })

        XCTAssertTrue(store.isInitialLoading)
        await store.loadIfNeeded()
        XCTAssertTrue(store.hasHomeLoadFailure)

        service.failGet = false
        await store.retry()
        XCTAssertNotNil(store.currentView)
        XCTAssertFalse(store.hasHomeLoadFailure)

        service.failGet = true
        await store.refresh()
        XCTAssertNotNil(store.currentView, "A failed refresh keeps the last good view")
    }

    func testSelectedYearFollowsAccountYearUntilReaderPicksOne() async {
        var accountToday = CalendarDay(year: 2026, month: 12, day: 31)
        let service = StubGoalService()
        let store = ReadingGoalStore(service: service, today: { accountToday })
        XCTAssertEqual(store.selectedYear, 2026)

        accountToday = CalendarDay(year: 2025, month: 12, day: 31)
        await store.refresh()
        XCTAssertEqual(store.currentYear, 2025)
        XCTAssertEqual(store.selectedYear, 2025)
        XCTAssertTrue(store.isEditable(2025))
        XCTAssertFalse(store.isEditable(2024))

        await store.select(year: 2027)
        accountToday = CalendarDay(year: 2026, month: 1, day: 1)
        await store.refresh()
        XCTAssertEqual(store.selectedYear, 2027, "A year the reader picked is kept")
    }

    func testCurrentGoalFollowsAccountYearWhenItChangesDuringLoading() async {
        for refresh in [false, true] {
            var accountToday = CalendarDay(year: 2026, month: 12, day: 31)
            let service = StubGoalService()
            service.onGet = { _ in accountToday = CalendarDay(year: 2027, month: 1, day: 1) }
            let store = ReadingGoalStore(service: service, today: { accountToday })

            if refresh { await store.refresh() } else { await store.loadIfNeeded() }

            XCTAssertEqual(store.selectedYear, 2027)
            XCTAssertEqual(store.currentView?.year, 2027)
            XCTAssertFalse(store.isInitialLoading)
        }
    }

    func testYearChangeKeepsAChosenYearAndLoadsTheNewCurrentGoal() async {
        var accountToday = CalendarDay(year: 2026, month: 12, day: 31)
        let service = StubGoalService()
        let store = ReadingGoalStore(service: service, today: { accountToday })
        await store.select(year: 2028)
        service.onGet = { _ in accountToday = CalendarDay(year: 2027, month: 1, day: 1) }

        await store.refresh()

        XCTAssertEqual(store.selectedYear, 2028)
        XCTAssertEqual(store.selectedView?.year, 2028)
        XCTAssertEqual(store.currentView?.year, 2027)
    }

    func testNewCurrentYearShowsFailureWhenItsGoalCannotLoad() async {
        var accountToday = CalendarDay(year: 2026, month: 12, day: 31)
        let service = StubGoalService()
        service.onGet = { [weak service] _ in
            accountToday = CalendarDay(year: 2027, month: 1, day: 1)
            service?.failGet = true
        }
        let store = ReadingGoalStore(service: service, today: { accountToday })

        await store.refresh()

        XCTAssertTrue(store.hasHomeLoadFailure)
        XCTAssertFalse(store.isInitialLoading)
    }

    func testPastYearsAreReadOnlyAndNeverSaved() async {
        let service = StubGoalService()
        let store = ReadingGoalStore(service: service, today: { self.today })

        XCTAssertFalse(store.isEditable(2025))
        XCTAssertTrue(store.isEditable(2026))
        XCTAssertTrue(store.isEditable(2036))
        XCTAssertFalse(store.isEditable(2037))

        let saved = await store.save(targetBooks: 12, year: 2025)
        XCTAssertFalse(saved)
        XCTAssertTrue(service.puts.isEmpty)
    }

    func testSaveReplacesTheViewAndZeroRemovesTheGoal() async {
        let service = StubGoalService()
        let store = ReadingGoalStore(service: service, today: { self.today })

        let saved = await store.save(targetBooks: 24)
        XCTAssertTrue(saved)
        XCTAssertEqual(store.currentView?.targetBooks, 24)

        _ = await store.save(targetBooks: 0)
        XCTAssertEqual(service.puts.map(\.targetBooks), [24, 0])
        XCTAssertNil(store.currentView?.targetBooks)
        XCTAssertFalse(store.currentView?.hasGoal ?? true)
    }

    func testSaveFailureIsReportedAndCleared() async {
        let service = StubGoalService()
        service.failPut = true
        let store = ReadingGoalStore(service: service, today: { self.today })

        let saved = await store.save(targetBooks: 10)
        XCTAssertFalse(saved)
        XCTAssertTrue(store.saveFailed)
        store.clearSaveFailure()
        XCTAssertFalse(store.saveFailed)
    }

    func testYearSwitcherStopsAtTheRange() async {
        let store = ReadingGoalStore(service: StubGoalService(), today: { self.today })
        XCTAssertEqual(store.selectedYear, 2026)

        await store.showNextYear()
        XCTAssertEqual(store.selectedYear, 2027)
        await store.select(year: 2036)
        await store.showNextYear()
        XCTAssertEqual(store.selectedYear, 2036)
        XCTAssertFalse(store.canShowNextYear)

        await store.select(year: store.years.first ?? 2026)
        XCTAssertFalse(store.canShowPreviousYear)
    }

    func testSessionLossForgetsEveryYear() async {
        let store = ReadingGoalStore(service: StubGoalService(), today: { self.today })
        await store.loadIfNeeded()
        XCTAssertNotNil(store.currentView)

        store.clearForSessionLoss()
        XCTAssertNil(store.currentView)
        XCTAssertTrue(store.viewsByYear.isEmpty)
    }

    func testSaveCompletingAfterSessionLossCannotRepublishOrClearNewSaveState() async {
        let service = SuspendedGoalService()
        let store = ReadingGoalStore(service: service, today: { self.today })

        let oldSave = Task { await store.save(targetBooks: 17) }
        while service.pendingPutCount < 1 { await Task.yield() }

        store.clearForSessionLoss()
        let newSave = Task { await store.save(targetBooks: 22) }
        while service.pendingPutCount < 2 { await Task.yield() }

        service.resumePut(at: 0, targetBooks: 17, year: 2026)
        let oldSaveResult = await oldSave.value
        XCTAssertFalse(oldSaveResult)
        XCTAssertNil(store.currentView)
        XCTAssertTrue(store.isSaving, "An old session must not clear the new session's saving state")
        XCTAssertFalse(store.saveFailed)

        service.resumePut(at: 1, targetBooks: 22, year: 2026)
        let newSaveResult = await newSave.value
        XCTAssertTrue(newSaveResult)
        XCTAssertEqual(store.currentView?.targetBooks, 22)
        XCTAssertFalse(store.isSaving)
    }

    func testLoadInvalidatedBySaveStillClearsItsLoadingMarker() async {
        let service = SuspendedGoalService()
        let store = ReadingGoalStore(service: service, today: { self.today })

        let load = Task { await store.load(year: 2026) }
        while service.pendingGetCount < 1 { await Task.yield() }

        let save = Task { await store.save(targetBooks: 33) }
        while service.pendingPutCount < 1 { await Task.yield() }
        service.resumePut(at: 0, targetBooks: 33, year: 2026)
        let saveResult = await save.value
        XCTAssertTrue(saveResult)
        XCTAssertTrue(store.loadingYears.contains(2026), "The original load is still in flight")

        service.resumeGet(at: 0, year: 2026)
        await load.value

        XCTAssertFalse(store.loadingYears.contains(2026))
        XCTAssertEqual(store.currentView?.targetBooks, 33, "The stale load cannot replace the saved view")
    }

    func testLoadMoreInvalidatedBySaveStillClearsItsLoadingMarker() async {
        let service = SuspendedGoalService()
        let store = ReadingGoalStore(service: service, today: { self.today })

        let initialLoad = Task { await store.load(year: 2026) }
        while service.pendingGetCount < 1 { await Task.yield() }
        service.resumeGet(at: 0, year: 2026, hasNextPage: true)
        await initialLoad.value

        let pageLoad = Task { await store.loadMore(year: 2026, list: .finished) }
        while service.pendingGetCount < 2 { await Task.yield() }
        XCTAssertTrue(store.loadingMoreYears.contains(2026))

        let save = Task { await store.save(targetBooks: 33, year: 2026) }
        while service.pendingPutCount < 1 { await Task.yield() }
        service.resumePut(at: 0, targetBooks: 33, year: 2026)
        let saveResult = await save.value
        XCTAssertTrue(saveResult)
        XCTAssertTrue(store.loadingMoreYears.contains(2026), "The page request is still in flight")

        service.resumeGet(at: 1, year: 2026)
        await pageLoad.value

        XCTAssertFalse(store.loadingMoreYears.contains(2026))
        XCTAssertEqual(store.currentView?.targetBooks, 33, "The superseded page cannot replace the saved view")
    }
}

@MainActor
private final class SelectionGoalService: ReadingGoalFetching {
    var ids: [String]
    var failGet = false
    var omitSelection = false
    private(set) var putCount = 0
    init(ids: [String]) { self.ids = ids }
    func getGoal(year: Int, page: Int) async throws -> ReadingGoalSnapshot {
        if failGet { throw URLError(.notConnectedToInternet) }
        return snapshot(year)
    }
    func putGoal(year: Int, targetBooks: Int, selectedBookIds: [String]?) async throws -> ReadingGoalSnapshot {
        putCount += 1
        ids = selectedBookIds ?? []
        return snapshot(year)
    }
    private func snapshot(_ year: Int) -> ReadingGoalSnapshot {
        ReadingGoalSnapshot(year: year, targetBooks: ids.isEmpty ? nil : ids.count, finishedCount: 0,
            pace: nil, reachedAt: nil, plannedAndFinished: 0,
            goalBooks: omitSelection ? nil : ids.map { ReadingGoalBook(userBookId: $0, bookId: $0, title: $0, coverImageUrl: nil, finishedInGoalYear: false) },
            finishedBooks: ReadingGoalBookPage(items: [], page: 1, limit: 20, hasNextPage: false),
            plannedBooks: ReadingGoalBookPage(items: [], page: 1, limit: 20, hasNextPage: false))
    }
}

@MainActor
private final class StubGoalService: ReadingGoalFetching {
    var failGet = false
    var failPut = false
    var onGet: ((Int) -> Void)?
    private(set) var puts: [PutReadingGoalRequest] = []
    private var target: Int?

    func getGoal(year: Int, page: Int) async throws -> ReadingGoalSnapshot {
        if failGet { throw URLError(.notConnectedToInternet) }
        onGet?(year)
        return snapshot(year: year)
    }

    func putGoal(year: Int, targetBooks: Int, selectedBookIds: [String]?) async throws -> ReadingGoalSnapshot {
        if failPut { throw URLError(.notConnectedToInternet) }
        puts.append(PutReadingGoalRequest(targetBooks: targetBooks))
        target = targetBooks > 0 ? targetBooks : nil
        return snapshot(year: year)
    }

    private func snapshot(year: Int) -> ReadingGoalSnapshot {
        let json = """
        {"year":\(year),"targetBooks":\(target.map(String.init) ?? "null"),"finishedCount":0,
         "pace":null,"reachedAt":null,"plannedAndFinished":0,
         "finishedBooks":{"items":[],"page":1,"limit":20,"hasNextPage":false},
         "plannedBooks":{"items":[],"page":1,"limit":20,"hasNextPage":false}}
        """
        return try! JSONDecoder().decode(ReadingGoalSnapshot.self, from: Data(json.utf8))
    }
}

@MainActor
private final class SuspendedGoalService: ReadingGoalFetching {
    private var putContinuations: [CheckedContinuation<ReadingGoalSnapshot, Error>] = []
    private var getContinuations: [CheckedContinuation<ReadingGoalSnapshot, Error>] = []

    var pendingPutCount: Int { putContinuations.count }
    var pendingGetCount: Int { getContinuations.count }

    func getGoal(year: Int, page: Int) async throws -> ReadingGoalSnapshot {
        try await withCheckedThrowingContinuation { continuation in
            getContinuations.append(continuation)
        }
    }

    func putGoal(year: Int, targetBooks: Int, selectedBookIds: [String]?) async throws -> ReadingGoalSnapshot {
        try await withCheckedThrowingContinuation { continuation in
            putContinuations.append(continuation)
        }
    }

    func resumePut(at index: Int, targetBooks: Int, year: Int) {
        putContinuations[index].resume(returning: snapshot(year: year, targetBooks: targetBooks))
    }

    func resumeGet(at index: Int, year: Int, hasNextPage: Bool = false) {
        getContinuations[index].resume(returning: snapshot(year: year, targetBooks: nil, hasNextPage: hasNextPage))
    }

    private func snapshot(year: Int, targetBooks: Int?, hasNextPage: Bool = false) -> ReadingGoalSnapshot {
        ReadingGoalSnapshot(
            year: year,
            targetBooks: targetBooks,
            finishedCount: 0,
            pace: nil,
            reachedAt: nil,
            plannedAndFinished: 0,
            finishedBooks: ReadingGoalBookPage(items: [], page: 1, limit: 20, hasNextPage: hasNextPage),
            plannedBooks: ReadingGoalBookPage(items: [], page: 1, limit: 20, hasNextPage: false)
        )
    }
}
