import SwiftUI

/// The club could not be loaded and nothing is cached: a message and a retry.
struct ClubDetailErrorState: View {
    let copy: BookclubCopy
    let message: String
    let isRetrying: Bool
    let onRetry: () -> Void

    var body: some View {
        BookclubEmptyState(
            title: copy.clubLoadFailedTitle,
            message: message,
            glyph: "person.2",
            accent: .lagoon
        ) {
            Button(copy.clubRetry) { onRetry() }
                .buttonStyle(
                    BookclubButtonStyle(
                        variant: .solid,
                        size: .md,
                        isLoading: isRetrying
                    )
                )
        }
    }
}
