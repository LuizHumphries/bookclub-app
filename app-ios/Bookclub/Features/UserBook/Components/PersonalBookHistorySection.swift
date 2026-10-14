import SwiftUI

/// One previous reading, already localized.
struct PersonalBookHistoryItem: Identifiable {
    let id: String
    let period: String
    let detail: String
    let deleteLabel: String
}

/// The reader's earlier passes at this book, newest first, each with a delete control.
struct PersonalBookHistorySection: View {
    let title: String
    let items: [PersonalBookHistoryItem]
    let onDelete: (String) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubSectionHeader(title: title)

            BookclubCard {
                VStack(spacing: 0) {
                    ForEach(Array(items.enumerated()), id: \.element.id) { index, item in
                        PersonalBookHistoryRow(item: item) { onDelete(item.id) }

                        if index < items.count - 1 {
                            BookclubRowDivider()
                        }
                    }
                }
            }
        }
    }
}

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
