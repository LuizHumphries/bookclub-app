import SwiftUI

struct ReadingStats: View {
    let store: LibraryStore
    let copy: BookclubCopy
    let onOpenLibrary: (LibraryFilter) -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        let counts = HomeStatCounts(books: store.books)

        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            BookclubStatStrip {
                filterTile(.onTheGo, counts.onTheGo, copy.homeStatsReading, id: "home.stat.onTheGo")
                filterTile(.wantToRead, counts.wantToRead, copy.homeStatsWantToRead, id: "home.stat.wantToRead")
                filterTile(.finished, counts.finished, copy.homeStatsFinished, id: "home.stat.finished")
                BookclubStatTile(
                    value: counts.pages,
                    label: copy.homeStatsPages,
                    ink: BookclubColor.tertiary,
                    accessibilityID: "home.stat.pages"
                )
            }
        }
        .animation(reduceMotion ? nil : BookclubMotion.expressive, value: counts)
    }

    private func filterTile(_ filter: LibraryFilter, _ value: Int, _ label: String, id: String) -> some View {
        BookclubStatTile(
            value: value,
            label: label,
            hint: copy.homeStatsOpensLibrary(label),
            accessibilityID: id,
            action: { onOpenLibrary(filter) }
        )
    }
}
