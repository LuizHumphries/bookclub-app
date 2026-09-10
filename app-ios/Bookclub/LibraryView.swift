import SwiftUI

private let libraryGridColumns = Array(
    repeating: GridItem(
        .flexible(),
        spacing: BookclubLibraryCardMetric.gridGap,
        alignment: .top
    ),
    count: BookclubLibraryCardMetric.gridColumnCount
)

/// Every book the reader has added, filtered by its reading state or want-to-read state.
///
/// A grid of covers, because the cover is how a teenager finds a book again —
/// status and query chips keep the remaining chrome light.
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
    @State private var query = LibraryQuery()
    @State private var isDateRangePresented = false
    @State private var customRangeStart = Calendar.current.date(byAdding: .month, value: -1, to: .now) ?? .now
    @State private var customRangeEnd = Date.now

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    private var availableYears: [Int] {
        let currentYear = Calendar.current.component(.year, from: .now)
        let years = store.books.compactMap { entry in
            entry.selectedLibraryDate.map { Calendar.current.component(.year, from: $0) }
        }
        return Set(years + [currentYear]).sorted(by: >)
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

                        LibraryQueryControls(
                            query: $query,
                            categories: LibraryQuery.categoryOptions(from: store.books),
                            copy: copy,
                            years: availableYears,
                            customRangeStart: $customRangeStart,
                            customRangeEnd: $customRangeEnd,
                            isDateRangePresented: $isDateRangePresented
                        )

                        let entries = store.entries(for: filter, query: query)

                        if entries.isEmpty {
                            LibraryFilterEmptyState(copy: copy, filter: filter) {
                                onNavigate(.search)
                            }
                            .transition(.opacity)
                        } else if viewMode == .grid {
                            LazyVGrid(
                                columns: libraryGridColumns,
                                alignment: .leading,
                                spacing: BookclubLibraryCardMetric.gridGap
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
        if store.entries(for: filter, query: query).isEmpty {
            filter = store.preferredLibraryFilter
        }
        hasResolvedInitialFilter = true
    }
}

private struct LibraryQueryControls: View {
    @Binding var query: LibraryQuery
    let categories: [LibraryCategoryOption]
    let copy: BookclubCopy
    let years: [Int]
    @Binding var customRangeStart: Date
    @Binding var customRangeEnd: Date
    @Binding var isDateRangePresented: Bool

    var body: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: BookclubSpace.s1) {
                Menu {
                    Button(copy.librarySortLatestActivity) { query.sort = .latestActivity }
                    Button(copy.librarySortDateAdded) { query.sort = .dateAdded }
                    Button(copy.librarySortTitleAZ) { query.sort = .titleAZ }
                    Button(copy.librarySortTitleZA) { query.sort = .titleZA }
                } label: {
                    menuLabel(sortLabel, isSelected: query.sort != .latestActivity)
                }

                Menu {
                    Button(copy.libraryGenreAll) { query.genre = .all }
                    Button(copy.libraryGenreUnknown) { query.genre = .unknown }
                    ForEach(categories) { category in
                        Button(category.label) { query.genre = .category(category.key) }
                    }
                } label: {
                    menuLabel(genreLabel, isSelected: query.genre != .all)
                }

                Menu {
                    Button(copy.libraryDateAll) { query.date = .all }
                    ForEach(years, id: \.self) { year in
                        Button("\(copy.libraryDateYear) \(year)") { query.date = .year(year) }
                    }
                    Button(copy.libraryDateCustom) { isDateRangePresented = true }
                } label: {
                    menuLabel(dateLabel, isSelected: query.date != .all)
                }
            }
            .padding(.vertical, BookclubRadius.hairline)
        }
        .sheet(isPresented: $isDateRangePresented) {
            NavigationStack {
                Form {
                    DatePicker(copy.libraryDateStart, selection: $customRangeStart, displayedComponents: .date)
                    DatePicker(copy.libraryDateEnd, selection: $customRangeEnd, displayedComponents: .date)
                    if customRangeStart > customRangeEnd {
                        Text(copy.libraryDateInvalid)
                            .foregroundStyle(BookclubColor.error)
                            .bookclubText(.labelSm)
                    }
                    Button(copy.libraryDateApply) {
                        guard customRangeStart <= customRangeEnd else { return }
                        query.date = .custom(start: customRangeStart, end: customRangeEnd)
                        isDateRangePresented = false
                    }
                    .disabled(customRangeStart > customRangeEnd)
                }
                .navigationTitle(copy.libraryDateCustom)
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) {
                        Button(copy.libraryCancel) { isDateRangePresented = false }
                    }
                }
            }
            .presentationDetents([.medium])
        }
    }

    private var sortLabel: String {
        switch query.sort {
        case .latestActivity: return copy.librarySortLabel
        case .dateAdded: return copy.librarySortDateAdded
        case .titleAZ: return copy.librarySortTitleAZ
        case .titleZA: return copy.librarySortTitleZA
        }
    }

    private var genreLabel: String {
        switch query.genre {
        case .all: return copy.libraryGenreLabel
        case .unknown: return copy.libraryGenreUnknown
        case let .category(key): return categories.first { $0.key == key }?.label ?? copy.libraryGenreLabel
        }
    }

    private var dateLabel: String {
        switch query.date {
        case .all: return copy.libraryDateLabel
        case let .year(year): return "\(copy.libraryDateYear) \(year)"
        case .custom: return copy.libraryDateCustom
        }
    }

    private func menuLabel(_ title: String, isSelected: Bool) -> some View {
        HStack(spacing: BookclubSpace.s1) {
            Text(title)
                .bookclubText(.labelBold)
                .foregroundStyle(isSelected ? BookclubColor.onPrimary : BookclubColor.onSurfaceVariant)
            Image(systemName: "chevron.down")
                .font(.caption.weight(.bold))
                .foregroundStyle(isSelected ? BookclubColor.onPrimary : BookclubColor.onSurfaceVariant)
        }
        .padding(.horizontal, BookclubSpace.s2)
        .frame(minHeight: BookclubSpace.tapTarget)
        .background(isSelected ? BookclubColor.primary : BookclubColor.surfaceContainerLowest)
        .overlay {
            if !isSelected {
                Capsule().stroke(BookclubColor.outlineVariant, lineWidth: BookclubRadius.hairline)
            }
        }
        .clipShape(Capsule())
    }
}

