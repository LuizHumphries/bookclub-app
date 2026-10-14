import SwiftUI

/// Row that opens the club's invitations.
struct ClubSettingsInvitationsLink: View {
    let clubID: String
    let service: ClubService
    let copy: BookclubCopy
    let onClubUpdated: @MainActor (APIClub) -> Void

    var body: some View {
        NavigationLink {
            ClubInvitationsView(
                clubID: clubID,
                service: service,
                onClubUpdated: onClubUpdated
            )
        } label: {
            HStack(spacing: BookclubSpace.stackSm) {
                Image(systemName: "envelope.badge")
                    .bookclubIcon(BookclubIcon.md)
                    .foregroundStyle(BookclubColor.primary)
                Text(copy.clubInvitationsAction)
                    .bookclubText(.headlineSm)
                    .foregroundStyle(BookclubColor.onSurface)
                Spacer(minLength: 0)
                Image(systemName: "chevron.right")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            }
            .frame(minHeight: BookclubSpace.tapTarget)
            .contentShape(Rectangle())
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityIdentifier("club.settings.invitations")
    }
}
