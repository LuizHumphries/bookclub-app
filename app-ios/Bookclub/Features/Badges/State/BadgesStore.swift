import Foundation
import Observation

/// Session-owned source of truth shared by Home, Account, and the pushed collection.
/// It never derives awards from LibraryStore; badge presentation acknowledgements are
/// sent only through the contract service.
@MainActor
@Observable
final class BadgesStore {
    let service: any BadgesFetching
    @ObservationIgnored let pendingMutationJournal: (any PendingMutationJournal)?
    @ObservationIgnored let pendingMutationAccountScope: PendingMutationAccountScope?
    @ObservationIgnored let initialAccountID: String?
    var request: Task<Void, Never>?
    var requestOwnerID = 0
    var nextRequestOwnerID = 0
    var generation = 0
    var refreshRequestedAfterCurrent = false
    var sessionGeneration = 0
    var seenAcknowledgementTasks: [String: Task<Void, Never>] = [:]
    // This is a set-once acknowledgement rather than a user command. The journal is
    // the durable source for an ambiguous request; the in-memory map only prevents
    // duplicate starts while the authenticated process is running.
    var pendingSeenMutationIDs: [String: String] = [:]
    /// IDs that have been shown during this authenticated session. This remains set
    /// after dismissal so a failed acknowledgement cannot reopen the same celebration.
    var presentedAwardIDs = Set<String>()
    /// A successful receipt is stronger than any in-flight GET. Keep it until the
    /// session ends so a stale response cannot erase the server-confirmed state.
    var confirmedSeenAtByID: [String: String] = [:]
    var awardDismissalInFlight = false
    var dismissalBatchIDs = Set<String>()

    var items: [BadgeDefinition] = []
    var families: [BadgeFamilyProgress] = []
    var state: BadgesLoadState = .idle
    var error: Error?
    var selectedID: String?
    /// Awards remain queued for this authenticated session until the reader dismisses
    /// each native celebration. Keeping the active item in the queue prevents a second
    /// response from replacing a modal that is already on screen.
    var awardQueue: [BadgeDefinition] = []
    var isAwardPresented = false

    init(
        service: any BadgesFetching,
        pendingMutationJournal: (any PendingMutationJournal)? = nil,
        accountID: String? = nil,
        pendingMutationAccountScope: PendingMutationAccountScope? = nil
    ) {
        self.service = service
        self.pendingMutationJournal = pendingMutationJournal
        let normalizedAccountID = accountID?.trimmingCharacters(in: .whitespacesAndNewlines)
        self.initialAccountID = normalizedAccountID?.isEmpty == true ? nil : normalizedAccountID
        self.pendingMutationAccountScope = pendingMutationAccountScope ??
            ((pendingMutationJournal != nil || self.initialAccountID != nil)
                ? PendingMutationAccountScope(accountID: self.initialAccountID, journal: pendingMutationJournal)
                : nil)
    }

    var isInitialLoading: Bool {
        state == .idle || (state == .loading && items.isEmpty)
    }
    var isRefreshing: Bool { state == .refreshing }
    var hasLoaded: Bool {
        switch state {
        case .loaded, .refreshing: true
        case .failed: !items.isEmpty
        default: false
        }
    }
    var isSuccessfulEmpty: Bool { hasLoaded && items.isEmpty }
    var earnedItems: [BadgeDefinition] {
        items
            .enumerated()
            .filter { $0.element.earnedAt != nil }
            .sorted { lhs, rhs in
                let left = APITimestamp.parse(lhs.element.earnedAt) ?? .distantPast
                let right = APITimestamp.parse(rhs.element.earnedAt) ?? .distantPast
                if left != right { return left > right }
                if lhs.offset != rhs.offset { return lhs.offset < rhs.offset }
                return lhs.element.id < rhs.element.id
            }
            .map(\.element)
    }

    /// Temporary Home fallback until the API can return a reader-selected featured badge.
    /// The catalogue order is authoritative, so this deliberately does not sort by earnedAt.
    var featuredItem: BadgeDefinition? {
        items.first(where: { $0.earnedAt != nil })
    }

    var selectedItem: BadgeDefinition? {
        guard let selectedID else { return nil }
        return items.first { $0.id == selectedID }
    }

    var currentAward: BadgeDefinition? { awardQueue.first }

    /// Ends the current native presentation. The whole visible batch is acknowledged
    /// before the cover closes; `advanceAwardQueue()` is called by the presentation
    /// lifecycle after the cover has actually dismissed, so a new response cannot be
    /// mistaken for one of the awards that was already on screen.
    func dismissAwardPresentation(ids: [String]? = nil) {
        guard !awardQueue.isEmpty else {
            isAwardPresented = false
            awardDismissalInFlight = false
            return
        }
        let requestedIDs = ids.map(Set.init) ?? Set(awardQueue.map(\.id))
        dismissalBatchIDs = Set(awardQueue.map(\.id).filter(requestedIDs.contains))
        for item in awardQueue where dismissalBatchIDs.contains(item.id) {
            awardDidAppear(item.id)
        }
        guard !dismissalBatchIDs.isEmpty else {
            isAwardPresented = true
            return
        }
        isAwardPresented = false
        awardDismissalInFlight = !dismissalBatchIDs.isEmpty
    }

