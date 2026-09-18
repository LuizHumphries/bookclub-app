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

    /// Status chips use their stable filter key, never their localized label, for accent choice.
    private func libraryFilterAccent(for filter: LibraryFilter) -> BookclubAccent {
        BookclubAccent.forKey(filter.rawValue)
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
                            illustration: Image("LibraryEmpty"),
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
                                    BookclubChip(
                                        label: label(for: option),
                                        isSelected: filter == option,
                                        action: { filter = option },
                                        unselectedAccent: libraryFilterAccent(for: option)
                                    )
                                }
                            }
                            .padding(.trailing, BookclubSpace.s2)
                        }
                        .scrollClipDisabled()
                        .overlay(alignment: .trailing) {
                            LinearGradient(
                                colors: [BookclubColor.surface.opacity(0), BookclubColor.surface],
                                startPoint: .leading,
                                endPoint: .trailing
                            )
                            .frame(width: BookclubSpace.containerMargin)
                            .allowsHitTesting(false)
                        }

                        LibraryQueryControls(
                            query: $query,
                            categories: LibraryQuery.categoryOptions(from: store.books, copy: copy),
                            copy: copy,
                            years: availableYears,
                            customRangeStart: $customRangeStart,
                            customRangeEnd: $customRangeEnd,
                            isDateRangePresented: $isDateRangePresented
                        )

                        let entries = store.entries(for: filter, query: query)

                        if entries.isEmpty {
                            Group {
                                if query.hasContentFilters,
                                   !store.entries(for: filter, query: query.withoutContentFilters).isEmpty {
                                    LibraryQueryEmptyState(copy: copy) {
                                        query.genre = .all
                                        query.date = .all
                                    }
                                } else {
                                    LibraryFilterEmptyState(copy: copy, filter: filter) {
                                        onNavigate(.search)
                                    }
                                }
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

    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    private var filterCount: Int {
        [query.genre != .all, query.date != .all].filter { $0 }.count
    }

    var body: some View {
        Group {
            if dynamicTypeSize.isBookclubAccessibilitySize {
                VStack(spacing: BookclubSpace.s1) {
                    sortMenu
                    filterMenu
                }
            } else {
                HStack(spacing: BookclubSpace.s1) {
                    sortMenu
                    filterMenu
                }
            }
        }
        .sheet(isPresented: $isDateRangePresented) {
            LibraryDateRangeSheet(
                copy: copy,
                start: $customRangeStart,
                end: $customRangeEnd,
                onApply: { start, end in
                    query.date = .custom(start: start, end: end)
                    isDateRangePresented = false
                },
                onCancel: { isDateRangePresented = false }
            )
        }
    }

    private var sortValue: String {
        switch query.sort {
        case .latestActivity: return copy.librarySortLatestActivity
        case .dateAdded: return copy.librarySortDateAdded
        case .titleAZ: return copy.librarySortTitleAZ
        case .titleZA: return copy.librarySortTitleZA
        }
    }

    private var genreValue: String {
        switch query.genre {
        case .all: return copy.libraryGenreAll
        case .unknown: return copy.libraryGenreUnknown
        case let .category(key): return categories.first { $0.key == key }?.label ?? copy.libraryGenreAll
        }
    }

    private var dateValue: String {
        switch query.date {
        case .all: return copy.libraryDateAll
        case let .year(year): return "\(copy.libraryDateYear) \(year)"
        case .custom: return copy.libraryDateCustom
        }
    }

    private var sortMenu: some View {
        Menu {
            queryOption(copy.librarySortLatestActivity, isSelected: query.sort == .latestActivity) {
                query.sort = .latestActivity
            }
            queryOption(copy.librarySortDateAdded, isSelected: query.sort == .dateAdded) {
                query.sort = .dateAdded
            }
            queryOption(copy.librarySortTitleAZ, isSelected: query.sort == .titleAZ) {
                query.sort = .titleAZ
            }
            queryOption(copy.librarySortTitleZA, isSelected: query.sort == .titleZA) {
                query.sort = .titleZA
            }
        } label: {
            utilityLabel(
                title: copy.librarySortLabel,
                systemImage: "arrow.up.arrow.down",
                isActive: query.sort != .latestActivity
            )
        }
        .accessibilityLabel(copy.librarySortLabel)
        .accessibilityValue(sortValue)
    }

    /// Genre and date are submenus, not sections. A library of any size pushes the date
    /// rows off the bottom of a flat menu — one category per book read — so the two
    /// filters are peers here and each opens onto its own short list.
    private var filterMenu: some View {
        Menu {
            Menu {
                queryOption(copy.libraryGenreAll, isSelected: query.genre == .all) {
                    query.genre = .all
                }
                queryOption(copy.libraryGenreUnknown, isSelected: query.genre == .unknown) {
                    query.genre = .unknown
                }
                ForEach(categories) { category in
                    queryOption(category.label, isSelected: query.genre == .category(category.key)) {
                        query.genre = .category(category.key)
                    }
                }
            } label: {
                filterGroupLabel(copy.libraryGenreLabel, value: genreValue)
            }

            Menu {
                queryOption(copy.libraryDateAll, isSelected: query.date == .all) {
                    query.date = .all
                }
                ForEach(years, id: \.self) { year in
                    queryOption("\(copy.libraryDateYear) \(year)", isSelected: query.date == .year(year)) {
                        query.date = .year(year)
                    }
                }
                queryOption(copy.libraryDateCustom, isSelected: query.date.isCustom) {
                    isDateRangePresented = true
                }
            } label: {
                filterGroupLabel(copy.libraryDateLabel, value: dateValue)
            }

            // Reaching a filter's own All row costs two taps and has to be repeated per
            // filter, so the reset that undoes every content filter stays on the first
            // level, and only while there is something to undo.
            if filterCount > 0 {
                Section {
                    Button {
                        query = query.withoutContentFilters
                    } label: {
                        Label(copy.libraryQueryClearFilters, systemImage: "arrow.counterclockwise")
                    }
                }
            }
        } label: {
            utilityLabel(
                title: filterCount == 0
                    ? copy.libraryQueryFilterLabel
                    : copy.libraryQueryFilterActive(filterCount),
                systemImage: "line.3.horizontal.decrease.circle",
                isActive: filterCount > 0
            )
        }
        .accessibilityLabel(copy.libraryQueryFilterLabel)
        .accessibilityValue("\(genreValue), \(dateValue)")
    }

    /// A submenu row states the filter and what it is currently set to, so the reader
    /// does not have to open both to see where they are. Two `Text` views in a menu row
    /// are the platform's title-and-subtitle pair.
    private func filterGroupLabel(_ title: String, value: String) -> some View {
        VStack(alignment: .leading) {
            Text(title)
            Text(value)
        }
    }

    private func queryOption(
        _ title: String,
        isSelected: Bool,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            if isSelected {
                Label(title, systemImage: "checkmark")
            } else {
                Text(title)
            }
        }
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }

    private func utilityLabel(
        title: String,
        systemImage: String,
        isActive: Bool
    ) -> some View {
        HStack(alignment: .center, spacing: BookclubSpace.s1) {
            Image(systemName: systemImage)
                .bookclubIcon(BookclubIcon.md)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            Text(title)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurface)
                .frame(maxWidth: .infinity, alignment: .leading)

            Image(systemName: "chevron.down")
                .bookclubIcon(BookclubIcon.xs)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
        }
        .padding(.horizontal, BookclubSpace.s2)
        .padding(.vertical, BookclubSpace.s1)
        .frame(maxWidth: .infinity, minHeight: BookclubSpace.tapTarget, alignment: .leading)
        .background(isActive ? BookclubColor.surfaceContainerHigh : BookclubColor.surfaceContainerLow)
        .overlay {
            RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                .stroke(BookclubColor.outlineVariant, lineWidth: BookclubRadius.hairline)
        }
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
    }
}

