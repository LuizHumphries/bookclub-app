import SwiftUI

struct BadgesFailureState: View {
    let copy: BookclubCopy
    let retry: () -> Void
    var body: some View {
        BookclubEmptyState(title: copy.badgesFailedTitle, message: copy.badgesFailedBody, glyph: "arrow.clockwise", accent: .cobalt) {
            Button(copy.clubRetry, action: retry)
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
        }
    }
}
