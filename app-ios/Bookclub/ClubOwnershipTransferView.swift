import Foundation
import Observation
import SwiftUI

/// A candidate is a server-projected membership, not a locally inferred role.
/// Keeping the whole membership here means the later confirmation surface can
/// display the server's user/name/role/state projection without reconstructing it.
struct OwnershipTransferCandidate: Hashable, Identifiable, Sendable {
    let membership: APIClubMembership

    var id: String { membership.id }
    var membershipID: String { membership.id }
    var user: APIClubUser? { membership.user }
    var role: String { membership.role }
    var state: String { membership.state }
    var availableActions: [MembershipAction] { membership.typedAvailableActions }

    init(membership: APIClubMembership) {
        self.membership = membership
    }
}

/// Candidate entry is intentionally narrow: the viewer must be the active owner,
/// and the roster must expose at least one *other* membership with the exact action
/// value. A role on the candidate is presentation data; the preview remains the
/// authority for eligibility.
enum OwnershipTransferCandidateResolver {
    static func resolve(
        club: APIClub,
        memberships: [APIClubMembership]
    ) -> [OwnershipTransferCandidate] {
        guard let viewerMembership = club.viewerMembership,
              viewerMembership.role == "owner",
              viewerMembership.state == "active" else {
            return []
        }

        return memberships
            .filter { membership in
                membership.id != viewerMembership.id
                    && membership.availableActions?.contains(.transferOwnership) == true
            }
            .map(OwnershipTransferCandidate.init)
    }

    static func candidates(
        for club: APIClub,
        memberships: [APIClubMembership]
    ) -> [OwnershipTransferCandidate] {
        resolve(club: club, memberships: memberships)
    }
}

typealias ClubOwnershipTransferCandidateResolver = OwnershipTransferCandidateResolver

enum OwnershipTransferState: Equatable, Sendable {
    case selecting
    case previewing(OwnershipTransferCandidate)
    case ineligible(
        OwnershipTransferCandidate,
        reason: OwnershipTransferRejectionReason?,
        policy: OwnershipTransferPolicy
    )
    case eligible(OwnershipTransferCandidate, policy: OwnershipTransferPolicy)
    case confirming(OwnershipTransferCandidate, policy: OwnershipTransferPolicy)
    case committing(OwnershipTransferCandidate, mutationID: String)
    case commitFailed(
        candidate: OwnershipTransferCandidate,
        mutationID: String?,
        failure: OwnershipTransferFailure,
        retryTarget: OwnershipTransferRetryTarget
    )
    case refreshingAfterCommit
    case succeeded
    case dismissed
}

typealias ClubOwnershipTransferState = OwnershipTransferState
typealias ClubOwnershipTransferPhase = OwnershipTransferState

enum OwnershipTransferFailure: Equatable, Sendable {
    case connectivity
    case resultMismatch
    case refresh
    case implementation
    case semantic(code: String)
}

enum OwnershipTransferRetryTarget: Equatable, Sendable {
    case none
    case mutation
    case fullRefresh
    case freshPreview
}

enum OwnershipTransferCoordinatorError: Error, Equatable, Sendable {
    case missingPreviewOperation
    case missingCommitOperation
    case missingFullRefreshOperation
}

/// Coordinates candidate projection and the read-only preview. Callers own the
/// `Task` that awaits `select`; the coordinator owns only the generation fence, so a
/// late response for candidate A cannot overwrite the newer preview for candidate B.
@MainActor
@Observable
final class ClubOwnershipTransferCoordinator {
    private enum RecoveryOutcome {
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

    private let previewOperation: PreviewOperation
    private let commitOperation: CommitOperation
    private let fullRefreshOperation: FullRefreshOperation
    private let atomicInstall: AtomicInstallOperation
    private let acceptedCommit: AcceptedCommitOperation
    private let dismissFlow: DismissFlowOperation
    private let announce: AnnouncementOperation
    private let mutationIDProvider: MutationIDProvider
    private var generation: UInt64 = 0
    private var serverBackedCandidates: [OwnershipTransferCandidate]
    private var selectedCandidateID: String?
    private var returnedCommitInstalled = false
    private var postCommitFailure: OwnershipTransferFailure?
    private var pendingRecoveryOutcome: RecoveryOutcome?
    private var idempotencyKeyReuseLocked = false