/// The custom date range. It is two dates and one action, so it is sized to two dates
/// and one action: a measured detent instead of the half-screen `Form` this used to be,
/// the opaque sheet ground every other Bookclub sheet stands on, and the page rhythm
/// rather than the inset grey grouping iOS gives a `Form`.
private struct LibraryDateRangeSheet: View {
    let copy: BookclubCopy
    @Binding var start: Date
    @Binding var end: Date
    let onApply: (Date, Date) -> Void
    let onCancel: () -> Void

    @State private var contentHeight: CGFloat = BookclubSheetMetric.formMinimumHeight

    private var isValid: Bool { start <= end }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            Text(copy.libraryDateCustom)
                .bookclubText(.headlineSm)
                .foregroundStyle(BookclubColor.onSurface)

            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                dateRow(copy.libraryDateStart, selection: $start)
                dateRow(copy.libraryDateEnd, selection: $end)

                if !isValid {
                    Text(copy.libraryDateInvalid)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.error)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }

            HStack(spacing: BookclubSpace.s1) {
                Button(copy.libraryCancel, action: onCancel)
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md, fullWidth: false))

                Button(copy.libraryDateApply) {
                    guard isValid else { return }
                    onApply(start, end)
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                .disabled(!isValid)
            }
        }
        .padding(.horizontal, BookclubSpace.pageHorizontalInset)
        .padding(.top, BookclubSpace.stackLg)
        .padding(.bottom, BookclubSpace.stackMd)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background {
            GeometryReader { proxy in
                Color.clear.preference(
                    key: LibraryDateSheetHeightKey.self,
                    value: proxy.size.height
                )
            }
        }
        .onPreferenceChange(LibraryDateSheetHeightKey.self) { height in
            guard height > 0 else { return }
            contentHeight = height
        }
        .bookclubContentSizedSheet(
            contentHeight: contentHeight,
            minimumHeight: BookclubSheetMetric.formMinimumHeight
        )
    }

    private func dateRow(_ label: String, selection: Binding<Date>) -> some View {
        HStack(alignment: .center, spacing: BookclubSpace.s1) {
            Text(label)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            Spacer(minLength: 0)

            DatePicker(label, selection: selection, displayedComponents: .date)
                .datePickerStyle(.compact)
                .labelsHidden()
                .tint(BookclubColor.primary)
        }
        .padding(.horizontal, BookclubSpace.stackSm)
        .frame(minHeight: BookclubSpace.tapTarget)
        .background(BookclubColor.surfaceContainerLowest)
        .overlay {
            RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                .stroke(BookclubColor.outlineVariant, lineWidth: BookclubRadius.hairline)
        }
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
    }
}

