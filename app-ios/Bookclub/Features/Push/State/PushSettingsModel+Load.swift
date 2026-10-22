import Foundation
import Observation

extension PushSettingsModel {
    func load(language: AppLanguage) async {
        guard !isSignOutInProgress,
              let accountID = authService.currentUser?.id else { return }
        let expectedGeneration = authService.sessionGeneration
        isConfigured = pushSynchronizer.isConfigured
        permissionGranted = await notificationPermissionGranted()
        guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }

        isLoading = true
        errorMessage = nil
        do {
            let settings = try await readingTimeZoneSynchronizer.synchronize(
                accountID: accountID,
                generation: expectedGeneration,
                forceRefresh: true
            )
            guard isCurrent(accountID: accountID, generation: expectedGeneration) else {
                isLoading = false
                return
            }
            engagementSettings = settings
            changelogPresentationState.observe(
                accountID: accountID,
                lastPresentedSequence: settings.lastPresentedChangelogSequence,
                isSuppressed: NotificationPermissionPromptEnvironment.isSuppressed()
            )
            changelogPresentationPending = changelogPresentationState.isPresented
            isLoading = false
            await synchronizeIfPossible()
        } catch is CancellationError {
            isLoading = false
            return
        } catch {
            isLoading = false
            guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
            errorMessage = BookclubCopy(language: language).notificationsLoadFailed
        }
    }
}
