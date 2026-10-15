import SwiftUI

/// Empty invitations screen. `onRetry` is present for the failure variants and
/// absent for the plain empty list, which has no action.
struct ClubInvitationsEmptyState: View {
    let title: String
    let message: String
    let retryLabel: String
    let onRetry: (() -> Void)?

    var body: some View {
        BookclubEmptyState(
            title: title,
            message: message,
            glyph: "envelope",
            accent: .lagoon
        ) {
            if let onRetry {
                Button(retryLabel, action: onRetry)
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
            }
        }
    }
}