private struct LibraryDateSheetHeightKey: PreferenceKey {
    static let defaultValue: CGFloat = 0

    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) {
        value = max(value, nextValue())
    }
}

struct LibraryLoadingState: View {
    let label: String
    var viewMode: BookclubViewMode = .grid

    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: BookclubSpace.s1) {
                    ForEach(0..<5, id: \.self) { index in
                        Capsule()
                            .fill(BookclubColor.surfaceContainerHigh)
                            .frame(
                                width: BookclubSpace.s6 + BookclubSpace.s1 * CGFloat(index + 1),
                                height: BookclubSpace.badgeHeight
                            )
                    }
                }
            }

            Group {
                if dynamicTypeSize.isBookclubAccessibilitySize {
                    VStack(spacing: BookclubSpace.s1) {
                        queryPlaceholder
                        queryPlaceholder
                    }
                } else {
                    HStack(spacing: BookclubSpace.s1) {
                        queryPlaceholder
                        queryPlaceholder
                    }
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
                                BookclubSkeletonLine(.labelSm, width: BookclubLibraryCardMetric.compactStatusMaxWidth)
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

    private var queryPlaceholder: some View {
        RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
            .fill(BookclubColor.surfaceContainerHigh)
            .frame(maxWidth: .infinity, minHeight: BookclubSpace.controlHeightSm)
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

private struct LibraryQueryEmptyState: View {
    let copy: BookclubCopy
    let onClearFilters: () -> Void

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                    Image(systemName: "line.3.horizontal.decrease.circle")
                        .bookclubIcon(BookclubIcon.lg)
                        .foregroundStyle(BookclubAccent.cobalt.ink)
                        .frame(
                            width: BookclubSpace.controlHeightSm,
                            height: BookclubSpace.controlHeightSm + BookclubSpace.s1
                        )
                        .background(BookclubAccent.cobalt.fill)
                        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))

                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        Text(copy.libraryQueryEmptyTitle)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .fixedSize(horizontal: false, vertical: true)

                        Text(copy.libraryQueryEmptyBody)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                }

                Button(action: onClearFilters) {
                    Label(copy.libraryQueryClearFilters, systemImage: "line.3.horizontal.decrease.circle")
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

    /// A list row is read left to right, so its status has to hold its own line beside a
    /// 56pt cover. The two word states take the Badge — the one status mark this system
    /// has — and a reading book keeps the measurable mint track, because a fraction is a
    /// value and a badge cannot carry one. Tiles keep the inline mark instead: their
    /// footer is a fixed single line so a grid of covers stays aligned.
    @ViewBuilder
    private var listStatus: some View {
        LibraryStatusSlot {
            if entry.isFinished {
                BookclubStatusBadge(
                    label: copy.libraryFinishedBadge,
                    tone: .progress,
                    systemImage: "checkmark.circle.fill"
                )
            } else if entry.hasStarted {
                BookclubProgressBar(fraction: entry.fraction, showsPercent: false)
                    .frame(maxWidth: BookclubLibraryCardMetric.compactStatusMaxWidth)
            } else {
                BookclubStatusBadge(label: copy.bookStatusWantToRead)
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
            .frame(minHeight: BookclubLibraryCardMetric.footerBaseHeight, alignment: .leading)
    }
}
