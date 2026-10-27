import SwiftUI

/// One list of goal books, filtered by completion in the selected year.
struct ReadingGoalBookSection: View {
    let books: [ReadingGoalBook]
    let copy: BookclubCopy
    let onOpen: (String) -> Void

    @State private var showRead = false

    private var visibleBooks: [ReadingGoalBook] {
        books.filter { $0.finishedInGoalYear == showRead }
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubSectionHeader(title: copy.readingGoalSelectedBooks)
                .accessibilityIdentifier("reading-goal.books")
            Text(copy.readingGoalSelectionHint)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)
            HStack(spacing: BookclubSpace.s1) {
                BookclubChip(label: copy.readingGoalToReadTab, isSelected: !showRead) { showRead = false }
                    .accessibilityIdentifier("reading-goal.tab.to-read")
                BookclubChip(label: copy.readingGoalReadTab, isSelected: showRead) { showRead = true }
                    .accessibilityIdentifier("reading-goal.tab.read")
            }
            if visibleBooks.isEmpty {
                Text(showRead ? copy.readingGoalNoBooksRead : copy.readingGoalNoBooksToRead)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
            } else {
                BookclubCard {
                    VStack(spacing: 0) {
                        ForEach(Array(visibleBooks.enumerated()), id: \.element.id) { index, book in
                            row(book)
                            if index < visibleBooks.count - 1 { BookclubRowDivider() }
                        }
                    }
                }
            }
        }
    }

    private func row(_ book: ReadingGoalBook) -> some View {
        Button { onOpen(book.userBookId) } label: {
            HStack(spacing: BookclubSpace.s2) {
                BookclubCover(title: book.title, url: book.coverURL, size: .sm).accessibilityHidden(true)
                Text(book.title)
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onSurface)
                    .multilineTextAlignment(.leading)
                    .frame(maxWidth: .infinity, alignment: .leading)
                Image(systemName: "chevron.right")
                    .bookclubIcon(BookclubIcon.xs)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            }
            .padding(BookclubSpace.stackSm)
            .frame(maxWidth: .infinity, minHeight: BookclubSpace.tapTarget, alignment: .leading)
        }
        .buttonStyle(BookclubPressStyle())
    }
}