    private(set) var snapshot: ClubSnapshot
    private(set) var club: APIClub
    private(set) var memberships: [APIClubMembership]
    private(set) var candidates: [OwnershipTransferCandidate]
    private(set) var state: OwnershipTransferState = .selecting
    private(set) var isRefreshing = false
    private(set) var pendingMutationID: String?
    private(set) var failure: OwnershipTransferFailure?
    private(set) var retryTarget: OwnershipTransferRetryTarget = .none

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

    private var isCommitInFlight: Bool {
        if case .committing = state { return true }
        return false
    }

    private var hasAmbiguousMutationFailure: Bool {
        guard case let .commitFailed(_, _, failure, retryTarget) = state else {
            return false
        }
        return failure == .connectivity && retryTarget == .mutation
    }

    /// Opens confirmation only. The mutation identifier is intentionally absent
    /// until `confirm()` is called.
    @discardableResult
    func requestConfirmation() -> Bool {
        guard case let .eligible(candidate, policy) = state,
              selectedCandidateID == candidate.id,
              !isRefreshing,
              !idempotencyKeyReuseLocked else {
            return false
        }

        failure = nil
        retryTarget = .none
        state = .confirming(candidate, policy: policy)
        return true
    }

    /// Returns from the confirmation surface to the already-authorized preview
    /// without dismissing the ownership-transfer flow itself.
    @discardableResult
    func cancelConfirmation() -> Bool {
        guard case let .confirming(candidate, policy) = state,
              pendingMutationID == nil else {
            return false
        }
        state = .eligible(candidate, policy: policy)
        failure = nil
        retryTarget = .none
        return true
    }

    /// A refresh starts by retaining the previous server-backed projection. The
    /// roster may briefly be empty while its request is in flight, but a user cannot
    /// start a new preview against that transient state.
    func updateSnapshot(
        club: APIClub,
        memberships: [APIClubMembership],
        isRefreshing: Bool
    ) {
        generation &+= 1
        self.club = club
        self.memberships = memberships
        snapshot = ClubSnapshot(
            club: club,
            memberships: memberships,
            membershipPolicy: snapshot.membershipPolicy,
            clubBookPolicy: snapshot.clubBookPolicy,
            clubBookLoadEpoch: snapshot.clubBookLoadEpoch,
            clubBookLoadGeneration: snapshot.clubBookLoadGeneration,
            books: snapshot.books,
            readings: snapshot.readings
        )

        if isRefreshing {
            self.isRefreshing = true
            candidates = serverBackedCandidates
            if case .previewing = state {
                state = .selecting
            }
            return
        }

        self.isRefreshing = false
        let resolved = OwnershipTransferCandidateResolver.resolve(
            club: club,
            memberships: memberships
        )
        idempotencyKeyReuseLocked = false
        serverBackedCandidates = resolved
        candidates = resolved

        guard let selectedCandidateID,
              resolved.contains(where: { $0.id == selectedCandidateID }) else {
            self.selectedCandidateID = nil
            state = .selecting
            return
        }

        // A completed GET invalidates an old preview even when the selected row
        // still exists. The next explicit selection obtains fresh server evidence.
        state = .selecting
    }

    /// Selects a candidate and starts its read-only preview. Selecting another
    /// candidate increments the generation, invalidating any earlier response.
    @discardableResult
    func select(candidateID: String) async -> Bool {
        guard canSelectCandidates,
              let candidate = candidates.first(where: { $0.id == candidateID }) else {
            return false
        }

        if case let .previewing(inFlightCandidate) = state,
           inFlightCandidate.id == candidateID {
            return false
        }

        generation &+= 1
        let requestGeneration = generation
        selectedCandidateID = candidateID
        pendingMutationID = nil
        failure = nil
        retryTarget = .none
        returnedCommitInstalled = false
        postCommitFailure = nil
        pendingRecoveryOutcome = nil
        state = .previewing(candidate)

        do {
            let preview = try await previewOperation(club.id, candidateID)
            guard requestGeneration == generation,
                  !isRefreshing,
                  selectedCandidateID == candidateID,
                  let currentCandidate = candidates.first(where: { $0.id == candidateID }) else {
                return false
            }

            // A preview is evidence for exactly one candidate. Never let a
            // malformed/stale response make a different row eligible.
            guard preview.candidateMembershipID == candidateID else {
                state = .selecting
                return false
            }

            if preview.eligible {
                state = .eligible(currentCandidate, policy: preview.policy)
            } else {
                // A nil rejection reason is still ineligible. Never infer an
                // eligible state from a missing explanatory string.
                state = .ineligible(
                    currentCandidate,
                    reason: preview.rejectionReason,
                    policy: preview.policy
                )
            }
            return true
        } catch {
            guard requestGeneration == generation,
                  selectedCandidateID == candidateID else {
                return false
            }
            state = .selecting
            return false
        }
    }

