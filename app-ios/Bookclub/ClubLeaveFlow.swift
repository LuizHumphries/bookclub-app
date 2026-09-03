import Foundation
import Observation
import SwiftUI

// MARK: - Leave a Club

/// The leave flow has a smaller state machine than Club lifecycle changes because a
/// successful leave never waits for a new Club projection: the detail route is no
/// longer valid as soon as the server answers `204`.
enum ClubLeavePhase: Equatable, Sendable {
    case idle
    case confirming
    case leaving
    case convergingClubList
    case refreshing
    case retryableFailure
    case accessChanged
    case ownershipTransferRequired
    case deterministicFailure
    case succeeded
}

enum ClubLeaveFailure: Equatable, Sendable {
    case connectivity
    case clubListConvergence
    case fullRefresh
    case forbidden
    case membershipNotActive
    case notFound
    case clubStillPresent
    case ownershipRequired
    case idempotencyKeyReused
    case unknown(String)
}

/// Every retry button in the departure surface names one of these targets. In
/// particular, a list-convergence or refresh failure can never accidentally repost the
/// destructive command.
enum ClubLeaveRetryTarget: Equatable, Sendable {
    case none
    case mutation
    case clubListConvergence
    case fullRefresh
}

enum ClubLeaveEvent: Equatable, Sendable {
    case accepted
    case converged
    case accessChanged
    case ownershipTransferRequired
    case failure
    case refreshFailed
}

enum ClubLeaveCoordinatorError: Error, Equatable, Sendable {
    case missingClubList
    case missingFullRefresh
}

/// Coordinates one permanent departure intent. The mutation ID is created only by
/// `confirm()` and remains attached to the Club until either the POST resolves or the
/// reader explicitly cancels the recoverable error state.
@MainActor
@Observable
final class ClubLeaveCoordinator {
    typealias LeaveOperation = @MainActor (_ clubID: String, _ mutationID: String) async throws -> Void
    typealias ClubListOperation = @MainActor () async throws -> [APIClub]
    typealias FullRefreshOperation = @MainActor () async throws -> ClubSnapshot
    typealias InstallSnapshotOperation = @MainActor (_ snapshot: ClubSnapshot) -> Void
    typealias VoidOperation = @MainActor () -> Void
    typealias ReloadOperation = @MainActor () async -> Bool
    typealias EventOperation = @MainActor (_ event: ClubLeaveEvent) -> Void
    typealias MutationIDProvider = @MainActor () -> String

    private let leaveOperation: LeaveOperation
    private let clubListOperation: ClubListOperation
    private let fullRefreshOperation: FullRefreshOperation
    private let installSnapshot: InstallSnapshotOperation
    private let forgetSnapshot: VoidOperation
    private let removeClub: VoidOperation
    private let clearClubPresentation: VoidOperation
    private let dismissDetail: VoidOperation
    private let reloadClubs: ReloadOperation
    private let routeOwnershipTransfer: VoidOperation
    private let announce: EventOperation
    private let mutationIDProvider: MutationIDProvider

    private var generation: UInt64 = 0
    /// A refresh retry must preserve the semantic reason that caused the refresh.
    /// In particular, an IDEMPOTENCY_KEY_REUSED response stays terminal and can
    /// never become a mutation retry merely because the follow-up refresh failed.
    private var pendingRefreshOutcome: RefreshOutcome = .unknown

    private(set) var club: APIClub?
    private(set) var memberships: [APIClubMembership]
    private(set) var phase: ClubLeavePhase = .idle
    private(set) var failure: ClubLeaveFailure?
    private(set) var retryTarget: ClubLeaveRetryTarget = .none
    private(set) var pendingClubID: String?
    private(set) var pendingMutationID: String?
    private(set) var lastMutationID: String?

