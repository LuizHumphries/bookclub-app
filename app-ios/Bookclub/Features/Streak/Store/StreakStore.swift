import Foundation
import Observation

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
    @ObservationIgnored private let prepareReadingTimeZone: @MainActor () async throws -> Void
    private var loadedMonth: CalendarMonth?
    @ObservationIgnored private var generation = 0
    @ObservationIgnored private var readerPaged = false

    init(
        service: any StreakFetching,
        calendar: Calendar = .current,
        now: @escaping () -> Date = Date.init,
        prepareReadingTimeZone: @escaping @MainActor () async throws -> Void = {}
    ) {
        self.service = service
        self.calendar = calendar
        self.now = now
        self.prepareReadingTimeZone = prepareReadingTimeZone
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
        do {
            try await prepareReadingTimeZone()
        } catch is CancellationError {
            return
        } catch {
            guard token == generation else { return }
            statsFailed = true
            monthFailed = true
            return
        }
        guard token == generation else { return }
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
            try await prepareReadingTimeZone()
            let response = try await service.getCalendar(from: month.firstDay, to: month.lastDay)
            guard token == generation, month == visibleMonth else { return }
            daysByDate = Dictionary(response.days.map { ($0.date, $0) }, uniquingKeysWith: { $1 })
            loadedMonth = month
            monthFailed = false
        } catch is CancellationError {
            return
        } catch {
            guard token == generation, month == visibleMonth else { return }
            if loadedMonth != month { daysByDate = [:] }
            monthFailed = true
        }
    }
}
