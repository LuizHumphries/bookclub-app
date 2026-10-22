import Foundation

struct EngagementSettingsRequest: Encodable {
    let timeZone: String?
    let streakReminderEnabled: Bool?
    let streakReminderLocalHour: Int?
    let newClubBookNotificationsEnabled: Bool?
    let milestoneNotificationEnabled: Bool?
    let lastPresentedChangelogSequence: Int?
    let clientMutationId: String

    private enum CodingKeys: String, CodingKey {
        case timeZone
        case streakReminderEnabled
        case streakReminderLocalHour
        case newClubBookNotificationsEnabled
        case milestoneNotificationEnabled
        case lastPresentedChangelogSequence
        case clientMutationId
    }

    func encode(to encoder: any Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encodeIfPresent(timeZone, forKey: .timeZone)
        try container.encodeIfPresent(streakReminderEnabled, forKey: .streakReminderEnabled)
        try container.encodeIfPresent(streakReminderLocalHour, forKey: .streakReminderLocalHour)
        try container.encodeIfPresent(
            newClubBookNotificationsEnabled,
            forKey: .newClubBookNotificationsEnabled
        )
        try container.encodeIfPresent(milestoneNotificationEnabled, forKey: .milestoneNotificationEnabled)
        try container.encodeIfPresent(
            lastPresentedChangelogSequence,
            forKey: .lastPresentedChangelogSequence
        )
        try container.encode(clientMutationId, forKey: .clientMutationId)
    }
}
