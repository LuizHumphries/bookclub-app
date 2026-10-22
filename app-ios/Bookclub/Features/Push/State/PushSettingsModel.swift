import Foundation
import Observation

@MainActor
@Observable
final class PushSettingsModel {
    @ObservationIgnored let authService: AuthService
    @ObservationIgnored let pushSynchronizer: PushInstallationSynchronizer
    @ObservationIgnored let engagementService: EngagementSettingsService
    @ObservationIgnored let readingTimeZoneSynchronizer: ReadingTimeZoneSynchronizer
    @ObservationIgnored let runtime: any NotificationPermissionRuntime
    @ObservationIgnored var mappingObserver: NotificationObserverToken?

    var engagementSettings: EngagementSettings?
    var notificationsEnabled = false
    var permissionGranted = false
    var isConfigured = false
    var isLoading = false
    var isUpdating = false
    /// Becomes true after the authenticated settings load reports an unseen release. It
    /// remains true while the modal is visible and until its final acknowledgement wins.
    var changelogPresentationPending = false
    var changelogErrorMessage: String?
    var isChangelogAcknowledging = false
    @ObservationIgnored var changelogPresentationState = ChangelogPresentationState()
    /// Once sign-out starts, no notification or engagement operation may be queued
    /// behind the installation delete. The shell reopens this fence if the overall
    /// sign-out attempt returns while the authenticated session is still present.
    private(set) var isSignOutInProgress = false
    var errorMessage: String?

    init(
        authService: AuthService,
        pushSynchronizer: PushInstallationSynchronizer,
        engagementService: EngagementSettingsService,
        readingTimeZoneSynchronizer: ReadingTimeZoneSynchronizer? = nil,
        runtime: any NotificationPermissionRuntime = PushNotificationCoordinator.shared
    ) {
        self.authService = authService
        self.pushSynchronizer = pushSynchronizer
        self.engagementService = engagementService
        self.readingTimeZoneSynchronizer = readingTimeZoneSynchronizer ?? ReadingTimeZoneSynchronizer(
            settingsService: engagementService,
            isCurrent: { [weak authService] accountID, generation in
                authService?.currentUser?.id == accountID && authService?.sessionGeneration == generation
            }
        )
        self.runtime = runtime
        isConfigured = pushSynchronizer.isConfigured
        let observer = NotificationCenter.default.addObserver(
            forName: .bookclubPushMappingReady,
            object: nil,
            queue: .main
        ) { [weak self] _ in
            Task { @MainActor [weak self] in
                self?.pushSynchronizer.tokenDidChange()
                await self?.synchronizeIfPossible()
            }
        }
        mappingObserver = NotificationObserverToken(center: .default, token: observer)
    }

    func disableBeforeSignOut(accountID: String, expectedGeneration: UUID) async -> Bool {
        guard !isSignOutInProgress else { return false }
        // Close the fence before awaiting the delete. Mapping callbacks, foreground
        // refreshes, and already queued UI tasks must all observe it before they can
        // enqueue another settings or registration request.
        isSignOutInProgress = true
        guard sessionMatches(accountID: accountID, generation: expectedGeneration) else {
            isSignOutInProgress = false
            return false
        }
        do {
            _ = try await pushSynchronizer.disable(accountID: accountID)
            let canSignOut = sessionMatches(accountID: accountID, generation: expectedGeneration)
            if !canSignOut { isSignOutInProgress = false }
            return canSignOut
        } catch is CancellationError {
            isSignOutInProgress = false
            return false
        } catch {
            // The synchronizer has retained the delete intent. Local sign-out remains
            // available even when the server is temporarily unreachable.
            let canSignOut = sessionMatches(accountID: accountID, generation: expectedGeneration)
            if !canSignOut { isSignOutInProgress = false }
            return canSignOut
        }
    }

    /// Account sign-out may still fail after the installation delete succeeds. The
    /// shell calls this after the whole attempt returns so a retry can use the settings
    /// controls while the authenticated session is still present.
    func finishSignOutAttempt() {
        isSignOutInProgress = false
    }
}
