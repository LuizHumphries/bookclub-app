import Foundation

@MainActor
final class EngagementSettingsService {
    private let client: APIClient

    init(client: APIClient) {
        self.client = client
    }

    func get() async throws -> EngagementSettings {
        try await client.get(
            path: "v1/engagement-settings",
            cachePolicy: .reloadIgnoringLocalCacheData,
            response: EngagementSettings.self,
            authenticated: true
        ).value
    }

    func update(_ settings: EngagementSettings, mutationID: String = UUID().uuidString) async throws -> EngagementSettings {
        try await update(
            timeZone: settings.timeZone,
            streakReminderEnabled: settings.streakReminderEnabled,
            streakReminderLocalHour: settings.streakReminderLocalHour,
            newClubBookNotificationsEnabled: settings.newClubBookNotificationsEnabled,
            milestoneNotificationEnabled: settings.milestoneNotificationEnabled,
            lastPresentedChangelogSequence: settings.lastPresentedChangelogSequence,
            mutationID: mutationID
        )
    }

    func updateTimeZone(_ timeZone: String, mutationID: String = UUID().uuidString) async throws -> EngagementSettings {
        try await update(timeZone: timeZone, mutationID: mutationID)
    }

    /// Persists the highest changelog sequence shown by this client. The API applies
    /// greatest(existing, supplied), so retries and concurrent devices never regress it.
    func updateChangelogSequence(_ sequence: Int, mutationID: String = UUID().uuidString) async throws -> EngagementSettings {
        try await update(lastPresentedChangelogSequence: sequence, mutationID: mutationID)
    }

    private func update(
        timeZone: String? = nil,
        streakReminderEnabled: Bool? = nil,
        streakReminderLocalHour: Int? = nil,
        newClubBookNotificationsEnabled: Bool? = nil,
        milestoneNotificationEnabled: Bool? = nil,
        lastPresentedChangelogSequence: Int? = nil,
        mutationID: String
    ) async throws -> EngagementSettings {
        try await client.patch(
            path: "v1/engagement-settings",
            body: EngagementSettingsRequest(
                timeZone: timeZone,
                streakReminderEnabled: streakReminderEnabled,
                streakReminderLocalHour: streakReminderLocalHour,
                newClubBookNotificationsEnabled: newClubBookNotificationsEnabled,
                milestoneNotificationEnabled: milestoneNotificationEnabled,
                lastPresentedChangelogSequence: lastPresentedChangelogSequence,
                clientMutationId: mutationID
            ),
            response: EngagementSettings.self,
            authenticated: true
        ).value
    }
}
