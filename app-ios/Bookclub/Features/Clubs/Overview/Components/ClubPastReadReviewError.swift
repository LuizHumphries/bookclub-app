import SwiftUI

/// The pending past-read reviews failed to load: the message and a retry.
struct ClubPastReadReviewError: View {
    let copy: BookclubCopy
    let message: String
    let isLoading: Bool
    let onRetry: () -> Void

    var body: some View {
        BookclubNotice(text: message, isError: true)
        Button(copy.clubPastReadReviewRetry) {
            onRetry()
        }
        .buttonStyle(
            BookclubButtonStyle(
                variant: .text,
                size: .md,
                isLoading: isLoading
            )
        )
        .disabled(isLoading)
    }
}
