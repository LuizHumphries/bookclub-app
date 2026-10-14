import SwiftUI

/// Leading chevron of the composer header that returns to the previous step.
struct PageReactionComposerBackButton: View {
    let label: String
    let onBack: () -> Void

    var body: some View {
        Button(action: onBack) {
            Image(systemName: "chevron.left")
                .bookclubIcon(BookclubIcon.md)
                .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(label)
    }
}
