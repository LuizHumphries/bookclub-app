import SwiftUI

struct BadgesEmptyState: View {
    let copy: BookclubCopy
    var body: some View {
        // intentionally no CTA: badges are a session-owned read-only catalogue; an empty catalogue has no action to perform.
        BookclubEmptyState(title: copy.badgesEmptyTitle, message: copy.badgesEmptyBody, glyph: "seal", accent: .cobalt) {
            EmptyView()
        }
    }
}
