import SwiftUI

/// A selectable book in the day log form.
struct StreakDayLogBookRow: View {
    let book: LibraryBook
    let isSelected: Bool
    let onSelect: () -> Void

    var body: some View {
        let selected = isSelected
        Button {
            onSelect()
        } label: {
            HStack(spacing: BookclubSpace.s1) {
                Image(systemName: selected ? "checkmark.circle.fill" : "circle")
                    .bookclubIcon(BookclubIcon.md)
                    .foregroundStyle(selected ? BookclubColor.primary : BookclubColor.onSurfaceVariant)
                VStack(alignment: .leading, spacing: 0) {
                    Text(book.title)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.onSurface)
                        .lineLimit(2)
                    Text(book.author)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .lineLimit(1)
                }
                Spacer(minLength: 0)
            }
            .frame(maxWidth: .infinity, minHeight: BookclubSpace.tapTarget, alignment: .leading)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(book.title)
        .accessibilityAddTraits(selected ? [.isButton, .isSelected] : .isButton)
        .accessibilityIdentifier("home.streak.daylog.book.\(book.id)")
    }
}
