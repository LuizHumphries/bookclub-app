import SwiftUI

/// The composer's single emoji slot: a button that opens the emoji picker and shows the chosen
/// emoji once there is one.
struct PageReactionComposerToolButtons: View {
    let copy: BookclubCopy
    let emoji: String?
    let onOpenEmoji: () -> Void

    var body: some View {
        Button(action: onOpenEmoji) {
            if let emoji {
                Text(emoji)
                    .font(.system(size: BookclubIcon.lg))
                    .frame(minWidth: BookclubSpace.tapTarget, minHeight: BookclubSpace.tapTarget)
                    .background(BookclubAccent.sunset.fill, in: Capsule())
            } else {
                Label {
                    Text(copy.reactionComposerEmojiLabel).lineLimit(1)
                } icon: {
                    Image(systemName: "face.smiling")
                        .font(.system(size: BookclubIcon.md, weight: .medium))
                }
                .bookclubText(.labelSm)
                .frame(minHeight: BookclubSpace.tapTarget)
                .padding(.horizontal, BookclubSpace.s2)
                .foregroundStyle(BookclubAccent.sunset.ink)
                .background(BookclubAccent.sunset.fill, in: Capsule())
                .contentShape(Capsule())
            }
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(emoji.map(copy.reactionComposerEmojiSelectedLabel) ?? copy.reactionComposerEmojiLabel)
        .accessibilityIdentifier("reaction.composer.emoji")
    }
}
