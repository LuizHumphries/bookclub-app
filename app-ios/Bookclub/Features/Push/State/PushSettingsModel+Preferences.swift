import Foundation
import Observation

extension PushSettingsModel {
    func setNotificationsEnabled(_ enabled: Bool, language: AppLanguage) {
        guard !isSignOutInProgress,
              !isUpdating,
              let accountID = authService.currentUser?.id,
              engagementSettings != nil else { return }
        let expectedGeneration = authService.sessionGeneration
        if !enabled {
            // The master preference is local consent. Category choices remain intact
            // so re-enabling notifications restores the reader's previous choices.
            notificationsEnabled = false
        }
        isUpdating = true
        Task {
            await updateNotifications(
                enabled,
                accountID: accountID,
                expectedGeneration: expectedGeneration,
                language: language
            )
        }
    }

    func setStreakReminder(_ enabled: Bool, language: AppLanguage) {
        guard !isSignOutInProgress,
              notificationsEnabled,
              let accountID = authService.currentUser?.id,
              let settings = engagementSettings,
              !isUpdating else { return }
        let expectedGeneration = authService.sessionGeneration
        var updated = settings
        updated = EngagementSettings(
            timeZone: settings.timeZone,
            streakReminderEnabled: enabled,
            streakReminderLocalHour: settings.streakReminderLocalHour,
            newClubBookNotificationsEnabled: settings.newClubBookNotificationsEnabled,
            milestoneNotificationEnabled: settings.milestoneNotificationEnabled,
            lastPresentedChangelogSequence: settings.lastPresentedChangelogSequence,
            leaderboardParticipationEnabled: settings.leaderboardParticipationEnabled,
            quietHoursEnabled: settings.quietHoursEnabled
        )
        isUpdating = true
        Task {
            await updateEngagement(
                updated,
                accountID: accountID,
                expectedGeneration: expectedGeneration,
                language: language
            )
        }
    }

    func setNewClubBookNotifications(_ enabled: Bool, language: AppLanguage) {
        guard !isSignOutInProgress,
              notificationsEnabled,
              let accountID = authService.currentUser?.id,
              let settings = engagementSettings,
              !isUpdating else { return }
        let expectedGeneration = authService.sessionGeneration
        let updated = EngagementSettings(
            timeZone: settings.timeZone,
            streakReminderEnabled: settings.streakReminderEnabled,
            streakReminderLocalHour: settings.streakReminderLocalHour,
            newClubBookNotificationsEnabled: enabled,
            milestoneNotificationEnabled: settings.milestoneNotificationEnabled,
            lastPresentedChangelogSequence: settings.lastPresentedChangelogSequence,
            leaderboardParticipationEnabled: settings.leaderboardParticipationEnabled,
            quietHoursEnabled: settings.quietHoursEnabled
        )
        isUpdating = true
        Task {
            await updateEngagement(
                updated,
                accountID: accountID,
                expectedGeneration: expectedGeneration,
                language: language
            )
        }
    }

    func setMilestoneNotifications(_ enabled: Bool, language: AppLanguage) {
        guard !isSignOutInProgress,
              notificationsEnabled,
              let accountID = authService.currentUser?.id,
              let settings = engagementSettings,
              !isUpdating else { return }
        let expectedGeneration = authService.sessionGeneration
        let updated = EngagementSettings(
            timeZone: settings.timeZone,
            streakReminderEnabled: settings.streakReminderEnabled,
            streakReminderLocalHour: settings.streakReminderLocalHour,
            newClubBookNotificationsEnabled: settings.newClubBookNotificationsEnabled,
            milestoneNotificationEnabled: enabled,
            lastPresentedChangelogSequence: settings.lastPresentedChangelogSequence,
            leaderboardParticipationEnabled: settings.leaderboardParticipationEnabled,
            quietHoursEnabled: settings.quietHoursEnabled
        )
        isUpdating = true
        Task {
            await updateEngagement(
                updated,
                accountID: accountID,
                expectedGeneration: expectedGeneration,
                language: language
            )
        }
    }
}
