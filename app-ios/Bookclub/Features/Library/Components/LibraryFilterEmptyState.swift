import SwiftUI

struct LibraryFilterEmptyState: View {
    let copy: BookclubCopy
    let filter: LibraryFilter
    let onSearch: () -> Void

    private var title: String {
        switch filter {
        case .reading: return copy.libraryReadingEmptyTitle
        case .paused: return copy.libraryPausedEmptyTitle
        case .onTheGo: return copy.libraryOnTheGoEmptyTitle
        case .wantToRead: return copy.libraryWantToReadEmptyTitle
        case .finished: return copy.libraryFinishedEmptyTitle
        case .all: return copy.libraryEmptyTitle
        }
    }

    var body: some View {
        LibraryEmptyStateCard(
            glyph: "books.vertical",
            title: title,
            message: copy.libraryFilterEmptyBody,
            actionTitle: copy.libraryFilterSearchAction,
            actionGlyph: "magnifyingglass",
            onAction: onSearch
        )
    }
}
