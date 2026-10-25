import SwiftUI

/// Read-only rendering of the drafted `PageReactionContent` on the review step.
struct PageReactionComposerContentSummary: View {
    let content: PageReactionContent

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            if let text = content.bodyText {
                Text(text).bookclubText(.bodyLg).foregroundStyle(BookclubColor.onSurface)
            }
            if let emoji = content.attachedEmoji {
                Text(emoji).font(.system(size: BookclubIcon.lg))
            }
        }
    }
}
