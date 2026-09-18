import Foundation
import Observation

/// The user intent being coordinated. The mutation ID belongs to this intent and is
/// passed unchanged to the transport on an explicit retry.
enum ClubLifecycleOperation: String, Equatable, Hashable, Sendable {
    case close
    case reopen
}

/// Public lifecycle state for the detail surface. The phase deliberately does not
/// encode an optimistic Club state: only a returned or fetched `APIClub` can change
/// `club`.
enum ClubLifecyclePhase: Equatable, Sendable {
    case idle
    case confirmingClose
    case closing
    case reopening
    case refreshing
    case retryableFailure
    case deterministicFailure
    case accessChanged
    case notFound
}

enum ClubLifecycleFailure: Equatable, Sendable {
    case connectivity
    case refresh
    case forbidden
    case notFound
    case idempotencyKeyReused
    case conflict
    case unknown(String)
}

/// The only operation an explicit Retry control is allowed to repeat. Keeping this
/// typed avoids turning every retryable error into another mutation POST.
enum ClubLifecycleRetryTarget: Equatable, Sendable {
    case none
    case mutation
    case authoritativeFetch
    case fullRefresh
}

enum ClubLifecycleEvent: Equatable, Sendable {
    case returnedClubInstalled(ClubLifecycleOperation)
    case mutationSucceeded(ClubLifecycleOperation)
    case accessChanged
    case refreshFailed
    case notFound
}

enum ClubLifecycleCoordinatorError: Error, Equatable, Sendable {
    case missingAuthoritativeFetch
    case missingDetailRefresh
    case libraryRefreshFailed
    case refreshStateMismatch(expected: ClubState, actual: ClubState)
}

/// Coordinates the reversible Club mutation and the projections it affects.
///
/// The coordinator owns no `Task`: callers own the task that awaits its public async
/// methods, and `generation` fences any result that comes back after cancellation,
/// dismissal, or a newer mutation. Network and store seams are closures so tests can
/// observe the public ordering without mocking this coordinator's internals.
@MainActor
@Observable
final class ClubLifecycleCoordinator {
    typealias MutationOperation = @MainActor (String) async throws -> APIClub
    typealias AuthoritativeFetch = @MainActor () async throws -> APIClub
    typealias DetailRefreshOperation = @MainActor () async throws -> APIClub?
    typealias DetailProjectionRefreshOperation = @MainActor () async throws -> ClubSnapshot
    typealias ReloadLibraryOperation = @MainActor () async throws -> Void
    typealias InstallClubOperation = @MainActor (APIClub) -> Void
    typealias InstallSnapshotOperation = @MainActor (ClubSnapshot) -> Void
    typealias ForgetAndDismissOperation = @MainActor () -> Void
    typealias AnnouncementOperation = @MainActor (ClubLifecycleEvent) -> Void
    typealias ReturnedClubInstalledOperation = @MainActor (ClubLifecycleOperation) -> Void
    typealias MutationIDProvider = @MainActor () -> String

    private enum Reconciliation: Equatable, Sendable {
        case conflict(operation: ClubLifecycleOperation, desiredState: ClubState)
        case accessChanged(operation: ClubLifecycleOperation)
        case notFound(operation: ClubLifecycleOperation)
    }

    private let closeOperation: MutationOperation
    private let reopenOperation: MutationOperation
    private let fetchAuthoritativeClub: AuthoritativeFetch
    private let refreshDetail: DetailRefreshOperation
    private let refreshProjection: DetailProjectionRefreshOperation?
    private let reloadLibrary: ReloadLibraryOperation
    private let installClub: InstallClubOperation
    private let installSnapshot: InstallSnapshotOperation
    private let forgetAndDismiss: ForgetAndDismissOperation
    private let announce: AnnouncementOperation
    private let returnedClubInstalled: ReturnedClubInstalledOperation
    private let mutationIDProvider: MutationIDProvider

    private var generation: UInt64 = 0
    private var desiredStateAfterMutation: ClubState?
    private var reconciliation: Reconciliation?