struct LibraryLoadingState: View {
    let label: String
    var viewMode: BookclubViewMode = .grid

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
                LazyVGrid(
                    columns: libraryGridColumns,
                    alignment: .leading,
                    spacing: BookclubLibraryCardMetric.gridGap
                ) {
                    ForEach(0..<4, id: \.self) { _ in
                        VStack(alignment: .leading, spacing: BookclubLibraryCardMetric.contentGap) {
                            RoundedRectangle(cornerRadius: BookclubRadius.cover, style: .continuous)
                                .fill(BookclubColor.surfaceContainerHigh)
                                .aspectRatio(BookclubCoverMetric.widthToHeightRatio, contentMode: .fit)
                                .padding(.horizontal, BookclubLibraryCardMetric.coverInlineInset)
                            LibraryMetadataSlot {
                                VStack(spacing: 0) {
                                    ForEach(0..<BookclubLibraryCardMetric.titleLineCount, id: \.self) { _ in
                                        BookclubSkeletonLine(.labelBold)
                                    }
                                }
                            } author: {
                                BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6 * 2)
                            }
                            LibraryStatusSlot {
                                BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6)
                            }
                        }
                        .padding(BookclubLibraryCardMetric.cardInset)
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
        LibraryStatusSlot(compact: true) {
            if entry.isFinished {
                Label(copy.libraryFinishedBadge, systemImage: "checkmark.circle.fill")
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.tertiary)
                    .lineLimit(1)
            } else if entry.hasStarted {
                BookclubProgressBar(fraction: entry.fraction, showsPercent: false)
            } else {
                Text(copy.bookStatusWantToRead)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .lineLimit(1)
            }
        }
    }
}

