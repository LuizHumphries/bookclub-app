import SwiftUI

struct LibraryList: View {
    let entries: [LibraryBook]
    let copy: BookclubCopy
    var namespace: Namespace.ID?
    let onOpenBook: (String) -> Void
    var plannedYearBase = Calendar.current.component(.year, from: .now)
    var onSetPlannedYear: ((String, Int?) -> Void)?

    var body: some View {
        BookclubCard(padding: 0) {
            VStack(spacing: 0) {
                ForEach(Array(entries.enumerated()), id: \.element.id) { index, entry in
                    LibraryListRow(
                        entry: entry,
                        copy: copy,
                        namespace: namespace,
                        onOpenBook: { onOpenBook(entry.id) },
                        plannedYearBase: plannedYearBase,
                        onSetPlannedYear: onSetPlannedYear.map { handler in { handler(entry.id, $0) } }
                    )

                    if index < entries.count - 1 {
                        BookclubRowDivider()
                    }
                }
            }
        }
    }
}
