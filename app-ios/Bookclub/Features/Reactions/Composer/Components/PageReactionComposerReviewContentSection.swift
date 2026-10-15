import SwiftUI

/// Review card for the drafted content; the summary is supplied as a slot.
struct PageReactionComposerReviewContentSection<Summary: View>: View {
    let title: String
    let editLabel: String
    let onEdit: () -> Void
    @ViewBuilder let summary: Summary

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                Text(title)
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .frame(maxWidth: .infinity, alignment: .leading)
                Button(editLabel, action: onEdit)
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
                    .accessibilityLabel("\(editLabel) \(title)")
            }
            summary
        }
        .padding(BookclubSpace.s2)
        .background(BookclubColor.surfaceContainer)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
    }
}
