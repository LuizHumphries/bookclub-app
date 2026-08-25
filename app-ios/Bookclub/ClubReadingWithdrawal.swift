import Foundation
import Observation
import SwiftUI

// MARK: - Withdrawal coordination

enum ClubReadingWithdrawalPhase: Equatable, Sendable {
    case idle
    case confirming
    case withdrawing
    case refreshing
    case retryableFailure
    case deterministicFailure
    case succeeded
}

enum ClubReadingWithdrawalFailure: Equatable, Sendable {
    case connectivity
    case refresh
    case notActive
    case notFound
    case clubClosed
    case membershipNotActive
    case forbidden
    case idempotencyKeyReused
    case unknown(String)
}

enum ClubReadingWithdrawalRetryTarget: Equatable, Sendable {
    case none
    case mutation
    case refresh
}

enum ClubReadingWithdrawalEvent: Equatable, Sendable {
    case succeeded
    case converged
    case refreshFailed
    case failed
}

enum ClubReadingWithdrawalError: Error, Equatable, Sendable {
    case responseIdentityMismatch
    case responseStillActive
}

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

    private let withdrawOperation: WithdrawOperation
    private let refreshOperation: RefreshOperation
    private let installSnapshot: InstallSnapshotOperation
    private let reloadLibrary: ReloadLibraryOperation
    private let refreshShared: RefreshSharedOperation
    private let announce: EventOperation
    private let mutationIDProvider: MutationIDProvider

    private var generation: UInt64 = 0
    private var targetReading: APIClubReading?
    private var acceptedReading: APIClubReading?

    private(set) var snapshot: ClubSnapshot
    let clubBookID: String
    private(set) var phase: ClubReadingWithdrawalPhase = .idle
    private(set) var failure: ClubReadingWithdrawalFailure?
    private(set) var retryTarget: ClubReadingWithdrawalRetryTarget = .none
    private(set) var pendingClubID: String?
    private(set) var pendingReadingID: String?
    private(set) var pendingMutationID: String?
    private(set) var lastMutationID: String?
    private(set) var completionEvent: ClubReadingWithdrawalEvent?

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

    /// Confirmation is a presentation-only transition. No mutation ID is generated
    /// and no network operation begins until the reader taps the confirm action.
    @discardableResult
    func requestConfirmation() -> Bool {
        guard phase == .idle,
              let reading = snapshot.viewerActiveReading(for: clubBookID) else {
            return false
        }

        generation &+= 1
        targetReading = reading
        acceptedReading = nil
        pendingClubID = snapshot.club.id
        pendingReadingID = reading.id
        pendingMutationID = nil
        lastMutationID = nil
        completionEvent = nil
        failure = nil
        retryTarget = .none
        phase = .confirming
        return true
    }

    func beginConfirmation() {
        _ = requestConfirmation()
    }

    /// Cancelling a confirmation or a recoverable failure sends no request. An
    /// in-flight POST/GET must finish or be explicitly superseded by its generation
    /// fence before the sheet can be dismissed.
    func cancel() {
        guard !isWorking else { return }
        generation &+= 1
        targetReading = nil
        acceptedReading = nil
        pendingClubID = nil
        pendingReadingID = nil
        pendingMutationID = nil
        failure = nil
        retryTarget = .none
        completionEvent = nil
        phase = .idle
    }

    func cancelConfirmation() {
        cancel()
    }

    /// Confirms a fresh intent or retries an ambiguous transport failure with the
    /// original Club ID, reading ID, payload, and mutation ID.
    func confirm() async {
        guard phase == .confirming
                || (phase == .retryableFailure && retryTarget == .mutation)
        else { return }
        guard let clubID = pendingClubID,
              let readingID = pendingReadingID,
              let expected = targetReading else { return }

        let mutationID = pendingMutationID ?? mutationIDProvider()
        pendingMutationID = mutationID
        let requestGeneration = beginGeneration()
        phase = .withdrawing
        failure = nil
        retryTarget = .none

        do {
            let returned = try await withdrawOperation(clubID, readingID, mutationID)
            guard requestGeneration == generation, !Task.isCancelled else { return }
            try validate(returned, matching: expected)

            guard let replaced = snapshot.replacingClubReading(returned, matching: expected) else {
                throw ClubReadingWithdrawalError.responseIdentityMismatch
            }

            // The 200 response is the first point at which a local outcome may
            // change. It is installed before any follow-up refresh begins.
            snapshot = replaced
            acceptedReading = returned
            installSnapshot(replaced)
            lastMutationID = mutationID
            pendingMutationID = nil
            await refreshAfterAccepted(returned, generation: requestGeneration)
        } catch is CancellationError {
            guard requestGeneration == generation else { return }
            phase = .retryableFailure
            failure = .connectivity
            retryTarget = .mutation
        } catch {
            guard requestGeneration == generation else { return }
            await handleMutationFailure(
                error,
                generation: requestGeneration
            )
        }
    }

    func withdraw() async {
        await confirm()
    }

    func retry() async {
        switch retryTarget {
        case .mutation:
            await confirm()
        case .refresh:
            let refreshGeneration = beginGeneration()
            if let acceptedReading {
                await refreshAfterAccepted(acceptedReading, generation: refreshGeneration)
            } else {
                await refreshAfterMutationFailure(
                    failure: failure ?? .refresh,
                    generation: refreshGeneration
                )
            }
        case .none:
            return
        }
    }

    func retryMutation() async {
        guard retryTarget == .mutation else { return }
        await confirm()
    }

    func retryRefresh() async {
        guard retryTarget == .refresh else { return }
        await retry()
    }

    private func beginGeneration() -> UInt64 {
        generation &+= 1
        return generation
    }

    private func validate(
        _ returned: APIClubReading,
        matching expected: APIClubReading
    ) throws {
        guard returned.id == expected.id,
              returned.clubMembershipId == expected.clubMembershipId,
              returned.clubBookId == expected.clubBookId else {
            throw ClubReadingWithdrawalError.responseIdentityMismatch
        }
        // The transport contract describes this as the withdrawn representation.
        // A different non-null terminal value is still safe to apply and converge;
        // an active/null response is not a valid withdrawal result.
        guard returned.outcome != nil else {
            throw ClubReadingWithdrawalError.responseStillActive
        }
    }

    private func refreshAfterAccepted(
        _ returned: APIClubReading,
        generation requestGeneration: UInt64
    ) async {
        phase = .refreshing
        retryTarget = .none

        do {
            let refreshed = try await refreshOperation()
            guard requestGeneration == generation, !Task.isCancelled else { return }

            let merged = merge(refresh: refreshed, accepted: returned)
            snapshot = merged
            installSnapshot(merged)

            let libraryDidRefresh = await reloadLibrary()
            guard requestGeneration == generation, !Task.isCancelled else { return }

            // LibraryStore reloads the Club projection as part of its authoritative
            // fan-out. Re-install the accepted ClubReading after that request so an
            // older server projection cannot put the active object back in the vault
            // while the command's follow-up refresh is still converging.
            installSnapshot(snapshot)

            let sharedDidRefresh = await refreshShared()
            guard requestGeneration == generation, !Task.isCancelled else { return }

            guard libraryDidRefresh, sharedDidRefresh else {
                phase = .retryableFailure
                failure = .refresh
                retryTarget = .refresh
                announce(.refreshFailed)
                return
            }

            let event: ClubReadingWithdrawalEvent = returned.typedOutcome == .withdrawn
                ? .succeeded
                : .converged
            completionEvent = event
            phase = .succeeded
            failure = nil
            retryTarget = .none
            pendingClubID = nil
            pendingReadingID = nil
            announce(event)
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

    /// Applies an authoritative refresh while preserving the returned terminal
    /// reading when a refresh that started before the 200 still reports active data.
    /// A terminal refresh result wins; an omitted reading keeps the returned object so
    /// the vault cannot regress or lose the confirmed outcome during convergence.
    private func merge(
        refresh refreshed: ClubSnapshot,
        accepted returned: APIClubReading
    ) -> ClubSnapshot {
        guard let local = snapshot.readings.first(where: { $0.id == returned.id }) else {
            return refreshed
        }

        guard let remote = refreshed.readings.first(where: {
            $0.id == returned.id
                && $0.clubMembershipId == returned.clubMembershipId
                && $0.clubBookId == returned.clubBookId
        }) else {
            var readings = refreshed.readings
            readings.append(local)
            return ClubSnapshot(
                club: refreshed.club,
                memberships: refreshed.memberships,
                membershipPolicy: refreshed.membershipPolicy,
                clubBookPolicy: refreshed.clubBookPolicy,
                clubBookLoadEpoch: refreshed.clubBookLoadEpoch,
                clubBookLoadGeneration: refreshed.clubBookLoadGeneration,
                books: refreshed.books,
                readings: readings
            )
        }

        guard remote.outcome == nil, local.outcome != nil else {
            return refreshed
        }
        return refreshed.replacingClubReading(local, matching: remote) ?? refreshed
    }

    private func handleMutationFailure(
        _ error: Error,
        generation requestGeneration: UInt64
    ) async {
        guard requestGeneration == generation else { return }

        if isConnectivity(error) {
            phase = .retryableFailure
            failure = .connectivity
            retryTarget = .mutation
            // Keep pendingMutationID: the explicit retry must replay the same intent.
            return
        }

        let mappedFailure: ClubReadingWithdrawalFailure
        switch apiErrorCode(error) {
        case "CLUB_READING_NOT_ACTIVE":
            mappedFailure = .notActive
        case "CLUB_READING_NOT_FOUND", "NOT_FOUND":
            mappedFailure = .notFound
        case "CLUB_CLOSED":
            mappedFailure = .clubClosed
        case "MEMBERSHIP_NOT_ACTIVE":
            mappedFailure = .membershipNotActive
        case "FORBIDDEN":
            mappedFailure = .forbidden
        case "IDEMPOTENCY_KEY_REUSED":
            mappedFailure = .idempotencyKeyReused
        default:
            mappedFailure = .unknown(apiErrorCode(error) ?? "unknown")
        }

        // A semantic response never reposts the command. The follow-up GET is the
        // only safe path to learn whether a race already resolved the ClubReading.
        pendingMutationID = nil
        await refreshAfterMutationFailure(
            failure: mappedFailure,
            generation: requestGeneration
        )
    }

    private func refreshAfterMutationFailure(
        failure mutationFailure: ClubReadingWithdrawalFailure,
        generation requestGeneration: UInt64
    ) async {
        phase = .refreshing
        failure = mutationFailure
        retryTarget = .none

        do {
            let refreshed = try await refreshOperation()
            guard requestGeneration == generation, !Task.isCancelled else { return }
            snapshot = refreshed
            installSnapshot(refreshed)

            guard await refreshShared(), requestGeneration == generation else {
                phase = .retryableFailure
                failure = .refresh
                retryTarget = .refresh
                announce(.refreshFailed)
                return
            }

            phase = .deterministicFailure
            retryTarget = .none
            announce(.failed)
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

    private func apiErrorCode(_ error: Error) -> String? {
        (error as? APIClientError)?.errorCode?.rawValue
    }

    private func isConnectivity(_ error: Error) -> Bool {
        if error is URLError { return true }
        if case APIClientError.transport = error { return true }
        return false
    }
}

// MARK: - Withdrawal action and sheet

struct ClubReadingWithdrawalAction: View {
    let bookTitle: String
    let copy: BookclubCopy
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(copy.clubRemoveReadingAction)
        }
        .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .sm, fullWidth: false))
        .accessibilityLabel(copy.clubRemoveReadingAccessibility(bookTitle))
        .accessibilityHint(copy.clubRemoveReadingHint)
    }
}

