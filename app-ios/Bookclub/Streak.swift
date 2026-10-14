import Foundation
import Observation

/// The API-owned flame tier. The client only maps it to tokens; thresholds live in the API.
enum FlameTier: String, Sendable, CaseIterable {
    case none, ember, flame, blaze, inferno, legend

    /// An unknown future tier degrades to `none` rather than failing the Home page.
    init(wire: String?) {
        self = wire.flatMap(FlameTier.init(rawValue:)) ?? .none
    }
}

extension FlameTier: Decodable {
    init(from decoder: any Decoder) throws {
        self.init(wire: try? decoder.singleValueContainer().decode(String.self))
    }
}

/// The streak summary from `GET /v1/reading-stats`. Only the streak fields are read.
struct ReadingStreakStats: Decodable, Equatable, Sendable {
    let timeZone: String?
    let asOfDate: String?
    let currentStreak: Int
    let longestStreak: Int
    let flameTier: FlameTier

    init(
        timeZone: String? = nil,
        asOfDate: String? = nil,
        currentStreak: Int,
        longestStreak: Int = 0,
        flameTier: FlameTier = .none
    ) {
        self.timeZone = timeZone
        self.asOfDate = asOfDate
        self.currentStreak = currentStreak
        self.longestStreak = longestStreak
        self.flameTier = flameTier
    }

    private enum CodingKeys: String, CodingKey {
        case timeZone, asOfDate, currentStreak, longestStreak, flameTier
    }

    init(from decoder: any Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        self.init(
            timeZone: try container.decodeIfPresent(String.self, forKey: .timeZone),
            asOfDate: try container.decodeIfPresent(String.self, forKey: .asOfDate),
            currentStreak: try container.decode(Int.self, forKey: .currentStreak),
            longestStreak: try container.decodeIfPresent(Int.self, forKey: .longestStreak) ?? 0,
            // The tier is an additive field, so an older API simply has no tier.
            flameTier: try container.decodeIfPresent(FlameTier.self, forKey: .flameTier) ?? .none
        )
    }
}

struct ReadingCalendarBook: Decodable, Hashable, Sendable {
    let bookId: String
    let title: String
    let coverUrl: String?
}

struct ReadingCalendarDay: Decodable, Hashable, Sendable {
    let date: String
    let books: [ReadingCalendarBook]
    let moreCount: Int
    /// Pages advanced that day (API `pagesAdvanced`, integer >= 0).
    let pagesAdvanced: Int

    /// Books read on the day, including the ones beyond the three the API lists.
    var bookCount: Int { max(books.count + moreCount, 1) }
}

struct ReadingCalendarResponse: Decodable, Hashable, Sendable {
    let days: [ReadingCalendarDay]
}

/// A calendar date without a time zone. Dates stay as components end to end so a day can
/// never move across midnight through a UTC round trip.
struct CalendarDay: Hashable, Comparable, Sendable {
    let year: Int
    let month: Int
    let day: Int

    init(year: Int, month: Int, day: Int) {
        self.year = year
        self.month = month
        self.day = day
    }

    /// Parses `YYYY-MM-DD`.
    init?(iso: String) {
        let parts = iso.split(separator: "-", omittingEmptySubsequences: false)
        guard parts.count == 3, parts[0].count == 4, parts[1].count == 2, parts[2].count == 2,
              let year = Int(parts[0]), let month = Int(parts[1]), let day = Int(parts[2]),
              (1...12).contains(month), (1...31).contains(day) else { return nil }
        self.init(year: year, month: month, day: day)
    }

    init(_ date: Date, calendar: Calendar = .current) {
        let parts = calendar.dateComponents([.year, .month, .day], from: date)
        self.init(year: parts.year ?? 1970, month: parts.month ?? 1, day: parts.day ?? 1)
    }

    var iso: String { String(format: "%04d-%02d-%02d", year, month, day) }

    static func < (lhs: CalendarDay, rhs: CalendarDay) -> Bool {
        (lhs.year, lhs.month, lhs.day) < (rhs.year, rhs.month, rhs.day)
    }
}

struct CalendarMonth: Hashable, Comparable, Sendable {
    let year: Int
    let month: Int

    init(year: Int, month: Int) {
        self.year = year
        self.month = month
    }

    init(containing day: CalendarDay) {
        self.init(year: day.year, month: day.month)
    }

