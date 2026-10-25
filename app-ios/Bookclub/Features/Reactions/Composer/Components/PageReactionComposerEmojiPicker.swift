import SwiftUI

/// Fixed set offered by the composer's single emoji slot.
enum PageReactionEmojiPalette {
    static let all: [String] = [
        "😀", "😂", "🥹", "😍", "🥰", "😭",
        "😮", "🤯", "😡", "😢", "🤔", "🙄",
        "🔥", "❤️", "💔", "✨", "👏", "🙌",
        "👍", "👎", "🎉", "📚", "😴", "🤩"
    ]
}

/// Small sheet with a grid of common emoji and a clear option. Choosing one reports it and the
/// host dismisses the sheet.
struct PageReactionComposerEmojiPicker: View {
    let copy: BookclubCopy
    let selected: String?
    let onSelect: (String) -> Void
    let onClear: () -> Void

    private let columns = [GridItem(.adaptive(minimum: BookclubSpace.tapTarget), spacing: BookclubSpace.s1)]

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            Text(copy.reactionComposerEmojiPickerTitle)
                .bookclubText(.headlineSm)
                .foregroundStyle(BookclubColor.onSurface)
                .accessibilityAddTraits(.isHeader)
            LazyVGrid(columns: columns, spacing: BookclubSpace.s1) {
                ForEach(PageReactionEmojiPalette.all, id: \.self) { emoji in
                    Button { onSelect(emoji) } label: {
                        Text(emoji)
                            .font(.system(size: BookclubIcon.lg))
                            .frame(minWidth: BookclubSpace.tapTarget, minHeight: BookclubSpace.tapTarget)
                            .background(
                                selected == emoji ? BookclubColor.surfaceContainerHigh : Color.clear,
                                in: RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                            )
                    }
                    .buttonStyle(BookclubPressStyle())
                    .accessibilityLabel(emoji)
                    .accessibilityAddTraits(selected == emoji ? .isSelected : [])
                }
            }
            if selected != nil {
                Button(action: onClear) {
                    Text(copy.reactionComposerEmojiClear)
                }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                .accessibilityIdentifier("reaction.composer.emoji.clear")
            }
        }
        .padding(.horizontal, BookclubSpace.pageHorizontalInset)
        .padding(.top, BookclubSpace.s3)
        .padding(.bottom, BookclubSpace.s2)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(BookclubColor.surface)
    }
}
