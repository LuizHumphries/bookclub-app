import Foundation
import Observation
import SwiftUI

// MARK: - ClubBook state and capability

/// A ClubBook state is a contract value, not a Boolean. Unknown future states stay
/// readable and fail closed for every mutation.
enum ClubBookState: Hashable, Sendable, Codable {
    case available
    case archived
    case pastRead
    case unknown(String)

    init(rawValue: String) {
        switch rawValue {
        case "available": self = .available
        case "archived": self = .archived
        case "past_read": self = .pastRead
        default: self = .unknown(rawValue)
        }
    }

    var rawValue: String {
        switch self {
        case .available: return "available"
        case .archived: return "archived"
        case .pastRead: return "past_read"
        case let .unknown(raw): return raw
        }
    }

    init(from decoder: Decoder) throws {
        self.init(rawValue: try decoder.singleValueContainer().decode(String.self))
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.singleValueContainer()
        try container.encode(rawValue)
    }

    var isKnown: Bool {
        switch self {
        case .available, .archived, .pastRead: return true
        case .unknown: return false
        }
    }
}

extension APIClubBook {
    var typedState: ClubBookState { ClubBookState(rawValue: state) }
    /// Alias kept for callers that use domain language rather than transport names.
    var clubBookState: ClubBookState { typedState }
}

/// The focused ClubBook transport seam. Callers own the mutation ID so an
/// ambiguous result can be replayed with the exact same id. The command key is
/// scoped to operation + club + book, so a duplicate tap cannot create a second
/// request while a different action remains independent.
@MainActor
extension ClubService {
    func createPastReadClubBook(
        clubID: String,
        externalID: String,
        memberCompletion: String = "all_read",
        notReadMembershipIds: [String] = [],
        readOn: PartialDate? = nil,
        rereadMembershipIds: [String] = [],
        mutationID: String
    ) async throws -> APIClubBook {
        let payloadKey = [
            memberCompletion,
            notReadMembershipIds.joined(separator: ","),
            readOn.map { "\($0.wireValue)/\($0.precision.rawValue)" } ?? "",
            rereadMembershipIds.joined(separator: ",")
        ].joined(separator: "|")
        return try await command("createPastReadClubBook:\(clubID):\(externalID):\(payloadKey)") {
            try await self.contractService.createPastReadClubBook(
                clubID: clubID,
                externalID: externalID,
                memberCompletion: memberCompletion,
                notReadMembershipIds: notReadMembershipIds,
                readOn: readOn,
                rereadMembershipIds: rereadMembershipIds,
                clientMutationId: mutationID
            )
        }
    }

    func listPastReadReviews(clubID: String) async throws -> [APIPastReadReview] {
        try await contractService.listPastReadReviews(clubID: clubID)
    }

    func resolvePastReadReview(
        clubID: String,
        clubBookID: String,
        outcome: String,
        mutationID: String
    ) async throws -> APIPastReadReview {
        try await command("resolvePastReadReview:\(clubID):\(clubBookID):\(outcome)") {
            try await self.contractService.resolvePastReadReview(
                clubID: clubID,
                clubBookID: clubBookID,
                outcome: outcome,
                clientMutationId: mutationID
            )
        }
    }

    func finishClubBook(
        clubID: String,
        clubBookID: String,
        mutationID: String
    ) async throws -> APIClubBook {
        try await command("finishClubBook:\(clubID):\(clubBookID)") {
            try await self.contractService.finishClubBook(
                clubID: clubID,
                clubBookID: clubBookID,
                clientMutationId: mutationID
            )
        }
    }

    func extendClubBookGrace(
        clubID: String,
        clubBookID: String,
        mutationID: String
    ) async throws -> APIClubBook {
        try await command("extendClubBookGrace:\(clubID):\(clubBookID)") {
            try await self.contractService.extendClubBookGrace(
                clubID: clubID,
                clubBookID: clubBookID,
                clientMutationId: mutationID
            )
        }
    }

