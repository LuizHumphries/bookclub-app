import SwiftUI

/// Every book the reader has added, filtered by its reading state or want-to-read state.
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
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var hasResolvedInitialFilter = false
    @State private var viewMode: BookclubViewMode = .grid

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    private func label(for filter: LibraryFilter) -> String {
        switch filter {
        case .reading: return copy.libraryFilterReading
        case .paused: return copy.libraryFilterPaused
        case .wantToRead: return copy.libraryFilterWantToRead
        case .finished: return copy.libraryFilterFinished
        case .all: return copy.libraryFilterAll
        }
    }

    /// Two columns with inset covers. The 1.5 ratio fixes each cover's height so tiles
    /// in the same row stay aligned.
    private let columns = [
        GridItem(.flexible(), spacing: BookclubSpace.stackSm, alignment: .top),
        GridItem(.flexible(), spacing: BookclubSpace.stackSm, alignment: .top)
    ]

    var body: some View {
        BookclubPage(flow: .page, backdrop: .none) {
            HStack(alignment: .center, spacing: BookclubSpace.gutter) {
                Text(copy.libraryTitle)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.onSurface)

                Spacer(minLength: 0)

                BookclubViewModeToggle(
                    mode: $viewMode,
                    gridLabel: copy.libraryGridView,
                    listLabel: copy.libraryListView
                )
            }

            Group {
                if store.loadFailed && store.books.isEmpty && !store.isInitialLoad {
                    BookclubEmptyState(
                        title: copy.libraryEmptyTitle,
                        message: copy.libraryLoadFailed,
                        glyph: "arrow.clockwise",
                        tone: .neutral
                    ) {
                        Button(copy.libraryRetry) {
                            Task { await store.reload() }
                        }
                        .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md, fullWidth: false))
                    }
                    .transition(.opacity)
                } else if store.books.isEmpty {
                    if store.isInitialLoad {
                        LibraryLoadingState(label: copy.libraryLoading, viewMode: viewMode)
                            .transition(.opacity)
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
                        .transition(.opacity)
                    }
                } else {
                    VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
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
                            LibraryFilterEmptyState(copy: copy, filter: filter) {
                                onNavigate(.search)
                            }
                            .transition(.opacity)
                        } else if viewMode == .grid {
                            LazyVGrid(
                                columns: columns,
                                alignment: .leading,
                                spacing: BookclubSpace.stackSm
                            ) {
                                ForEach(entries) { entry in
                                    LibraryTile(
                                        entry: entry,
                                        copy: copy,
                                        namespace: namespace,
                                        onOpen: { onOpenBook(entry.id) }
                                    )
                                }
                            }
                            .animation(reduceMotion ? nil : BookclubMotion.standard, value: entries.map(\.id))
                            .transition(.opacity)
                        } else {
                            LibraryList(
                                entries: entries,
                                copy: copy,
                                namespace: namespace,
                                onOpenBook: { onOpenBook($0) }
                            )
                            .transition(.opacity)
                        }
                    }
                    .transition(.opacity)
                }
            }
            .animation(reduceMotion ? nil : BookclubMotion.standard, value: store.loadFailed)
            .animation(reduceMotion ? nil : BookclubMotion.standard, value: store.isInitialLoad || store.isLoading)
            .animation(reduceMotion ? nil : BookclubMotion.standard, value: store.books.isEmpty)
        }
        .task {
            await store.loadIfNeeded()
            resolveInitialFilterIfNeeded()
        }
        .onChange(of: store.books.map(\.id)) { _, _ in
            resolveInitialFilterIfNeeded()
        }
        .refreshable { await store.reload() }
    }

    private func resolveInitialFilterIfNeeded() {
        guard !hasResolvedInitialFilter, !store.isLoading, !store.loadFailed else { return }
        if store.entries(for: filter).isEmpty {
            filter = store.preferredLibraryFilter
        }
        hasResolvedInitialFilter = true
    }
}

struct LibraryLoadingState: View {
    let label: String
    var viewMode: BookclubViewMode = .grid
    private let columns = [
        GridItem(.flexible(), spacing: BookclubSpace.stackSm, alignment: .top),
        GridItem(.flexible(), spacing: BookclubSpace.stackSm, alignment: .top)
    ]

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            HStack(spacing: BookclubSpace.s1) {
                ForEach(0..<3, id: \.self) { _ in
                    Capsule().fill(BookclubColor.surfaceContainerHigh)
                        .frame(maxWidth: .infinity)
                        .frame(height: BookclubSpace.controlHeightSm)
                }
            }
            if viewMode == .grid {
                LazyVGrid(columns: columns, alignment: .leading, spacing: BookclubSpace.stackSm) {
                    ForEach(0..<4, id: \.self) { _ in
                        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                            RoundedRectangle(cornerRadius: BookclubRadius.cover, style: .continuous)
                                .fill(BookclubColor.surfaceContainerHigh)
                                .aspectRatio(1 / 1.5, contentMode: .fit)
                                .padding(.horizontal, BookclubSpace.stackSm)
                            VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                                VStack(spacing: 0) {
                                    BookclubSkeletonLine(.labelBold)
                                    BookclubSkeletonLine(.labelBold)
                                }
                                BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6 * 2)
                            }
                            BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6)
                                .frame(height: BookclubSpace.rowFooterHeight)
                        }
                        .padding(BookclubSpace.stackSm)
                        .background(BookclubColor.surfaceContainerLowest)
                        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
                    }
                }
            } else {
                BookclubCard(padding: 0) {
                    ForEach(0..<4, id: \.self) { index in
                        HStack(spacing: BookclubSpace.gutter) {
                            BookclubSkeletonCover()
                            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                                BookclubSkeletonLine(.bodyMd)
                                BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6 * 2)
                                BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            BookclubSkeletonLine(.labelSm, width: BookclubIcon.sm)
                        }
                        .padding(.horizontal, BookclubSpace.cardPaddingLg)
                        .padding(.vertical, BookclubSpace.stackSm)
                        if index < 3 { BookclubRowDivider() }
                    }
                }
            }
        }
        .bookclubSkeleton(label: label)
    }
}