    @discardableResult
    func selectCandidate(_ candidateID: String) async -> Bool {
        await select(candidateID: candidateID)
    }

    /// Confirms the currently presented preview. The caller-owned mutation ID is
    /// born here—never when confirmation is merely requested.
    @discardableResult
    func confirm() async -> Bool {
        guard case let .confirming(candidate, _) = state,
              selectedCandidateID == candidate.id,
              !isRefreshing,
              pendingMutationID == nil else {
            return false
        }

        let mutationID = mutationIDProvider()
        pendingMutationID = mutationID
        failure = nil
        retryTarget = .none
        generation &+= 1
        state = .committing(candidate, mutationID: mutationID)
        return await performCommit(candidate: candidate, mutationID: mutationID)
    }

    /// Repeats only the explicitly permitted operation. Connectivity retries use
    /// the exact candidate and mutation ID; a full-refresh retry never POSTs.
    @discardableResult
    func retry() async -> Bool {
        guard case let .commitFailed(candidate, mutationID, _, retryTarget) = state else {
            return false
        }

        switch retryTarget {
        case .none:
            return false
        case .mutation:
            guard let mutationID,
                  selectedCandidateID == candidate.id,
                  !isRefreshing else {
                return false
            }
            generation &+= 1
            state = .committing(candidate, mutationID: mutationID)
            return await performCommit(candidate: candidate, mutationID: mutationID)
        case .fullRefresh:
            generation &+= 1
            return await refreshAfterCommit(
                candidate: candidate,
                mutationID: mutationID,
                requestGeneration: generation,
                finalizeSuccess: returnedCommitInstalled
            )
        case .freshPreview:
            guard candidates.contains(where: {
                $0.id == candidate.id
                    && $0.availableActions.contains(.transferOwnership)
            }) else {
                selectedCandidateID = nil
                self.retryTarget = .none
                state = .selecting
                return false
            }
            return await select(candidateID: candidate.id)
        }
    }

    /// Performs an authoritative roster refresh without starting a mutation. This is
    /// the only recovery offered for an unknown or missing preview reason and for
    /// semantic failures whose server projection may have changed.
    @discardableResult
    func refresh() async -> Bool {
        guard !isCommitInFlight, !hasAmbiguousMutationFailure else { return false }

        generation &+= 1
        let requestGeneration = generation
        let previousCandidate = selectedCandidate ?? candidates.first
        isRefreshing = true
        defer { isRefreshing = false }
        candidates = serverBackedCandidates
        state = .refreshingAfterCommit

        do {
            let refreshedSnapshot = try await fullRefreshOperation()
            guard requestGeneration == generation,
                  isCoherent(refreshedSnapshot, forClubID: snapshot.club.id) else {
                throw OwnershipTransferCoordinatorError.missingFullRefreshOperation
            }
            installAuthoritativeSnapshot(refreshedSnapshot)
            selectedCandidateID = nil
            pendingMutationID = nil
            failure = nil
            retryTarget = .none
            state = .selecting
            return true
        } catch {
            guard requestGeneration == generation else { return false }
            isRefreshing = false
            failure = .refresh
            retryTarget = .fullRefresh
            if let previousCandidate {
                state = .commitFailed(
                    candidate: previousCandidate,
                    mutationID: nil,
                    failure: .refresh,
                    retryTarget: .fullRefresh
                )
            } else {
                state = .selecting
            }
            return false
        }
    }

    /// A manual dismissal is unavailable while a mutation is in flight or its
    /// connectivity outcome is ambiguous.
    @discardableResult
    func dismiss() -> Bool {
        guard canDismiss else { return false }
        generation &+= 1
        state = .dismissed
        dismissFlow()
        return true
    }

    @discardableResult
    func cancel() -> Bool {
        dismiss()
    }

