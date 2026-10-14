import SwiftUI

/// The arrow never sits naked beside the label; it rides in its own well on the button's edge.
struct WhatIsNewTrailingGlyph: View {
    let name: String

    var body: some View {
        Image(systemName: name)
            .bookclubIcon(BookclubIcon.sm)
            .frame(width: BookclubChangelogMetric.trailingIconWell, height: BookclubChangelogMetric.trailingIconWell)
            .background(BookclubColor.onPrimary.opacity(BookclubChangelogMetric.trailingIconWellOpacity), in: Circle())
            .accessibilityHidden(true)
    }
}