    func archiveClubBook(
        clubID: String,
        clubBookID: String,
        mutationID: String
    ) async throws -> APIClubBook {
        try await command("archiveClubBook:\(clubID):\(clubBookID)") {
            try await self.contractService.archiveClubBook(
                clubID: clubID,
                clubBookID: clubBookID,
                clientMutationId: mutationID
            )
        }
    }

    func unarchiveClubBook(
        clubID: String,
        clubBookID: String,
        mutationID: String
    ) async throws -> APIClubBook {
        try await command("unarchiveClubBook:\(clubID):\(clubBookID)") {
            try await self.contractService.unarchiveClubBook(
                clubID: clubID,
                clubBookID: clubBookID,
                clientMutationId: mutationID
            )
        }
    }

    func deleteClubBook(
        clubID: String,
        clubBookID: String,
        mutationID: String
    ) async throws {
        try await command("deleteClubBook:\(clubID):\(clubBookID)") {
            try await self.contractService.deleteClubBook(
                clubID: clubID,
                clubBookID: clubBookID,
                clientMutationId: mutationID
            )
        }
    }
}

/// One capability helper for all ClubBook actions. The viewer projection is the
/// first authority; a matching roster row is a second authority when present. Any
/// contradictory state or role fails closed.
enum ClubBookManagementCapability {
    static func canManage(
        club: APIClub?,
        memberships: [APIClubMembership]
    ) -> Bool {
        guard let club,
              club.state == .open,
              let viewer = club.viewerMembership,
              viewer.state == "active",
              ClubAccess.canManage(role: viewer.role) else {
            return false
        }

        let rosterMatches = memberships.filter { $0.id == viewer.id }
        guard rosterMatches.count == 1,
              let roster = rosterMatches.first,
              roster.state == "active",
              roster.role == viewer.role else {
            return false
        }

        return true
    }

    static func canManage(snapshot: ClubSnapshot?) -> Bool {
        guard let snapshot else { return false }
        return canManage(club: snapshot.club, memberships: snapshot.memberships)
    }

    static func canArchive(book: APIClubBook, snapshot: ClubSnapshot?) -> Bool {
        guard let snapshot else { return false }
        return canManage(snapshot: snapshot)
            && book.clubId == snapshot.club.id
            && book.typedState == .available
    }

    static func canUnarchive(book: APIClubBook, snapshot: ClubSnapshot?) -> Bool {
        guard let snapshot else { return false }
        return canManage(snapshot: snapshot)
            && book.clubId == snapshot.club.id
            && book.typedState == .archived
    }

    static func canDelete(book: APIClubBook, snapshot: ClubSnapshot?) -> Bool {
        guard let snapshot else { return false }
        return canManage(snapshot: snapshot)
            && book.clubId == snapshot.club.id
            && book.typedState.isKnown
    }
}

// MARK: - Management coordinator

enum ClubBookManagementIntent: Equatable, Sendable {
    case archive
    case unarchive
    case delete
}

enum ClubBookManagementPhase: Equatable, Sendable {
    case idle
    case confirmingArchive
    case confirmingDelete
    case archiving
    case unarchiving
    case deleting
    case refreshing
    case retryableFailure
    case deterministicFailure
    case succeeded
}

enum ClubBookManagementFailure: Equatable, Sendable {
    case connectivity
    case refresh
    case inUse
    case limitReached
    case notAvailable
    case notFound
    case clubClosed
    case membershipNotActive
    case forbidden
    case idempotencyKeyReused
    case responseMismatch
    case unknown(String)
}

enum ClubBookManagementRetryTarget: Equatable, Sendable {
    case none
    case mutation
    case refresh
}

enum ClubBookManagementEvent: Equatable, Sendable {
    case archived
    case unarchived
    case deleted
    case inUse
    case refreshFailed
}

enum ClubBookManagementError: Error, Equatable, Sendable {
    case responseIdentityMismatch
}

