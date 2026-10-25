import SwiftUI
struct LibraryImportBookResolver: View {
    let row: LibraryImportRow
    let results: [BookSearchItem]
    let isSearching: Bool
    let searchFailed: Bool
    let isResolving: Bool
    let copy: BookclubCopy
    let onSearch: (String) -> Void
    let onSelect: (BookSearchItem) -> Void
    let onCancel: () -> Void
    @State private var query: String
    init(row: LibraryImportRow, results: [BookSearchItem], isSearching: Bool, searchFailed: Bool,
         isResolving: Bool, copy: BookclubCopy, onSearch: @escaping (String) -> Void,
         onSelect: @escaping (BookSearchItem) -> Void, onCancel: @escaping () -> Void) {
        self.row = row; self.results = results; self.isSearching = isSearching; self.searchFailed = searchFailed
        self.isResolving = isResolving; self.copy = copy; self.onSearch = onSearch; self.onSelect = onSelect; self.onCancel = onCancel
        _query = State(initialValue: row.isbn13 ?? row.isbn10 ?? row.title)
    }
    var body: some View {
        NavigationStack {
            BookclubPage(flow: .form, backdrop: .none) {
                BookclubField(label: copy.searchTitle, placeholder: copy.searchTitle, text: $query,
                    inputAccessibilityIdentifier: "library-import.resolver.query")
                if isSearching { ProgressView().accessibilityLabel(copy.searchLoading) }
                if searchFailed { BookclubNotice(text: copy.clubBookSearchFailed, isError: true) }
                if results.isEmpty, !isSearching, !searchFailed { Text(copy.clubBookSearchNoResults).bookclubText(.bodyMd) }
                ForEach(results) { item in
                    Button { onSelect(item) } label: {
                        HStack(spacing: BookclubSpace.s2) {
                            BookclubCover(title: item.title, url: item.coverURL, size: .sm).accessibilityHidden(true)
                            VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                                Text(item.title).bookclubText(.labelBold)
                                Text(item.authorLine).bookclubText(.labelSm)
                                if !item.publisher.isEmpty { Text(item.publisher).bookclubText(.labelSm) }
                                if let year = item.publishedYear { Text(year).bookclubText(.labelSm) }
                                if let isbn = item.isbnLine { Text(isbn).bookclubText(.labelSm) }
                                switch item.source {
                                case .googleBooks: Text(copy.bookSourceAttributionGoogleBooks).bookclubText(.labelSm)
                                case .openLibrary: Text(copy.bookSourceAttributionOpenLibrary).bookclubText(.labelSm)
                                case .manual, .unknown: EmptyView()
                                }
                            }
                        }.frame(maxWidth: .infinity, alignment: .leading)
                    }.buttonStyle(.plain).disabled(isResolving)
                        .accessibilityIdentifier("library-import.resolver.result.\(item.id)")
                }
            }
            .navigationTitle(copy.libraryImportResolverTitle).navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button(copy.cancelAction, action: onCancel) } }
            .task(id: query) {
                guard !Task.isCancelled else { return }; onSearch(query)
            }
        }.bookclubSheet([.medium, .large])
    }
}
