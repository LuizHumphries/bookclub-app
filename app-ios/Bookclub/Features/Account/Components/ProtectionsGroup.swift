import SwiftUI

/// Read-only reflection of the server-owned defaults (quiet hours, leaderboard). The
/// API sets them from the account's age band; the client never sends these fields.
struct ProtectionsGroup: View {
    let copy: BookclubCopy
    let settings: EngagementSettings

    var body: some View {
        BookclubSettingsGroup(title: copy.accountSectionProtections) {
            row(
                title: copy.protectionsQuietHoursTitle,
                note: copy.protectionsQuietHoursNote,
                value: settings.quietHoursEnabled ? copy.protectionsOnValue : copy.protectionsOffValue,
                id: "account.protections.quiet-hours"
            )
            BookclubRowDivider()
            row(
                title: copy.protectionsLeaderboardTitle,
                note: copy.protectionsLeaderboardNote,
                value: settings.leaderboardParticipationEnabled
                    ? copy.protectionsVisibleValue : copy.protectionsHiddenValue,
                id: "account.protections.leaderboard"
            )
        }
        .accessibilityIdentifier("account.protections")
    }

    private func row(title: String, note: String, value: String, id: String) -> some View {
        BookclubSettingsRow(title: title, note: note) {
            Text(value)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
        }
        .accessibilityElement(children: .combine)
        .accessibilityIdentifier(id)
    }
}
