import XCTest
@testable import Bookclub

@MainActor final class EntitlementStoreTests: XCTestCase {
    func testForcedForegroundOrMutationRefreshSupersedesHeldRead() async {
        let service = HeldEntitlements()
        let store = EntitlementStore(service: service, session: { "account:1" })
        let first = Task { await store.refresh() }
        await wait { service.pending.count == 1 }
        let fresh = Task { await store.refresh(force: true) }
        await wait { service.pending.count == 2 }
        guard service.pending.count == 2 else { service.finishAll(); await first.value; await fresh.value; return }
        service.pending[1].resume(returning: caps(true))
        await fresh.value
        XCTAssertEqual(store.snapshot?.perks.advancedStats, true)
        service.pending[0].resume(returning: caps(false))
        await first.value
        XCTAssertEqual(store.snapshot?.perks.advancedStats, true, "A canceled pre-foreground read cannot revert capabilities")
        XCTAssertFalse(store.isRefreshing)
    }
    func testSessionLossDiscardsHeldReadAndTransientFailureKeepsSameSessionData() async {
        let service = HeldEntitlements()
        var scope: String? = "a:1"
        let store = EntitlementStore(service: service, session: { scope })
        let first = Task { await store.refresh() }
        await wait { service.pending.count == 1 }
        scope = "b:2"; store.clearForSessionLoss()
        service.pending[0].resume(returning: caps(true)); await first.value
        XCTAssertNil(store.snapshot)
        let second = Task { await store.refresh() }
        await wait { service.pending.count == 2 }
        service.pending[1].resume(returning: caps(false)); await second.value
        let third = Task { await store.refresh(force: true) }
        await wait { service.pending.count == 3 }
        service.pending[2].resume(throwing: URLError(.notConnectedToInternet)); await third.value
        XCTAssertEqual(store.snapshot?.perks.advancedStats, false)
    }
    func testPerkRefusalFencesAnOlderCapabilitiesRead() async {
        let service = HeldEntitlements()
        let store = EntitlementStore(service: service, session: { "a:1" })
        let initial = Task { await store.refresh() }; await wait { service.pending.count == 1 }
        service.pending[0].resume(returning: caps(true)); await initial.value
        let stale = Task { await store.refresh() }; await wait { service.pending.count == 2 }
        store.reject(.advancedStats)
        service.pending[1].resume(returning: caps(true)); await stale.value
        XCTAssertEqual(store.snapshot?.perks.advancedStats, false)
        XCTAssertEqual(store.snapshot?.perks.libraryImport, true)
    }
    private func caps(_ enabled: Bool) -> EntitlementCapabilities {
        .init(perks: .init(advancedStats: enabled, retrospectiva: enabled, libraryImport: enabled),
              account: .init(limits: .init(maxOpenOwnedClubs: 7, maxTotalMemberships: 11)), clubs: [])
    }
    private func wait(_ condition: () -> Bool) async {
        let deadline = ContinuousClock.now + .seconds(2)
        while !condition(), ContinuousClock.now < deadline { await Task.yield() }
        XCTAssertTrue(condition(), "Expected controlled request did not start")
    }
}
@MainActor private final class HeldEntitlements: EntitlementFetching {
    var pending: [CheckedContinuation<EntitlementCapabilities, Error>] = []
    func getCapabilities() async throws -> EntitlementCapabilities {
        try await withCheckedThrowingContinuation { pending.append($0) }
    }
    func finishAll() { pending.forEach { $0.resume(throwing: CancellationError()) } }
}
