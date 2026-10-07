import Foundation
import Observation

extension Notification.Name {
    /// Posted after an authenticated mutation that can change the server-owned badge
    /// projection. The payload is intentionally empty; badge state remains read-only
    /// and is always confirmed by a subsequent GET /v1/badges.
    static let bookclubBadgeAffectingMutationSucceeded = Notification.Name(
        "bookclub.badgeAffectingMutationSucceeded"
    )
}

/// The server's stable family names. Unknown values remain visible instead of making the
/// entire response undecodable when the catalogue grows.
enum BadgeFamily: Hashable, Sendable {
    case firstEvents
    case specials
    case libraryMilestones
    case readingMilestones
    case duration
    case streakMilestones
    case unknown(String)

    init(rawValue: String) {
        switch rawValue.trimmingCharacters(in: .whitespacesAndNewlines).lowercased() {
        case "first_events": self = .firstEvents
        case "special", "specials": self = .specials
        case "library_milestones": self = .libraryMilestones
        case "reading_milestones": self = .readingMilestones
        case "duration": self = .duration
        case "streak_milestones": self = .streakMilestones
        default: self = .unknown(rawValue)
        }
    }

    var rawValue: String {
        switch self {
        case .firstEvents: "first_events"
        case .specials: "specials"
        case .libraryMilestones: "library_milestones"
        case .readingMilestones: "reading_milestones"
        case .duration: "duration"
        case .streakMilestones: "streak_milestones"
        case let .unknown(value): value
        }
    }
}

extension BadgeFamily: Decodable {
    init(from decoder: any Decoder) throws {
        self.init(rawValue: try decoder.singleValueContainer().decode(String.self))
    }
}

struct BadgeDefinition: Decodable, Hashable, Sendable, Identifiable {
    let id: String
    let family: BadgeFamily
    /// API copy remains available as a safe fallback for a newly returned definition.
    let title: String
    let description: String
    let threshold: Int?
    /// Keep the wire value so the durable first-award instant is not rounded or localized
    /// before the UI chooses how to present it.
    let earnedAt: String?
    /// The server-owned presentation acknowledgement. A non-null value suppresses the
    /// award across launches and sessions; clients never manufacture this timestamp.
    let seenAt: String?

    init(
        id: String,
        family: BadgeFamily,
        title: String,
        description: String,
        threshold: Int?,
        earnedAt: String?,
        seenAt: String? = nil
    ) {
        self.id = id
        self.family = family
        self.title = title
        self.description = description
        self.threshold = threshold
        self.earnedAt = earnedAt
        self.seenAt = seenAt
    }

    init(from decoder: any Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        self.init(
            id: try container.decode(String.self, forKey: .id),
            family: try container.decode(BadgeFamily.self, forKey: .family),
            title: try container.decode(String.self, forKey: .title),
            description: try container.decode(String.self, forKey: .description),
            threshold: try container.decodeIfPresent(Int.self, forKey: .threshold),
            earnedAt: try container.decodeIfPresent(String.self, forKey: .earnedAt),
            // The contract requires this nullable key to be present, so `null` is
            // accepted while an omitted field is rejected as a malformed response.
            seenAt: try container.decode(String?.self, forKey: .seenAt)
        )
    }

    private enum CodingKeys: String, CodingKey {
        case id, family, title, description, threshold, earnedAt, seenAt
    }
}

struct BadgeSeenReceipt: Decodable, Hashable, Sendable {
    let id: String
    let seenAt: String
}

struct BadgeFamilyProgress: Decodable, Hashable, Sendable {
    let family: BadgeFamily
    let current: Int?
    let nextThreshold: Int?
    let nextBadgeId: String?
}

struct BadgesResponse: Decodable, Hashable, Sendable {
    let items: [BadgeDefinition]
    let families: [BadgeFamilyProgress]
}

enum BadgeDisplayState: Equatable, Sendable {
    case earned
    case inProgress
    case locked
}

