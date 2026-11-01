import Foundation
import Observation

/// Session-owned reading-goal state: one view per calendar year, the year the Meta de
/// leitura screen is showing, and the goal editor's in-flight save. Home reads the
/// current year; the screen reads whichever year the reader switched to.
@MainActor
@Observable
final class ReadingGoalStore {
    /// How far back the year switcher goes. Past years are read-only.
    static let yearsBack = 5
    /// The API accepts the current year and ten ahead.
    static let yearsAhead = 10

    private(set) var viewsByYear: [Int: ReadingGoalSnapshot] = [:]
    private(set) var failedYears: Set<Int> = []
    private(set) var loadingYears: Set<Int> = []
    private(set) var loadingMoreYears: Set<Int> = []
    private(set) var isSaving = false
    private(set) var saveFailed = false
    private(set) var saveAtLimit = false
    var selectedYear: Int

    @ObservationIgnored private let service: any ReadingGoalFetching
    @ObservationIgnored private let todayProvider: () -> CalendarDay
    @ObservationIgnored private let prepareReadingTimeZone: @MainActor () async throws -> Void
    @ObservationIgnored private var generations: [Int: Int] = [:]
    @ObservationIgnored private var loadGenerations: [Int: Int] = [:]
    @ObservationIgnored private var sessionGeneration = 0
    /// Until the reader picks a year, the screen follows the account-local current year as it becomes known.
    @ObservationIgnored private var hasChosenYear = false

    init(
        service: any ReadingGoalFetching,
        today: @escaping () -> CalendarDay = { CalendarDay(Date()) },
        prepareReadingTimeZone: @escaping @MainActor () async throws -> Void = {}
    ) {
        self.service = service
        self.todayProvider = today
        self.prepareReadingTimeZone = prepareReadingTimeZone
        self.selectedYear = today().year
    }

    /// The reader's "today" year, following the profile time zone when the shell supplies it.
    var currentYear: Int { todayProvider().year }
    var years: [Int] { Array((currentYear - Self.yearsBack)...(currentYear + Self.yearsAhead)) }
    var canShowPreviousYear: Bool { selectedYear > years.first ?? selectedYear }
    var canShowNextYear: Bool { selectedYear < years.last ?? selectedYear }
    func isEditable(_ year: Int) -> Bool { year >= currentYear && year <= currentYear + Self.yearsAhead }

    var currentView: ReadingGoalSnapshot? { viewsByYear[currentYear] }
    var selectedView: ReadingGoalSnapshot? { viewsByYear[selectedYear] }
    var isInitialLoading: Bool { currentView == nil && !failedYears.contains(currentYear) }
    var hasHomeLoadFailure: Bool { currentView == nil && failedYears.contains(currentYear) }
    var isSelectedLoading: Bool { selectedView == nil && !failedYears.contains(selectedYear) }
    var selectedFailed: Bool { selectedView == nil && failedYears.contains(selectedYear) }

    func loadIfNeeded() async { await loadCurrentYear(refresh: false) }

    /// Reloads the current year and, when different, the year on screen.
    func refresh() async { await loadCurrentYear(refresh: true) }

    private func loadCurrentYear(refresh: Bool) async {
        let sessionToken = sessionGeneration
        while !Task.isCancelled {
            let year = currentYear
            if !hasChosenYear { selectedYear = year }
            if refresh || viewsByYear[year] == nil { await load(year: year) }
            guard sessionGeneration == sessionToken else { return }
            // The account-local year can change while the request is in flight.
            if currentYear != year { continue }
            if refresh, selectedYear != year { await load(year: selectedYear) }
            guard sessionGeneration == sessionToken else { return }
            if currentYear == year { return }
        }
    }

    func select(year: Int) async {
        guard years.contains(year) else { return }
        hasChosenYear = true
        selectedYear = year
        await load(year: year)
    }

    func showPreviousYear() async { if canShowPreviousYear { await select(year: selectedYear - 1) } }
    func showNextYear() async { if canShowNextYear { await select(year: selectedYear + 1) } }

    func retry() async { await load(year: selectedYear) }

    func load(year: Int) async {
        let sessionToken = sessionGeneration
        loadGenerations[year, default: 0] += 1
        let loadToken = loadGenerations[year] ?? 0
        generations[year, default: 0] += 1
        let token = generations[year] ?? 0
        loadingYears.insert(year)
        defer {
            if sessionGeneration == sessionToken, loadGenerations[year] == loadToken {
                loadingYears.remove(year)
            }
        }
        do {
            try await prepareReadingTimeZone()
            let view = try await service.getGoal(year: year, page: 1)
            guard sessionGeneration == sessionToken, generations[year] == token else { return }
            viewsByYear[year] = view
            failedYears.remove(year)
        } catch is CancellationError {
            return
        } catch {
            guard sessionGeneration == sessionToken, generations[year] == token else { return }
            // A failed refresh keeps the last good view; only a first load shows failure.
            if viewsByYear[year] == nil { failedYears.insert(year) }
        }
    }

