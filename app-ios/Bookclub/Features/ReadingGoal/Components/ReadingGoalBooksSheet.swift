import SwiftUI

/// Selects owned books for one year's goal without changing their reading status.
struct ReadingGoalBooksSheet: View {
    let books: [LibraryBook]
    let isLoading: Bool
    let loadFailed: Bool
    let onRetry: () -> Void
    let isSaving: Bool
    let saveFailed: Bool
    let copy: BookclubCopy
    let searchModel: SearchViewModel
    let library: LibraryStore
    let goal: ReadingGoalStore
    let year: Int
    let onSave: ([String]) -> Void
    let onCancel: () -> Void
    @State private var selected: Set<String>
    @State private var isSearchingBooks = false

    init(books: [LibraryBook], selectedIDs: Set<String>, isLoading: Bool, loadFailed: Bool, onRetry: @escaping () -> Void, isSaving: Bool, saveFailed: Bool,
         copy: BookclubCopy, searchModel: SearchViewModel, library: LibraryStore, goal: ReadingGoalStore, year: Int,
         onSave: @escaping ([String]) -> Void, onCancel: @escaping () -> Void) {
        self.books = books
        self.isLoading = isLoading
        self.loadFailed = loadFailed
        self.onRetry = onRetry
        self.isSaving = isSaving
        self.saveFailed = saveFailed
        self.copy = copy
        self.searchModel = searchModel
        self.library = library
        self.goal = goal
        self.year = year
        self.onSave = onSave
        self.onCancel = onCancel
        _selected = State(initialValue: selectedIDs)
    }

    var body: some View {
        NavigationStack {
            VStack(alignment: .leading, spacing: BookclubSpace.zero) {
                Text(copy.readingGoalChooseBooks)
                    .bookclubText(.headlineSm)
                    .foregroundStyle(BookclubColor.onSurface)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.horizontal, BookclubSpace.pageHorizontalInset)
                    .padding(.top, BookclubSpace.s1)
                    .accessibilityAddTraits(.isHeader)
                ScrollView {
                    LazyVStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        Button {
                            isSearchingBooks = true
                        } label: {
                            HStack(spacing: BookclubSpace.s1) {
                                Image(systemName: "plus").bookclubIcon(BookclubIcon.md).accessibilityHidden(true)
                                Text(copy.readingGoalAddBook)
                            }
                        }
                        .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md))
                        .accessibilityIdentifier("reading-goal.add-book")
                        .padding(.bottom, BookclubSpace.s1)
                        if selected.count >= 500 { Text(copy.readingGoalSelectionLimit) }
                        if books.isEmpty {
                            if isLoading {
                                ProgressView(copy.libraryLoading)
                            } else if loadFailed {
                                Text(copy.libraryLoadFailed)
                                Button(copy.libraryRetry, action: onRetry)
                            } else {
                                Text(copy.readingGoalNoLibraryBooks)
                            }
                        }
                        ForEach(books.sorted { $0.title.localizedStandardCompare($1.title) == .orderedAscending }) { book in
                            let isSelected = selected.contains(book.id)
                            Button {
                                if isSelected { selected.remove(book.id) } else if selected.count < 500 { selected.insert(book.id) }
                            } label: {
                                HStack(spacing: BookclubSpace.s2) {
                                    BookclubCover(title: book.title, url: book.coverURL, size: .sm).accessibilityHidden(true)
                                        .rotationEffect(.degrees(isSelected ? BookclubReadingGoalSelectionMetric.coverTiltDegrees : 0))
                                    Text(book.title)
                                        .bookclubText(isSelected ? .headlineSm : .labelBold)
                                        .foregroundStyle(isSelected ? BookclubColor.onPrimaryFixedVariant : BookclubColor.onSurface)
                                    Spacer()
                                    if isSelected {
                                        Color.clear.frame(width: BookclubReadingGoalSelectionMetric.bookmarkWidth)
                                    }
                                }
                                .padding(isSelected ? BookclubSpace.s2 : BookclubSpace.s1)
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .background {
                                    if isSelected {
                                        RoundedRectangle(cornerRadius: BookclubRadius.card)
                                            .fill(BookclubColor.primaryFixed)
                                            .bookclubShadow(.level2)
                                    }
                                }
                                .overlay(alignment: .topTrailing) {
                                    if isSelected { ReadingGoalBookmark().padding(.trailing, BookclubSpace.s2) }
                                }
                                .contentShape(Rectangle())
                            }
                            .buttonStyle(.plain)
                            .accessibilityAddTraits(isSelected ? .isSelected : [])
                            .accessibilityIdentifier("reading-goal.book.\(book.id)")
                            .disabled(!isSelected && selected.count >= 500)
                        }
                    }
                    .padding(.horizontal, BookclubSpace.pageHorizontalInset)
                    .padding(.vertical, BookclubSpace.s2)
                }
                .background(BookclubColor.surface)
                .safeAreaInset(edge: .bottom, spacing: BookclubSpace.zero) {
                    VStack(spacing: BookclubSpace.s1) {
                        if saveFailed { BookclubNotice(text: copy.readingGoalSaveFailed, isError: true) }
                        Button(copy.readingGoalSaveAction) { onSave(selected.sorted()) }
                            .buttonStyle(BookclubButtonStyle())
                            .disabled(isSaving || selected.count > 500)
                            .accessibilityIdentifier("reading-goal.books.save")
                        Button(copy.cancelAction, action: onCancel)
                            .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                    }
                    .padding(.horizontal, BookclubSpace.pageHorizontalInset)
                    .padding(.top, BookclubSpace.s1)
                    .padding(.bottom, BookclubSpace.s1)
                    .background(BookclubColor.surface)
                }
            }
            .toolbar(.hidden, for: .navigationBar)
        }
        .sheet(isPresented: $isSearchingBooks, onDismiss: { goal.clearSaveFailure() }) {
            ReadingGoalSearchSheet(sourceModel: searchModel, library: library, goal: goal, year: year, copy: copy,
                selectedIDs: selected, hasPendingChanges: selected != Set((goal.viewsByYear[year]?.goalBooks ?? []).map(\.userBookId))) { id in
                selected.insert(id)
            }
        }
        .presentationDetents([.large])
    }
}