    init(
        club: APIClub?,
        memberships: [APIClubMembership] = [],
        leave: @escaping LeaveOperation,
        clubList: @escaping ClubListOperation = {
            throw ClubLeaveCoordinatorError.missingClubList
        },
        fullRefresh: @escaping FullRefreshOperation = {
            throw ClubLeaveCoordinatorError.missingFullRefresh
        },
        installSnapshot: @escaping InstallSnapshotOperation = { _ in },
        forgetSnapshot: @escaping VoidOperation = {},
        removeClub: @escaping VoidOperation = {},
        clearClubPresentation: @escaping VoidOperation = {},
        dismissDetail: @escaping VoidOperation = {},
        reloadClubs: @escaping ReloadOperation = { false },
        routeOwnershipTransfer: @escaping VoidOperation = {},
        announce: @escaping EventOperation = { _ in },
        idProvider: @escaping MutationIDProvider = { UUID().uuidString }
    ) {
        self.club = club
        self.memberships = memberships
        self.leaveOperation = leave
        self.clubListOperation = clubList
        self.fullRefreshOperation = fullRefresh
        self.installSnapshot = installSnapshot
        self.forgetSnapshot = forgetSnapshot
        self.removeClub = removeClub
        self.clearClubPresentation = clearClubPresentation
        self.dismissDetail = dismissDetail
        self.reloadClubs = reloadClubs
        self.routeOwnershipTransfer = routeOwnershipTransfer
        self.announce = announce
        self.mutationIDProvider = idProvider
    }

    /// Compatibility spelling for callers that use the transport operation name.
    convenience init(
        club: APIClub?,
        memberships: [APIClubMembership] = [],
        leaveClub: @escaping LeaveOperation,
        clubList: @escaping ClubListOperation = {
            throw ClubLeaveCoordinatorError.missingClubList
        },
        fullRefresh: @escaping FullRefreshOperation = {
            throw ClubLeaveCoordinatorError.missingFullRefresh
        },
        installSnapshot: @escaping InstallSnapshotOperation = { _ in },
        forgetSnapshot: @escaping VoidOperation = {},
        removeClub: @escaping VoidOperation = {},
        clearClubPresentation: @escaping VoidOperation = {},
        dismissDetail: @escaping VoidOperation = {},
        reloadClubs: @escaping ReloadOperation = { false },
        routeOwnershipTransfer: @escaping VoidOperation = {},
        announce: @escaping EventOperation = { _ in },
        idProvider: @escaping MutationIDProvider = { UUID().uuidString }
    ) {
        self.init(
            club: club,
            memberships: memberships,
            leave: leaveClub,
            clubList: clubList,
            fullRefresh: fullRefresh,
            installSnapshot: installSnapshot,
            forgetSnapshot: forgetSnapshot,
            removeClub: removeClub,
            clearClubPresentation: clearClubPresentation,
            dismissDetail: dismissDetail,
            reloadClubs: reloadClubs,
            routeOwnershipTransfer: routeOwnershipTransfer,
            announce: announce,
            idProvider: idProvider
        )
    }

    var state: ClubLeavePhase { phase }
    var mutationID: String? { pendingMutationID }
    var pendingClientMutationID: String? { pendingMutationID }
    var isWorking: Bool {
        phase == .leaving || phase == .convergingClubList || phase == .refreshing
    }
    var isBlockingClubMutations: Bool {
        isWorking || phase == .confirming
    }
    /// A transport or authoritative-list retry owns the Club intent. A system swipe
    /// cannot discard its mutation ID; only the explicit Cancel button may do that.
    var requiresExplicitResolution: Bool {
        isWorking
            || retryTarget == .mutation
            || retryTarget == .clubListConvergence
    }
    var canDismiss: Bool { !requiresExplicitResolution }

    /// Opening the confirmation is deliberately side-effect free: no UUID, no request,
    /// and no local projection change.
    @discardableResult
    func requestConfirmation() -> Bool {
        guard phase == .idle,
              let club,
              ClubDetailSurfaceCapabilities.resolve(
                  club: club,
                  memberships: memberships
              ).canLeaveClub,
              // A server projection should never grant leave to an owner, but keep the
              // owner prerequisite fail-closed if a stale or malformed projection does.
              (memberships.first { $0.id == club.viewerMembership?.id }?.role
                  ?? club.viewerMembership?.role) != "owner" else {
            return false
        }

        generation &+= 1
        pendingClubID = club.id
        pendingMutationID = nil
        lastMutationID = nil
        failure = nil
        retryTarget = .none
        phase = .confirming
        return true
    }