    private(set) var club: APIClub?
    private(set) var phase: ClubLifecyclePhase = .idle
    private(set) var operation: ClubLifecycleOperation?
    private(set) var failure: ClubLifecycleFailure?
    private(set) var pendingMutationID: String?
    private(set) var lastMutationID: String?
    private(set) var retryTarget: ClubLifecycleRetryTarget = .none

    init(
        club: APIClub?,
        close: @escaping MutationOperation,
        reopen: @escaping MutationOperation,
        fetch: @escaping AuthoritativeFetch = {
            throw ClubLifecycleCoordinatorError.missingAuthoritativeFetch
        },
        refresh: @escaping DetailRefreshOperation = {
            throw ClubLifecycleCoordinatorError.missingDetailRefresh
        },
        refreshProjection: DetailProjectionRefreshOperation? = nil,
        reloadLibrary: @escaping ReloadLibraryOperation = {},
        installReturnedClub: @escaping InstallClubOperation = { _ in },
        installRefreshedSnapshot: @escaping InstallSnapshotOperation = { _ in },
        forgetAndDismiss: @escaping ForgetAndDismissOperation = {},
        announce: @escaping AnnouncementOperation = { _ in },
        returnedClubInstalled: @escaping ReturnedClubInstalledOperation = { _ in },
        idProvider: @escaping MutationIDProvider = { UUID().uuidString }
    ) {
        self.club = club
        self.closeOperation = close
        self.reopenOperation = reopen
        self.fetchAuthoritativeClub = fetch
        self.refreshDetail = refresh
        self.refreshProjection = refreshProjection
        self.reloadLibrary = reloadLibrary
        self.installClub = installReturnedClub
        self.installSnapshot = installRefreshedSnapshot
        self.forgetAndDismiss = forgetAndDismiss
        self.announce = announce
        self.returnedClubInstalled = returnedClubInstalled
        self.mutationIDProvider = idProvider
    }

    /// Label-compatible initializer for callers that prefer transport/domain names.
    convenience init(
        club: APIClub?,
        closeClub: @escaping MutationOperation,
        reopenClub: @escaping MutationOperation,
        authoritativeFetch: @escaping AuthoritativeFetch = {
            throw ClubLifecycleCoordinatorError.missingAuthoritativeFetch
        },
        refreshDetail: @escaping DetailRefreshOperation = {
            throw ClubLifecycleCoordinatorError.missingDetailRefresh
        },
        refreshProjection: DetailProjectionRefreshOperation? = nil,
        reloadLibrary: @escaping ReloadLibraryOperation = {},
        installReturnedClub: @escaping InstallClubOperation = { _ in },
        installRefreshedSnapshot: @escaping InstallSnapshotOperation = { _ in },
        forgetAndDismiss: @escaping ForgetAndDismissOperation = {},
        announce: @escaping AnnouncementOperation = { _ in },
        returnedClubInstalled: @escaping ReturnedClubInstalledOperation = { _ in },
        idProvider: @escaping MutationIDProvider = { UUID().uuidString }
    ) {
        self.init(
            club: club,
            close: closeClub,
            reopen: reopenClub,
            fetch: authoritativeFetch,
            refresh: refreshDetail,
            refreshProjection: refreshProjection,
            reloadLibrary: reloadLibrary,
            installReturnedClub: installReturnedClub,
            installRefreshedSnapshot: installRefreshedSnapshot,
            forgetAndDismiss: forgetAndDismiss,
            announce: announce,
            returnedClubInstalled: returnedClubInstalled,
            idProvider: idProvider
        )
    }

    var state: ClubLifecyclePhase { phase }
    var currentClub: APIClub? { club }
    var mutationID: String? { pendingMutationID }
    var pendingClientMutationID: String? { pendingMutationID }
    var isWorking: Bool {
        phase == .closing || phase == .reopening || phase == .refreshing
    }

