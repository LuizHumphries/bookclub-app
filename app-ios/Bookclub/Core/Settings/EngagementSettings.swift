import Foundation

struct EngagementSettings: Codable, Equatable, Sendable {
    let timeZone: String
    let streakReminderEnabled: Bool
    let streakReminderLocalHour: Int
    let newClubBookNotificationsEnabled: Bool
    let milestoneNotificationEnabled: Bool
    let lastPresentedChangelogSequence: Int
    /// Server-owned defaults for minors; the client shows them and never sends them.
    let leaderboardParticipationEnabled: Bool
    let quietHoursEnabled: Bool

    init(
        timeZone: String = TimeZone.current.identifier,
        streakReminderEnabled: Bool = true,
        streakReminderLocalHour: Int = 20,
        newClubBookNotificationsEnabled: Bool = true,
        milestoneNotificationEnabled: Bool = true,
        lastPresentedChangelogSequence: Int = 0,
        leaderboardParticipationEnabled: Bool = true,
        quietHoursEnabled: Bool = false
    ) {
        self.timeZone = timeZone
        self.streakReminderEnabled = streakReminderEnabled
        self.streakReminderLocalHour = streakReminderLocalHour
        self.newClubBookNotificationsEnabled = newClubBookNotificationsEnabled
        self.milestoneNotificationEnabled = milestoneNotificationEnabled
        self.lastPresentedChangelogSequence = lastPresentedChangelogSequence
        self.leaderboardParticipationEnabled = leaderboardParticipationEnabled
        self.quietHoursEnabled = quietHoursEnabled
    }

    private enum CodingKeys: String, CodingKey {
        case timeZone, streakReminderEnabled, streakReminderLocalHour
        case newClubBookNotificationsEnabled, milestoneNotificationEnabled, lastPresentedChangelogSequence
        case leaderboardParticipationEnabled, quietHoursEnabled
    }

    init(from decoder: any Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        self.init(
            timeZone: try container.decode(String.self, forKey: .timeZone),
            streakReminderEnabled: try container.decode(Bool.self, forKey: .streakReminderEnabled),
            streakReminderLocalHour: try container.decode(Int.self, forKey: .streakReminderLocalHour),
            newClubBookNotificationsEnabled: try container.decode(Bool.self, forKey: .newClubBookNotificationsEnabled),
            // Additive field: an older API response has no milestone flag and means "on".
            milestoneNotificationEnabled: try container.decodeIfPresent(Bool.self, forKey: .milestoneNotificationEnabled) ?? true,
            lastPresentedChangelogSequence: try container.decode(Int.self, forKey: .lastPresentedChangelogSequence),
            // Additive fields: an older API response means the adult defaults.
            leaderboardParticipationEnabled: try container.decodeIfPresent(Bool.self, forKey: .leaderboardParticipationEnabled) ?? true,
            quietHoursEnabled: try container.decodeIfPresent(Bool.self, forKey: .quietHoursEnabled) ?? false
        )
    }
}