    func beginConfirmation() {
        _ = requestConfirmation()
    }

    func cancelConfirmation() {
        cancel()
    }

    /// Cancelling an open confirmation or a recoverable error never creates a UUID or
    /// sends a request. It cannot dismiss a sheet while the POST/list/refresh is active.
    func cancel() {
        guard !isWorking else { return }
        generation &+= 1
        pendingClubID = nil
        pendingMutationID = nil
        failure = nil
        retryTarget = .none
        phase = .idle
    }

    /// Confirms a new intent, or retries only a connectivity failure with the original
    /// Club ID and mutation ID.
    func confirm() async {
        guard phase == .confirming
                || (phase == .retryableFailure && retryTarget == .mutation)
        else { return }
        guard let clubID = pendingClubID else { return }
        let mutationID = pendingMutationID ?? mutationIDProvider()
        pendingMutationID = mutationID
        let requestGeneration = generation
        phase = .leaving
        failure = nil
        retryTarget = .none

        do {
            try await leaveOperation(clubID, mutationID)
            guard requestGeneration == generation, !Task.isCancelled else { return }
            lastMutationID = mutationID
            pendingMutationID = nil
            completeDeparture(event: .accepted)
        } catch is CancellationError {
            guard requestGeneration == generation else { return }
            phase = .retryableFailure
            failure = .connectivity
            retryTarget = .mutation
        } catch {
            guard requestGeneration == generation else { return }
            await handleFailure(
                error,
                clubID: clubID,
                mutationID: mutationID,
                generation: requestGeneration
            )
        }
    }

    func confirmLeave() async {
        await confirm()
    }

    func retry() async {
        switch retryTarget {
        case .mutation:
            await confirm()
        case .clubListConvergence:
            await convergeClubList(generation: beginGeneration())
        case .fullRefresh:
            await refreshProjection(
                generation: beginGeneration(),
                outcome: pendingRefreshOutcome
            )
        case .none:
            return
        }
    }

    func retryMutation() async {
        guard retryTarget == .mutation else { return }
        await confirm()
    }

    func retryClubListConvergence() async {
        guard retryTarget == .clubListConvergence else { return }
        await convergeClubList(generation: beginGeneration())
    }

    func retryFullRefresh() async {
        guard retryTarget == .fullRefresh else { return }
        await refreshProjection(
            generation: beginGeneration(),
            outcome: pendingRefreshOutcome
        )
    }

    /// A new server-backed snapshot replaces the projection without reopening a pending
    /// departure. This is used when the detail screen refreshes after an ownership or
    /// membership race.
    func adopt(_ snapshot: ClubSnapshot) {
        guard phase == .idle || phase == .accessChanged || phase == .deterministicFailure
            || phase == .ownershipTransferRequired else { return }
        club = snapshot.club
        memberships = snapshot.memberships
        installSnapshot(snapshot)
    }

    private enum RefreshOutcome {
        case ownershipRequired
        case forbidden
        case membershipNotActive
        case idempotencyKeyReused
        case unknown
    }

    private func handleFailure(
        _ error: Error,
        clubID: String,
        mutationID: String,
        generation requestGeneration: UInt64
    ) async {
        if isConnectivity(error) {
            failure = .connectivity
            phase = .retryableFailure
            pendingClubID = clubID
            pendingMutationID = mutationID
            retryTarget = .mutation
            return
        }

        switch apiErrorCode(error) {
        case "NOT_FOUND", "MEMBERSHIP_NOT_FOUND":
            await convergeClubList(generation: requestGeneration)
        case "CLUB_OWNERSHIP_TRANSFER_REQUIRED", "OWNERSHIP_TRANSFER_REQUIRED":
            await refreshProjection(generation: requestGeneration, outcome: .ownershipRequired)
        case "FORBIDDEN":
            await refreshProjection(generation: requestGeneration, outcome: .forbidden)
        case "MEMBERSHIP_NOT_ACTIVE":
            await refreshProjection(generation: requestGeneration, outcome: .membershipNotActive)
        case "IDEMPOTENCY_KEY_REUSED":
            await refreshProjection(generation: requestGeneration, outcome: .idempotencyKeyReused)
        default:
            await refreshProjection(generation: requestGeneration, outcome: .unknown)
        }
    }