    /// A stale or ambiguous outcome must be resolved before a new lifecycle intent can
    /// be opened from the menu. Retry controls use `retryTarget` instead.
    var canStartLifecycleMutation: Bool {
        retryTarget == .none && phase != .closing && phase != .reopening
    }

    private var isMutationInFlight: Bool {
        phase == .closing || phase == .reopening
    }

    /// Opens the confirmation surface only. No UUID is generated and no request is
    /// sent until the caller confirms.
    func requestCloseConfirmation() {
        guard canStartLifecycleMutation,
              let club,
              ClubDetailSurfaceCapabilities.resolve(club: club).canCloseClub else {
            return
        }

        invalidateWork()
        operation = .close
        phase = .confirmingClose
        failure = nil
        pendingMutationID = nil
        desiredStateAfterMutation = nil
        reconciliation = nil
        retryTarget = .none
    }

    func beginCloseConfirmation() {
        requestCloseConfirmation()
    }

    func cancelCloseConfirmation() {
        cancel()
    }

    /// Confirms a close intent, or explicitly retries a failed close with its original
    /// mutation ID. A new ID is produced only when this intent has never had one.
    func confirmClose() async {
        guard phase == .confirmingClose
                || (retryTarget == .mutation && phase == .retryableFailure
                    && operation == .close && pendingMutationID != nil)
        else { return }

        let id = pendingMutationID ?? mutationIDProvider()
        pendingMutationID = id
        await performMutation(.close, mutationID: id)
    }

    func close() async {
        await confirmClose()
    }

    /// Reopen is a direct action. It uses the same ID/retry path as close but never
    /// enters a destructive confirmation phase.
    func reopen() async {
        if retryTarget == .mutation,
           phase == .retryableFailure,
           operation == .reopen,
           pendingMutationID != nil {
            await retryMutation()
            return
        }

        guard canStartLifecycleMutation,
              let club,
              ClubDetailSurfaceCapabilities.resolve(club: club).canReopenClub else {
            return
        }

        invalidateWork()
        operation = .reopen
        failure = nil
        reconciliation = nil
        retryTarget = .none
        pendingMutationID = mutationIDProvider()
        await performMutation(.reopen, mutationID: pendingMutationID ?? "")
    }

    func performReopen() async {
        await reopen()
    }

    /// Retries a failed mutation or, after a successful mutation whose projection
    /// refresh failed, retries only the refresh. It never creates a replacement UUID.
    func retry() async {
        switch retryTarget {
        case .mutation:
            await retryMutation()
        case .authoritativeFetch:
            await retryAuthoritativeFetch()
        case .fullRefresh:
            await retryRefresh()
        case .none:
            return
        }
    }

    func retryMutation() async {
        guard retryTarget == .mutation,
              let operation,
              let pendingMutationID else { return }
        await performMutation(operation, mutationID: pendingMutationID)
    }

    func retryRefresh() async {
        guard retryTarget == .fullRefresh else { return }
        await runRefresh(
            generation: beginGeneration(),
            desiredState: desiredStateAfterMutation,
            completedOperation: operation
        )
    }

    private func retryAuthoritativeFetch() async {
        guard retryTarget == .authoritativeFetch,
              let reconciliation else { return }

        let fetchGeneration = beginGeneration()
        retryTarget = .none
        switch reconciliation {
        case let .conflict(operation, desiredState):
            await convergeConflict(
                operation: operation,
                mutationID: nil,
                desiredState: desiredState,
                generation: fetchGeneration
            )
        case let .accessChanged(operation):
            await resolveAccessChanged(operation: operation, generation: fetchGeneration)
        case let .notFound(operation):
            await resolveNotFound(operation: operation, generation: fetchGeneration)
        }
    }

    /// Refreshes the current detail projections without mutating the Club locally.
    func refresh() async {
        guard !isWorking else { return }
        invalidateWork()
        operation = nil
        failure = nil
        pendingMutationID = nil
        desiredStateAfterMutation = nil
        reconciliation = nil
        retryTarget = .fullRefresh
        await runRefresh(
            generation: generation,
            desiredState: nil,
            completedOperation: nil
        )
    }