/// Coordinates one ClubBook intent. The coordinator owns mutation IDs and
/// generation fences; the view only installs server-backed snapshots and handles
/// navigation/toasts.
@MainActor
@Observable
final class ClubBookManagementCoordinator {
    typealias ArchiveOperation = @MainActor (
        _ clubID: String,
        _ clubBookID: String,
        _ mutationID: String
    ) async throws -> APIClubBook
    typealias UnarchiveOperation = ArchiveOperation
    typealias DeleteOperation = @MainActor (
        _ clubID: String,
        _ clubBookID: String,
        _ mutationID: String
    ) async throws -> Void
    typealias RefreshOperation = @MainActor () async throws -> ClubSnapshot
    typealias InstallSnapshotOperation = @MainActor (ClubSnapshot) -> Void
    typealias InstallReturnedBookOperation = @MainActor (APIClubBook) -> Void
    typealias RemoveBookOperation = @MainActor () -> Void
    typealias ReloadLibraryOperation = @MainActor () async -> Bool
    typealias MutationIDProvider = @MainActor () -> String
    typealias EventOperation = @MainActor (ClubBookManagementEvent) -> Void

    private let archiveOperation: ArchiveOperation
    private let unarchiveOperation: UnarchiveOperation
    private let deleteOperation: DeleteOperation
    private let refreshOperation: RefreshOperation
    private let installSnapshot: InstallSnapshotOperation
    private let installReturnedBook: InstallReturnedBookOperation
    private let removeBook: RemoveBookOperation
    private let reloadLibrary: ReloadLibraryOperation
    private let mutationIDProvider: MutationIDProvider
    private let announce: EventOperation

    private var generation: UInt64 = 0
    private var acceptedBook: APIClubBook?
    private var pendingOperation: ClubBookManagementIntent?

    private(set) var snapshot: ClubSnapshot
    let clubBookID: String
    private(set) var intent: ClubBookManagementIntent?
    private(set) var phase: ClubBookManagementPhase = .idle
    private(set) var failure: ClubBookManagementFailure?
    /// The server outcome that caused a refresh reconciliation. This survives a
    /// transient refresh failure so retrying the refresh can restore the original
    /// semantic resolution (for example, CLUB_BOOK_IN_USE) instead of presenting
    /// the transport failure as the final outcome.
    private(set) var resolutionFailure: ClubBookManagementFailure?
    private(set) var retryTarget: ClubBookManagementRetryTarget = .none
    private(set) var pendingMutationID: String?
    private(set) var lastMutationID: String?
    private(set) var completionEvent: ClubBookManagementEvent?

    init(
        snapshot: ClubSnapshot,
        clubBookID: String,
        archive: @escaping ArchiveOperation,
        unarchive: @escaping UnarchiveOperation,
        delete: @escaping DeleteOperation,
        refresh: @escaping RefreshOperation,
        installSnapshot: @escaping InstallSnapshotOperation = { _ in },
        installReturnedBook: @escaping InstallReturnedBookOperation = { _ in },
        removeBook: @escaping RemoveBookOperation = {},
        reloadLibrary: @escaping ReloadLibraryOperation = { true },
        announce: @escaping EventOperation = { _ in },
        idProvider: @escaping MutationIDProvider = { UUID().uuidString }
    ) {
        self.snapshot = snapshot
        self.clubBookID = clubBookID
        self.archiveOperation = archive
        self.unarchiveOperation = unarchive
        self.deleteOperation = delete
        self.refreshOperation = refresh
        self.installSnapshot = installSnapshot
        self.installReturnedBook = installReturnedBook
        self.removeBook = removeBook
        self.reloadLibrary = reloadLibrary
        self.announce = announce
        self.mutationIDProvider = idProvider
    }

    var currentBook: APIClubBook? {
        snapshot.books.first { $0.id == clubBookID }
    }

    var canArchive: Bool {
        guard let currentBook else { return false }
        return ClubBookManagementCapability.canArchive(book: currentBook, snapshot: snapshot)
    }

    var canUnarchive: Bool {
        guard let currentBook else { return false }
        return ClubBookManagementCapability.canUnarchive(book: currentBook, snapshot: snapshot)
    }

