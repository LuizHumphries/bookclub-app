import SwiftUI

/// One previous reading with its delete control.
struct PersonalBookHistoryRow: View {
    let item: PersonalBookHistoryItem
    let onDelete: () -> Void

    var body: some View {
        HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                Text(item.period)
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(item.detail)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .lineLimit(2)
            }
            .frame(maxWidth: .infinity, alignment: .leading)

            Button(action: onDelete) {
                Image(systemName: "xmark")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(BookclubColor.error)
                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    .contentShape(Rectangle())
            }
            .buttonStyle(BookclubPressStyle())
            .accessibilityLabel(item.deleteLabel)
        }
        .padding(.horizontal, BookclubSpace.cardPadding)
        .padding(.vertical, BookclubSpace.stackSm)
    }
}