    private func performCommit(
        candidate: OwnershipTransferCandidate,
        mutationID: String
    ) async -> Bool {
        let requestGeneration = generation

        do {
            let result = try await commitOperation(
                snapshot.club.id,
                candidate.id,
                mutationID
            )
            guard requestGeneration == generation else { return false }

            guard let returnedSnapshot = validatedReturnedSnapshot(
                result,
                candidateID: candidate.id
            ) else {
                returnedCommitInstalled = false
                postCommitFailure = .resultMismatch
                return await refreshAfterCommit(
                    candidate: candidate,
                    mutationID: mutationID,
                    requestGeneration: requestGeneration,
                    finalizeSuccess: false
                )
            }

            installAtomically(returnedSnapshot)
            returnedCommitInstalled = true
            postCommitFailure = nil
            acceptedCommit()
            return await refreshAfterCommit(
                candidate: candidate,
                mutationID: mutationID,
                requestGeneration: requestGeneration,
                finalizeSuccess: true
            )
        } catch {
            guard requestGeneration == generation else { return false }
            let commitFailure = classify(error)
            if case let .semantic(code) = commitFailure {
                if code == "IDEMPOTENCY_KEY_REUSED" {
                    idempotencyKeyReuseLocked = true
                    failure = commitFailure
                    retryTarget = .none
                    state = .commitFailed(
                        candidate: candidate,
                        mutationID: mutationID,
                        failure: commitFailure,
                        retryTarget: .none
                    )
                    return false
                }
                return await recoverSemanticFailure(
                    candidate: candidate,
                    mutationID: mutationID,
                    failure: .semantic(code: code),
                    requestGeneration: requestGeneration
                )
            }
            if commitFailure != .connectivity {
                return await recoverNonTransportFailure(
                    candidate: candidate,
                    mutationID: mutationID,
                    failure: commitFailure,
                    requestGeneration: requestGeneration
                )
            }
            failure = commitFailure
            retryTarget = commitFailure == .connectivity ? .mutation : .none
            state = .commitFailed(
                candidate: candidate,
                mutationID: mutationID,
                failure: commitFailure,
                retryTarget: retryTarget
            )
            return false
        }
    }

    private func recoverSemanticFailure(
        candidate: OwnershipTransferCandidate,
        mutationID: String?,
        failure: OwnershipTransferFailure,
        requestGeneration: UInt64
    ) async -> Bool {
        guard case let .semantic(code) = failure else { return false }
        returnedCommitInstalled = false
        postCommitFailure = failure
        pendingRecoveryOutcome = recoveryOutcome(for: code)
        return await refreshAfterCommit(
            candidate: candidate,
            mutationID: mutationID,
            requestGeneration: requestGeneration,
            finalizeSuccess: false
        )
    }

    private func recoverNonTransportFailure(
        candidate: OwnershipTransferCandidate,
        mutationID: String?,
        failure: OwnershipTransferFailure,
        requestGeneration: UInt64
    ) async -> Bool {
        returnedCommitInstalled = false
        postCommitFailure = failure
        pendingRecoveryOutcome = .freshPreview
        return await refreshAfterCommit(
            candidate: candidate,
            mutationID: mutationID,
            requestGeneration: requestGeneration,
            finalizeSuccess: false
        )
    }

    private func recoveryOutcome(for code: String) -> RecoveryOutcome {
        switch code {
        case "MEMBERSHIP_NOT_FOUND", "MEMBERSHIP_NOT_ACTIVE":
            return .clearSelection
        case "FORBIDDEN":
            return .dismissIfNoLongerOwner
        case "USER_CLUB_LIMIT_REACHED",
             "MEMBERSHIP_ROLE_CONFLICT",
             "OWNERSHIP_TRANSFER_REQUIRED",
             "CLUB_OWNERSHIP_TRANSFER_REQUIRED",
             "CLUB_CLOSED":
            return .freshPreview
        default:
            // Unknown server codes and non-transport API failures get an
            // authoritative GET before the user can begin fresh evidence.
            return .freshPreview
        }
    }

    private func validatedReturnedSnapshot(
        _ result: OwnershipTransferResult,
        candidateID: String
    ) -> ClubSnapshot? {
        let previousOwnerID = snapshot.club.viewerMembership?.id
        guard result.club.id == snapshot.club.id,
              let previousOwnerID,
              result.previousOwnerMembership.id == previousOwnerID,
              result.newOwnerMembership.id == candidateID,
              previousOwnerID != candidateID else {
            return nil
        }

        let previousRows = snapshot.memberships.indices.filter {
            snapshot.memberships[$0].id == previousOwnerID
        }
        let candidateRows = snapshot.memberships.indices.filter {
            snapshot.memberships[$0].id == candidateID
        }
        guard previousRows.count == 1, candidateRows.count == 1 else { return nil }

        var memberships = snapshot.memberships
        memberships[previousRows[0]] = result.previousOwnerMembership
        memberships[candidateRows[0]] = result.newOwnerMembership
        let ownerRows = memberships.filter { $0.role == "owner" }
        guard ownerRows.count == 1,
              ownerRows[0].id == candidateID else {
            return nil
        }

        return ClubSnapshot(
            club: result.club,
            memberships: memberships,
            membershipPolicy: snapshot.membershipPolicy,
            clubBookPolicy: snapshot.clubBookPolicy,
            clubBookLoadEpoch: snapshot.clubBookLoadEpoch,
            clubBookLoadGeneration: snapshot.clubBookLoadGeneration,
            books: snapshot.books,
            readings: snapshot.readings
        )
    }