private struct ReadingGoalBookmark: View {
    var body: some View {
        ReadingGoalBookmarkShape()
            .fill(BookclubColor.primary)
            .frame(width: BookclubReadingGoalSelectionMetric.bookmarkWidth, height: BookclubReadingGoalSelectionMetric.bookmarkHeight)
            .overlay(alignment: .top) {
                Image(systemName: "checkmark")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(BookclubColor.onPrimary)
                    .padding(.top, BookclubSpace.s1)
            }
            .accessibilityHidden(true)
    }
}

private struct ReadingGoalBookmarkShape: Shape {
    func path(in rect: CGRect) -> Path {
        Path { path in
            path.move(to: CGPoint(x: rect.minX, y: rect.minY))
            path.addLine(to: CGPoint(x: rect.maxX, y: rect.minY))
            path.addLine(to: CGPoint(x: rect.maxX, y: rect.maxY))
            path.addLine(to: CGPoint(x: rect.midX, y: rect.maxY - rect.height * BookclubReadingGoalSelectionMetric.bookmarkNotchFraction))
            path.addLine(to: CGPoint(x: rect.minX, y: rect.maxY))
            path.closeSubpath()
        }
    }
}

/// Searches the catalogue and adds the chosen book to both the shelf and this goal.
struct ReadingGoalSearchSheet: View {
    let library: LibraryStore
    let goal: ReadingGoalStore
    let year: Int
    let copy: BookclubCopy
    let selectedIDs: Set<String>
    let hasPendingChanges: Bool
    let onAdded: (String) -> Void
    @State private var model: SearchViewModel
    @Environment(\.dismiss) private var dismiss
    @Environment(AppSettings.self) private var settings

