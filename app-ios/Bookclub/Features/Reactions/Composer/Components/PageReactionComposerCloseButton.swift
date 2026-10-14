import SwiftUI

/// Trailing close control of the composer header.
struct PageReactionComposerCloseButton: View {
    let label: String
    let onDismiss: () -> Void

    var body: some View {
        Button(action: onDismiss) {
            Image(systemName: "xmark")
                .bookclubIcon(BookclubIcon.md)
                .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(label)
    }
}
