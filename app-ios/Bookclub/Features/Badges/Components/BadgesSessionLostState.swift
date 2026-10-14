import SwiftUI

struct BadgesSessionLostState: View {
    let copy: BookclubCopy

    var body: some View {
        // intentionally no CTA: session loss is handled by the authenticated shell; this state has no local recovery action.
        BookclubEmptyState(
            title: copy.badgesFailedTitle,
            message: copy.badgesFailedBody,
            glyph: "person.crop.circle.badge.xmark",
            accent: .cobalt
        ) {
            EmptyView()
        }
    }
}
