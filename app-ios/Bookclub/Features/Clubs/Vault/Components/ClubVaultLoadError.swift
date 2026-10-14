import SwiftUI

/// The empty state for a club book that could not be loaded, with its retry.
struct ClubVaultLoadError: View {
    let copy: BookclubCopy
    let message: String
    let onRetry: () -> Void

    var body: some View {
        BookclubEmptyState(
            title: copy.clubLoadFailedTitle,
            message: message,
            glyph: "book.closed",
            accent: .lagoon
        ) {
            Button(copy.clubRetry) { onRetry() }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
        }
    }
}
