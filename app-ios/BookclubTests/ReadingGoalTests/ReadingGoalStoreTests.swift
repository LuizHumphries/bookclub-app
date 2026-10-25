import XCTest
@testable import Bookclub

@MainActor
final class ReadingGoalStoreTests: XCTestCase {
    private let today = CalendarDay(year: 2026, month: 10, day: 25)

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
}

@MainActor
private final class StubGoalService: ReadingGoalFetching {
    var failGet = false
    var failPut = false
    private(set) var puts: [PutReadingGoalRequest] = []
    private var target: Int?

    func getGoal(year: Int, page: Int) async throws -> ReadingGoalSnapshot {
        if failGet { throw URLError(.notConnectedToInternet) }
        return snapshot(year: year)
    }

    func putGoal(year: Int, targetBooks: Int) async throws -> ReadingGoalSnapshot {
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