    var canDelete: Bool {
        guard let currentBook else { return false }
        return ClubBookManagementCapability.canDelete(book: currentBook, snapshot: snapshot)
    }

    var canOfferArchiveAlternative: Bool {
        canArchive && failure == .inUse
    }

    var isWorking: Bool {
        switch phase {
        case .archiving, .unarchiving, .deleting, .refreshing: return true
        default: return false
        }
    }

    var requiresExplicitResolution: Bool {
        isWorking
            || retryTarget == .mutation
            || ((intent == .delete || intent == .unarchive) && retryTarget == .refresh)
    }

    var canDismiss: Bool { !requiresExplicitResolution }

    /// Presentation only: no ID and no request are created while the sheet is
    /// merely being opened.
    @discardableResult
    func requestArchiveConfirmation() -> Bool {
        guard phase == .idle, canArchive else { return false }
        beginIntent(.archive)
        phase = .confirmingArchive
        return true
    }

    @discardableResult
    func requestDeleteConfirmation() -> Bool {
        guard phase == .idle, canDelete else { return false }
        beginIntent(.delete)
        phase = .confirmingDelete
        return true
    }

    /// The alternative offered after CLUB_BOOK_IN_USE is a fresh intent and therefore
    /// receives a fresh mutation ID only after the reader confirms it.
    @discardableResult
    func requestArchiveAlternative() -> Bool {
        guard failure == .inUse,
              phase == .deterministicFailure,
              canArchive else { return false }
        beginIntent(.archive)
        phase = .confirmingArchive
        return true
    }

    /// Unarchive is intentionally direct and does not open a destructive sheet.
    /// Reserve the intent and its mutation ID synchronously so presenting the
    /// progress surface cannot lose the retry identity if the view is dismissed.
    @discardableResult
    func requestMakeAvailable() -> Bool {
        guard phase == .idle, canUnarchive else { return false }
        beginIntent(.unarchive)
        pendingMutationID = mutationIDProvider()
        phase = .unarchiving
        return true
    }

    func makeAvailable() async {
        guard requestMakeAvailable() else { return }
        await executePending()
    }

    /// Starts the already-presented direct unarchive intent. The method is
    /// separate from `requestMakeAvailable()` so the sheet can be installed
    /// before the request starts and retain the mutation ID through ambiguity.
    func executePending() async {
        guard pendingOperation == .unarchive,
              phase == .unarchiving,
              pendingMutationID != nil else { return }
        await execute(.unarchive)
    }

    /// Confirms archive/delete, or retries an ambiguous identical mutation with
    /// the same caller-owned ID.
    func confirm() async {
        guard let pendingOperation,
              phase == .confirmingArchive
                || phase == .confirmingDelete
                || (phase == .retryableFailure && retryTarget == .mutation) else {
            return
        }
        await execute(pendingOperation)
    }

    func retry() async {
        switch retryTarget {
        case .mutation:
            await confirm()
        case .refresh:
            await retryRefresh()
        case .none:
            return
        }
    }

