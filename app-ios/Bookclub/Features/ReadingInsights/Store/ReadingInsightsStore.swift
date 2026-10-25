import Foundation
import Observation

@MainActor @Observable
final class ReadingInsightsStore {
    private(set) var stats: AdvancedStatsSnapshot?
    private(set) var isLoadingStats = false
    private(set) var statsFailed = false
    private(set) var unlockedYears: [Int] = []
    private(set) var yearsLoaded = false
    private(set) var retrospectiva: RetrospectivaSnapshot?
    private(set) var selectedYear: Int?
    private(set) var isLoadingRetrospectiva = false
    private(set) var retrospectivaErrorCode: String?
    private(set) var yearsFailed = false
    @ObservationIgnored private let service: any ReadingInsightsFetching
    @ObservationIgnored private let session: () -> String?
    @ObservationIgnored private let today: () -> CalendarDay
    @ObservationIgnored private let canOpenNewYears: () -> Bool
    @ObservationIgnored private let prepareReadingTimeZone: () async throws -> Void
    @ObservationIgnored private let onPerkRejected: (EntitlementPerk) async -> Void
    @ObservationIgnored private var statsGeneration = 0
    @ObservationIgnored private var yearsGeneration = 0
    @ObservationIgnored private var storyGeneration = 0
    @ObservationIgnored private var requestedRange: ReadingInsightsRange?

    init(service: any ReadingInsightsFetching, session: @escaping () -> String?, today: @escaping () -> CalendarDay,
         canOpenNewYears: @escaping () -> Bool, prepareReadingTimeZone: @escaping () async throws -> Void = {},
         onPerkRejected: @escaping (EntitlementPerk) async -> Void = { _ in }) {
        self.service = service; self.session = session; self.today = today
        self.canOpenNewYears = canOpenNewYears; self.prepareReadingTimeZone = prepareReadingTimeZone
        self.onPerkRejected = onPerkRejected
    }
    var canOpenRetrospectiva: Bool { canOpenNewYears() || !unlockedYears.isEmpty }
    var years: [Int] {
        let current = min(2200, max(2000, today().year))
        return canOpenNewYears() ? Array(Set(unlockedYears + Array(2000...current))).sorted(by: >) : unlockedYears
    }
    func loadStats(range: ReadingInsightsRange? = nil) async {
        guard let scope = session() else { return }
        requestedRange = range; statsGeneration += 1
        let token = statsGeneration
        isLoadingStats = true; statsFailed = false
        defer { if statsGeneration == token { isLoadingStats = false } }
        do {
            try await prepareReadingTimeZone()
            guard !Task.isCancelled, session() == scope, statsGeneration == token else { return }
            let value = try await service.getAdvancedStats(range: range)
            guard !Task.isCancelled, session() == scope, statsGeneration == token else { return }
            stats = value
        } catch is CancellationError {} catch {
            guard session() == scope, statsGeneration == token else { return }
            statsFailed = true
            if (error as? APIClientError)?.errorCode?.rawValue == "PERK_REQUIRED" { await onPerkRejected(.advancedStats) }
        }
    }
    func refreshStats() async { await loadStats(range: requestedRange) }
    func refreshUnlockedYears() async {
        guard let scope = session() else { return }
        yearsGeneration += 1; let token = yearsGeneration
        do {
            let value = try await service.getUnlockedYears()
            guard !Task.isCancelled, session() == scope, yearsGeneration == token else { return }
            unlockedYears = value.years; yearsLoaded = true; yearsFailed = false
        } catch is CancellationError {} catch {
            if session() == scope, yearsGeneration == token { yearsFailed = true }
        }
    }
    /// This GET intentionally unlocks the chosen year. Never prefetch other years.
    func openRetrospectiva(year: Int? = nil) async {
        guard let scope = session() else { return }
        let chosen = year ?? selectedYear ?? unlockedYears.first ?? min(2200, max(2000, today().year - 1))
        guard years.contains(chosen) else { return }
        selectedYear = chosen; storyGeneration += 1
        let token = storyGeneration
        isLoadingRetrospectiva = true; retrospectivaErrorCode = nil
        if retrospectiva?.year != chosen { retrospectiva = nil }
        defer { if storyGeneration == token { isLoadingRetrospectiva = false } }
        do {
            try await prepareReadingTimeZone()
            guard !Task.isCancelled, session() == scope, storyGeneration == token else { return }
            let value = try await service.getRetrospectiva(year: chosen)
            guard !Task.isCancelled, session() == scope, storyGeneration == token else { return }
            retrospectiva = value
            await refreshUnlockedYears()
        } catch is CancellationError {} catch {
            guard session() == scope, storyGeneration == token else { return }
            retrospectivaErrorCode = (error as? APIClientError)?.errorCode?.rawValue ?? "REQUEST_FAILED"
            if retrospectivaErrorCode == "PERK_REQUIRED" { await onPerkRejected(.retrospectiva); await refreshUnlockedYears() }
        }
    }
    func clearForSessionLoss() {
        statsGeneration += 1; yearsGeneration += 1; storyGeneration += 1
        stats = nil; retrospectiva = nil; unlockedYears = []; selectedYear = nil
        yearsLoaded = false; yearsFailed = false; statsFailed = false; retrospectivaErrorCode = nil
        isLoadingStats = false; isLoadingRetrospectiva = false; requestedRange = nil
    }
}
