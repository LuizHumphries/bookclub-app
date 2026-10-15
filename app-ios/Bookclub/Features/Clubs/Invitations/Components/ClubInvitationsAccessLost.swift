import SwiftUI

/// Shown when the viewer can no longer manage invitations for the club.
struct ClubInvitationsAccessLost: View {
    let copy: BookclubCopy
    let onBack: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            BookclubNotice(text: copy.clubInvitationsLostAccess, isError: true)

            Button(copy.backAction, action: onBack)
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                .accessibilityLabel(copy.backAction)
        }
    }
}