    /// Accepts a new server-backed Club projection and abandons any older work. This
    /// is useful when the detail screen is re-entered or an access-changing GET wins.
    func adopt(_ club: APIClub) {
        invalidateWork()
        self.club = club
        operation = nil
        failure = nil
        pendingMutationID = nil
        desiredStateAfterMutation = nil
        reconciliation = nil
        retryTarget = .none
        phase = .idle
    }

    /// Dismissal/cancellation invalidates every in-flight result before clearing the
    /// intent, so a late URL response cannot publish a toast or resurrect a screen.
    func cancel() {
        invalidateWork()
        operation = nil
        phase = .idle
        failure = nil
        pendingMutationID = nil
        desiredStateAfterMutation = nil
        reconciliation = nil
        retryTarget = .none
    }

    private func performMutation(
        _ operation: ClubLifecycleOperation,
        mutationID: String
    ) async {
        let requestGeneration = beginGeneration()
        self.operation = operation
        phase = operation == .close ? .closing : .reopening
        failure = nil
        reconciliation = nil
        retryTarget = .none

        do {
            let returnedClub = try await mutation(operation, mutationID: mutationID)
            guard isCurrent(requestGeneration) else { return }

            // This is the first publication after a successful POST. No refresh or
            // announcement can happen before this returned Club is installed.
            install(returnedClub)
            returnedClubInstalled(operation)
            lastMutationID = mutationID
            pendingMutationID = nil
            desiredStateAfterMutation = returnedClub.state

            await runRefresh(
                generation: requestGeneration,
                desiredState: returnedClub.state,
                completedOperation: operation
            )
        } catch is CancellationError {
            guard isCurrent(requestGeneration) else { return }
            phase = .idle
        } catch {
            guard isCurrent(requestGeneration) else { return }
            await handleMutationFailure(
                error,
                operation: operation,
                mutationID: mutationID,
                generation: requestGeneration
            )
        }
    }

    private func mutation(
        _ operation: ClubLifecycleOperation,
        mutationID: String
    ) async throws -> APIClub {
        switch operation {
        case .close:
            return try await closeOperation(mutationID)
        case .reopen:
            return try await reopenOperation(mutationID)
        }
    }

    private func runRefresh(
        generation refreshGeneration: UInt64,
        desiredState: ClubState?,
        completedOperation: ClubLifecycleOperation?
    ) async {
        guard isCurrent(refreshGeneration) else { return }
        phase = .refreshing
        retryTarget = .none

        do {
            var pendingSnapshot: ClubSnapshot?
            var pendingClub: APIClub?

            if let refreshProjection {
                let snapshot = try await refreshProjection()
                guard isCurrent(refreshGeneration) else { return }

                // Fetch the complete projection as a value. Nothing in the detail or
                // service cache is published until its Club state agrees with the
                // returned mutation and the library refresh also succeeds.
                if let desiredState, snapshot.club.state != desiredState {
                    throw ClubLifecycleCoordinatorError.refreshStateMismatch(
                        expected: desiredState,
                        actual: snapshot.club.state
                    )
                }
                pendingSnapshot = snapshot
            } else {
                let refreshedClub = try await refreshDetail()
                guard isCurrent(refreshGeneration) else { return }

                // Legacy callers provide only a Club. The UI uses the snapshot seam
                // above so this branch never synthesizes detail content.
                if let refreshedClub {
                    if let desiredState, refreshedClub.state != desiredState {
                        throw ClubLifecycleCoordinatorError.refreshStateMismatch(
                            expected: desiredState,
                            actual: refreshedClub.state
                        )
                    }
                    pendingClub = refreshedClub
                }
            }

            guard isCurrent(refreshGeneration) else { return }

            // LibraryStore has its own generation fence. It is deliberately awaited
            // before applying the staged detail snapshot, so a failed full refresh
            // leaves the returned Club and the previous detail content intact.
            try await reloadLibrary()
            guard isCurrent(refreshGeneration) else { return }

            if let pendingSnapshot {
                club = pendingSnapshot.club
                installSnapshot(pendingSnapshot)
            } else if let pendingClub {
                club = pendingClub
            }

            failure = nil
            desiredStateAfterMutation = nil
            reconciliation = nil
            retryTarget = .none
            operation = nil
            phase = .idle
            if let completedOperation {
                announce(.mutationSucceeded(completedOperation))
            }
        } catch is CancellationError {
            guard isCurrent(refreshGeneration) else { return }
            phase = .idle
        } catch {
            guard isCurrent(refreshGeneration) else { return }
            if apiErrorCode(error) == "NOT_FOUND" {
                failure = .notFound
                operation = nil
                pendingMutationID = nil
                desiredStateAfterMutation = nil
                reconciliation = nil
                retryTarget = .none
                phase = .notFound
                forgetAndDismiss()
                announce(.notFound)
                return
            }
            failure = .refresh
            retryTarget = .fullRefresh
            operation = completedOperation
            phase = .retryableFailure
            // Keep `club` and the returned mutation projection exactly as installed.
        }
    }

