import PhotosUI
import SwiftUI

/// Which composer text field currently owns focus.
enum PageReactionComposerField { case text, altText }

/// Step 3: text/emoji or image/GIF with alt text. Media state lives in the host; the step
/// reports tool taps and removal through closures.
struct PageReactionComposerComposeStep: View {
    let copy: BookclubCopy
    let mediaData: Data?
    let isAnimatedMedia: Bool
    let isLoadingMedia: Bool
    @Binding var text: String
    @Binding var altText: String
    @Binding var photoItem: PhotosPickerItem?
    var focusedField: FocusState<PageReactionComposerField?>.Binding
    let onAddGIF: () -> Void
    let onRemoveMedia: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            Text(copy.reactionsComposeStep).bookclubText(.headlineSm).foregroundStyle(BookclubColor.onSurface)
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                TextField(
                    mediaData == nil ? copy.reactionsComposePlaceholder : copy.reactionsMediaCaption,
                    text: $text,
                    axis: .vertical
                )
                .lineLimit(3...8)
                .textFieldStyle(.plain)
                .bookclubText(.bodyLg)
                .accessibilityIdentifier("reactions.compose.text")
                .focused(focusedField, equals: .text)
                Divider()
                HStack(spacing: BookclubSpace.s1) {
                    PageReactionComposerToolButtons(copy: copy, photoItem: $photoItem, onAddGIF: onAddGIF)
                    Spacer(minLength: BookclubSpace.zero)
                }
            }
            .padding(BookclubSpace.s2)
            .background(BookclubColor.surfaceContainerLowest)
            .overlay {
                RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                    .stroke(BookclubColor.outlineVariant, lineWidth: BookclubRadius.hairline)
            }
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
            if let mediaData {
                PageReactionComposerMediaPreview(
                    data: mediaData,
                    isAnimated: isAnimatedMedia,
                    accessibilityText: altText.isEmpty ? copy.reactionsMediaAltText : altText,
                    removeLabel: copy.reactionsRemoveMedia,
                    onRemove: onRemoveMedia
                )
                Text(copy.reactionsMediaAltText)
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onSurface)
                TextField(copy.reactionsMediaAltText, text: $altText)
                    .textFieldStyle(.roundedBorder)
                    .focused(focusedField, equals: .altText)
            }
            if isLoadingMedia {
                BookclubNotice(text: copy.reactionsMediaLoading, leading: .progress)
            }
        }
    }
}