    private func installAtomically(_ newSnapshot: ClubSnapshot) {
        snapshot = newSnapshot
        club = newSnapshot.club
        memberships = newSnapshot.memberships
        atomicInstall(newSnapshot)
    }

    private func refreshAfterCommit(
        candidate: OwnershipTransferCandidate,
        mutationID: String?,
        requestGeneration: UInt64,
        finalizeSuccess: Bool
    ) async -> Bool {
        isRefreshing = true
        defer { isRefreshing = false }
        state = .refreshingAfterCommit

        do {
            let refreshedSnapshot = try await fullRefreshOperation()
            guard requestGeneration == generation,
                  isCoherent(refreshedSnapshot, forClubID: snapshot.club.id) else {
                throw OwnershipTransferCoordinatorError.missingFullRefreshOperation
            }
            installAuthoritativeSnapshot(refreshedSnapshot)

            if finalizeSuccess {
                pendingRecoveryOutcome = nil
                failure = nil
                retryTarget = .none
                state = .succeeded
                dismissFlow()
                announce()
                return true
            }

            let terminalFailure = postCommitFailure ?? .resultMismatch
            let outcome = pendingRecoveryOutcome ?? .freshPreview
            pendingRecoveryOutcome = nil
            failure = terminalFailure

            switch outcome {
            case .clearSelection:
                selectedCandidateID = nil
                retryTarget = .none
                state = .selecting
            case .dismissIfNoLongerOwner:
                selectedCandidateID = nil
                if isViewerActiveOwner(in: refreshedSnapshot) {
                    if let refreshedCandidate = candidates.first(where: {
                        $0.id == candidate.id
                            && $0.availableActions.contains(.transferOwnership)
                    }) {
                        retryTarget = .freshPreview
                        state = .commitFailed(
                            candidate: refreshedCandidate,
                            mutationID: mutationID,
                            failure: terminalFailure,
                            retryTarget: .freshPreview
                        )
                    } else {
                        retryTarget = .none
                        state = .selecting
                    }
                } else {
                    retryTarget = .none
                    state = .dismissed
                    dismissFlow()
                }
            case .terminal:
                retryTarget = .none
                state = .commitFailed(
                    candidate: candidate,
                    mutationID: mutationID,
                    failure: terminalFailure,
                    retryTarget: .none
                )
            case .freshPreview:
                selectedCandidateID = nil
                if let refreshedCandidate = candidates.first(where: {
                    $0.id == candidate.id
                        && $0.availableActions.contains(.transferOwnership)
                }) {
                    retryTarget = .freshPreview
                    state = .commitFailed(
                        candidate: refreshedCandidate,
                        mutationID: mutationID,
                        failure: terminalFailure,
                        retryTarget: .freshPreview
                    )
                } else {
                    retryTarget = .none
                    state = .selecting
                }
            }
            return false
        } catch {
            guard requestGeneration == generation else { return false }
            failure = .refresh
            retryTarget = .fullRefresh
            state = .commitFailed(
                candidate: candidate,
                mutationID: mutationID,
                failure: .refresh,
                retryTarget: .fullRefresh
            )
            return false
        }
    }

    private func installAuthoritativeSnapshot(_ newSnapshot: ClubSnapshot) {
        installAtomically(newSnapshot)
        isRefreshing = false
        idempotencyKeyReuseLocked = false

        let resolved = OwnershipTransferCandidateResolver.resolve(
            club: newSnapshot.club,
            memberships: newSnapshot.memberships
        )
        serverBackedCandidates = resolved
        candidates = resolved
        if let selectedCandidateID,
           resolved.contains(where: { $0.id == selectedCandidateID }) == false {
            self.selectedCandidateID = nil
        }
    }

    private func isCoherent(_ snapshot: ClubSnapshot, forClubID clubID: String) -> Bool {
        snapshot.club.id == clubID
            && snapshot.memberships.filter { $0.role == "owner" }.count == 1
    }