    func retryRefresh() async {
        guard retryTarget == .refresh else { return }
        let requestGeneration = beginGeneration()
        phase = .refreshing
        do {
            let refreshed = try await refreshOperation()
            guard requestGeneration == generation, !Task.isCancelled else { return }
            let merged = mergeRefreshed(
                refreshed,
                accepted: acceptedBook,
                deleted: intent == .delete && resolutionFailure == nil
            )
            snapshot = merged

            let acceptedOperation: ClubBookManagementIntent? = {
                guard resolutionFailure == nil,
                      acceptedBook != nil else { return nil }
                switch intent {
                case .archive: return .archive
                case .unarchive: return .unarchive
                case .delete, nil: return nil
                }
            }()

            if intent == .delete, resolutionFailure == nil {
                // DELETE has already been accepted, but the vault must remain
                // present until both the authoritative club refresh and the
                // personal library reload have converged.
                guard await reloadLibrary(),
                      requestGeneration == generation,
                      !Task.isCancelled else {
                    guard requestGeneration == generation, !Task.isCancelled else { return }
                    phase = .retryableFailure
                    failure = .refresh
                    retryTarget = .refresh
                    announce(.refreshFailed)
                    return
                }

                installSnapshot(merged)
                completionEvent = .deleted
                phase = .succeeded
                failure = nil
                retryTarget = .none
                intent = nil
                pendingOperation = nil
                announce(.deleted)
                removeBook()
                return
            }

            installSnapshot(merged)

            if let acceptedOperation {
                let event: ClubBookManagementEvent =
                    acceptedOperation == .archive ? .archived : .unarchived
                completionEvent = event
                phase = .succeeded
                failure = nil
                retryTarget = .none
                intent = nil
                pendingOperation = nil
                announce(event)
                return
            }

            failure = resolutionFailure ?? failure
            if resolutionFailure == .notFound && currentBook == nil {
                removeBook()
            }
            phase = .deterministicFailure
            retryTarget = .none
        } catch is CancellationError {
            guard requestGeneration == generation else { return }
            phase = .retryableFailure
            failure = .refresh
            retryTarget = .refresh
            announce(.refreshFailed)
        } catch {
            guard requestGeneration == generation else { return }
            phase = .retryableFailure
            failure = .refresh
            retryTarget = .refresh
            announce(.refreshFailed)
        }
    }

    @discardableResult
    func cancel() -> Bool {
        guard canDismiss else { return false }
        generation &+= 1
        intent = nil
        pendingOperation = nil
        pendingMutationID = nil
        acceptedBook = nil
        failure = nil
        resolutionFailure = nil
        retryTarget = .none
        completionEvent = nil
        phase = .idle
        return true
    }

    private func beginIntent(_ newIntent: ClubBookManagementIntent) {
        generation &+= 1
        intent = newIntent
        pendingOperation = newIntent
        pendingMutationID = nil
        acceptedBook = nil
        failure = nil
        resolutionFailure = nil
        retryTarget = .none
        completionEvent = nil
    }

    private func beginGeneration() -> UInt64 {
        generation &+= 1
        return generation
    }

    private func execute(_ operation: ClubBookManagementIntent) async {
        guard let currentBook,
              currentBook.id == clubBookID,
              ClubBookManagementCapability.canManage(snapshot: snapshot) else {
            return
        }

        let mutationID = pendingMutationID ?? mutationIDProvider()
        pendingMutationID = mutationID
        let requestGeneration = beginGeneration()
        phase = phaseFor(operation)
        failure = nil
        retryTarget = .none

        do {
            switch operation {
            case .archive, .unarchive:
                let returned: APIClubBook
                switch operation {
                case .archive:
                    returned = try await archiveOperation(
                        snapshot.club.id,
                        clubBookID,
                        mutationID
                    )
                case .unarchive:
                    returned = try await unarchiveOperation(
                        snapshot.club.id,
                        clubBookID,
                        mutationID
                    )
                case .delete:
                    // Exhaustiveness is kept explicit even though delete is handled
                    // by the following switch branch.
                    return
                }
                guard requestGeneration == generation, !Task.isCancelled else { return }
                try validate(returned)
                guard let replaced = snapshot.replacingClubBook(returned, matching: clubBookID) else {
                    throw ClubBookManagementError.responseIdentityMismatch
                }
                snapshot = replaced
                acceptedBook = returned
                installReturnedBook(returned)
                lastMutationID = mutationID
                pendingMutationID = nil
                await refreshAfterAccepted(returned, generation: requestGeneration, operation: operation)

            case .delete:
                try await deleteOperation(snapshot.club.id, clubBookID, mutationID)
                guard requestGeneration == generation, !Task.isCancelled else { return }
                let removed = snapshot.removingClubBook(id: clubBookID)
                snapshot = removed
                // Keep the vault mounted until the post-204 refresh and library
                // reload converge. A transport success alone is not enough to
                // safely dismantle the route or lose the retry surface.
                lastMutationID = mutationID
                pendingMutationID = nil
                await refreshAfterDelete(generation: requestGeneration)
            }
        } catch is CancellationError {
            guard requestGeneration == generation else { return }
            phase = .retryableFailure
            failure = .connectivity
            retryTarget = .mutation
        } catch {
            guard requestGeneration == generation else { return }
            await handleMutationFailure(error, operation: operation, generation: requestGeneration)
        }
    }

