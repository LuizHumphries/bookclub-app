import SwiftUI

/// Every book the reader has added, filtered by the state its reading record is in.
///
/// A grid of covers, because the cover is how a teenager finds a book again — the
/// filter chips are the only chrome.
struct LibraryView: View {
    let store: LibraryStore
    var namespace: Namespace.ID?
    @Binding var filter: LibraryFilter
    let onNavigate: (HomeRoute) -> Void
    let onOpenBook: (String) -> Void

    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    private func label(for filter: LibraryFilter) -> String {
        switch filter {
        case .reading: return copy.libraryFilterReading
        case .wantToRead: return copy.libraryFilterWantToRead
        case .finished: return copy.libraryFilterFinished
        case .all: return copy.libraryFilterAll
        }
    }

    /// Two columns whose covers take the whole column width. The 1.5 ratio then fixes
    /// the height, so the two tiles in a row always line up.
    private let columns = [
        GridItem(.flexible(), spacing: BookclubSpace.stackSm, alignment: .top),
        GridItem(.flexible(), spacing: BookclubSpace.stackSm, alignment: .top)
    ]

    var body: some View {
        BookclubPage(showsPattern: false) {
            Text(copy.libraryTitle)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)

            if store.loadFailed {
                BookclubEmptyState(
                    title: copy.libraryEmptyTitle,
                    message: copy.libraryLoadFailed,
                    glyph: "arrow.clockwise",
                    accent: .clay
                ) {
                    Button(copy.libraryRetry) {
                        Task { await store.reload() }
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md, fullWidth: false))
                }
            } else if store.books.isEmpty {
                if store.isLoading {
                    ProgressView()
                        .tint(BookclubColor.primary)
                        .frame(maxWidth: .infinity, alignment: .center)
                        .padding(.top, BookclubSpace.stackLg)
                } else {
                    BookclubEmptyState(
                        title: copy.libraryEmptyTitle,
                        message: copy.libraryEmptyBody,
                        glyph: "books.vertical",
                        accent: .moss
                    ) {
                        Button(copy.addFirstBook) { onNavigate(.search) }
                            .buttonStyle(
                                BookclubButtonStyle(variant: .solid, size: .md, fullWidth: false)
                            )
                    }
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
                    LazyVGrid(
                        columns: columns,
                        alignment: .leading,
                        spacing: BookclubSpace.stackSm
                    ) {
                        ForEach(Array(entries.enumerated()), id: \.element.id) { index, entry in
                            LibraryTile(
                                entry: entry,
                                copy: copy,
                                namespace: namespace,
                                onOpen: { onOpenBook(entry.id) }
                            )
                            .bookclubEntrance(index)
                        }
                    }
                    .animation(BookclubMotion.standard, value: entries.map(\.id))
                }
            }
        }
        .task { await store.loadIfNeeded() }
        .refreshable { await store.reload() }
    }
}

/// A card whose subject is the cover. Title and author live under it in a slot of fixed
/// height, so two tiles side by side line up whether one is called *It* and the other
/// *The Strange Case of Dr Jekyll and Mr Hyde*.
private struct LibraryTile: View {
    let entry: LibraryBook
    let copy: BookclubCopy
    var namespace: Namespace.ID?
    let onOpen: () -> Void

    var body: some View {
        Button(action: onOpen) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                cover

                VStack(alignment: .leading, spacing: 2) {
                    Text(entry.title)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.onSurface)
                        .lineLimit(2, reservesSpace: true)
                        .multilineTextAlignment(.leading)

                    Text(entry.author)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .lineLimit(1)
                }
                .frame(maxWidth: .infinity, alignment: .leading)

                footer
            }
            .padding(BookclubSpace.stackSm)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(BookclubColor.surfaceContainerLowest)
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
            .bookclubShadow(.level1)
        }
        .buttonStyle(BookclubPressStyle())
    }

    @ViewBuilder
    private var cover: some View {
        let art = BookclubCover(
            title: entry.title,
            url: entry.coverURL,
            size: .md,
            fillsWidth: true
        )

        if let namespace {
            art.bookclubZoomSource(id: entry.id, in: namespace)
        } else {
            art
        }
    }

    /// One line, always present: a finished book says so, an open one shows the mint
    /// line it has filled, and an unopened one waits to be started.
    @ViewBuilder
    private var footer: some View {
        if entry.isFinished {
            HStack(spacing: 4) {
                Image(systemName: "checkmark.circle.fill")
                    .font(.system(size: 12, weight: .semibold))

                Text(copy.libraryFinishedBadge)
                    .bookclubText(.labelSm)
            }
            .foregroundStyle(BookclubColor.tertiary)
            .frame(height: 18)
        } else if entry.hasStarted {
            BookclubProgressBar(fraction: entry.fraction, showsPercent: false)
                .frame(height: 18)
        } else {
            Text(copy.bookStatusWantToRead)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .frame(height: 18)
        }
    }
}