private struct LibraryFilterEmptyState: View {
    let copy: BookclubCopy
    let filter: LibraryFilter
    let onSearch: () -> Void

    private var title: String {
        switch filter {
        case .reading: return copy.libraryReadingEmptyTitle
        case .paused: return copy.libraryPausedEmptyTitle
        case .wantToRead: return copy.libraryWantToReadEmptyTitle
        case .finished: return copy.libraryFinishedEmptyTitle
        case .all: return copy.libraryEmptyTitle
        }
    }

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                    Image(systemName: "books.vertical")
                        .bookclubIcon(BookclubIcon.lg)
                        .foregroundStyle(BookclubAccent.cobalt.ink)
                        .frame(
                            width: BookclubSpace.controlHeightSm,
                            height: BookclubSpace.controlHeightSm + BookclubSpace.s1
                        )
                        .background(BookclubAccent.cobalt.fill)
                        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))

                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        Text(title)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .fixedSize(horizontal: false, vertical: true)

                        Text(copy.libraryFilterEmptyBody)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                }

                Button(action: onSearch) {
                    Label(copy.libraryFilterSearchAction, systemImage: "magnifyingglass")
                }
                .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md, fullWidth: false))
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}

private struct LibraryList: View {
    let entries: [LibraryBook]
    let copy: BookclubCopy
    var namespace: Namespace.ID?
    let onOpenBook: (String) -> Void

    var body: some View {
        BookclubCard(padding: 0) {
            VStack(spacing: 0) {
                ForEach(Array(entries.enumerated()), id: \.element.id) { index, entry in
                    LibraryListRow(
                        entry: entry,
                        copy: copy,
                        namespace: namespace,
                        onOpenBook: { onOpenBook(entry.id) }
                    )

                    if index < entries.count - 1 {
                        BookclubRowDivider()
                    }
                }
            }
        }
    }
}

private struct LibraryListRow: View {
    let entry: LibraryBook
    let copy: BookclubCopy
    var namespace: Namespace.ID?
    let onOpenBook: () -> Void

    var body: some View {
        Button(action: onOpenBook) {
            HStack(alignment: .center, spacing: BookclubSpace.gutter) {
                cover

                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(entry.title)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurface)
                        .lineLimit(2)
                        .multilineTextAlignment(.leading)

                    Text(entry.author)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .lineLimit(1)

                    listStatus
                }
                .frame(maxWidth: .infinity, alignment: .leading)

                Image(systemName: "chevron.right")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(BookclubColor.outline)
            }
            .padding(.horizontal, BookclubSpace.cardPaddingLg)
            .padding(.vertical, BookclubSpace.stackSm)
            .frame(minHeight: BookclubSpace.controlHeight)
            .contentShape(Rectangle())
        }
        .buttonStyle(BookclubPressStyle())
    }

    @ViewBuilder
    private var cover: some View {
        let art = BookclubCover(
            title: entry.title,
            url: entry.coverURL,
            size: .sm
        )

        if let namespace {
            art.bookclubZoomSource(id: entry.id, in: namespace)
        } else {
            art
        }
    }

    @ViewBuilder
    private var listStatus: some View {
        if entry.isFinished {
            Label(copy.libraryFinishedBadge, systemImage: "checkmark.circle.fill")
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.tertiary)
        } else if entry.hasStarted {
            BookclubProgressBar(fraction: entry.fraction, showsPercent: false)
                .frame(maxWidth: BookclubSpace.s6)
        } else {
            Text(copy.bookStatusWantToRead)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
        }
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

                VStack(alignment: .leading, spacing: BookclubSpace.micro) {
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
        .padding(.horizontal, BookclubSpace.stackSm)

        if let namespace {
            art.bookclubZoomSource(id: entry.id, in: namespace)
        } else {
            art
        }
    }

    /// One line, always present: a finished book says so, an open one shows the mint
    /// line it has filled, and a want-to-read book names the next action.
    @ViewBuilder
    private var footer: some View {
        if entry.isFinished {
            HStack(spacing: BookclubSpace.micro) {
                Image(systemName: "checkmark.circle.fill")
                    .bookclubIcon(BookclubIcon.xs)

                Text(copy.libraryFinishedBadge)
                    .bookclubText(.labelSm)
            }
            .foregroundStyle(BookclubColor.tertiary)
            .frame(height: BookclubSpace.rowFooterHeight)
        } else if entry.hasStarted {
            BookclubProgressBar(fraction: entry.fraction, showsPercent: false)
                .frame(height: BookclubSpace.rowFooterHeight)
        } else {
            Text(copy.bookStatusWantToRead)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .frame(height: BookclubSpace.rowFooterHeight)
        }
    }
}
