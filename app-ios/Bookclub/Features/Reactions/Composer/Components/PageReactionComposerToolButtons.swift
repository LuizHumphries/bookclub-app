import PhotosUI
import SwiftUI

/// Image (photo library) and GIF (file importer) entry points. They stack vertically when the
/// pills do not fit on one line.
struct PageReactionComposerToolButtons: View {
    let copy: BookclubCopy
    @Binding var photoItem: PhotosPickerItem?
    let onAddGIF: () -> Void

    var body: some View {
        ViewThatFits(in: .horizontal) {
            HStack(spacing: BookclubSpace.s1) {
                imageTool
                gifTool
            }
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                imageTool
                gifTool
            }
        }
    }

    private var imageTool: some View {
        PhotosPicker(selection: $photoItem, matching: .images) {
            PageReactionComposerMediaPill(title: copy.reactionsAddImage, icon: "photo", accent: .lagoon)
        }
        .bookclubText(.labelSm)
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(copy.reactionsAddImage)
    }

    private var gifTool: some View {
        Button(action: onAddGIF) {
            PageReactionComposerMediaPill(title: copy.reactionsAddGIF, icon: "play.rectangle", accent: .sunset)
        }
        .bookclubText(.labelSm)
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(copy.reactionsAddGIF)
    }
}
