import SwiftUI

/// Search field plus its result, loading, no-result and empty states.
/// Android counterpart: `ClubBookPickerSearchSection`.
struct ClubBookPickerSearchSection: View {
    let copy: BookclubCopy
    let isPastRead: Bool
    @Binding var term: String
    let results: [BookSearchItem]
    let isSearching: Bool
    let hasSearched: Bool
    let knownBookIDs: Set<String>
    let knownExternalBookIDs: Set<String>
    let addingID: String?
    let onSearch: () -> Void
    let onAdd: (BookSearchItem) -> Void
    let onDetails: (BookSearchItem) -> Void

    var body: some View {
        Group {
            BookclubSearchField(
                placeholder: isPastRead ? copy.clubAddPastReadTitle : copy.clubBookSearchPlaceholder,
                text: $term,
                clearLabel: copy.searchClear,
                onSubmit: onSearch
            )

            if isSearching && results.isEmpty {
                ClubBookSearchLoading(label: copy.clubLoading)
            } else if !results.isEmpty {
                VStack(spacing: BookclubSpace.gutter) {
                    ForEach(results) { item in
                        ClubBookSearchRow(
                            item: item,
                            copy: copy,
                            isAlreadyAdded: knownBookIDs.contains(item.bookID ?? "") ||
                                (item.externalId.map(knownExternalBookIDs.contains) ?? false),
                            isAdding: addingID == item.id,
                            isAddInFlight: addingID != nil,
                            addActionLabel: isPastRead ? copy.clubAddToClubAction : copy.clubAddBookAction,
                            onAdd: { onAdd(item) },
                            onDetails: { onDetails(item) }
                        )
                    }
                }
            } else if hasSearched {
                Text(copy.clubBookSearchNoResults)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            } else {
                // intentionally no CTA: the search field above is the resolving action.
                BookclubEmptyState(
                    title: copy.clubBooksTitle,
                    message: copy.clubBookSearchEmpty,
                    glyph: "book.closed",
                    accent: .amber
                ) { EmptyView() }
            }
        }
    }
}