    init(sourceModel: SearchViewModel, library: LibraryStore, goal: ReadingGoalStore, year: Int, copy: BookclubCopy,
         selectedIDs: Set<String>, hasPendingChanges: Bool, onAdded: @escaping (String) -> Void) {
        self.library = library
        self.goal = goal
        self.year = year
        self.copy = copy
        self.selectedIDs = selectedIDs
        self.hasPendingChanges = hasPendingChanges
        self.onAdded = onAdded
        _model = State(initialValue: sourceModel.makeSecondarySearchModel())
    }

    var body: some View {
        @Bindable var model = model
        NavigationStack {
            List {
                BookclubSearchField(placeholder: copy.searchPlaceholder, text: $model.term,
                    clearLabel: copy.searchClear, accessibilityIdentifier: "reading-goal.search",
                    onSubmit: { model.submit(language: settings.language) })
                if hasPendingChanges { Text(copy.readingGoalAddSavesDraft).bookclubText(.bodyMd) }
                if selectedIDs.count >= 500 { Text(copy.readingGoalSelectionLimit).bookclubText(.bodyMd) }
                if let message = model.errorMessage ?? model.addErrorMessage { BookclubNotice(text: message, isError: true) }
                if goal.saveFailed { BookclubNotice(text: goal.saveAtLimit ? copy.readingGoalSelectionLimit : copy.readingGoalAddSearchFailed, isError: true) }
                if model.isSearching { ProgressView(copy.searchLoading) }
                ForEach(model.results) { item in
                    if item.isAddable || ownedBook(for: item) != nil {
                        HStack {
                            BookclubCover(title: item.title, url: item.coverURL, size: .sm).accessibilityHidden(true)
                            VStack(alignment: .leading) {
                                Text(item.title).bookclubText(.headlineSm).foregroundStyle(BookclubColor.onSurface)
                                Text(item.authorLine).bookclubText(.labelSm).foregroundStyle(BookclubColor.onSurfaceVariant)
                            }
                            Spacer()
                            Button(copy.readingGoalAddAction) {
                                goal.clearSaveFailure()
                                if let owned = ownedBook(for: item) { addToGoal(owned.id) }
                                else { model.add(item, language: settings.language) }
                            }
                            .disabled(model.isAddingAny || goal.isSaving || (selectedIDs.count >= 500 && !(ownedBook(for: item).map { selectedIDs.contains($0.id) } ?? false)))
                            .accessibilityIdentifier("reading-goal.search.add.\(item.id)")
                        }
                    }
                }
                if model.canLoadMore { Button(copy.searchLoadMore) { model.loadMore(language: settings.language) } }
                if !model.results.isEmpty { BookSourceAttributionList(items: model.results, copy: copy) }
            }
            .navigationTitle(copy.readingGoalAddSearchTitle)
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button(copy.cancelAction) { dismiss() }.disabled(model.isAddingAny || goal.isSaving) } }
        }
        .interactiveDismissDisabled(model.isAddingAny || goal.isSaving)
        .onChange(of: model.term) { _, _ in model.termChanged(language: settings.language) }
        .onChange(of: model.addedBook) { _, book in
            guard let book, model.consumeAddedBook() != nil else { return }
            library.insert(book)
            addToGoal(book.id)
        }
    }

    private func ownedBook(for item: BookSearchItem) -> LibraryBook? {
        library.books.first { entry in
            if let id = item.bookID, id == entry.book.id { return true }
            guard let externalID = item.externalId, !externalID.isEmpty else { return false }
            return entry.book.externalId == externalID
        }
    }

    private func addToGoal(_ id: String) {
        guard let ids = ReadingGoalSelection.adding(id, to: selectedIDs) else { return }
        Task { if await goal.save(targetBooks: ids.count, year: year, selectedBookIds: ids) { onAdded(id); dismiss() } }
    }
}
