import Foundation
import Observation

/// The server's stable family names. Unknown values remain visible instead of making the
/// entire response undecodable when the catalogue grows.
enum BadgeFamily: Hashable, Sendable {
    case firstEvents
    case libraryMilestones
    case readingMilestones
    case duration
    case unknown(String)

    init(rawValue: String) {
        switch rawValue {
        case "first_events": self = .firstEvents
        case "library_milestones": self = .libraryMilestones
        case "reading_milestones": self = .readingMilestones
        case "duration": self = .duration
        default: self = .unknown(rawValue)
        }
    }

    var rawValue: String {
        switch self {
        case .firstEvents: "first_events"
        case .libraryMilestones: "library_milestones"
        case .readingMilestones: "reading_milestones"
        case .duration: "duration"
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
    /// Only the server's next milestone can be shown as in progress. First-event
    /// counts and duration records do not describe per-item progress.
    func displayState(familyProgress: BadgeFamilyProgress?) -> BadgeDisplayState {
        guard earnedAt == nil else { return .earned }
        guard family == .libraryMilestones || family == .readingMilestones,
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
}

/// Read-only transport for the contract's authenticated `getBadges` operation.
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
/// It never derives awards from LibraryStore and never writes badge state back to a server.
@MainActor
@Observable
final class BadgesStore {
    private let service: any BadgesFetching
    private var request: Task<Void, Never>?
    private var generation = 0

    private(set) var items: [BadgeDefinition] = []
    private(set) var families: [BadgeFamilyProgress] = []
    private(set) var state: BadgesLoadState = .idle
    private(set) var error: Error?
    private(set) var selectedID: String?

    init(service: any BadgesFetching) {
        self.service = service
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

    func loadIfNeeded() async {
        guard state == .idle else { return await waitForRequest() }
        await refresh()
    }

    func refresh() async {
        if let request {
            await request.value
            return
        }

        generation += 1
        let requestGeneration = generation
        state = items.isEmpty ? .loading : .refreshing
        error = nil
        let service = self.service
        let task = Task { [weak self] in
            do {
                let response = try await service.getBadges()
                guard !Task.isCancelled else { return }
                self?.publish(response, generation: requestGeneration)
            } catch is CancellationError {
                return
            } catch {
                self?.publish(error: error, generation: requestGeneration)
            }
        }
        request = task
        await task.value
        if request?.isCancelled != false { request = nil }
        if request != nil { request = nil }
    }

    func clearForSessionLoss() {
        generation += 1
        request?.cancel()
        request = nil
        items = []
        families = []
        selectedID = nil
        error = nil
        state = .sessionLost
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

    private func publish(_ response: BadgesResponse, generation: Int) {
        guard generation == self.generation else { return }
        var seenIDs = Set<String>()
        items = response.items.filter { seenIDs.insert($0.id).inserted }
        families = response.families
        error = nil
        state = .loaded
        if let selectedID, !items.contains(where: { $0.id == selectedID }) {
            self.selectedID = nil
        }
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
    var displayOrder: Int {
        switch self {
        case .firstEvents: 0
        case .libraryMilestones: 1
        case .readingMilestones: 2
        case .duration: 3
        case .unknown: 4
        }
    }
}

extension BadgesResponse {
    /// The backend order is authoritative; this helper only groups contiguous family
    /// sections without sorting individual definitions.
    var groupedItems: [(family: BadgeFamily, items: [BadgeDefinition])] {
        var groups: [(BadgeFamily, [BadgeDefinition])] = []
        for item in items {
            if let index = groups.firstIndex(where: { $0.0 == item.family }) {
                groups[index].1.append(item)
            } else {
                groups.append((item.family, [item]))
            }
        }
        return groups.map { (family: $0.0, items: $0.1) }
    }
}
