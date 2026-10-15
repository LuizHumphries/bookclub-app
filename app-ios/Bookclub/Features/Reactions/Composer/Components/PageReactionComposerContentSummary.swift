import SwiftUI

/// Read-only rendering of the drafted `PageReactionContent` on the review step.
struct PageReactionComposerContentSummary: View {
    let copy: BookclubCopy
    let content: PageReactionContent
    let mediaData: Data?
    let isAnimatedMedia: Bool

    var body: some View {
        switch content {
        case let .text(value): Text(value).bookclubText(.bodyLg).foregroundStyle(BookclubColor.onSurface)
        case let .emoji(value): Text(value).font(.system(size: BookclubIcon.lg))
        case let .image(_, altText, caption), let .gif(_, altText, caption):
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                if let mediaData {
                    PageReactionMediaView(data: mediaData, animated: isAnimatedMedia)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .frame(maxHeight: BookclubSpace.s6 * 5)
                        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
                        .accessibilityLabel(altText)
                }
                if let caption, !caption.isEmpty {
                    Text(caption)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
                Text(copy.reactionsMediaAltText)
                    .bookclubText(.labelSm)
                    .fontWeight(.semibold)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                Text(altText)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            }
        }
    }
}
