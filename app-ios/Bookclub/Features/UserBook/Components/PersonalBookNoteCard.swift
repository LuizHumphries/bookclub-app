import SwiftUI

/// One note: its text in the audience's accent, the audience control under it and a quiet
/// trash button beside it. The audience control is a slot.
struct PersonalBookNoteCard<AudienceChip: View>: View {
    let text: String
    let accent: BookclubAccent
    let deleteLabel: String
    let isWorking: Bool
    let onDelete: () -> Void
    @ViewBuilder let audienceChip: () -> AudienceChip

    @ScaledMetric(relativeTo: .body) private var firstLineHeight = BookclubTextStyle.bodyMd.lineHeight

    var body: some View {
        let firstLineHeight = firstLineHeight
        HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
            VStack(alignment: .leading, spacing: 0) {
                Text(text)
                    .bookclubText(.bodyMdStrong)
                    .foregroundStyle(accent.ink)
                    .fixedSize(horizontal: false, vertical: true)

                audienceChip()
            }
            .frame(maxWidth: .infinity, alignment: .leading)

            Button(action: onDelete) {
                // Quiet by default: a destructive action should not out-shout the note
                // it belongs to. The confirmation dialog carries the weight.
                Image(systemName: "trash")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(accent.ink)
                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    .contentShape(Rectangle())
            }
            .buttonStyle(BookclubPressStyle(scale: 0.9))
            .disabled(isWorking)
            .accessibilityLabel(deleteLabel)
            .alignmentGuide(.top) { _ in
                (BookclubSpace.tapTarget - firstLineHeight) / 2
            }
        }
        .padding(BookclubSpace.stackSm)
        .background(accent.fill)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
    }
}