    private func phaseFor(_ operation: ClubBookManagementIntent) -> ClubBookManagementPhase {
        switch operation {
        case .archive: return .archiving
        case .unarchive: return .unarchiving
        case .delete: return .deleting
        }
    }

    private func validate(_ returned: APIClubBook) throws {
        guard returned.id == clubBookID,
              returned.clubId == snapshot.club.id else {
            throw ClubBookManagementError.responseIdentityMismatch
        }
    }

    private func refreshAfterAccepted(
        _ returned: APIClubBook,
        generation requestGeneration: UInt64,
        operation: ClubBookManagementIntent
    ) async {
        phase = .refreshing
        do {
            let refreshed = try await refreshOperation()
            guard requestGeneration == generation, !Task.isCancelled else { return }
            let merged = mergeRefreshed(refreshed, accepted: returned, deleted: false)
            snapshot = merged
            installSnapshot(merged)
            completionEvent = operation == .archive ? .archived : .unarchived
            phase = .succeeded
            failure = nil
            retryTarget = .none
            intent = nil
            pendingOperation = nil
            announce(completionEvent ?? .refreshFailed)
        } catch is CancellationError {
            guard requestGeneration == generation else { return }
            phase = .retryableFailure
            failure = .refresh
            retryTarget = .refresh
            announce(.refreshFailed)
        } catch {
            guard requestGeneration == generation else { return }
            phase = .retryableFailure
            failure = .refresh
            retryTarget = .refresh
            announce(.refreshFailed)
        }
    }

    private func refreshAfterDelete(generation requestGeneration: UInt64) async {
        phase = .refreshing
        do {
            let refreshed = try await refreshOperation()
            guard requestGeneration == generation, !Task.isCancelled else { return }
            let merged = refreshed.removingClubBook(id: clubBookID)
            guard await reloadLibrary(),
                  requestGeneration == generation,
                  !Task.isCancelled else {
                guard requestGeneration == generation, !Task.isCancelled else { return }
                phase = .retryableFailure
                failure = .refresh
                retryTarget = .refresh
                announce(.refreshFailed)
                return
            }

            snapshot = merged
            installSnapshot(merged)
            completionEvent = .deleted
            phase = .succeeded
            failure = nil
            retryTarget = .none
            intent = nil
            pendingOperation = nil
            announce(.deleted)
            removeBook()
        } catch is CancellationError {
            guard requestGeneration == generation else { return }
            phase = .retryableFailure
            failure = .refresh
            retryTarget = .refresh
            announce(.refreshFailed)
        } catch {
            guard requestGeneration == generation else { return }
            phase = .retryableFailure
            failure = .refresh
            retryTarget = .refresh
            announce(.refreshFailed)
        }
    }

    /// The response or a newer refresh wins over any load that began earlier. For
    /// delete, the tombstone is retained by removing the row from every merged load.
    private func mergeRefreshed(
        _ refreshed: ClubSnapshot,
        accepted: APIClubBook?,
        deleted: Bool
    ) -> ClubSnapshot {
        var merged = ClubSnapshot(
            club: refreshed.club,
            memberships: refreshed.memberships,
            membershipPolicy: refreshed.membershipPolicy,
            clubBookPolicy: refreshed.clubBookPolicy ?? snapshot.clubBookPolicy,
            clubBookLoadEpoch: refreshed.clubBookLoadEpoch,
            clubBookLoadGeneration: refreshed.clubBookLoadGeneration,
            books: refreshed.books,
            readings: refreshed.readings
        )

        if deleted {
            return merged.removingClubBook(id: clubBookID)
        }

        guard let accepted else { return merged }
        // A collection fetched after the mutation carries its request epoch and
        // is authoritative, even when another actor has already moved the book
        // to the opposite state. Test/synthetic snapshots without an epoch retain
        // the accepted response fence for compatibility.
        guard refreshed.clubBookLoadEpoch == nil else { return merged }
        if let remote = merged.books.first(where: { $0.id == clubBookID }) {
            if remote.state != accepted.state || remote.clubId != accepted.clubId {
                merged = merged.replacingClubBook(accepted, matching: clubBookID) ?? merged
            }
        } else if accepted.clubId == merged.club.id {
            var books = merged.books
            books.append(accepted)
            merged = ClubSnapshot(
                club: merged.club,
                memberships: merged.memberships,
                membershipPolicy: merged.membershipPolicy,
                clubBookPolicy: merged.clubBookPolicy,
                clubBookLoadEpoch: merged.clubBookLoadEpoch,
                clubBookLoadGeneration: merged.clubBookLoadGeneration,
                books: books,
                readings: merged.readings
            )
        }
        return merged
    }

