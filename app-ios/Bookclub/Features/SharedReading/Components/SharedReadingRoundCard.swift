import Foundation
import SwiftUI

/// Current round summary. Manager actions and the viewer's pending selection are slotted in.
struct SharedReadingRoundCard<Content: View>: View {
    let state: SharedReadingRoundState
    let title: String
    let deadlineText: String
    let copy: BookclubCopy
    @ViewBuilder let content: () -> Content

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                let roundStatus: (label: String, systemImage: String) = switch state {
                case .active: (copy.sharedReadingNow, "book.fill")
                case .scheduled: (copy.sharedReadingStartsSoon, "calendar")
                case .finalized, .unknown:
                    (copy.sharedReadingStateUnavailable, "questionmark.circle")
                }
                Label(roundStatus.label, systemImage: roundStatus.systemImage)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.primary)

                Text(title)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(deadlineText)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)

                content()
            }
        }
        .frame(maxWidth: .infinity, alignment: .center)
    }
}
