import SwiftUI

/// The cover beside the book's title, author and state badge. Android counterpart:
/// `ClubVaultBookHeader`.
struct ClubVaultBookHeader: View {
    let book: APIClubBook
    let copy: BookclubCopy
    let focus: AccessibilityFocusState<ClubVaultAccessibilityFocus?>.Binding

    var body: some View {
        HStack(alignment: .top, spacing: BookclubSpace.stackMd) {
            BookclubCover(title: book.book.title, url: book.book.coverURL, size: .hero)

            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                Text(book.book.title)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .fixedSize(horizontal: false, vertical: true)
                    .accessibilityFocused(focus, equals: .bookState)

                Text(book.book.authorLine)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                if book.typedState == .archived {
                    BookclubStatusBadge(label: copy.clubArchivedBook, tone: .neutral)
                } else if book.typedState == .pastRead {
                    BookclubStatusBadge(label: copy.clubReadingFinished, tone: .progress)
                } else if case .unknown = book.typedState {
                    BookclubStatusBadge(label: copy.clubBookStateUnavailable, tone: .neutral)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}
