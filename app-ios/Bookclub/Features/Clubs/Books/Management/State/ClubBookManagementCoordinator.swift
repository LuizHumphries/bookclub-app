import Foundation
import Observation
import SwiftUI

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

    let archiveOperation: ArchiveOperation
    let unarchiveOperation: UnarchiveOperation
    let deleteOperation: DeleteOperation
    let refreshOperation: RefreshOperation
    let installSnapshot: InstallSnapshotOperation
    let installReturnedBook: InstallReturnedBookOperation
    let removeBook: RemoveBookOperation
    let reloadLibrary: ReloadLibraryOperation
    let mutationIDProvider: MutationIDProvider
    let announce: EventOperation

    var generation: UInt64 = 0
    var acceptedBook: APIClubBook?
    var pendingOperation: ClubBookManagementIntent?

    var snapshot: ClubSnapshot
    let clubBookID: String
    var intent: ClubBookManagementIntent?
    var phase: ClubBookManagementPhase = .idle
    var failure: ClubBookManagementFailure?
    /// The server outcome that caused a refresh reconciliation. This survives a
    /// transient refresh failure so retrying the refresh can restore the original
    /// semantic resolution (for example, CLUB_BOOK_IN_USE) instead of presenting
    /// the transport failure as the final outcome.
    var resolutionFailure: ClubBookManagementFailure?
    var retryTarget: ClubBookManagementRetryTarget = .none
    var pendingMutationID: String?
    var lastMutationID: String?
    var completionEvent: ClubBookManagementEvent?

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

}

// MARK: - Management confirmation surface
