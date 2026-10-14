import SwiftUI

/// The Reviews tab before a review exists: an invitation to write it.
struct PersonalBookReviewEmpty: View {
    let emptyText: String
    let createLabel: String
    let canWrite: Bool
    let onCreate: () -> Void

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                Text(emptyText)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                Button(createLabel, action: onCreate)
                    .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md, fullWidth: true))
                    .disabled(!canWrite)
                    .accessibilityIdentifier("review.create")
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}
