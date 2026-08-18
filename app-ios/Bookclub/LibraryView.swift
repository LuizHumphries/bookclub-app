import SwiftUI

/// Every book the reader has added, filtered by the state its reading record is in.
///
/// A grid of covers, because the cover is how a teenager finds a book again — the
/// filter chips are the only chrome.
struct LibraryView: View {
    let store: LibraryStore
    let onNavigate: (HomeRoute) -> Void

    @Environment(AppSettings.self) private var settings
    @State private var filter: LibraryFilter = .reading

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    private func label(for filter: LibraryFilter) -> String {
        switch filter {
        case .reading: return copy.libraryFilterReading
        case .finished: return copy.libraryFilterFinished
        case .all: return copy.libraryFilterAll
        }
    }

    /// Two columns at 84pt covers with a 16pt gutter, so the grid keeps its rhythm when
    /// text scales up instead of reflowing to one column.
    private let columns = [
        GridItem(.flexible(), spacing: BookclubSpace.gutter, alignment: .topLeading),
        GridItem(.flexible(), spacing: BookclubSpace.gutter, alignment: .topLeading)
    ]

    var body: some View {
        BookclubPage(showsPattern: false) {
            Text(copy.libraryTitle)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)

            if store.library.isEmpty {
                BookclubEmptyState(
                    title: copy.libraryEmptyTitle,
                    message: copy.libraryEmptyBody
                ) {
                    Button(copy.addFirstBook) { onNavigate(.search) }
                        .buttonStyle(
                            BookclubButtonStyle(variant: .solid, size: .md, fullWidth: false)
                        )
                }
            } else {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: BookclubSpace.s1) {
                        ForEach(LibraryFilter.allCases) { option in
                            BookclubChip(label: label(for: option), isSelected: filter == option) {
                                filter = option
                            }
                        }
                    }
                }
                .scrollClipDisabled()

                let entries = store.entries(for: filter)

                if entries.isEmpty {
                    Text(copy.libraryFilterEmpty)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .padding(.top, BookclubSpace.s1)
                } else {
                    LazyVGrid(columns: columns, alignment: .leading, spacing: BookclubSpace.stackMd) {
                        ForEach(entries) { entry in
                            LibraryTile(entry: entry, copy: copy)
                        }
                    }
                }
            }
        }
    }
}

private struct LibraryTile: View {
    let entry: LibraryEntry
    let copy: BookclubCopy

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            BookclubCover(title: entry.book.title, url: entry.book.coverURL, size: .md)

            VStack(alignment: .leading, spacing: 2) {
                Text(entry.book.title)
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onSurface)
                    .lineLimit(2)
                    .fixedSize(horizontal: false, vertical: true)

                Text(entry.book.author)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .lineLimit(1)
            }

            if entry.isFinished {
                Text(copy.libraryFinishedBadge)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.tertiary)
            } else if let progress = entry.progress {
                BookclubProgressBar(fraction: progress, showsPercent: false)
                    .frame(width: BookclubCover.Size.md.width)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}
