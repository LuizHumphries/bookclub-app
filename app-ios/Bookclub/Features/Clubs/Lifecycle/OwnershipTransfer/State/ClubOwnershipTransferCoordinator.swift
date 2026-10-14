import Foundation
import Observation
import SwiftUI

/// Coordinates candidate projection and the read-only preview. Callers own the
/// `Task` that awaits `select`; the coordinator owns only the generation fence, so a
/// late response for candidate A cannot overwrite the newer preview for candidate B.
@MainActor
@Observable
final class ClubOwnershipTransferCoordinator {
    enum RecoveryOutcome {
        case freshPreview
        case clearSelection
        case dismissIfNoLongerOwner
        case terminal
    }

    typealias PreviewOperation = @MainActor (
        _ clubID: String,
        _ candidateMembershipID: String
    ) async throws -> OwnershipTransferPreview

    typealias CommitOperation = @MainActor (
        _ clubID: String,
        _ candidateMembershipID: String,
        _ mutationID: String
    ) async throws -> OwnershipTransferResult
    typealias FullRefreshOperation = @MainActor () async throws -> ClubSnapshot
    typealias AtomicInstallOperation = @MainActor (ClubSnapshot) -> Void
    typealias AcceptedCommitOperation = @MainActor () -> Void
    typealias DismissFlowOperation = @MainActor () -> Void
    typealias AnnouncementOperation = @MainActor () -> Void
    typealias MutationIDProvider = @MainActor () -> String

    let previewOperation: PreviewOperation
    let commitOperation: CommitOperation
    let fullRefreshOperation: FullRefreshOperation
    let atomicInstall: AtomicInstallOperation
    let acceptedCommit: AcceptedCommitOperation
    let dismissFlow: DismissFlowOperation
    let announce: AnnouncementOperation
    let mutationIDProvider: MutationIDProvider
    var generation: UInt64 = 0
    var serverBackedCandidates: [OwnershipTransferCandidate]
    var selectedCandidateID: String?
    var returnedCommitInstalled = false
    var postCommitFailure: OwnershipTransferFailure?
    var pendingRecoveryOutcome: RecoveryOutcome?
    var idempotencyKeyReuseLocked = false

    var snapshot: ClubSnapshot
    var club: APIClub
    var memberships: [APIClubMembership]
    var candidates: [OwnershipTransferCandidate]
    var state: OwnershipTransferState = .selecting
    var isRefreshing = false
    var pendingMutationID: String?
    var failure: OwnershipTransferFailure?
    var retryTarget: OwnershipTransferRetryTarget = .none

    init(
        snapshot: ClubSnapshot,
        preview: @escaping PreviewOperation,
        commit: @escaping CommitOperation = { _, _, _ in
            throw OwnershipTransferCoordinatorError.missingCommitOperation
        },
        fullRefresh: @escaping FullRefreshOperation = {
            throw OwnershipTransferCoordinatorError.missingFullRefreshOperation
        },
        atomicInstall: @escaping AtomicInstallOperation = { _ in },
        acceptedCommit: @escaping AcceptedCommitOperation = {},
        dismissFlow: @escaping DismissFlowOperation = {},
        announce: @escaping AnnouncementOperation = {},
        idProvider: @escaping MutationIDProvider = { UUID().uuidString }
    ) {
        self.snapshot = snapshot
        self.club = snapshot.club
        self.memberships = snapshot.memberships
        self.previewOperation = preview
        self.commitOperation = commit
        self.fullRefreshOperation = fullRefresh
        self.atomicInstall = atomicInstall
        self.acceptedCommit = acceptedCommit
        self.dismissFlow = dismissFlow
        self.announce = announce
        self.mutationIDProvider = idProvider
        let resolved = OwnershipTransferCandidateResolver.resolve(
            club: snapshot.club,
            memberships: snapshot.memberships
        )
        self.serverBackedCandidates = resolved
        self.candidates = resolved
    }

    convenience init(
        club: APIClub,
        memberships: [APIClubMembership],
        preview: @escaping PreviewOperation,
        commit: @escaping CommitOperation = { _, _, _ in
            throw OwnershipTransferCoordinatorError.missingCommitOperation
        },
        fullRefresh: @escaping FullRefreshOperation = {
            throw OwnershipTransferCoordinatorError.missingFullRefreshOperation
        },
        atomicInstall: @escaping AtomicInstallOperation = { _ in },
        acceptedCommit: @escaping AcceptedCommitOperation = {},
        dismissFlow: @escaping DismissFlowOperation = {},
        announce: @escaping AnnouncementOperation = {},
        idProvider: @escaping MutationIDProvider = { UUID().uuidString }
    ) {
        self.init(
            snapshot: ClubSnapshot(
                club: club,
                memberships: memberships,
                membershipPolicy: nil,
                clubBookPolicy: nil,
                books: [],
                readings: []
            ),
            preview: preview,
            commit: commit,
            fullRefresh: fullRefresh,
            atomicInstall: atomicInstall,
            acceptedCommit: acceptedCommit,
            dismissFlow: dismissFlow,
            announce: announce,
            idProvider: idProvider
        )
    }

    convenience init(
        club: APIClub,
        memberships: [APIClubMembership],
        previewOwnershipTransfer: @escaping PreviewOperation,
        commit: @escaping CommitOperation = { _, _, _ in
            throw OwnershipTransferCoordinatorError.missingCommitOperation
        },
        fullRefresh: @escaping FullRefreshOperation = {
            throw OwnershipTransferCoordinatorError.missingFullRefreshOperation
        },
        atomicInstall: @escaping AtomicInstallOperation = { _ in },
        acceptedCommit: @escaping AcceptedCommitOperation = {},
        dismissFlow: @escaping DismissFlowOperation = {},
        announce: @escaping AnnouncementOperation = {},
        idProvider: @escaping MutationIDProvider = { UUID().uuidString }
    ) {
        self.init(
            club: club,
            memberships: memberships,
            preview: previewOwnershipTransfer,
            commit: commit,
            fullRefresh: fullRefresh,
            atomicInstall: atomicInstall,
            acceptedCommit: acceptedCommit,
            dismissFlow: dismissFlow,
            announce: announce,
            idProvider: idProvider
        )
    }

    var phase: OwnershipTransferState { state }
    var currentSnapshot: ClubSnapshot { snapshot }
    var mutationID: String? { pendingMutationID }
    var pendingClientMutationID: String? { pendingMutationID }
    var selectedCandidate: OwnershipTransferCandidate? {
        guard let selectedCandidateID else { return nil }
        return candidates.first { $0.id == selectedCandidateID }
    }

    var selectedMembershipID: String? { selectedCandidateID }
    var canSelectCandidates: Bool {
        !isRefreshing
            && !isCommitInFlight
            && !hasAmbiguousMutationFailure
            && !idempotencyKeyReuseLocked
    }
    var isSelectionDisabled: Bool { !canSelectCandidates }
    var canDismiss: Bool {
        !isRefreshing && !isCommitInFlight && !hasAmbiguousMutationFailure
    }
    var canEnter: Bool { !candidates.isEmpty && !isRefreshing }
    var canConfirm: Bool {
        if case .eligible = state { return true }
        return false
    }

    var isCommitInFlight: Bool {
        if case .committing = state { return true }
        return false
    }

    var hasAmbiguousMutationFailure: Bool {
        guard case let .commitFailed(_, _, failure, retryTarget) = state else {
            return false
        }
        return failure == .connectivity && retryTarget == .mutation
    }

}

typealias OwnershipTransferCoordinator = ClubOwnershipTransferCoordinator
