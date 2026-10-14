import SwiftUI
import UIKit

/// `nil` selection renders a read-only preview; a Boolean renders a single-choice row.
struct SharedReadingBookOption: View {
    let book: APIClubBook
    var isSelected: Bool?

    var body: some View {
        BookclubSelectionSurface(
            rim: isSelected == true ? BookclubColor.primaryFixed : BookclubColor.surfaceContainerLow
        ) {
            HStack(spacing: BookclubSpace.gutter) {
                BookclubCover(title: book.book.title, url: book.book.coverURL, size: .sm)
                    .accessibilityHidden(true)
                VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                    Text(book.book.title)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)
                        .fixedSize(horizontal: false, vertical: true)
                    Text(book.book.authors.joined(separator: ", "))
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                if let isSelected {
                    Image(systemName: isSelected ? "checkmark.circle.fill" : "circle")
                        .bookclubIcon(BookclubIcon.xl)
                        .foregroundStyle(isSelected ? BookclubColor.primary : BookclubColor.outlineVariant)
                        .accessibilityHidden(true)
                }
            }
            .padding(BookclubSpace.gutter)
            .multilineTextAlignment(.leading)
        }
        .accessibilityElement(children: .combine)
    }
}
