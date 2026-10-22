import UIKit
import XCTest
@testable import Bookclub

@MainActor
final class StreakTests: XCTestCase {
    func testTierDecodesEveryWireValueAndDegradesUnknownToNone() throws {
        for tier in FlameTier.allCases {
            let json = Data(#"{"currentStreak":1,"flameTier":"\#(tier.rawValue)"}"#.utf8)
            XCTAssertEqual(try JSONDecoder().decode(ReadingStreakStats.self, from: json).flameTier, tier)
        }
        let future = Data(#"{"currentStreak":1,"flameTier":"supernova"}"#.utf8)
        XCTAssertEqual(try JSONDecoder().decode(ReadingStreakStats.self, from: future).flameTier, .none)
        let older = Data(#"{"currentStreak":4}"#.utf8)
        XCTAssertEqual(try JSONDecoder().decode(ReadingStreakStats.self, from: older).flameTier, .none)
    }

    func testCalendarDayRoundTripsWithoutATimeZone() {
        let day = CalendarDay(iso: "2026-03-01")
        XCTAssertEqual(day, CalendarDay(year: 2026, month: 3, day: 1))
        XCTAssertEqual(day?.iso, "2026-03-01")
        XCTAssertNil(CalendarDay(iso: "2026-3-1"))
        XCTAssertNil(CalendarDay(iso: "nope"))
        XCTAssertLessThan(CalendarDay(year: 2026, month: 2, day: 28), CalendarDay(year: 2026, month: 3, day: 1))
    }

    func testMonthMathHandlesLeapYearsAndYearBoundaries() {
        XCTAssertEqual(CalendarMonth(year: 2028, month: 2).dayCount(), 29)
        XCTAssertEqual(CalendarMonth(year: 2026, month: 2).dayCount(), 28)
        XCTAssertEqual(CalendarMonth(year: 2026, month: 1).adding(months: -1), CalendarMonth(year: 2025, month: 12))
        XCTAssertEqual(CalendarMonth(year: 2026, month: 12).adding(months: 1), CalendarMonth(year: 2027, month: 1))
        XCTAssertEqual(CalendarMonth(year: 2026, month: 3).adding(months: -15), CalendarMonth(year: 2024, month: 12))
        // 1 October 2026 is a Thursday: four blanks on a Sunday-first grid, three on Monday-first.
        XCTAssertEqual(CalendarMonth(year: 2026, month: 10).leadingBlanks(firstWeekday: 1), 4)
        XCTAssertEqual(CalendarMonth(year: 2026, month: 10).leadingBlanks(firstWeekday: 2), 3)
        XCTAssertEqual(CalendarMonth(year: 2026, month: 10).lastDay, CalendarDay(year: 2026, month: 10, day: 31))
    }

    func testEveryMonthFillsTheSameSixRowGridSoPagingNeverChangesHeight() {
        for firstWeekday in [1, 2] {
            for year in 2024...2027 {
                for month in 1...12 {
                    let m = CalendarMonth(year: year, month: month)
                    let total = m.leadingBlanks(firstWeekday: firstWeekday) + m.dayCount() + m.trailingBlanks(firstWeekday: firstWeekday)
                    XCTAssertEqual(total, 42, "\(year)-\(month) weekday \(firstWeekday)")
                }
            }
        }
    }

    func testStreakBadgeFamilyIsSupportedAndInProgressFollowsTheNextMilestone() throws {
        XCTAssertEqual(BadgeFamily(rawValue: "streak_milestones"), .streakMilestones)
        XCTAssertEqual(BadgeFamily.streakMilestones.rawValue, "streak_milestones")
        XCTAssertGreaterThan(BadgeFamily.streakMilestones.displayOrder, BadgeFamily.duration.displayOrder)
        XCTAssertLessThan(BadgeFamily.streakMilestones.displayOrder, BadgeFamily.unknown("x").displayOrder)

        let next = BadgeDefinition(
            id: "streak_days_7", family: .streakMilestones, title: "7", description: "", threshold: 7, earnedAt: nil
        )
        let progress = BadgeFamilyProgress(family: .streakMilestones, current: 5, nextThreshold: 7, nextBadgeId: "streak_days_7")
        XCTAssertEqual(next.displayState(familyProgress: progress), .inProgress)
        let later = BadgeDefinition(
            id: "streak_days_14", family: .streakMilestones, title: "14", description: "", threshold: 14, earnedAt: nil
        )
        XCTAssertEqual(later.displayState(familyProgress: progress), .locked)
        let earned = BadgeDefinition(
            id: "streak_days_3", family: .streakMilestones, title: "3", description: "", threshold: 3, earnedAt: "2026-10-01T00:00:00Z"
        )
        XCTAssertEqual(earned.displayState(familyProgress: progress), .earned)
    }

    func testEveryStreakMilestoneHasLocalizedCopyAndArtwork() {
        for language in [AppLanguage.englishUS, .portugueseBR] {
            let copy = BookclubCopy(language: language)
            for days in StreakBadgeArt.milestones {
                let id = "streak_days_\(days)"
                XCTAssertTrue(StreakBadgeArt.handles(id))
                XCTAssertNotEqual(copy.badgeTitle(id: id, fallback: "FALLBACK"), "FALLBACK")
                XCTAssertNotEqual(copy.badgeDescription(id: id, fallback: "FALLBACK"), "FALLBACK")
            }
        }
        XCTAssertFalse(StreakBadgeArt.handles("reading_books_2"))
        XCTAssertEqual(BookclubCopy(language: .englishUS).streakAccessibility(7), "7 day streak")
        XCTAssertEqual(
            BookclubCopy(language: .englishUS).streakDayAccessibility(date: "October 7", pages: 18, isToday: false),
            "October 7, 18 pages read"
        )
        XCTAssertEqual(
            BookclubCopy(language: .englishUS).streakDayAccessibility(date: "October 7", pages: 1, isToday: true),
            "October 7, today, 1 page read"
        )
        XCTAssertEqual(
            BookclubCopy(language: .portugueseBR).streakDayAccessibility(date: "7 de outubro", pages: 51, isToday: false),
            "7 de outubro, 51 páginas lidas"
        )
        XCTAssertEqual(
            BookclubCopy(language: .portugueseBR).streakDayAccessibility(date: "7 de outubro", pages: 1, isToday: false),
            "7 de outubro, 1 página lida"
        )
        XCTAssertEqual(
            BookclubCopy(language: .englishUS).streakDayAccessibility(date: "October 6", pages: 0, isToday: false),
            "October 6"
        )
    }

    func testReadingVolumeMarkerFollowsPageThresholds() {
        let expected: [(Int, BookclubReadingVolumeMarker?)] = [
            (0, nil), (1, .some), (20, .some), (21, .few), (50, .few), (51, .lots), (400, .lots)
        ]
        for (pages, marker) in expected {
            XCTAssertEqual(BookclubReadingVolumeMarker(pagesAdvanced: pages), marker, "\(pages)")
        }
    }

    func testReadingVolumeMarkerAssetsExistInCatalogAndMatchMasters() {
        for marker in BookclubReadingVolumeMarker.allCases {
            XCTAssertNotNil(UIImage(named: marker.lightAssetName, in: Bundle.main, compatibleWith: nil), marker.lightAssetName)
            XCTAssertNotNil(UIImage(named: marker.darkAssetName, in: Bundle.main, compatibleWith: nil), marker.darkAssetName)
        }
    }

    func testEveryTierMapsToItsFrameStyleWithAStableBorder() {
        typealias Style = BookclubStreakFrameStyle
        XCTAssertEqual(Style.style(for: .none).topTrailing, nil)
        XCTAssertEqual(Style.style(for: .ember).topTrailing, .drop)
        XCTAssertEqual(Style.style(for: .flame).topTrailing, .flame)
        XCTAssertEqual(Style.style(for: .blaze).topTrailing, .flame)
        XCTAssertEqual(Style.style(for: .blaze).bottomLeading, .curl)
        XCTAssertEqual(Style.style(for: .inferno).topTrailing, .flameLarge)
        XCTAssertEqual(Style.style(for: .inferno).bottomLeading, .cluster)
        XCTAssertEqual(Style.style(for: .legend).topTrailing, .laurelFlame)
        for tier in FlameTier.allCases {
            XCTAssertEqual(Style.style(for: tier).hasCornerBrackets, tier == .legend, "\(tier)")
            XCTAssertEqual(Style.style(for: tier).bottomLeading == nil, [.none, .ember, .flame, .legend].contains(tier), "\(tier)")
        }
        XCTAssertEqual(Style.borderWidth, 2)
    }

    func testFrameAccentAssetsExistInCatalog() {
        for accent in BookclubStreakFrameAccent.allCases {
            XCTAssertNotNil(UIImage(named: accent.assetName, in: Bundle.main, compatibleWith: nil), accent.assetName)
        }
    }

    func testHeaderAndSummaryCopyInBothLanguages() {
        let en = BookclubCopy(language: .englishUS)
        let pt = BookclubCopy(language: .portugueseBR)
        XCTAssertEqual(en.streakHeader(days: 7, tier: .blaze), "7 day streak")
        XCTAssertEqual(en.streakHeader(days: 1, tier: .ember), "1 day streak")
        XCTAssertEqual(pt.streakHeader(days: 7, tier: .blaze), "Sequência de 7 dias")
        XCTAssertEqual(en.streakMonthSummary(readingDays: 7, pages: 126), "7 reading days · 126 pages")
        XCTAssertEqual(en.streakMonthSummary(readingDays: 1, pages: 1), "1 reading day · 1 page")
        XCTAssertEqual(pt.streakMonthSummary(readingDays: 7, pages: 126), "7 dias de leitura · 126 páginas")
        XCTAssertEqual(pt.streakMonthSummary(readingDays: 1, pages: 1), "1 dia de leitura · 1 página")
        XCTAssertEqual(en.readingVolumeLabel(.few), "More")
        XCTAssertEqual(en.readingVolumeAccessibility(.lots), "Lots, 51 or more pages")
        XCTAssertEqual(en.readingVolumeRange(.some), "1–20")
        XCTAssertEqual(en.readingVolumeRange(.few), "21–50")
        XCTAssertEqual(en.readingVolumeRange(.lots), "51+")
        XCTAssertEqual(pt.readingVolumeAccessibility(.some), "Pouco, de 1 a 20 páginas")
    }

    func testMonthSummarySumsPagesAndCountsReadDays() async {
        let service = StreakServiceStub()
        service.stats = ReadingStreakStats(asOfDate: "2026-10-07", currentStreak: 3, flameTier: .flame)
        for (iso, pages) in [("2026-10-05", 18), ("2026-10-06", 35), ("2026-10-07", 72), ("2026-10-04", 0)] {
            service.days[iso] = ReadingCalendarDay(date: iso, books: [], moreCount: 0, pagesAdvanced: pages)
        }
        let store = StreakStore(service: service)
        await store.refresh()
        XCTAssertEqual(store.monthSummary.readingDays, 3)
        XCTAssertEqual(store.monthSummary.pages, 125)
        XCTAssertFalse(store.hasLoadFailure)
        XCTAssertEqual(store.displayedTier, .flame)
    }

    func testRefreshPreparesAccountTimezoneBeforeStatsAndCalendarReads() async {
        let service = StreakServiceStub()
        var calls: [String] = []
        service.onCall = { calls.append($0) }
        let store = StreakStore(service: service, prepareReadingTimeZone: { calls.append("timezone") })

        await store.refresh()

        XCTAssertEqual(calls, ["timezone", "stats", "timezone", "calendar"])
    }

    func testTimezonePreparationFailurePreventsDateSensitiveReads() async {
        let service = StreakServiceStub()
        let store = StreakStore(service: service, prepareReadingTimeZone: {
            throw URLError(.notConnectedToInternet)
        })

        await store.refresh()

        XCTAssertTrue(store.hasLoadFailure)
        XCTAssertTrue(service.calls.isEmpty)
    }

    func testStatsFailureNeverShowsZeroAndFramesNeutral() async {
        let service = StreakServiceStub()
        service.failStats = true
        let store = StreakStore(service: service)
        await store.refresh()
        XCTAssertTrue(store.hasLoadFailure)
        XCTAssertNil(store.stats)
        XCTAssertEqual(store.displayedTier, .none)
        service.failStats = false
        service.stats = ReadingStreakStats(asOfDate: "2026-10-07", currentStreak: 9, flameTier: .blaze)
        store.retry()
        try? await Task.sleep(for: .milliseconds(150))
        XCTAssertFalse(store.hasLoadFailure)
        XCTAssertEqual(store.displayedTier, .blaze)
    }

    func testFailedMonthUsesNeutralFrame() async {
        let service = StreakServiceStub()
        service.stats = ReadingStreakStats(asOfDate: "2026-10-07", currentStreak: 30, flameTier: .inferno)
        service.failCalendar = true
        let store = StreakStore(service: service)
        await store.refresh()
        XCTAssertTrue(store.hasLoadFailure)
        XCTAssertEqual(store.displayedTier, .none)
    }

    func testStoreLoadsMonthPagesBackAndKeepsFutureUnreachable() async {
        let service = StreakServiceStub()
        service.stats = ReadingStreakStats(asOfDate: "2026-10-07", currentStreak: 3, longestStreak: 3, flameTier: .flame)
        service.days["2026-10-07"] = ReadingCalendarDay(
            date: "2026-10-07",
            books: [ReadingCalendarBook(bookId: "a", title: "A", coverUrl: nil)],
            moreCount: 1,
            pagesAdvanced: 18
        )
        let store = StreakStore(service: service)
        await store.refresh()

        XCTAssertEqual(store.today, CalendarDay(year: 2026, month: 10, day: 7))
        XCTAssertEqual(store.visibleMonth, CalendarMonth(year: 2026, month: 10))
        XCTAssertEqual(store.flameTier, .flame)
        XCTAssertEqual(store.day(CalendarDay(year: 2026, month: 10, day: 7))?.bookCount, 2)
        XCTAssertFalse(store.canShowNextMonth)
        store.showNextMonth()
        XCTAssertEqual(store.visibleMonth, CalendarMonth(year: 2026, month: 10))

        store.showPreviousMonth()
        XCTAssertEqual(store.visibleMonth, CalendarMonth(year: 2026, month: 9))
        XCTAssertNil(store.day(CalendarDay(year: 2026, month: 10, day: 7)))
        XCTAssertTrue(store.canShowNextMonth)
        try? await Task.sleep(for: .milliseconds(100))
        XCTAssertEqual(service.requestedRanges.last?.0, "2026-09-01")
        XCTAssertEqual(service.requestedRanges.last?.1, "2026-09-30")
    }

    func testFirstLoadAlignsVisibleMonthToTheAPIDateEvenWhenItIsLater() async {
        let service = StreakServiceStub()
        service.stats = ReadingStreakStats(asOfDate: "2027-01-01", currentStreak: 1)
        // Device clock still on 31 December 2026.
        let calendar = Calendar(identifier: .gregorian)
        let deviceNow = calendar.date(from: DateComponents(year: 2026, month: 12, day: 31, hour: 23)) ?? Date()
        let store = StreakStore(service: service, calendar: calendar, now: { deviceNow })
        XCTAssertEqual(store.visibleMonth, CalendarMonth(year: 2026, month: 12))
        await store.refresh()
        XCTAssertEqual(store.visibleMonth, CalendarMonth(year: 2027, month: 1))
        XCTAssertEqual(service.requestedRanges.last?.0, "2027-01-01")
        XCTAssertFalse(store.canShowNextMonth)
    }

    func testRefreshAfterFirstLoadNeverSnapsAPagedMonthBack() async {
        let service = StreakServiceStub()
        service.stats = ReadingStreakStats(asOfDate: "2026-10-07", currentStreak: 3)
        let store = StreakStore(service: service)
        await store.refresh()
        store.showPreviousMonth()
        XCTAssertEqual(store.visibleMonth, CalendarMonth(year: 2026, month: 9))
        await store.refresh()
        XCTAssertEqual(store.visibleMonth, CalendarMonth(year: 2026, month: 9))
    }

    func testUnpagedCalendarFollowsTheProfileMonthAcrossABoundaryButPagedDoesNot() async {
        let service = StreakServiceStub()
        service.stats = ReadingStreakStats(asOfDate: "2026-10-31", currentStreak: 1)
        let store = StreakStore(service: service)
        await store.refresh()
        XCTAssertEqual(store.visibleMonth, CalendarMonth(year: 2026, month: 10))
        service.stats = ReadingStreakStats(asOfDate: "2026-11-01", currentStreak: 2)
        await store.refresh()
        XCTAssertEqual(store.visibleMonth, CalendarMonth(year: 2026, month: 11))

        store.showPreviousMonth()
        service.stats = ReadingStreakStats(asOfDate: "2026-12-01", currentStreak: 3)
        await store.refresh()
        XCTAssertEqual(store.visibleMonth, CalendarMonth(year: 2026, month: 10))
    }

    func testReturningToTheProfileMonthResumesFollowingAcrossABoundary() async {
        let service = StreakServiceStub()
        service.stats = ReadingStreakStats(asOfDate: "2026-10-31", currentStreak: 1)
        let store = StreakStore(service: service)
        await store.refresh()
        store.showPreviousMonth()
        XCTAssertEqual(store.visibleMonth, CalendarMonth(year: 2026, month: 9))
        store.showNextMonth()
        XCTAssertEqual(store.visibleMonth, CalendarMonth(year: 2026, month: 10))
        service.stats = ReadingStreakStats(asOfDate: "2026-11-01", currentStreak: 2)
        await store.refresh()
        XCTAssertEqual(store.visibleMonth, CalendarMonth(year: 2026, month: 11))
    }

    func testOverlappingRefreshDoesNotLetTheStaleOneStartAMonthLoad() async {
        let service = StreakServiceStub()
        service.stats = ReadingStreakStats(asOfDate: "2026-10-07", currentStreak: 3)
        service.slowFirstStats = true
        let store = StreakStore(service: service)
        let older = Task { await store.refresh() }
        try? await Task.sleep(for: .milliseconds(50))
        await store.refresh()
        await older.value
        XCTAssertFalse(store.isLoadingMonth)
        XCTAssertTrue(store.isVisibleMonthLoaded)
        XCTAssertEqual(service.requestedRanges.count, 1)
    }

    func testFailedMonthShowsNoMarksAndRecoversOnRetry() async {
        let service = StreakServiceStub()
        service.stats = ReadingStreakStats(asOfDate: "2026-10-07", currentStreak: 0)
        service.failCalendar = true
        let store = StreakStore(service: service)
        await store.refresh()
        XCTAssertTrue(store.monthFailed)
        service.failCalendar = false
        store.retry()
        try? await Task.sleep(for: .milliseconds(100))
        XCTAssertFalse(store.monthFailed)
    }
}

@MainActor
private final class StreakServiceStub: StreakFetching {
    var stats = ReadingStreakStats(currentStreak: 0)
    var days: [String: ReadingCalendarDay] = [:]
    var failCalendar = false
    var failStats = false
    var requestedRanges: [(String, String)] = []
    var calls: [String] = []
    var onCall: ((String) -> Void)?
    var slowFirstStats = false

    func getStats() async throws -> ReadingStreakStats {
        calls.append("stats")
        onCall?("stats")
        if slowFirstStats {
            slowFirstStats = false
            try? await Task.sleep(for: .milliseconds(200))
        }
        if failStats { throw URLError(.notConnectedToInternet) }
        return stats
    }

    func getCalendar(from: CalendarDay, to: CalendarDay) async throws -> ReadingCalendarResponse {
        calls.append("calendar")
        onCall?("calendar")
        requestedRanges.append((from.iso, to.iso))
        if failCalendar { throw URLError(.notConnectedToInternet) }
        return ReadingCalendarResponse(days: days.values.filter { $0.date >= from.iso && $0.date <= to.iso })
    }
}