extension BadgeDefinition {
    func withSeenAt(_ seenAt: String?) -> BadgeDefinition {
        BadgeDefinition(
            id: id,
            family: family,
            title: title,
            description: description,
            threshold: threshold,
            earnedAt: earnedAt,
            seenAt: seenAt
        )
    }

    /// Only the server's next milestone can be shown as in progress. First-event
    /// counts and duration records do not describe per-item progress.
    func displayState(familyProgress: BadgeFamilyProgress?) -> BadgeDisplayState {
        guard earnedAt == nil else { return .earned }
        guard family == .libraryMilestones || family == .readingMilestones || family == .streakMilestones,
              let familyProgress,
              familyProgress.family == family,
              let current = familyProgress.current,
              current > 0,
              familyProgress.nextBadgeId == id,
              let nextThreshold = familyProgress.nextThreshold,
              let threshold,
              threshold == nextThreshold,
              current < threshold else {
            return .locked
        }
        return .inProgress
    }
}

@MainActor
protocol BadgesFetching: Sendable {
    func getBadges() async throws -> BadgesResponse
    func markBadgeSeen(id: String, clientMutationID: String) async throws -> BadgeSeenReceipt
}

enum BadgesServiceError: Error, Equatable {
    case seenAcknowledgementUnavailable
    case invalidSeenReceipt
}

extension BadgesFetching {
    /// Fixtures and read-only probes can opt into only GET behavior. Production's
    /// `BadgeService` implements the contract operation below.
    func markBadgeSeen(id: String, clientMutationID: String) async throws -> BadgeSeenReceipt {
        throw BadgesServiceError.seenAcknowledgementUnavailable
    }
}

/// Transport for the contract's authenticated badge projection and its
/// server-backed presentation acknowledgement.
@MainActor
final class BadgeService: BadgesFetching {
    private let client: APIClient

    init(client: APIClient) {
        self.client = client
    }

    func getBadges() async throws -> BadgesResponse {
        try await client.get(
            path: "v1/badges",
            cachePolicy: .reloadRevalidatingCacheData,
            response: BadgesResponse.self,
            authenticated: true
        ).value
    }

    func markBadgeSeen(id: String, clientMutationID: String) async throws -> BadgeSeenReceipt {
        try await client.post(
            path: "v1/badges/\(id)/seen",
            body: BadgeSeenRequest(clientMutationId: clientMutationID),
            response: BadgeSeenReceipt.self,
            authenticated: true
        ).value
    }
}

private struct BadgeSeenRequest: Encodable {
    let clientMutationId: String
}

enum BadgesLoadState: Equatable, Sendable {
    case idle
    case loading
    case loaded
    case refreshing
    case failed
    case sessionLost
}

/// Session-owned source of truth shared by Home, Account, and the pushed collection.
/// It never derives awards from LibraryStore; badge presentation acknowledgements are
/// sent only through the contract service.
@MainActor
@Observable
final class BadgesStore {
    private let service: any BadgesFetching
    @ObservationIgnored private let pendingMutationJournal: (any PendingMutationJournal)?
    @ObservationIgnored private let pendingMutationAccountScope: PendingMutationAccountScope?
    @ObservationIgnored private let initialAccountID: String?
    private var request: Task<Void, Never>?
    private var requestOwnerID = 0
    private var nextRequestOwnerID = 0
    private var generation = 0
    private var refreshRequestedAfterCurrent = false
    private var sessionGeneration = 0
    private var seenAcknowledgementTasks: [String: Task<Void, Never>] = [:]
    // This is a set-once acknowledgement rather than a user command. The journal is
    // the durable source for an ambiguous request; the in-memory map only prevents
    // duplicate starts while the authenticated process is running.
    private var pendingSeenMutationIDs: [String: String] = [:]
    /// IDs that have been shown during this authenticated session. This remains set
    /// after dismissal so a failed acknowledgement cannot reopen the same celebration.
    private var presentedAwardIDs = Set<String>()
    /// A successful receipt is stronger than any in-flight GET. Keep it until the
    /// session ends so a stale response cannot erase the server-confirmed state.
    private var confirmedSeenAtByID: [String: String] = [:]
    private var awardDismissalInFlight = false
    private var dismissalBatchIDs = Set<String>()

