import SwiftUI

/// Every book the reader has added, filtered by its reading state or want-to-read state.
///
/// A grid of covers, because the cover is how a teenager finds a book again —
/// status and query chips keep the remaining chrome light.
struct LibraryView: View {
    let store: LibraryStore
    var namespace: Namespace.ID?
    @Binding var filter: LibraryFilter
    /// A filter chosen by a tapped stat is the reader's explicit request, so an empty
    /// result keeps it and shows that filter's own empty state instead of being replaced.
    var isFilterRequested = false
    let onNavigate: (HomeRoute) -> Void
    let onOpenBook: (String) -> Void
    /// The account-local year, which bounds the planned years the server accepts.
    var plannedYearBase = Calendar.current.component(.year, from: .now)
    var canOpenStats = false
    var onOpenStats: () -> Void = {}

    @Environment(AppSettings.self) private var settings
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var hasResolvedInitialFilter = false
    @State private var viewMode: BookclubViewMode = .grid
    @State private var query = LibraryQuery()
    @State private var isDateRangePresented = false
    @State private var customRangeStart = Calendar.current.date(byAdding: .month, value: -1, to: .now) ?? .now
    @State private var customRangeEnd = Date.now
    @State private var plannedYearFailed = false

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

    private var plannedYears: [Int] {
        Set(store.books.compactMap { $0.isWantToRead ? $0.userBook.plannedYear : nil }).sorted()
    }

    private func setPlannedYear(_ year: Int?, for id: String) {
        Task {
            do {
                try await store.setPlannedYear(year, for: id)
            } catch {
                plannedYearFailed = true
            }
        }
    }

    private func label(for filter: LibraryFilter) -> String {
        switch filter {
        case .reading: return copy.libraryFilterReading
        case .paused: return copy.libraryFilterPaused
        case .onTheGo: return copy.libraryFilterOnTheGo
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

            if canOpenStats { LibraryStatsAction(copy: copy, onOpen: onOpenStats) }

            Group {
                if store.loadFailed && store.books.isEmpty && !store.isInitialLoad {
                    BookclubEmptyState(
                        title: copy.libraryLoadFailedTitle,
                        message: copy.libraryLoadFailed,
                        glyph: "arrow.clockwise",
                        tone: .neutral
                    ) {
                        Button(copy.libraryRetry) {
                            Task { await store.reload() }
                        }
                        .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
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
                                    BookclubButtonStyle(variant: .solid, size: .md)
                                )
                        }
                        .transition(.opacity)
                    }
                } else {
                    VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                        LibraryFilterChips(
                            selected: filter,
                            label: { label(for: $0) },
                            accent: { libraryFilterAccent(for: $0) },
                            onSelect: { filter = $0 }
                        )

                        LibraryQueryControls(
                            query: $query,
                            categories: LibraryQuery.categoryOptions(from: store.books, copy: copy),
                            copy: copy,
                            years: availableYears,
                            plannedYears: plannedYears,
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
                                        query = query.withoutContentFilters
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
                                        onOpen: { onOpenBook(entry.id) },
                                        plannedYearBase: plannedYearBase,
                                        onSetPlannedYear: { setPlannedYear($0, for: entry.id) }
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
                                onOpenBook: { onOpenBook($0) },
                                plannedYearBase: plannedYearBase,
                                onSetPlannedYear: { setPlannedYear($1, for: $0) }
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
        .accessibilityIdentifier("tab.library.content")
        .task {
            await store.loadIfNeeded()
            resolveInitialFilterIfNeeded()
        }
        .onChange(of: store.books.map(\.id)) { _, _ in
            resolveInitialFilterIfNeeded()
        }
        .refreshable { await store.reload() }
        .alert(copy.plannedYearFailed, isPresented: $plannedYearFailed) {
            Button(copy.doneAction, role: .cancel) {}
        }
    }

    private func resolveInitialFilterIfNeeded() {
        guard !hasResolvedInitialFilter, !store.isLoading, !store.loadFailed else { return }
        if !isFilterRequested, store.entries(for: filter, query: query).isEmpty {
            filter = store.preferredLibraryFilter
        }
        hasResolvedInitialFilter = true
    }
}
