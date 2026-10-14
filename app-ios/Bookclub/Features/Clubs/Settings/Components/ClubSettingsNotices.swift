import SwiftUI

/// Why the form may be masked or read-only.
struct ClubSettingsNotices: View {
    let club: APIClub
    let copy: BookclubCopy

    var body: some View {
        if club.isRestricted {
            BookclubNotice(text: copy.clubRestrictedNotice, tone: .info)
        }
        if club.isReadOnly {
            BookclubNotice(
                text: club.state == .closed
                    ? copy.clubClosedNotice
                    : copy.clubUnknownStateNotice,
                tone: .info
            )
        }
    }
}