    /// Sets the goal for the selected year; `0` removes it. Returns whether it saved.
    @discardableResult
    func save(targetBooks: Int, year: Int? = nil, selectedBookIds: [String]? = nil) async -> Bool {
        let year = year ?? selectedYear
        guard isEditable(year), !isSaving else { return false }
        let sessionToken = sessionGeneration
        isSaving = true
        saveFailed = false
        saveAtLimit = false
        defer { if sessionGeneration == sessionToken { isSaving = false } }
        do {
            let view = try await service.putGoal(year: year, targetBooks: targetBooks, selectedBookIds: selectedBookIds)
            guard sessionGeneration == sessionToken else { return false }
            generations[year, default: 0] += 1
            viewsByYear[year] = view
            failedYears.remove(year)
            return true
        } catch {
            guard sessionGeneration == sessionToken else { return false }
            saveFailed = true
            return false
        }
    }

    func clearSaveFailure() { saveFailed = false; saveAtLimit = false }

    /// Adds one owned book to the latest selection for this year.
    @discardableResult
    func addBook(_ bookID: String, year: Int) async -> Bool {
        guard isEditable(year), !isSaving else { return false }
        let sessionToken = sessionGeneration
        isSaving = true
        saveFailed = false
        saveAtLimit = false
        defer { if sessionGeneration == sessionToken { isSaving = false } }
        do {
            try await prepareReadingTimeZone()
            let latest = try await service.getGoal(year: year, page: 1)
            guard sessionGeneration == sessionToken else { return false }
            guard let books = latest.goalBooks ?? (latest.hasGoal ? nil : []) else {
                saveFailed = true
                return false
            }
            var ids = Set(books.map(\.userBookId))
            if ids.contains(bookID) {
                generations[year, default: 0] += 1
                viewsByYear[year] = latest
                failedYears.remove(year)
                return true
            }
            guard ids.count < 500 else { saveFailed = true; saveAtLimit = true; return false }
            ids.insert(bookID)
            let saved = try await service.putGoal(year: year, targetBooks: ids.count, selectedBookIds: ids.sorted())
            guard sessionGeneration == sessionToken else { return false }
            generations[year, default: 0] += 1
            viewsByYear[year] = saved
            failedYears.remove(year)
            return true
        } catch {
            guard sessionGeneration == sessionToken else { return false }
            saveFailed = true
            return false
        }
    }

    /// Appends the next page of one list. `finished` and `planned` page independently on
    /// the server, but the request carries one `page`, so each list tracks its own.
    func loadMore(year: Int, list: ReadingGoalList) async {
        guard let view = viewsByYear[year], !loadingMoreYears.contains(year) else { return }
        loadingMoreYears.insert(year)
        let sessionToken = sessionGeneration
        let token = generations[year] ?? 0
        defer {
            if sessionGeneration == sessionToken { loadingMoreYears.remove(year) }
        }
        do {
            switch list {
            case .finished:
                guard view.finishedBooks.hasNextPage else { return }
                let next = try await service.getGoal(year: year, page: view.finishedBooks.page + 1)
                guard sessionGeneration == sessionToken, generations[year] == token, var latest = viewsByYear[year] else { return }
                let known = Set(latest.finishedBooks.items.map(\.id))
                latest.finishedBooks = ReadingGoalBookPage(
                    items: latest.finishedBooks.items + next.finishedBooks.items.filter { !known.contains($0.id) },
                    page: next.finishedBooks.page,
                    limit: next.finishedBooks.limit,
                    hasNextPage: next.finishedBooks.hasNextPage
                )
                viewsByYear[year] = latest
            case .planned:
                guard view.plannedBooks.hasNextPage else { return }
                let next = try await service.getGoal(year: year, page: view.plannedBooks.page + 1)
                guard sessionGeneration == sessionToken, generations[year] == token, var latest = viewsByYear[year] else { return }
                let known = Set(latest.plannedBooks.items.map(\.id))
                latest.plannedBooks = ReadingGoalBookPage(
                    items: latest.plannedBooks.items + next.plannedBooks.items.filter { !known.contains($0.id) },
                    page: next.plannedBooks.page,
                    limit: next.plannedBooks.limit,
                    hasNextPage: next.plannedBooks.hasNextPage
                )
                viewsByYear[year] = latest
            }
        } catch {
            // The list keeps what it has; the button stays for another try.
        }
    }

    func clearForSessionLoss() {
        sessionGeneration += 1
        for year in generations.keys { generations[year, default: 0] += 1 }
        loadGenerations.removeAll()
        viewsByYear = [:]
        failedYears = []
        loadingYears = []
        loadingMoreYears = []
        isSaving = false
        hasChosenYear = false
        saveFailed = false
        saveAtLimit = false
        selectedYear = currentYear
    }
}

enum ReadingGoalList: Equatable, Sendable { case finished, planned }
