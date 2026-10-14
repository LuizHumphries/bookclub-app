import SwiftUI

/// Step 2: the single page the reaction is attached to.
struct PageReactionComposerPagesStep: View {
    let copy: BookclubCopy
    let pageCount: Int
    let isInvalid: Bool
    @Binding var startPage: String

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            Text(copy.reactionsPagesStep).bookclubText(.headlineSm).foregroundStyle(BookclubColor.onSurface)
            Text(copy.reactionsPageBounds(pageCount))
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
            ReactionPageNumberField(
                label: copy.reactionsPagePlaceholder,
                accent: .amber,
                prominent: true,
                text: $startPage
            )
            .frame(maxWidth: .infinity)
            if isInvalid {
                Text(copy.reactionsPageInvalid).bookclubText(.labelSm).foregroundStyle(BookclubColor.error)
            }
        }
    }
}