    private func handleMutationFailure(
        _ error: Error,
        operation: ClubLifecycleOperation,
        mutationID: String,
        generation requestGeneration: UInt64
    ) async {
        let code = apiErrorCode(error)

        if isConnectivity(error) {
            failure = .connectivity
            phase = .retryableFailure
            self.operation = operation
            pendingMutationID = mutationID
            desiredStateAfterMutation = nil
            reconciliation = nil
            retryTarget = .mutation
            return
        }

        if code == "CLUB_CLOSED", operation == .close {
            await convergeConflict(
                operation: operation,
                mutationID: mutationID,
                desiredState: .closed,
                generation: requestGeneration
            )
            return
        }

        if code == "CLUB_NOT_CLOSED", operation == .reopen {
            await convergeConflict(
                operation: operation,
                mutationID: mutationID,
                desiredState: .open,
                generation: requestGeneration
            )
            return
        }

        if code == "FORBIDDEN" {
            await resolveAccessChanged(operation: operation, generation: requestGeneration)
            return
        }

        if code == "NOT_FOUND" {
            await resolveNotFound(operation: operation, generation: requestGeneration)
            return
        }

        if code == "IDEMPOTENCY_KEY_REUSED" {
            failure = .idempotencyKeyReused
            phase = .deterministicFailure
            // This is an implementation failure, not an ambiguous network outcome.
            // Do not expose the failed command as a retryable mutation and do not
            // allow a menu tap to create a replacement UUID. An authoritative full
            // refresh is the only recovery path.
            self.operation = nil
            pendingMutationID = nil
            desiredStateAfterMutation = nil
            reconciliation = nil
            retryTarget = .fullRefresh
            return
        }

        // A response outside the known command-error table still leaves the POST
        // outcome ambiguous. Reconcile with a GET; an explicit retry of that GET is
        // never permitted to repeat the command.
        await convergeConflict(
            operation: operation,
            mutationID: nil,
            desiredState: operation == .close ? .closed : .open,
            generation: requestGeneration
        )
    }

    private func convergeConflict(
        operation: ClubLifecycleOperation,
        mutationID: String?,
        desiredState: ClubState,
        generation requestGeneration: UInt64
    ) async {
        do {
            let fetched = try await fetchAuthoritativeClub()
            guard isCurrent(requestGeneration) else { return }

            guard fetched.state == desiredState else {
                failure = .conflict
                phase = .deterministicFailure
                self.operation = nil
                pendingMutationID = nil
                desiredStateAfterMutation = nil
                reconciliation = nil
                retryTarget = .fullRefresh
                return
            }

            install(fetched)
            if let mutationID {
                lastMutationID = mutationID
            }
            pendingMutationID = nil
            desiredStateAfterMutation = desiredState
            reconciliation = nil
            retryTarget = .none
            await runRefresh(
                generation: requestGeneration,
                desiredState: desiredState,
                completedOperation: operation
            )
        } catch is CancellationError {
            return
        } catch {
            guard isCurrent(requestGeneration) else { return }
            if apiErrorCode(error) == "NOT_FOUND" {
                await resolveNotFound(operation: operation, generation: requestGeneration)
            } else {
                failure = isConnectivity(error) ? .connectivity : .refresh
                phase = .retryableFailure
                self.operation = operation
                pendingMutationID = nil
                desiredStateAfterMutation = desiredState
                reconciliation = .conflict(
                    operation: operation,
                    desiredState: desiredState
                )
                retryTarget = .authoritativeFetch
            }
        }
    }

