import SwiftUI

/// Review row: a titled value with an Edit action that returns to its step.
struct PageReactionComposerReviewSection: View {
    let title: String
    let value: String
    let editLabel: String
    let onEdit: () -> Void

    var body: some View {
        HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
            VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                Text(title).bookclubText(.labelBold).foregroundStyle(BookclubColor.onSurfaceVariant)
                Text(value).bookclubText(.bodyMd).foregroundStyle(BookclubColor.onSurface)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            Button(editLabel, action: onEdit)
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
                .accessibilityLabel("\(editLabel) \(title)")
        }
        .padding(BookclubSpace.s2)
        .background(BookclubColor.surfaceContainer)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
    }
}
