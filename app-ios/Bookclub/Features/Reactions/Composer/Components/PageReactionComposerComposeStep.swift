import SwiftUI

/// Step 3: text plus at most one emoji, with a visible character counter. Draft state lives in
/// the host; the step reports the emoji tap through a closure.
struct PageReactionComposerComposeStep: View {
    let copy: BookclubCopy
    @Binding var text: String
    let emoji: String?
    let characterCount: Int
    var focusedField: FocusState<PageReactionComposerField?>.Binding
    let onOpenEmoji: () -> Void

    private var isAtLimit: Bool { characterCount >= PageReactionLimit.characters }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            Text(copy.reactionsComposeStep).bookclubText(.headlineSm).foregroundStyle(BookclubColor.onSurface)
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                TextField(copy.reactionsComposePlaceholder, text: $text, axis: .vertical)
                    .lineLimit(3...8)
                    .textFieldStyle(.plain)
                    .bookclubText(.bodyLg)
                    .accessibilityIdentifier("reaction.composer.text")
                    .focused(focusedField, equals: .text)
                Divider()
                HStack(spacing: BookclubSpace.s1) {
                    PageReactionComposerToolButtons(copy: copy, emoji: emoji, onOpenEmoji: onOpenEmoji)
                    Spacer(minLength: BookclubSpace.zero)
                    Text("\(characterCount)/\(PageReactionLimit.characters)")
                        .bookclubText(.labelSm)
                        .foregroundStyle(isAtLimit ? BookclubColor.error : BookclubColor.onSurfaceVariant)
                        .monospacedDigit()
                        .accessibilityLabel(copy.reactionComposerCounter(count: characterCount))
                        .accessibilityIdentifier("reaction.composer.counter")
                }
            }
            .padding(BookclubSpace.s2)
            .background(BookclubColor.surfaceContainerLowest)
            .overlay {
                RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                    .stroke(BookclubColor.outlineVariant, lineWidth: BookclubRadius.hairline)
            }
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
        }
    }
}
