import Foundation
import Observation
import SwiftUI

struct ClubInvitationRow: View {
    let invitation: APIClubInvitation
    let copy: BookclubCopy
    let canRevoke: Bool
    let isRevoking: Bool
    let onRevoke: () -> Void

    private var presentation: ClubInvitationStatusPresentation {
        .make(status: invitation.typedStatus, copy: copy)
    }

    private var canRevokeRow: Bool { canRevoke && invitation.typedStatus == .open }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                BookclubStatusBadge(label: presentation.label, tone: presentation.tone.bookclubTone)
                Spacer(minLength: 0)
                if isRevoking {
                    ProgressView()
                        .tint(BookclubColor.primary)
                        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                        .accessibilityLabel(copy.clubInvitationRevokeAction)
                }
            }

            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                Text(copy.clubInvitationCreated(invitation.localizedCreatedDate(copy: copy)))
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurface)

                if invitation.typedStatus == .open || invitation.typedStatus == .expired {
                    Text(copy.clubInvitationExpires(invitation.localizedExpiryDate(copy: copy)))
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
            }

            if let explanation = presentation.explanation {
                Text(explanation)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
            }

            if canRevokeRow {
                Button(action: onRevoke) {
                    Text(copy.clubInvitationRevokeAction)
                        .frame(minHeight: BookclubSpace.tapTarget, alignment: .leading)
                }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
                .disabled(isRevoking)
                .accessibilityLabel(copy.clubInvitationRevokeAction)
            }
        }
        .padding(BookclubSpace.cardPadding)
        .frame(maxWidth: .infinity, alignment: .leading)
        .accessibilityElement(children: .contain)
    }
}
