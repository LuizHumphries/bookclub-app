import Foundation
import Observation

extension PushSettingsModel {
    func updateNotifications(
        _ enabled: Bool,
        accountID: String,
        expectedGeneration: UUID,
        language: AppLanguage
    ) async {
        errorMessage = nil
        defer { isUpdating = false }

        guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }

        if !enabled {
            do {
                let result = try await pushSynchronizer.disable(accountID: accountID)
                guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
                if result == .sessionChanged {
                    return
                }
                errorMessage = result == .retryableFailure
                    ? BookclubCopy(language: language).notificationsRetry
                    : nil
            } catch is CancellationError {
                return
            } catch {
                errorMessage = BookclubCopy(language: language).notificationsRetry
            }
            notificationsEnabled = false
            return
        }

        permissionGranted = await notificationPermissionGranted()
        guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
        if !permissionGranted {
            permissionGranted = await runtime.requestAuthorization()
            guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
        }
        guard permissionGranted else {
            errorMessage = BookclubCopy(language: language).notificationsPermissionRequired
            return
        }

        do {
            // Keep the account-wide category choices returned above. The opt-in patch
            // only records this device's current timezone before registration.
            try await updateTimeZoneForOptIn(
                accountID: accountID,
                expectedGeneration: expectedGeneration
            )
            guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
            let result = try await pushSynchronizer.enable(
                accountID: accountID,
                permissionGranted: true,
                deviceMappingReady: runtime.isFirebaseMappingReady
            )
            guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
            switch result {
            case .permissionRequired:
                errorMessage = BookclubCopy(language: language).notificationsPermissionRequired
                notificationsEnabled = false
            case .configurationUnavailable:
                errorMessage = BookclubCopy(language: language).notificationsUnavailable
                // Consent is the account/device preference; registration may be retried
                // when Firebase becomes available without changing the reader's choice.
                notificationsEnabled = true
            case .retryableFailure:
                errorMessage = BookclubCopy(language: language).notificationsRetry
                notificationsEnabled = true
            case .sessionChanged:
                return
            case .nothingToDo, .registered, .waitingForDeviceMapping, .removed:
                notificationsEnabled = true
            }
        } catch is CancellationError {
            return
        } catch {
            guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
            errorMessage = BookclubCopy(language: language).notificationsRetry
            notificationsEnabled = false
        }
    }

    func updateEngagement(
        _ updated: EngagementSettings,
        accountID: String,
        expectedGeneration: UUID,
        language: AppLanguage
    ) async {
        errorMessage = nil
        defer { isUpdating = false }
        do {
            guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
            let saved = try await engagementService.update(updated)
            guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
            engagementSettings = saved
        } catch is CancellationError {
            return
        } catch {
            guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
            errorMessage = BookclubCopy(language: language).notificationsUpdateFailed
        }
    }

    func updateTimeZoneForOptIn(
        accountID: String,
        expectedGeneration: UUID
    ) async throws {
        guard isCurrent(accountID: accountID, generation: expectedGeneration) else {
            throw PushSyncModelError.sessionChanged
        }
        let saved = try await engagementService.updateTimeZone(TimeZone.current.identifier)
        guard isCurrent(accountID: accountID, generation: expectedGeneration) else {
            throw PushSyncModelError.sessionChanged
        }
        engagementSettings = saved
    }

    func synchronizeIfPossible() async {
        guard !isSignOutInProgress,
              let accountID = authService.currentUser?.id else { return }
        let expectedGeneration = authService.sessionGeneration
        permissionGranted = await notificationPermissionGranted()
        guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
        do {
            let result = try await pushSynchronizer.synchronize(
                accountID: accountID,
                permissionGranted: permissionGranted,
                deviceMappingReady: runtime.isFirebaseMappingReady
            )
            guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
            if result == .permissionRequired || result == .removed {
                notificationsEnabled = false
            } else if result != .sessionChanged {
                notificationsEnabled = pushSynchronizer.hasConsent(accountID: accountID)
            }
        } catch is CancellationError {
            return
        } catch {
            // The next foreground or mapping callback retries the retained intent.
        }
    }

    func isCurrent(accountID: String, generation: UUID) -> Bool {
        !isSignOutInProgress && sessionMatches(accountID: accountID, generation: generation)
    }

    func sessionMatches(accountID: String, generation: UUID) -> Bool {
        authService.currentUser?.id == accountID &&
            authService.sessionGeneration == generation
    }

    func notificationPermissionGranted() async -> Bool {
        let status = await runtime.refreshAuthorizationStatus()
        return status == .authorized || status == .provisional || status == .ephemeral
    }
}
