import SwiftUI

/// Draft image/GIF preview with its remove control.
struct PageReactionComposerMediaPreview: View {
    let data: Data
    let isAnimated: Bool
    let accessibilityText: String
    let removeLabel: String
    let onRemove: () -> Void

    var body: some View {
        HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
            PageReactionMediaView(data: data, animated: isAnimated)
                .frame(maxWidth: .infinity, minHeight: 80, maxHeight: BookclubSpace.s6 * 5, alignment: .leading)
                .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
                .accessibilityLabel(accessibilityText)
            Button(action: onRemove) {
                Image(systemName: "xmark.circle.fill").bookclubIcon(BookclubIcon.md)
            }
            .buttonStyle(BookclubPressStyle())
            .accessibilityLabel(removeLabel)
        }
    }
}
