import SwiftUI

/// Cover, title, subtitle and the author links at the top of the book details page.
struct SearchDetailHeader: View {
    let item: BookSearchItem
    let copy: BookclubCopy
    let showsAddAction: Bool
    let onSelectAuthor: (String) -> Void

    var body: some View {
    HStack(alignment: .top, spacing: BookclubSpace.gutter) {
        BookclubCover(title: item.title, url: item.coverURL, size: .lg)

        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            Text(item.title)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)

            if let subtitle = item.subtitle, !subtitle.isEmpty {
                Text(subtitle)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
            }

            if item.authors.isEmpty || !showsAddAction {
                // Read-only details (club picker) must not reach add actions via author results.
                Text(item.authorLine)
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
            } else {
                VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                    ForEach(item.authors, id: \.self) { author in
                        Button {
                            onSelectAuthor(author)
                        } label: {
                            Text(author)
                                .bookclubText(.labelBold)
                                .foregroundStyle(BookclubColor.primary)
                                .multilineTextAlignment(.leading)
                                .fixedSize(horizontal: false, vertical: true)
                                .frame(
                                    minHeight: BookclubSpace.tapTarget,
                                    alignment: .leading
                                )
                                .contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)
                        .accessibilityLabel(copy.searchAuthorAction(author))
                    }
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
    }
}