    private func isViewerActiveOwner(in snapshot: ClubSnapshot) -> Bool {
        guard let viewerMembership = snapshot.club.viewerMembership else { return false }
        return viewerMembership.role == "owner" && viewerMembership.state == "active"
    }

    private func classify(_ error: Error) -> OwnershipTransferFailure {
        if isConnectivityError(error) { return .connectivity }
        if let apiError = error as? APIClientError,
           let code = apiError.errorCode {
            return .semantic(code: code.rawValue)
        }
        return .implementation
    }

    private func isConnectivityError(_ error: Error) -> Bool {
        if error is URLError { return true }
        if case let APIClientError.transport(underlying) = error {
            return underlying is URLError
        }
        return false
    }
}

typealias OwnershipTransferCoordinator = ClubOwnershipTransferCoordinator

/// The dedicated ownership-transfer surface. It deliberately renders only the
/// coordinator's server-backed candidates and never infers eligibility from role or
/// state; the preview is the authority for the confirm action.
struct ClubOwnershipTransferView: View {
    @Bindable private var coordinator: ClubOwnershipTransferCoordinator
    let copy: BookclubCopy

    @Environment(\.dismiss) private var dismiss
    @State private var isShowingConfirmation = false
    @AccessibilityFocusState private var focusedContent: FocusTarget?

    private enum FocusTarget: Hashable {
        case status
    }

    init(
        coordinator: ClubOwnershipTransferCoordinator,
        copy: BookclubCopy
    ) {
        _coordinator = Bindable(wrappedValue: coordinator)
        self.copy = copy
    }