    private func handleMutationFailure(
        _ error: Error,
        operation: ClubBookManagementIntent,
        generation requestGeneration: UInt64
    ) async {
        if isConnectivity(error) {
            phase = .retryableFailure
            failure = .connectivity
            retryTarget = .mutation
            return
        }

        let mapped = mapFailure(error)
        resolutionFailure = mapped
        if mapped == .idempotencyKeyReused {
            // Keep the original ID attached to the intent. A replacement would
            // turn an implementation failure into a different server mutation.
            phase = .deterministicFailure
            failure = mapped
            retryTarget = .none
            return
        }

        pendingMutationID = nil
        phase = .refreshing
        failure = mapped
        retryTarget = .none

        do {
            let refreshed = try await refreshOperation()
            guard requestGeneration == generation, !Task.isCancelled else { return }
            let merged = mergeRefreshed(refreshed, accepted: nil, deleted: false)
            snapshot = merged
            installSnapshot(merged)

            if mapped == .notFound && currentBook == nil {
                removeBook()
            }

            phase = .deterministicFailure
            failure = mapped
            announce(mapped == .inUse ? .inUse : .refreshFailed)
        } catch is CancellationError {
            guard requestGeneration == generation else { return }
            phase = .retryableFailure
            failure = .refresh
            retryTarget = .refresh
            announce(.refreshFailed)
        } catch {
            guard requestGeneration == generation else { return }
            phase = .retryableFailure
            failure = .refresh
            retryTarget = .refresh
            announce(.refreshFailed)
        }
    }

    private func mapFailure(_ error: Error) -> ClubBookManagementFailure {
        if error is ClubBookManagementError { return .responseMismatch }
        switch apiErrorCode(error) {
        case "CLUB_BOOK_IN_USE": return .inUse
        case "CLUB_BOOK_LIMIT_REACHED": return .limitReached
        case "CLUB_BOOK_NOT_AVAILABLE": return .notAvailable
        case "CLUB_BOOK_NOT_FOUND", "NOT_FOUND": return .notFound
        case "CLUB_CLOSED": return .clubClosed
        case "MEMBERSHIP_NOT_ACTIVE": return .membershipNotActive
        case "FORBIDDEN": return .forbidden
        case "IDEMPOTENCY_KEY_REUSED": return .idempotencyKeyReused
        default: return .unknown(apiErrorCode(error) ?? "unknown")
        }
    }

    private func apiErrorCode(_ error: Error) -> String? {
        (error as? APIClientError)?.errorCode?.rawValue
    }

    private func isConnectivity(_ error: Error) -> Bool {
        if error is URLError { return true }
        if case APIClientError.transport = error { return true }
        return false
    }
}

// MARK: - Management confirmation surface

struct ClubBookManagementSheet: View {
    let bookTitle: String
    let clubName: String
    let copy: BookclubCopy
    let intent: ClubBookManagementIntent?
    let phase: ClubBookManagementPhase
    let failure: ClubBookManagementFailure?
    let retryTarget: ClubBookManagementRetryTarget
    let canDismiss: Bool
    let policy: ClubBookPolicy?
    var isPastRead: Bool = false
    let canOfferArchiveAlternative: Bool
    let onConfirm: () async -> Void
    let onRetry: () async -> Void
    let onArchiveAlternative: () -> Void
    let onCancel: () -> Void