struct ClubReadingWithdrawalSheet: View {
    let bookTitle: String
    let clubName: String
    let copy: BookclubCopy
    let phase: ClubReadingWithdrawalPhase
    let failure: ClubReadingWithdrawalFailure?
    let retryTarget: ClubReadingWithdrawalRetryTarget
    let requiresExplicitResolution: Bool
    let onConfirm: () async -> Void
    let onRetry: () async -> Void
    let onCancel: () -> Void

    private var isWorking: Bool {
        phase == .withdrawing || phase == .refreshing
    }

    private var failureMessage: String? {
        switch failure {
        case .connectivity:
            return copy.clubRemoveReadingConnectivityFailed
        case .refresh:
            return copy.clubRemoveReadingRefreshFailed
        case .notActive:
            return copy.clubRemoveReadingNotActive
        case .notFound:
            return copy.clubRemoveReadingNotFound
        case .clubClosed:
            return copy.clubRemoveReadingClubClosed
        case .membershipNotActive:
            return copy.clubRemoveReadingMembershipInactive
        case .forbidden:
            return copy.clubRemoveReadingForbidden
        case .idempotencyKeyReused:
            return copy.clubRemoveReadingIdempotencyFailed
        case .unknown:
            return copy.clubRemoveReadingUnknown
        case nil:
            return nil
        }
    }

