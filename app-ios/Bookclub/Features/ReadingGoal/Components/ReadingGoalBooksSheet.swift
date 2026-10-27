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
    let onSave: ([String]) -> Void
    let onCancel: () -> Void
    @State private var selected: Set<String>

    init(books: [LibraryBook], selectedIDs: Set<String>, isLoading: Bool, loadFailed: Bool, onRetry: @escaping () -> Void, isSaving: Bool, saveFailed: Bool,
         copy: BookclubCopy, onSave: @escaping ([String]) -> Void, onCancel: @escaping () -> Void) {
        self.books = books
        self.isLoading = isLoading
        self.loadFailed = loadFailed
        self.onRetry = onRetry
        self.isSaving = isSaving
        self.saveFailed = saveFailed
        self.copy = copy
        self.onSave = onSave
        self.onCancel = onCancel
        _selected = State(initialValue: selectedIDs)
    }

    var body: some View {
        NavigationStack {
            List {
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
                    Button {
                        if selected.contains(book.id) { selected.remove(book.id) } else if selected.count < 500 { selected.insert(book.id) }
                    } label: {
                        HStack {
                            BookclubCover(title: book.title, url: book.coverURL, size: .sm).accessibilityHidden(true)
                            Text(book.title).foregroundStyle(BookclubColor.onSurface)
                            Spacer()
                            if selected.contains(book.id) { Image(systemName: "checkmark").foregroundStyle(BookclubColor.primary) }
                        }
                    }
                    .accessibilityAddTraits(selected.contains(book.id) ? .isSelected : [])
                    .accessibilityIdentifier("reading-goal.book.\(book.id)")
                    .disabled(!selected.contains(book.id) && selected.count >= 500)
                }
                if saveFailed { BookclubNotice(text: copy.readingGoalSaveFailed, isError: true) }
            }
            .navigationTitle(copy.readingGoalChooseBooks)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(copy.cancelAction, action: onCancel) }
                ToolbarItem(placement: .confirmationAction) {
                    Button(copy.readingGoalSaveAction) { onSave(selected.sorted()) }.disabled(isSaving || selected.count > 500)
                        .accessibilityIdentifier("reading-goal.books.save")
                }
            }
        }
        .presentationDetents([.large])
    }
}
