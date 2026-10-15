import SwiftUI

/// Prompts the reader to settle past reads that are still waiting for a review.
struct ClubPastReadReviewBanner: View {
    let copy: BookclubCopy
    let onReview: () -> Void

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding, fill: BookclubColor.tertiaryTint10) {
            HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                Label(copy.clubPastReadReviewNotice, systemImage: "checklist")
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .frame(maxWidth: .infinity, alignment: .leading)

                Button(copy.clubPastReadReviewAction) {
                    onReview()
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .sm))
            }
        }
        .accessibilityElement(children: .contain)
    }
}