    static func < (lhs: CalendarMonth, rhs: CalendarMonth) -> Bool {
        (lhs.year, lhs.month) < (rhs.year, rhs.month)
    }

    func adding(months delta: Int) -> CalendarMonth {
        let index = year * 12 + (month - 1) + delta
        return CalendarMonth(year: Int((Double(index) / 12).rounded(.down)), month: ((index % 12) + 12) % 12 + 1)
    }

    var firstDay: CalendarDay { CalendarDay(year: year, month: month, day: 1) }

    func dayCount(calendar: Calendar = Calendar(identifier: .gregorian)) -> Int {
        var calendar = calendar
        calendar.timeZone = TimeZone(secondsFromGMT: 0) ?? calendar.timeZone
        let date = calendar.date(from: DateComponents(year: year, month: month, day: 1)) ?? Date(timeIntervalSince1970: 0)
        return calendar.range(of: .day, in: .month, for: date)?.count ?? 30
    }

    var lastDay: CalendarDay { CalendarDay(year: year, month: month, day: dayCount()) }

    /// Empty cells before day 1 so the grid starts on the reader's first weekday.
    func leadingBlanks(firstWeekday: Int) -> Int {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(secondsFromGMT: 0) ?? calendar.timeZone
        guard let date = calendar.date(from: DateComponents(year: year, month: month, day: 1)) else { return 0 }
        let weekday = calendar.component(.weekday, from: date)
        return (weekday - firstWeekday + 7) % 7
    }

    /// Grid rows every month occupies (6 x 7), so paging never changes the calendar's height.
    static let gridWeekRows = 6
    static var gridCellCount: Int { gridWeekRows * 7 }

    /// Trailing empty cells that pad the month out to the fixed grid.
    func trailingBlanks(firstWeekday: Int) -> Int {
        max(0, Self.gridCellCount - leadingBlanks(firstWeekday: firstWeekday) - dayCount())
    }

    /// A localized month and year title built from components, not from the device time zone.
    func title(locale: Locale) -> String {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(secondsFromGMT: 0) ?? calendar.timeZone
        guard let date = calendar.date(from: DateComponents(year: year, month: month, day: 1)) else { return "" }
        let formatter = DateFormatter()
        formatter.locale = locale
        formatter.calendar = calendar
        formatter.timeZone = calendar.timeZone
        formatter.setLocalizedDateFormatFromTemplate("MMMM yyyy")
        return formatter.string(from: date)
    }
}

@MainActor
protocol StreakFetching: Sendable {
    func getStats() async throws -> ReadingStreakStats
    func getCalendar(from: CalendarDay, to: CalendarDay) async throws -> ReadingCalendarResponse
}

@MainActor
final class StreakService: StreakFetching {
    private let client: APIClient

    init(client: APIClient) {
        self.client = client
    }

    func getStats() async throws -> ReadingStreakStats {
        try await client.get(
            path: "v1/reading-stats",
            cachePolicy: .reloadRevalidatingCacheData,
            response: ReadingStreakStats.self,
            authenticated: true
        ).value
    }

    func getCalendar(from: CalendarDay, to: CalendarDay) async throws -> ReadingCalendarResponse {
        try await client.get(
            path: "v1/reading-calendar",
            query: [
                URLQueryItem(name: "from", value: from.iso),
                URLQueryItem(name: "to", value: to.iso)
            ],
            cachePolicy: .reloadRevalidatingCacheData,
            response: ReadingCalendarResponse.self,
            authenticated: true
        ).value
    }
}

/// Session-owned Home streak state. A failed load keeps the last good snapshot and simply
/// shows nothing for a first failure; the streak is decoration, never a blocking error.
@MainActor
@Observable
final class StreakStore {
    private(set) var stats: ReadingStreakStats?
    private(set) var visibleMonth: CalendarMonth
    private(set) var daysByDate: [String: ReadingCalendarDay] = [:]
    private(set) var isLoadingMonth = false
    private(set) var monthFailed = false
    private(set) var statsFailed = false

    @ObservationIgnored private let service: any StreakFetching
    @ObservationIgnored private let calendar: Calendar
    @ObservationIgnored private let now: () -> Date
    private var loadedMonth: CalendarMonth?
    @ObservationIgnored private var generation = 0
    @ObservationIgnored private var readerPaged = false

    init(service: any StreakFetching, calendar: Calendar = .current, now: @escaping () -> Date = Date.init) {
        self.service = service
        self.calendar = calendar
        self.now = now
        self.visibleMonth = CalendarMonth(containing: CalendarDay(now(), calendar: calendar))
    }