/// A card whose subject is the cover. Title and author live under it in a slot of fixed
/// height, so two tiles side by side line up whether one is called *It* and the other
/// *The Strange Case of Dr Jekyll and Mr Hyde*.
struct LibraryTile: View {
    let entry: LibraryBook
    let copy: BookclubCopy
    var namespace: Namespace.ID?
    let onOpen: () -> Void

    var body: some View {
        Button(action: onOpen) {
            VStack(alignment: .leading, spacing: BookclubLibraryCardMetric.contentGap) {
                cover

                LibraryMetadataSlot {
                    Text(entry.title)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.onSurface)
                        .lineLimit(BookclubLibraryCardMetric.titleLineCount)
                        .multilineTextAlignment(.leading)
                } author: {
                    Text(entry.author)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .lineLimit(BookclubLibraryCardMetric.authorLineCount)
                }

                footer
            }
            .padding(BookclubLibraryCardMetric.cardInset)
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
        .padding(.horizontal, BookclubLibraryCardMetric.coverInlineInset)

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
        LibraryStatusSlot {
            if entry.isFinished {
                HStack(spacing: BookclubSpace.inlineIconLabel) {
                    Image(systemName: "checkmark.circle.fill")
                        .bookclubIcon(BookclubIcon.xs)

                    Text(copy.libraryFinishedBadge)
                        .bookclubText(.labelSm)
                        .lineLimit(1)
                }
                .foregroundStyle(BookclubColor.tertiary)
            } else if entry.hasStarted {
                BookclubProgressBar(fraction: entry.fraction, showsPercent: false)
            } else {
                Text(copy.bookStatusWantToRead)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .lineLimit(1)
            }
        }
    }
}

/// One exact metadata grid for every tile. SwiftUI's `reservesSpace` still rounds a
/// one-line and a wrapped `Text` differently, so the token line heights own both rows.
private struct LibraryMetadataSlot<Title: View, Author: View>: View {
    @ScaledMetric(relativeTo: .subheadline) private var titleHeight =
        BookclubTextStyle.labelBold.lineHeight * CGFloat(BookclubLibraryCardMetric.titleLineCount)
    @ScaledMetric(relativeTo: .caption) private var authorHeight =
        BookclubTextStyle.labelSm.lineHeight * CGFloat(BookclubLibraryCardMetric.authorLineCount)
    @ViewBuilder let title: () -> Title
    @ViewBuilder let author: () -> Author

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubLibraryCardMetric.metadataGap) {
            title()
                .frame(maxWidth: .infinity, alignment: .topLeading)
                .frame(height: titleHeight, alignment: .topLeading)
                .clipped()

            author()
                .frame(maxWidth: .infinity, alignment: .topLeading)
                .frame(height: authorHeight, alignment: .topLeading)
                .clipped()
        }
    }
}

/// Library status changes content, never geometry. The base height scales once for the
/// current content-size category and is then shared by every status and skeleton state.
private struct LibraryStatusSlot<Content: View>: View {
    var compact = false
    @ViewBuilder let content: () -> Content

    var body: some View {
        ZStack(alignment: .leading) {
            // The actual label style is the measuring stick. It preserves one readable
            // line at large content sizes without letting status branches size themselves.
            Text(verbatim: "Ag")
                .bookclubText(.labelSm)
                .hidden()
                .accessibilityHidden(true)

            content()
        }
            .frame(
                maxWidth: compact ? BookclubLibraryCardMetric.compactStatusMaxWidth : .infinity,
                alignment: .leading
            )
            .frame(minHeight: BookclubLibraryCardMetric.footerBaseHeight, alignment: .leading)
    }
}