    private func convergeClubList(generation requestGeneration: UInt64) async {
        guard let clubID = pendingClubID else { return }
        phase = .convergingClubList
        retryTarget = .none

        do {
            let clubs = try await clubListOperation()
            guard requestGeneration == generation, !Task.isCancelled else { return }
            if clubs.contains(where: { $0.id == clubID }) {
                pendingMutationID = nil
                failure = .clubStillPresent
                retryTarget = .none
                phase = .deterministicFailure
                announce(.failure)
            } else {
                pendingMutationID = nil
                completeDeparture(event: .converged)
            }
        } catch is CancellationError {
            guard requestGeneration == generation else { return }
            failure = .clubListConvergence
            phase = .retryableFailure
            retryTarget = .clubListConvergence
        } catch {
            guard requestGeneration == generation else { return }
            failure = .clubListConvergence
            phase = .retryableFailure
            retryTarget = .clubListConvergence
        }
    }

    private func refreshProjection(
        generation requestGeneration: UInt64,
        outcome: RefreshOutcome
    ) async {
        pendingRefreshOutcome = outcome
        phase = .refreshing
        retryTarget = .none

        do {
            let snapshot = try await fullRefreshOperation()
            guard requestGeneration == generation, !Task.isCancelled else { return }
            club = snapshot.club
            memberships = snapshot.memberships
            installSnapshot(snapshot)

            switch outcome {
            case .ownershipRequired:
                pendingMutationID = nil
                failure = .ownershipRequired
                retryTarget = .none
                phase = .ownershipTransferRequired
                let candidates = OwnershipTransferCandidateResolver.resolve(
                    club: snapshot.club,
                    memberships: snapshot.memberships
                )
                if snapshot.club.viewerMembership?.role == "owner",
                   snapshot.club.viewerMembership?.state == "active",
                   !candidates.isEmpty {
                    routeOwnershipTransfer()
                }
                announce(.ownershipTransferRequired)
            case .forbidden:
                pendingMutationID = nil
                failure = .forbidden
                retryTarget = .none
                phase = .accessChanged
                announce(.accessChanged)
            case .membershipNotActive:
                pendingMutationID = nil
                failure = .membershipNotActive
                retryTarget = .none
                phase = .accessChanged
                announce(.accessChanged)
            case .idempotencyKeyReused:
                pendingMutationID = nil
                failure = .idempotencyKeyReused
                // A terminal idempotency error may only be retried as a refresh. The
                // target is intentionally not `.mutation`.
                retryTarget = .fullRefresh
                phase = .deterministicFailure
                announce(.failure)
            case .unknown:
                pendingMutationID = nil
                failure = .unknown("unknown")
                // Unknown semantic failures keep the Club intact and can only
                // repeat the authoritative projection refresh, never the POST.
                retryTarget = .fullRefresh
                phase = .deterministicFailure
                announce(.failure)
            }
        } catch is CancellationError {
            guard requestGeneration == generation else { return }
            failure = .fullRefresh
            phase = .retryableFailure
            retryTarget = .fullRefresh
        } catch {
            guard requestGeneration == generation else { return }
            failure = .fullRefresh
            phase = .retryableFailure
            retryTarget = .fullRefresh
        }
    }

    private func completeDeparture(event: ClubLeaveEvent) {
        // This order is load-bearing. The Club cache and summary disappear before any
        // route is dismissed, and the list refresh starts only after the private detail
        // has been left. Personal LibraryStore books are never touched here.
        forgetSnapshot()
        removeClub()
        clearClubPresentation()
        dismissDetail()
        phase = .succeeded
        retryTarget = .none
        pendingClubID = nil
        failure = nil
        announce(event)

        let reloadClubs = self.reloadClubs
        let announce = self.announce
        Task { @MainActor in
            if await reloadClubs() == false {
                announce(.refreshFailed)
            }
        }
    }