    /// The reader's "today". The API's own date wins because the API convention reading-dates.md (docs/conventions/reading-dates.md in bookclub-api) counts days in the
    /// reader's profile time zone, which can differ from the device's.
    var today: CalendarDay {
        if let iso = stats?.asOfDate, let day = CalendarDay(iso: iso) { return day }
        return CalendarDay(now(), calendar: calendar)
    }

    var currentMonth: CalendarMonth { CalendarMonth(containing: today) }
    var canShowNextMonth: Bool { visibleMonth < currentMonth }
    var currentStreak: Int { stats?.currentStreak ?? 0 }
    var flameTier: FlameTier { stats?.flameTier ?? .none }

    /// Streak or reading history could not be loaded. Views show "unavailable", never zero.
    var hasLoadFailure: Bool { statsFailed || monthFailed }

    /// The tier the frame shows: neutral on failure so a stale or unknown tier is never claimed.
    var displayedTier: FlameTier { hasLoadFailure ? .none : flameTier }

    /// The visible month's calendar response has arrived and no request is in flight. The month
    /// summary stays hidden until then, so a pending request never reads as "0 reading days".
    var isVisibleMonthLoaded: Bool { loadedMonth == visibleMonth && !isLoadingMonth }

    /// Reading days and pages advanced across the visible month.
    var monthSummary: (readingDays: Int, pages: Int) {
        let read = daysByDate.values.filter { $0.pagesAdvanced > 0 }
        return (read.count, read.reduce(0) { $0 + $1.pagesAdvanced })
    }

    func loadIfNeeded() async {
        if stats == nil { await refresh() }
    }

    /// Reloads the stats and the visible month. Called on appear and after a badge-affecting
    /// mutation, which is also the moment progress can extend the streak.
    func refresh() async {
        generation += 1
        let token = generation
        async let statsResult: ReadingStreakStats? = try? await service.getStats()
        let fetched = await statsResult
        if token == generation { statsFailed = fetched == nil }
        if let fresh = fetched, token == generation {
            let isFirstLoad = stats == nil
            stats = fresh
            // The API's date is authoritative for the reader's month, whichever side of the
            // device month it falls on (device Dec 31, profile time zone already Jan 1).
            // Follow the profile month until the reader pages on purpose: first load, or a
            // month boundary crossed between launches (Oct 31 load, reopened on Nov 1).
            if isFirstLoad || !readerPaged { visibleMonth = currentMonth }
        }
        // A newer refresh or paging action superseded this one: it must not start a month load
        // (which would raise isLoadingMonth with no generation-matched reset).
        guard token == generation else { return }
        await loadMonth(visibleMonth, token: token)
    }

    func showPreviousMonth() {
        readerPaged = true
        visibleMonth = visibleMonth.adding(months: -1)
        readerPaged = visibleMonth != currentMonth
        clearMarksForPaging()
        reloadVisibleMonth()
    }

    func showNextMonth() {
        guard canShowNextMonth else { return }
        readerPaged = true
        visibleMonth = visibleMonth.adding(months: 1)
        readerPaged = visibleMonth != currentMonth
        clearMarksForPaging()
        reloadVisibleMonth()
    }

    func day(_ day: CalendarDay) -> ReadingCalendarDay? {
        daysByDate[day.iso]
    }

    /// Marks from the month being left must never sit on the month being shown.
    private func clearMarksForPaging() {
        daysByDate = [:]
        loadedMonth = nil
        monthFailed = false
    }

    func retry() { Task { await refresh() } }

    private func reloadVisibleMonth() {
        generation += 1
        let token = generation
        Task { await loadMonth(visibleMonth, token: token) }
    }

    private func loadMonth(_ month: CalendarMonth, token: Int) async {
        isLoadingMonth = true
        defer { if token == generation { isLoadingMonth = false } }
        do {
            let response = try await service.getCalendar(from: month.firstDay, to: month.lastDay)
            guard token == generation, month == visibleMonth else { return }
            daysByDate = Dictionary(response.days.map { ($0.date, $0) }, uniquingKeysWith: { $1 })
            loadedMonth = month
            monthFailed = false
        } catch {
            guard token == generation, month == visibleMonth else { return }
            if loadedMonth != month { daysByDate = [:] }
            monthFailed = true
        }
    }
}