    func advanceAwardQueue() {
        guard !dismissalBatchIDs.isEmpty else {
            isAwardPresented = false
            awardDismissalInFlight = false
            return
        }
        awardQueue.removeAll { dismissalBatchIDs.contains($0.id) }
        dismissalBatchIDs.removeAll()
        awardDismissalInFlight = false
        isAwardPresented = !awardQueue.isEmpty
    }

    /// A page calls this when its award medallion is actually visible. The request is
    /// idempotent and keeps its client mutation ID when a response is lost, while the
    /// server remains the only source of the durable `seenAt` timestamp.
    func awardDidAppear(_ id: String) {
        guard let item = awardQueue.first(where: { $0.id == id }),
              item.earnedAt != nil,
              item.seenAt == nil,
              !presentedAwardIDs.contains(id),
              seenAcknowledgementTasks[id] == nil else {
            return
        }
        presentedAwardIDs.insert(id)
        startSeenAcknowledgement(for: item)
    }

    func loadIfNeeded() async {
        guard state == .idle else { return await waitForRequest() }
        await refresh()
    }

    func refresh() async {
        guard state != .sessionLost else { return }
        if let request {
            // A mutation can complete while the baseline request is in flight. The
            // current owner drains this flag before releasing `request`, so the
            // follow-up cannot arrive in the small gap between a completed task and
            // its owner clearing the handle.
            refreshRequestedAfterCurrent = true
            await request.value
            return
        }

        nextRequestOwnerID += 1
        let ownerID = nextRequestOwnerID
        let task = Task { [weak self] in
            guard let self else { return }
            await self.runRefreshLoop()
            self.finishRequest(ownerID: ownerID)
        }
        requestOwnerID = ownerID
        request = task
        await task.value
    }

    func finishRequest(ownerID: Int) {
        guard requestOwnerID == ownerID else { return }
        request = nil
        requestOwnerID = 0
    }

    func runRefreshLoop() async {
        while true {
            refreshRequestedAfterCurrent = false
            await performRefreshRequest()
            guard refreshRequestedAfterCurrent, state != .sessionLost else { return }
        }
    }

    func performRefreshRequest() async {
        generation += 1
        let requestGeneration = generation
        state = items.isEmpty ? .loading : .refreshing
        error = nil
        do {
            let response = try await service.getBadges()
            guard !Task.isCancelled else { return }
            publish(response, generation: requestGeneration)
        } catch is CancellationError {
            return
        } catch {
            publish(error: error, generation: requestGeneration)
        }
    }

    func clearForSessionLoss() {
        generation += 1
        sessionGeneration += 1
        request?.cancel()
        request = nil
        requestOwnerID = 0
        refreshRequestedAfterCurrent = false
        seenAcknowledgementTasks.values.forEach { $0.cancel() }
        seenAcknowledgementTasks.removeAll()
        pendingMutationJournal?.clear(accountID: activeAccountID)
        pendingSeenMutationIDs.removeAll()
        presentedAwardIDs.removeAll()
        confirmedSeenAtByID.removeAll()
        awardDismissalInFlight = false
        dismissalBatchIDs.removeAll()
        items = []
        families = []
        selectedID = nil
        awardQueue.removeAll()
        isAwardPresented = false
        error = nil
        state = .sessionLost
    }

    /// Keeps the badge acknowledgement projection in lockstep with the shared
    /// account scope when authentication changes.
    func bindPendingMutationAccount(_ accountID: String?) {
        let normalizedAccountID = accountID?.trimmingCharacters(in: .whitespacesAndNewlines)
        let nextAccountID = normalizedAccountID?.isEmpty == true ? "" : normalizedAccountID ?? ""
        guard nextAccountID != activeAccountID else { return }
        sessionGeneration += 1
        seenAcknowledgementTasks.values.forEach { $0.cancel() }
        seenAcknowledgementTasks.removeAll()
        pendingSeenMutationIDs.removeAll()
        presentedAwardIDs.removeAll()
        confirmedSeenAtByID.removeAll()
        pendingMutationAccountScope?.bind(accountID)
    }

    func clearPendingMutationJournal() {
        pendingSeenMutationIDs.removeAll()
        pendingMutationJournal?.clear(accountID: activeAccountID)
    }

    func select(_ id: String?) {
        guard id == nil || items.contains(where: { $0.id == id }) else { return }
        selectedID = selectedID == id ? nil : id
    }

    func selectInitial(_ id: String) {
        guard items.contains(where: { $0.id == id }) else { return }
        selectedID = id
    }

    func clearSelection() {
        selectedID = nil
    }

    func waitForRequest() async {
        await request?.value
    }
}