    var body: some View {
        NavigationStack {
            BookclubPage(topPadding: BookclubSpace.s2, showsPattern: false) {
                header
                candidateList
                stateContent
            }
            .navigationTitle(copy.clubTransferOwnershipTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(copy.clubTransferCancel) {
                        _ = coordinator.dismiss()
                    }
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.primary)
                    .disabled(!coordinator.canDismiss)
                }
            }
        }
        .interactiveDismissDisabled(!coordinator.canDismiss)
        .sheet(
            isPresented: $isShowingConfirmation,
            onDismiss: {
                _ = coordinator.cancelConfirmation()
            }
        ) {
            confirmationSheet
        }
        .onChange(of: coordinator.state) { _, state in
            switch state {
            case .eligible, .ineligible:
                focusedContent = .status
            case .commitFailed, .refreshingAfterCommit:
                isShowingConfirmation = false
            case .succeeded:
                isShowingConfirmation = false
                dismiss()
            case .dismissed:
                isShowingConfirmation = false
                dismiss()
            default:
                break
            }
        }
        .onDisappear {
            switch coordinator.state {
            case .succeeded, .dismissed:
                break
            default:
                _ = coordinator.dismiss()
            }
        }
    }

    private var header: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            Text(copy.clubTransferOwnershipTitle)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)
                .accessibilityAddTraits(.isHeader)

            Text(copy.clubTransferOwnershipSubtitle)
                .bookclubText(.bodyLg)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)
        }
    }

    @ViewBuilder
    private var candidateList: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            Text(copy.clubTransferCandidatesTitle)
                .bookclubText(.headlineSm)
                .foregroundStyle(BookclubColor.onSurface)

            if coordinator.candidates.isEmpty {
                BookclubNotice(text: copy.clubTransferNoCandidates, tone: .info)
            } else {
                BookclubCard(padding: 0) {
                    ForEach(coordinator.candidates) { candidate in
                        OwnershipTransferCandidateRow(
                            candidate: candidate,
                            copy: copy,
                            isSelected: coordinator.selectedCandidate?.id == candidate.id,
                            eligibility: previewEligibility(for: candidate),
                            isPreviewing: isPreviewing(candidate),
                            isEnabled: coordinator.canSelectCandidates,
                            select: {
                                Task { _ = await coordinator.select(candidateID: candidate.id) }
                            }
                        )

                        if candidate.id != coordinator.candidates.last?.id {
                            BookclubRowDivider()
                        }
                    }
                }
            }
        }
    }

    @ViewBuilder
    private var stateContent: some View {
        switch coordinator.state {
        case .selecting:
            BookclubNotice(text: copy.clubTransferSelectHint, tone: .info)
                .accessibilityFocused($focusedContent, equals: .status)

        case .previewing:
            BookclubNotice(
                text: copy.clubTransferPreviewing,
                tone: .info,
                leading: .progress
            )
            .accessibilityFocused($focusedContent, equals: .status)

        case let .ineligible(_, reason, policy):
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubNotice(
                    text: copy.clubTransferRejection(reason),
                    tone: .error
                )
                if case .some(.userClubLimitReached) = reason {
                    Text(
                        copy.clubTransferPolicy(
                            current: policy.openOwnedClubs,
                            after: policy.openOwnedClubsAfterTransfer,
                            max: policy.maxOpenOwnedClubs
                        )
                    )
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
                Button(copy.clubTransferRefresh) {
                    Task { _ = await coordinator.refresh() }
                }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
            }
            .accessibilityFocused($focusedContent, equals: .status)

        case let .eligible(candidate, policy):
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubNotice(text: copy.clubTransferEligible, tone: .info)
                Text(
                    copy.clubTransferPolicy(
                        current: policy.openOwnedClubs,
                        after: policy.openOwnedClubsAfterTransfer,
                        max: policy.maxOpenOwnedClubs
                    )
                )
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

                Button {
                    guard coordinator.requestConfirmation() else { return }
                    isShowingConfirmation = true
                } label: {
                    Text(copy.clubTransferConfirm)
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
            }
            .accessibilityFocused($focusedContent, equals: .status)
            .accessibilityElement(children: .contain)
            .accessibilityLabel(
                "\(copy.clubTransferEligible) \(candidate.user?.name ?? copy.clubMemberFallback)"
            )

        case .confirming:
            BookclubNotice(text: copy.clubTransferSelectHint, tone: .info)

        case .committing:
            BookclubNotice(
                text: copy.clubTransferCommitProgress,
                tone: .info,
                leading: .progress
            )

        case let .commitFailed(candidate, mutationID, failure, retryTarget):
            failureContent(
                candidate: candidate,
                mutationID: mutationID,
                failure: failure,
                retryTarget: retryTarget
            )

        case .refreshingAfterCommit:
            BookclubNotice(
                text: copy.clubTransferRefreshing,
                tone: .info,
                leading: .progress
            )

        case .succeeded:
            BookclubNotice(text: copy.clubTransferSuccess, tone: .success)

        case .dismissed:
            EmptyView()
        }
    }

    @ViewBuilder
    private func failureContent(
        candidate: OwnershipTransferCandidate,
        mutationID: String?,
        failure: OwnershipTransferFailure,
        retryTarget: OwnershipTransferRetryTarget
    ) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubNotice(text: copy.clubTransferFailure(failure), tone: .error)

            switch retryTarget {
            case .mutation:
                Button(copy.clubTransferRetry) {
                    Task { _ = await coordinator.retry() }
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
            case .fullRefresh:
                Button(copy.clubTransferRefresh) {
                    Task {
                        if mutationID == nil {
                            _ = await coordinator.refresh()
                        } else {
                            _ = await coordinator.retry()
                        }
                    }
                }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
            case .freshPreview:
                Button(copy.clubTransferRetry) {
                    Task { _ = await coordinator.retry() }
                }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
            case .none:
                Button(copy.clubTransferRefresh) {
                    Task { _ = await coordinator.refresh() }
                }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
            }
        }
        .accessibilityElement(children: .contain)
        .accessibilityLabel(copy.clubTransferFailure(failure))
    }

    private func isPreviewing(_ candidate: OwnershipTransferCandidate) -> Bool {
        guard case let .previewing(previewCandidate) = coordinator.state else { return false }
        return previewCandidate.id == candidate.id
    }

    private func previewEligibility(for candidate: OwnershipTransferCandidate) -> Bool? {
        switch coordinator.state {
        case let .eligible(eligibleCandidate, _):
            return eligibleCandidate.id == candidate.id ? true : nil
        case let .ineligible(ineligibleCandidate, _, _):
            return ineligibleCandidate.id == candidate.id ? false : nil
        default:
            return nil
        }
    }

    @ViewBuilder
    private var confirmationSheet: some View {
        if case let .confirming(candidate, policy) = coordinator.state {
            ClubOwnershipTransferConfirmationView(
                clubName: coordinator.club.name,
                candidate: candidate,
                policy: policy,
                copy: copy,
                isWorking: coordinator.pendingMutationID != nil,
                confirm: {
                    Task { _ = await coordinator.confirm() }
                },
                cancel: {
                    _ = coordinator.cancelConfirmation()
                    isShowingConfirmation = false
                }
            )
        } else {
            EmptyView()
        }
    }
}

