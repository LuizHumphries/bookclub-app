import SwiftUI

/// One "Read in / Planned for <year>" list: a header, the covers with titles, an honest
/// empty line, and a "Show more" while the server has another page.
struct ReadingGoalBookSection: View {
    struct Item: Identifiable, Equatable {
        let id: String
        let bookID: String
        let title: String
        let coverURL: URL?
    }

    let title: String
    let emptyText: String
    let items: [Item]
    let hasNextPage: Bool
    let isLoadingMore: Bool
    let copy: BookclubCopy
    let identifier: String
    let onOpen: (String) -> Void
    let onShowMore: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubSectionHeader(title: title)

            if items.isEmpty {
                Text(emptyText)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
            } else {
                BookclubCard {
                    VStack(spacing: 0) {
                        ForEach(Array(items.enumerated()), id: \.element.id) { index, item in
                            row(item)
                            if index < items.count - 1 {
                                BookclubRowDivider()
                            }
                        }
                    }
                }

                if hasNextPage {
                    Button(copy.readingGoalShowMore, action: onShowMore)
                        .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                        .disabled(isLoadingMore)
                }
            }
        }
        .accessibilityIdentifier(identifier)
    }

    private func row(_ item: Item) -> some View {
        Button { onOpen(item.bookID) } label: {
            HStack(spacing: BookclubSpace.s2) {
                BookclubCover(title: item.title, url: item.coverURL, size: .sm)
                    .accessibilityHidden(true)
                Text(item.title)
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
