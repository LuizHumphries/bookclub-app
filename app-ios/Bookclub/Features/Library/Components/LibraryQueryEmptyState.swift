import SwiftUI

struct LibraryQueryEmptyState: View {
    let copy: BookclubCopy
    let onClearFilters: () -> Void

    var body: some View {
        LibraryEmptyStateCard(
            glyph: "line.3.horizontal.decrease.circle",
            title: copy.libraryQueryEmptyTitle,
            message: copy.libraryQueryEmptyBody,
            actionTitle: copy.libraryQueryClearFilters,
            actionGlyph: "line.3.horizontal.decrease.circle",
            onAction: onClearFilters
        )
    }
}
