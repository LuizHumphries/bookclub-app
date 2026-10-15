import SwiftUI

/// Title, step counter and navigation controls. Accessibility text sizes stack the title
/// under the controls so neither side is truncated.
struct PageReactionComposerHeader: View {
    let title: String
    let progressLabel: String
    let showsBack: Bool
    let isAccessibilitySize: Bool
    let backLabel: String
    let dismissLabel: String
    let onBack: () -> Void
    let onDismiss: () -> Void

    var body: some View {
        if isAccessibilitySize {
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                    if showsBack { PageReactionComposerBackButton(label: backLabel, onBack: onBack) }
                    Spacer(minLength: BookclubSpace.zero)
                    PageReactionComposerStepCounter(label: progressLabel)
                    PageReactionComposerCloseButton(label: dismissLabel, onDismiss: onDismiss)
                }
                Text(title)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .fixedSize(horizontal: false, vertical: true)
            }
        } else {
            HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                if showsBack { PageReactionComposerBackButton(label: backLabel, onBack: onBack) }
                Text(title)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .fixedSize(horizontal: false, vertical: true)
                Spacer()
                PageReactionComposerStepCounter(label: progressLabel)
                PageReactionComposerCloseButton(label: dismissLabel, onDismiss: onDismiss)
            }
        }
    }
}