    private func resolveAccessChanged(
        operation: ClubLifecycleOperation,
        generation requestGeneration: UInt64
    ) async {
        do {
            let fetched = try await fetchAuthoritativeClub()
            guard isCurrent(requestGeneration) else { return }
            install(fetched)
        } catch is CancellationError {
            return
        } catch {
            guard isCurrent(requestGeneration) else { return }
            // The stale-action response is deterministic, but an unsuccessful
            // reconciliation GET is not proof that access actually changed. Keep the
            // current Club visible and offer a refresh instead of announcing an
            // access loss based on an unavailable projection.
            failure = isConnectivity(error) ? .connectivity : .refresh
            phase = .retryableFailure
            self.operation = operation
            pendingMutationID = nil
            desiredStateAfterMutation = nil
            reconciliation = .accessChanged(operation: operation)
            retryTarget = .authoritativeFetch
            return
        }

        guard isCurrent(requestGeneration) else { return }
        failure = .forbidden
        phase = .accessChanged
        self.operation = operation
        pendingMutationID = nil
        desiredStateAfterMutation = nil
        reconciliation = nil
        retryTarget = .none
        announce(.accessChanged)
    }

    private func resolveNotFound(
        operation: ClubLifecycleOperation,
        generation requestGeneration: UInt64
    ) async {
        do {
            let fetched = try await fetchAuthoritativeClub()
            guard isCurrent(requestGeneration) else { return }
            // A successful authenticated GET means the POST's 404 was stale; keep the
            // screen and the server-returned actions rather than forgetting the Club.
            install(fetched)
            failure = .notFound
            self.operation = nil
            pendingMutationID = nil
            reconciliation = nil
            // The authenticated GET recovered the Club. Keep the screen visible and
            // complete one ordinary projection refresh without claiming that the
            // failed mutation succeeded.
            desiredStateAfterMutation = fetched.state
            retryTarget = .none
            await runRefresh(
                generation: requestGeneration,
                desiredState: fetched.state,
                completedOperation: nil
            )
        } catch is CancellationError {
            return
        } catch {
            guard isCurrent(requestGeneration) else { return }
            if apiErrorCode(error) == "NOT_FOUND" {
                failure = .notFound
                phase = .notFound
                self.operation = nil
                pendingMutationID = nil
                desiredStateAfterMutation = nil
                reconciliation = nil
                retryTarget = .none
                forgetAndDismiss()
                announce(.notFound)
            } else {
                failure = isConnectivity(error) ? .connectivity : .refresh
                phase = .retryableFailure
                self.operation = operation
                pendingMutationID = nil
                desiredStateAfterMutation = nil
                reconciliation = .notFound(operation: operation)
                retryTarget = .authoritativeFetch
            }
        }
    }

    private func install(_ club: APIClub) {
        self.club = club
        installClub(club)
    }

    private func beginGeneration() -> UInt64 {
        generation &+= 1
        return generation
    }

    private func invalidateWork() {
        _ = beginGeneration()
    }

    private func isCurrent(_ candidate: UInt64) -> Bool {
        candidate == generation && !Task.isCancelled
    }

    private func apiErrorCode(_ error: Error) -> String? {
        (error as? APIClientError)?.errorCode?.rawValue
    }

    private func isConnectivity(_ error: Error) -> Bool {
        if let apiError = error as? APIClientError {
            switch apiError {
            case .transport:
                return true
            default:
                break
            }
        }
        return error is URLError
    }
}
