import SwiftUI

/// A verified address is a confirmed permission boundary, so it carries the
/// cobalt role tone and seal instead of receding as a neutral metadata chip.
struct VerificationBadge: View {
    let isVerified: Bool
    let copy: BookclubCopy

    var body: some View {
        BookclubStatusBadge(
            label: isVerified ? copy.accountEmailVerified : copy.accountEmailUnverified,
            tone: isVerified ? .primary : .neutral,
            systemImage: isVerified ? "checkmark.seal.fill" : "envelope.badge"
        )
    }
}