    private var primaryTitle: String {
        switch phase {
        case .withdrawing:
            return copy.clubRemoveReadingInProgress
        case .refreshing:
            return copy.clubRemoveReadingRefreshing
        case .retryableFailure where retryTarget == .mutation:
            return copy.clubRemoveReadingRetry
        case .retryableFailure where retryTarget == .refresh:
            return copy.clubRemoveReadingRefresh
        default:
            return copy.clubRemoveReadingConfirm
        }
    }

    var body: some View {
        BookclubPage(
            topPadding: BookclubSpace.stackMd,
            bottomPadding: BookclubSpace.stackLg,
            showsPattern: false
        ) {
            Text(copy.clubRemoveReadingTitle(bookTitle, clubName))
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityAddTraits(.isHeader)

            Text(copy.clubRemoveReadingBody(bookTitle, clubName))
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)

            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                ForEach(Array(copy.clubRemoveReadingFacts(bookTitle, clubName).enumerated()), id: \.offset) { _, fact in
                    Text(fact)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurface)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }

            if let failureMessage {
                BookclubNotice(text: failureMessage, tone: .error)
                    .accessibilityLabel(failureMessage)
            }

            if phase != .deterministicFailure {
                Button {
                    Task {
                        if retryTarget == .none {
                            await onConfirm()
                        } else {
                            await onRetry()
                        }
                    }
                } label: {
                    HStack(spacing: BookclubSpace.stackSm) {
                        if isWorking {
                            ProgressView()
                                .tint(BookclubColor.onErrorContainer)
                                .accessibilityLabel(primaryTitle)
                        }
                        Text(primaryTitle)
                    }
                    .frame(maxWidth: .infinity)
                }
                .buttonStyle(BookclubButtonStyle(variant: .danger, size: .lg))
                .disabled(isWorking)
                .accessibilityLabel(primaryTitle)
            }

            Button(copy.cancelAction, action: onCancel)
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                .disabled(isWorking)
        }
        .interactiveDismissDisabled(requiresExplicitResolution)
        .bookclubSheet([.medium, .large])
    }
}