    private func beginGeneration() -> UInt64 {
        generation &+= 1
        return generation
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

typealias ClubDepartureCoordinator = ClubLeaveCoordinator

/// The permanent departure confirmation. It is a custom design-system sheet rather
/// than a system alert so the distinction between Club-scoped history and the reader's
/// personal library remains readable at every Dynamic Type size.
struct ClubLeaveSheet: View {
    let clubName: String
    let copy: BookclubCopy
    let phase: ClubLeavePhase
    let failure: ClubLeaveFailure?
    let requiresExplicitResolution: Bool
    let onConfirm: () async -> Void
    let onRetry: () async -> Void
    let onCancel: () -> Void

    private var isWorking: Bool {
        phase == .leaving || phase == .convergingClubList || phase == .refreshing
    }

    private var failureMessage: String? {
        switch failure {
        case .connectivity:
            return copy.clubLeaveConnectivityFailed
        case .clubListConvergence:
            return copy.clubLeaveConvergenceRetry
        case .clubStillPresent, .notFound:
            return copy.clubLeaveStillPresent
        case .fullRefresh:
            return copy.clubLeaveRefreshFailed
        case .forbidden, .membershipNotActive:
            return copy.clubLeaveAccessChanged
        case .ownershipRequired:
            return copy.clubLeaveOwnerRequired
        case .idempotencyKeyReused:
            return copy.clubLeaveIdempotencyFailed
        case let .unknown(code):
            return copy.clubLeaveUnknownFailure(code)
        case nil:
            return nil
        }
    }

    private var actionTitle: String {
        if phase == .leaving { return copy.clubLeaveProgress }
        if phase == .convergingClubList { return copy.clubLeaveConverging }
        if phase == .refreshing { return copy.clubLeaveRefreshing }
        if failureMessage != nil { return copy.clubLeaveRetry }
        return copy.clubLeaveAction
    }

    private var retryIsAllowed: Bool {
        switch failure {
        case .connectivity, .clubListConvergence, .fullRefresh, .idempotencyKeyReused, .unknown(_):
            return true
        default:
            return false
        }
    }

    var body: some View {
        BookclubPage(
            flow: .form,
            backdrop: .none,
            topPadding: BookclubSpace.stackMd,
            bottomPadding: BookclubSpace.stackLg
        ) {
            Text(copy.clubLeaveTitle(clubName))
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityAddTraits(.isHeader)

            Text(copy.clubLeaveBody(clubName))
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)

            VStack(alignment: .leading, spacing: BookclubSpace.gutter) {
                ForEach(Array(copy.clubLeaveFacts(clubName).enumerated()), id: \.offset) { _, fact in
                    Label {
                        Text(fact)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurface)
                            .fixedSize(horizontal: false, vertical: true)
                    } icon: {
                        Image(systemName: "checkmark.circle")
                            .bookclubIcon(BookclubIcon.md)
                            .foregroundStyle(BookclubColor.onSurface)
                    }
                }
            }
            .accessibilityElement(children: .combine)

            if let failureMessage {
                BookclubNotice(text: failureMessage, tone: .error)
                    .accessibilityLabel(failureMessage)
            }

            Button {
                Task {
                    if retryIsAllowed {
                        await onRetry()
                    } else {
                        await onConfirm()
                    }
                }
            } label: {
                Text(actionTitle)
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(
                BookclubButtonStyle(
                    variant: .danger,
                    size: .lg,
                    isLoading: isWorking
                )
            )
            .disabled(
                isWorking
                    || phase == .accessChanged
                    || phase == .ownershipTransferRequired
                    || (failure != nil && !retryIsAllowed)
            )
            .accessibilityLabel(copy.clubLeaveAccessibility(clubName))

            Button(copy.cancelAction, action: onCancel)
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                .disabled(isWorking)
        }
        .interactiveDismissDisabled(requiresExplicitResolution)
        .bookclubSheet([.medium, .large])
    }
}
