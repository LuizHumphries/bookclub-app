import SwiftUI

/// Invitation rows with an optional refresh-failure notice above them.
struct ClubInvitationsList: View {
    let rows: [APIClubInvitation]
    let copy: BookclubCopy
    let showsRefreshFailure: Bool
    let canRevoke: Bool
    let isRevoking: (String) -> Bool
    let onRevoke: (APIClubInvitation) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            if showsRefreshFailure {
                BookclubNotice(text: copy.clubInvitationsRefreshFailed, isError: true)
            }

            BookclubCard(padding: 0) {
                ForEach(Array(rows.enumerated()), id: \.element.id) { index, invitation in
                    ClubInvitationRow(
                        invitation: invitation,
                        copy: copy,
                        canRevoke: canRevoke,
                        isRevoking: isRevoking(invitation.id),
                        onRevoke: { onRevoke(invitation) }
                    )

                    if index < rows.count - 1 {
                        BookclubRowDivider()
                    }
                }
            }
        }
    }
}
