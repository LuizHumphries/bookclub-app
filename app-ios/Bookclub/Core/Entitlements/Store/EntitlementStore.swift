import Foundation
import Observation

@MainActor @Observable
final class EntitlementStore {
    private(set) var snapshot: EntitlementCapabilities?
    private(set) var isRefreshing = false
    @ObservationIgnored private let service: any EntitlementFetching
    @ObservationIgnored private let session: () -> String?
    @ObservationIgnored private var generation = 0
    @ObservationIgnored private var request: Task<Void, Never>?

    init(service: any EntitlementFetching, session: @escaping () -> String?) {
        self.service = service
        self.session = session
    }

    /// Required foreground and post-mutation reads supersede older requests; load-if-needed callers may coalesce.
    func refresh(force: Bool = false) async {
        guard let scope = session() else { clearForSessionLoss(); return }
        if !force, let request { await request.value; return }
        generation += 1
        let token = generation
        request?.cancel()
        isRefreshing = true
        let task = Task { [self] in
            do {
                let value = try await service.getCapabilities()
                guard !Task.isCancelled, generation == token, session() == scope else { return }
                snapshot = value
            } catch { /* A failed refresh retains the last same-session projection. */ }
        }
        request = task
        await task.value
        if generation == token { request = nil; isRefreshing = false }
    }

    /// PERK_REQUIRED is authoritative even if the capabilities refresh subsequently fails.
    func reject(_ perk: EntitlementPerk) {
        generation += 1; request?.cancel(); request = nil; isRefreshing = false
        guard let value = snapshot else { return }
        snapshot = .init(perks: .init(
            advancedStats: perk == .advancedStats ? false : value.perks.advancedStats,
            retrospectiva: perk == .retrospectiva ? false : value.perks.retrospectiva,
            libraryImport: perk == .libraryImport ? false : value.perks.libraryImport), account: value.account, clubs: value.clubs)
    }

    /// Called synchronously at the accepted command boundary, before any caller reload.
    /// Fence an older publication even before the scheduled fresh GET starts executing.
    func refreshAfterMutation() {
        guard let scope = session() else { return }
        generation += 1; request?.cancel(); request = nil; isRefreshing = false
        Task { [weak self] in
            guard let self, self.session() == scope else { return }
            await self.refresh(force: true)
        }
    }

    func clearForSessionLoss() {
        generation += 1
        request?.cancel()
        request = nil
        snapshot = nil
        isRefreshing = false
    }
}