private struct OwnershipTransferCandidateRow: View {
    let candidate: OwnershipTransferCandidate
    let copy: BookclubCopy
    let isSelected: Bool
    let eligibility: Bool?
    let isPreviewing: Bool
    let isEnabled: Bool
    let select: () -> Void

    private var name: String {
        candidate.user?.name ?? copy.clubMemberFallback
    }

    var body: some View {
        Button(action: select) {
            HStack(alignment: .center, spacing: BookclubSpace.gutter) {
                BookclubAvatar(
                    remoteURL: candidate.user?.image?.bookclubImageURL,
                    name: name,
                    size: BookclubSpace.tapTarget
                )

                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(name)
                        .bookclubText(.bodyLg)
                        .foregroundStyle(BookclubColor.onSurface)
                        .lineLimit(2)

                    HStack(spacing: BookclubSpace.s1) {
                        Text(copy.clubTransferRole(candidate.role))
                        Text(copy.clubTransferState(candidate.state))
                    }
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                }

                Spacer(minLength: 0)

                if isPreviewing {
                    ProgressView()
                        .tint(BookclubColor.primary)
                        .accessibilityLabel(copy.clubTransferPreviewing)
                } else {
                    Image(systemName: isSelected ? "checkmark.circle.fill" : "circle")
                        .bookclubIcon(BookclubIcon.md)
                        .foregroundStyle(
                            isSelected ? BookclubColor.primary : BookclubColor.onSurfaceVariant
                        )
                        .accessibilityHidden(true)
                }
            }
            .padding(.horizontal, BookclubSpace.cardPadding)
            .padding(.vertical, BookclubSpace.stackSm)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .disabled(!isEnabled)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(
            copy.clubTransferAccessibility(
                name: name,
                role: candidate.role,
                state: candidate.state,
                eligible: eligibility
            )
        )
        .accessibilityAddTraits(isSelected ? [.isButton, .isSelected] : .isButton)
    }
}

private struct ClubOwnershipTransferConfirmationView: View {
    let clubName: String
    let candidate: OwnershipTransferCandidate
    let policy: OwnershipTransferPolicy
    let copy: BookclubCopy
    let isWorking: Bool
    let confirm: () -> Void
    let cancel: () -> Void

    var body: some View {
        NavigationStack {
            BookclubPage(topPadding: BookclubSpace.s2, showsPattern: false) {
                Text(
                    copy.clubTransferConfirmationTitle(
                        clubName: clubName,
                        candidateName: candidate.user?.name ?? copy.clubMemberFallback
                    )
                )
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)
                .accessibilityAddTraits(.isHeader)

                BookclubCard(padding: BookclubSpace.cardPaddingLg) {
                    VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                        ForEach(
                            copy.clubTransferConfirmationConsequences(
                                clubName: clubName,
                                candidateName: candidate.user?.name ?? copy.clubMemberFallback
                            ),
                            id: \.self
                        ) { consequence in
                            Label(consequence, systemImage: "checkmark.circle")
                                .bookclubText(.bodyMd)
                                .foregroundStyle(BookclubColor.onSurface)
                                .fixedSize(horizontal: false, vertical: true)
                        }

                        Text(
                            copy.clubTransferPolicy(
                                current: policy.openOwnedClubs,
                                after: policy.openOwnedClubsAfterTransfer,
                                max: policy.maxOpenOwnedClubs
                            )
                        )
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                    }
                }

                Button(action: confirm) {
                    ZStack {
                        Text(copy.clubTransferConfirm)
                            .opacity(isWorking ? 0 : 1)
                        if isWorking {
                            ProgressView()
                                .tint(BookclubColor.onPrimary)
                                .accessibilityLabel(copy.clubTransferCommitProgress)
                        }
                    }
                }
                .buttonStyle(
                    BookclubButtonStyle(
                        variant: .danger,
                        size: .lg,
                        isEnabled: !isWorking
                    )
                )
                .disabled(isWorking)
                .accessibilityLabel(
                    isWorking ? copy.clubTransferCommitProgress : copy.clubTransferConfirm
                )

                Button(copy.clubTransferCancel, action: cancel)
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                    .disabled(isWorking)
            }
            .navigationTitle(copy.clubTransferConfirm)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(copy.clubTransferCancel, action: cancel)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.primary)
                        .disabled(isWorking)
                }
            }
        }
        .interactiveDismissDisabled(isWorking)
    }
}
