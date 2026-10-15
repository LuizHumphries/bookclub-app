import SwiftUI

/// Library status changes content, never geometry. The base height scales once for the
/// current content-size category and is then shared by every status and skeleton state.
struct LibraryStatusSlot<Content: View>: View {
    @ViewBuilder let content: () -> Content

    var body: some View {
        ZStack(alignment: .leading) {
            // The actual label style is the measuring stick. It preserves one readable
            // line at large content sizes without letting status branches size themselves.
            Text(verbatim: "Ag")
                .bookclubText(.labelSm)
                .hidden()
                .accessibilityHidden(true)

            content()
        }
            .frame(minHeight: BookclubLibraryCardMetric.footerBaseHeight, alignment: .leading)
    }
}
