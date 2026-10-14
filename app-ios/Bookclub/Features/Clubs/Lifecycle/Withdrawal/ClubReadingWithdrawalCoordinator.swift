import Foundation
import Observation
import SwiftUI

/// Coordinates one Club-scoped withdrawal intent. The personal UserBook and
/// ReadingRecord are deliberately absent from this type: a successful command
/// can only replace the matching ClubReading in a ClubSnapshot.
@MainActor
@Observable
final class ClubReadingWithdrawalCoordinator {
    typealias WithdrawOperation = @MainActor (
        _ clubID: String,
        _ readingID: String,
        _ mutationID: String
    ) async throws -> APIClubReading
    typealias RefreshOperation = @MainActor () async throws -> ClubSnapshot
    typealias InstallSnapshotOperation = @MainActor (ClubSnapshot) -> Void
    typealias ReloadLibraryOperation = @MainActor () async -> Bool
    typealias RefreshSharedOperation = @MainActor () async -> Bool
    typealias EventOperation = @MainActor (ClubReadingWithdrawalEvent) -> Void
    typealias MutationIDProvider = @MainActor () -> String

    let withdrawOperation: WithdrawOperation
    let refreshOperation: RefreshOperation
    let installSnapshot: InstallSnapshotOperation
    let reloadLibrary: ReloadLibraryOperation
    let refreshShared: RefreshSharedOperation
    let announce: EventOperation
    let mutationIDProvider: MutationIDProvider

    var generation: UInt64 = 0
    var targetReading: APIClubReading?
    var acceptedReading: APIClubReading?

    var snapshot: ClubSnapshot
    let clubBookID: String
    var phase: ClubReadingWithdrawalPhase = .idle
    var failure: ClubReadingWithdrawalFailure?
    var retryTarget: ClubReadingWithdrawalRetryTarget = .none
    var pendingClubID: String?
    var pendingReadingID: String?
    var pendingMutationID: String?
    var lastMutationID: String?
    var completionEvent: ClubReadingWithdrawalEvent?

    init(
        snapshot: ClubSnapshot,
        clubBookID: String,
        withdraw: @escaping WithdrawOperation,
        refresh: @escaping RefreshOperation,
        installSnapshot: @escaping InstallSnapshotOperation = { _ in },
        reloadLibrary: @escaping ReloadLibraryOperation = { true },
        refreshShared: @escaping RefreshSharedOperation = { true },
        announce: @escaping EventOperation = { _ in },
        idProvider: @escaping MutationIDProvider = { UUID().uuidString }
    ) {
        self.snapshot = snapshot
        self.clubBookID = clubBookID
        self.withdrawOperation = withdraw
        self.refreshOperation = refresh
        self.installSnapshot = installSnapshot
        self.reloadLibrary = reloadLibrary
        self.refreshShared = refreshShared
        self.announce = announce
        self.mutationIDProvider = idProvider
    }

    var state: ClubReadingWithdrawalPhase { phase }
    var mutationID: String? { pendingMutationID }
    var pendingClientMutationID: String? { pendingMutationID }
    var isWorking: Bool {
        phase == .withdrawing || phase == .refreshing
    }
    var requiresExplicitResolution: Bool {
        isWorking || retryTarget == .mutation
    }
    var canDismiss: Bool { !requiresExplicitResolution }

}

// MARK: - Withdrawal action and sheet
