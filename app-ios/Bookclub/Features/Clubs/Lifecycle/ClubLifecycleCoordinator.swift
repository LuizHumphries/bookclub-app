import Foundation
import Observation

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

    enum Reconciliation: Equatable, Sendable {
        case conflict(operation: ClubLifecycleOperation, desiredState: ClubState)
        case accessChanged(operation: ClubLifecycleOperation)
        case notFound(operation: ClubLifecycleOperation)
    }

    let closeOperation: MutationOperation
    let reopenOperation: MutationOperation
    let fetchAuthoritativeClub: AuthoritativeFetch
    let refreshDetail: DetailRefreshOperation
    let refreshProjection: DetailProjectionRefreshOperation?
    let reloadLibrary: ReloadLibraryOperation
    let installClub: InstallClubOperation
    let installSnapshot: InstallSnapshotOperation
    let forgetAndDismiss: ForgetAndDismissOperation
    let announce: AnnouncementOperation
    let returnedClubInstalled: ReturnedClubInstalledOperation
    let mutationIDProvider: MutationIDProvider

    var generation: UInt64 = 0
    var desiredStateAfterMutation: ClubState?
    var reconciliation: Reconciliation?

    var club: APIClub?
    var phase: ClubLifecyclePhase = .idle
    var operation: ClubLifecycleOperation?
    var failure: ClubLifecycleFailure?
    var pendingMutationID: String?
    var lastMutationID: String?
    var retryTarget: ClubLifecycleRetryTarget = .none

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

    var isMutationInFlight: Bool {
        phase == .closing || phase == .reopening
    }

}