    private(set) var items: [BadgeDefinition] = []
    private(set) var families: [BadgeFamilyProgress] = []
    private(set) var state: BadgesLoadState = .idle
    private(set) var error: Error?
    private(set) var selectedID: String?
    /// Awards remain queued for this authenticated session until the reader dismisses
    /// each native celebration. Keeping the active item in the queue prevents a second
    /// response from replacing a modal that is already on screen.
    private(set) var awardQueue: [BadgeDefinition] = []
    private(set) var isAwardPresented = false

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

    private func startSeenAcknowledgement(for item: BadgeDefinition) {
        let id = item.id
        guard item.earnedAt != nil,
              item.seenAt == nil,
              seenAcknowledgementTasks[id] == nil else {
            return
        }
        let intent = seenIntent(for: id)
        let accountID = activeAccountID
        let mutationID: String
        if let pendingMutationJournal, !accountID.isEmpty {
            if pendingMutationJournal.isExpired(intent: intent, accountID: accountID) {
                // A server-idempotency window has expired. The successful GET above
                // is the explicit reconciliation point; begin a fresh window rather
                // than silently replaying the old client mutation ID.
                mutationID = UUID().uuidString
                pendingMutationJournal.reconcileExpired(
                    intent: intent,
                    accountID: accountID,
                    newMutationID: mutationID,
                    createdAt: Date()
                )
            } else {
                mutationID = pendingSeenMutationIDs[id]
                    ?? pendingMutationJournal.mutationID(for: intent, accountID: accountID)
                    ?? UUID().uuidString
                pendingMutationJournal.save(
                    mutationID: mutationID,
                    intent: intent,
                    accountID: accountID,
                    createdAt: Date()
                )
            }
        } else {
            mutationID = pendingSeenMutationIDs[id] ?? UUID().uuidString
        }
        pendingSeenMutationIDs[id] = mutationID
        let requestSessionGeneration = sessionGeneration
        let requestAccountID = accountID
        seenAcknowledgementTasks[id] = Task { [weak self] in
            guard let self else { return }
            do {
                let receipt = try await self.service.markBadgeSeen(
                    id: id,
                    clientMutationID: mutationID
                )
                guard receipt.id == id else {
                    throw BadgesServiceError.invalidSeenReceipt
                }
                self.finishSeenAcknowledgement(
                    id: id,
                    seenAt: receipt.seenAt,
                    sessionGeneration: requestSessionGeneration,
                    accountID: requestAccountID
                )
            } catch is CancellationError {
                // Session loss cancels this task and clears its mutation identity.
            } catch {
                self.failSeenAcknowledgement(
                    id: id,
                    error: error,
                    sessionGeneration: requestSessionGeneration,
                    accountID: requestAccountID
                )
            }
        }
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

    private func finishRequest(ownerID: Int) {
        guard requestOwnerID == ownerID else { return }
        request = nil
        requestOwnerID = 0
    }

    private func runRefreshLoop() async {
        while true {
            refreshRequestedAfterCurrent = false
            await performRefreshRequest()
            guard refreshRequestedAfterCurrent, state != .sessionLost else { return }
        }
    }

    private func performRefreshRequest() async {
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

    private func waitForRequest() async {
        await request?.value
    }

    private var activeAccountID: String {
        pendingMutationAccountScope?.accountID ?? initialAccountID ?? ""
    }

    private func seenIntent(for id: String) -> PendingMutationIntentDescriptor {
        PendingMutationIntentDescriptor(operation: "badge.markSeen", target: id)
    }

    private func hydratePendingSeenMutationID(for id: String) {
        guard pendingSeenMutationIDs[id] == nil, !activeAccountID.isEmpty else { return }
        let intent = seenIntent(for: id)
        if let recovery = pendingMutationJournal?.latest(for: intent, accountID: activeAccountID),
           recovery.phase == .pending || recovery.phase == .retryable {
            // `mutationID(for:)` deliberately excludes expired entries. Keep the
            // original identity long enough for startSeenAcknowledgement to notice
            // expiry and reconcile it into a fresh idempotency window.
            pendingSeenMutationIDs[id] = recovery.mutationID
        }
    }

    private func markSeenIntent(
        _ id: String,
        phase: PendingMutationPhase,
        mutationID: String? = nil,
        accountID requestedAccountID: String? = nil
    ) {
        let accountID = requestedAccountID ?? activeAccountID
        guard !accountID.isEmpty else { return }
        let intent = seenIntent(for: id)
        let idToMark = mutationID
            ?? pendingSeenMutationIDs[id]
            ?? pendingMutationJournal?.mutationID(for: intent, accountID: accountID)
        guard let idToMark else { return }
        pendingMutationJournal?.mark(
            mutationID: idToMark,
            intent: intent,
            accountID: accountID,
            phase: phase
        )
    }

    private func publish(_ response: BadgesResponse, generation: Int) {
        guard generation == self.generation else { return }
        var seenIDs = Set<String>()
        let normalizedItems = response.items.filter { seenIDs.insert($0.id).inserted }
        let mergedItems = normalizedItems.map { item in
            if let serverSeenAt = item.seenAt {
                confirmedSeenAtByID[item.id] = serverSeenAt
                markSeenIntent(item.id, phase: .completed)
                pendingSeenMutationIDs[item.id] = nil
                seenAcknowledgementTasks[item.id]?.cancel()
                seenAcknowledgementTasks[item.id] = nil
                return item
            }
            guard let confirmedSeenAt = confirmedSeenAtByID[item.id] else { return item }
            return item.withSeenAt(confirmedSeenAt)
        }
        // `seenAt` is durable server state. Every earned item without it belongs in
        // the pending queue, including an award that was earned before this launch.
        enqueueAwards(mergedItems.filter { $0.earnedAt != nil && $0.seenAt == nil })
        // Keep the latest server copy in a queued item while it waits for dismissal.
        let latestByID = Dictionary(uniqueKeysWithValues: mergedItems.map { ($0.id, $0) })
        awardQueue = awardQueue.compactMap { item in
            let latest = latestByID[item.id] ?? item
            return latest.seenAt != nil && !presentedAwardIDs.contains(item.id) ? nil : latest
        }
        // Only an ambiguous transport failure is retryable. Retry directly from the
        // pending map even after dismissal, when the item has left awardQueue.
        for item in mergedItems where item.earnedAt != nil && item.seenAt == nil {
            hydratePendingSeenMutationID(for: item.id)
            if pendingSeenMutationIDs[item.id] != nil, seenAcknowledgementTasks[item.id] == nil {
                startSeenAcknowledgement(for: item)
            }
        }
        items = mergedItems
        families = response.families
        error = nil
        state = .loaded
        if awardQueue.isEmpty, !awardDismissalInFlight {
            isAwardPresented = false
        }
        if let selectedID, !items.contains(where: { $0.id == selectedID }) {
            self.selectedID = nil
        }
    }

    private func enqueueAwards(_ awards: [BadgeDefinition]) {
        let queuedIDs = Set(awardQueue.map(\.id))
        let newAwards = awards.filter {
            !queuedIDs.contains($0.id) && !presentedAwardIDs.contains($0.id)
        }
        guard !newAwards.isEmpty else { return }
        awardQueue.append(contentsOf: newAwards)
        if !isAwardPresented, !awardDismissalInFlight {
            isAwardPresented = true
        }
    }

    private func finishSeenAcknowledgement(
        id: String,
        seenAt: String,
        sessionGeneration: Int,
        accountID: String
    ) {
        guard sessionGeneration == self.sessionGeneration, accountID == activeAccountID else { return }
        seenAcknowledgementTasks[id] = nil
        // A GET that already returned the durable server timestamp can race a
        // response from the older POST. Never let that late receipt replace the
        // authoritative value with an older timestamp.
        guard items.first(where: { $0.id == id })?.seenAt == nil else {
            pendingSeenMutationIDs[id] = nil
            return
        }
        markSeenIntent(id, phase: .completed, mutationID: pendingSeenMutationIDs[id], accountID: accountID)
        pendingSeenMutationIDs[id] = nil
        confirmedSeenAtByID[id] = seenAt
        let update = { (item: BadgeDefinition) in item.withSeenAt(seenAt) }
        items = items.map { $0.id == id ? update($0) : $0 }
        awardQueue = awardQueue.map { $0.id == id ? update($0) : $0 }
    }

    private func failSeenAcknowledgement(
        id: String,
        error: Error,
        sessionGeneration: Int,
        accountID: String
    ) {
        guard sessionGeneration == self.sessionGeneration, accountID == activeAccountID else { return }
        seenAcknowledgementTasks[id] = nil
        guard isAmbiguousSeenAcknowledgementError(error) else {
            // A response was received for validation/authentication/conflict or the
            // receipt was malformed. The intent is known to have failed, so do not
            // replay it on every later collection refresh.
            markSeenIntent(id, phase: .abandoned, mutationID: pendingSeenMutationIDs[id], accountID: accountID)
            pendingSeenMutationIDs[id] = nil
            return
        }
        // The request had no authoritative outcome. Keep the ID for a deliberate
        // retry from the next successful GET; it is safe to retain in memory because
        // a successful GET returns the durable seenAt and suppresses any replay.
        markSeenIntent(id, phase: .retryable, mutationID: pendingSeenMutationIDs[id], accountID: accountID)
    }

    private func isAmbiguousSeenAcknowledgementError(_ error: Error) -> Bool {
        if error is URLError { return true }
        if case APIClientError.transport = error { return true }
        return false
    }

    private func publish(error: Error, generation: Int) {
        guard generation == self.generation else { return }
        self.error = error
        // A failed refresh keeps the last valid snapshot visible, but must not keep
        // advertising an in-flight refresh forever. The collection surface renders
        // this as a recoverable inline error with the same retry action.
        state = .failed
    }
}

extension BadgeFamily {
    var canonicalized: BadgeFamily {
        switch self {
        case let .unknown(value): BadgeFamily(rawValue: value)
        default: self
        }
    }

    var displayOrder: Int {
        switch self {
        case .firstEvents: 0
        case .specials: 1
        case .libraryMilestones: 2
        case .readingMilestones: 3
        case .duration: 4
        case .streakMilestones: 5
        case .unknown: 6
        }
    }
}

extension BadgesResponse {
    /// Groups aliases into one family while retaining item order within each family.
    /// Canonical families render first in product order; unknown families remain visible
    /// afterward in the order they first appear.
    var groupedItems: [(family: BadgeFamily, items: [BadgeDefinition])] {
        var groups: [(BadgeFamily, [BadgeDefinition])] = []
        for item in items {
            let family = item.family.canonicalized
            if let index = groups.firstIndex(where: { $0.0 == family }) {
                groups[index].1.append(item)
            } else {
                groups.append((family, [item]))
            }
        }
        return groups.enumerated()
            .sorted {
                if $0.element.0.displayOrder != $1.element.0.displayOrder {
                    return $0.element.0.displayOrder < $1.element.0.displayOrder
                }
                return $0.offset < $1.offset
            }
            .map { (family: $0.element.0, items: $0.element.1) }
    }
}
