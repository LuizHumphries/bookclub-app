import XCTest
@testable import Bookclub

@MainActor final class ReadingInsightsStoreTests: XCTestCase {
    func testLapsedAccountFetchesUngatedYearsAndOnlyOpensUnlockedYear() async {
        let service = InsightsFixture()
        let store = ReadingInsightsStore(service: service, session: { "a:1" },
            today: { CalendarDay(year: 2026, month: 1, day: 1) }, canOpenNewYears: { false })
        XCTAssertFalse(store.canOpenRetrospectiva)
        await store.refreshUnlockedYears()
        XCTAssertEqual(store.years, [2024])
        XCTAssertTrue(store.canOpenRetrospectiva)
        await store.openRetrospectiva(year: 2025)
        XCTAssertTrue(service.opened.isEmpty, "A GET unlocks a year; never prefetch an unavailable year")
        await store.openRetrospectiva()
        XCTAssertEqual(service.opened, [2024])
        XCTAssertEqual(store.retrospectiva?.year, 2024)
    }
    func testStatsNullsAndAllServerCollectionsSurviveTransientFailure() async throws {
        let service = InsightsFixture()
        let store = ReadingInsightsStore(service: service, session: { "a:1" },
            today: { CalendarDay(year: 2026, month: 10, day: 25) }, canOpenNewYears: { true })
        await store.loadStats(range: .init(from: "2025-01-01", to: "2025-12-31"))
        XCTAssertEqual(service.range?.from, "2025-01-01")
        XCTAssertNil(store.stats?.longestBook)
        XCTAssertNil(store.stats?.averageDaysToFinish)
        XCTAssertEqual(store.stats?.goalHistory.first?.year, 2024)
        service.fail = true; await store.refreshStats()
        XCTAssertTrue(store.statsFailed)
        XCTAssertNotNil(store.stats)
        store.clearForSessionLoss()
        XCTAssertNil(store.stats); XCTAssertTrue(store.unlockedYears.isEmpty)
    }
    func testHeldPrivateResultCannotPublishAcrossSession() async {
        let service = InsightsFixture(); var scope: String? = "a:1"
        service.onStats = { scope = "b:2" }
        let store = ReadingInsightsStore(service: service, session: { scope },
            today: { CalendarDay(year: 2026, month: 10, day: 25) }, canOpenNewYears: { true })
        await store.loadStats()
        XCTAssertNil(store.stats)
    }
}
@MainActor private final class InsightsFixture: ReadingInsightsFetching {
    var opened: [Int] = []; var fail = false; var range: ReadingInsightsRange?; var onStats: () -> Void = {}
    func getUnlockedYears() async throws -> UnlockedRetrospectivaYears { .init(years: [2024]) }
    func getAdvancedStats(range: ReadingInsightsRange?) async throws -> AdvancedStatsSnapshot {
        self.range = range; onStats()
        if fail { throw URLError(.notConnectedToInternet) }
        return try JSONDecoder().decode(AdvancedStatsSnapshot.self, from: Data("""
        {"timeZone":"America/Sao_Paulo","from":"2025-01-01","to":"2025-12-31","booksFinished":0,"pagesFinished":0,"dnfCount":0,"averageDaysToFinish":null,"longestBook":null,"shortestBook":null,"genres":[],"authors":[],"ratingDistribution":[],"monthly":[],"goalHistory":[{"year":2024,"targetBooks":12,"finishedCount":10,"reached":false}]}
        """.utf8))
    }
    func getRetrospectiva(year: Int) async throws -> RetrospectivaSnapshot {
        opened.append(year)
        return .init(year: year, timeZone: "America/Sao_Paulo", totals: .init(booksFinished: 0, pagesFinished: 0, dnfCount: 0,
            averageDaysToFinish: nil, longestBook: nil, shortestBook: nil), goal: nil, topGenres: [], topAuthors: [],
            bestRatedBook: nil, firstBook: nil, lastBook: nil, streakRecord: 0, heatmap: [], clubsReadWith: [])
    }
}
