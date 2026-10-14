import SwiftUI

/// Empty feed state. Intentionally no CTA: Add reaction is already the primary action above the
/// feed when the route permits it.
struct ReactionsEmptyState: View {
    let scope: ReactionsScope
    let copy: BookclubCopy

    var body: some View {
        BookclubEmptyState(
            title: copy.reactionsEmptyTitle,
            message: scope == .club ? copy.reactionsClubEmptyBody : copy.reactionsYoursEmptyBody,
            glyph: "face.smiling",
            accent: .amber
        ) { EmptyView() }
    }
}