    private var isWorking: Bool {
        switch phase {
        case .archiving, .unarchiving, .deleting, .refreshing: return true
        default: return false
        }
    }

    private var title: String {
        if isPastRead, intent == .delete {
            return copy.clubPastReadDeleteTitle(bookTitle, clubName)
        }
        switch failure {
        case .inUse: return copy.clubBookInUseTitle(bookTitle)
        default:
            return copy.clubBookManagementTitle(bookTitle, clubName, intent)
        }
    }

    private var bodyText: String {
        if isPastRead, intent == .delete {
            return copy.clubPastReadDeleteBody(clubName)
        }
        switch failure {
        case .inUse:
            return copy.clubBookInUseBody
        default:
            return copy.clubBookManagementBody(bookTitle, clubName, intent)
        }
    }

    private var failureMessage: String? {
        guard let failure else { return nil }
        return copy.clubBookManagementFailure(failure, policy: policy)
    }

    private var primaryTitle: String {
        if failure == .inUse { return copy.clubBookArchiveAlternative }
        switch phase {
        case .archiving: return copy.clubBookArchiveProgress
        case .unarchiving: return copy.clubBookUnarchiveProgress
        case .deleting: return copy.clubBookDeleteProgress
        case .refreshing:
            return copy.clubBookRefreshProgress
        case .retryableFailure where retryTarget == .mutation:
            return copy.clubBookRetry
        case .retryableFailure where retryTarget == .refresh:
            return copy.clubBookRefreshAction
        default:
            switch intent {
            case .delete: return copy.clubBookDeleteConfirm
            case .archive: return copy.clubBookArchiveConfirm
            case .unarchive: return copy.clubBookUnarchiveAction
            case nil: return copy.clubBookRetry
            }
        }
    }

    private var primaryVariant: BookclubButtonStyle.Variant {
        intent == .delete && failure != .inUse ? .danger : .solid
    }

    var body: some View {
        BookclubPage(
            flow: .form,
            backdrop: .none,
            topPadding: BookclubSpace.stackMd,
            bottomPadding: BookclubSpace.stackLg
        ) {
            Text(title)
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityAddTraits(.isHeader)

            Text(bodyText)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)

            if (failure == nil || failure == .inUse) && !(isPastRead && intent == .delete) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    ForEach(
                        Array(copy.clubBookManagementFacts(bookTitle, clubName, intent).enumerated()),
                        id: \.offset
                    ) { _, fact in
                        Text(fact)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurface)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                }
            }

            if let failureMessage {
                BookclubNotice(text: failureMessage, tone: .error)
                    .accessibilityLabel(failureMessage)
            }

            if let policy,
               let available = policy.availableClubBooks,
               let maximum = policy.maxAvailableClubBooks {
                Text(copy.clubBookCapacity(available: available, maximum: maximum))
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
            }

            if canOfferArchiveAlternative {
                Button(copy.clubBookArchiveAlternative, action: onArchiveAlternative)
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
                    .disabled(isWorking)
                    .accessibilityLabel(copy.clubBookArchiveAccessibility(bookTitle))
            } else if phase != .deterministicFailure || failure == .inUse {
                Button {
                    Task {
                        if retryTarget == .none {
                            await onConfirm()
                        } else {
                            await onRetry()
                        }
                    }
                } label: {
                    Text(primaryTitle)
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(
                    BookclubButtonStyle(
                        variant: primaryVariant,
                        size: .lg,
                        isLoading: isWorking
                    )
                )
                .disabled(isWorking)
                .accessibilityLabel(primaryTitle)
            }

            Button(copy.cancelAction, action: onCancel)
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                .disabled(!canDismiss)
        }
        .interactiveDismissDisabled(!canDismiss)
        .bookclubSheet([.medium, .large])
    }
}
