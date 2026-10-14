import SwiftUI

struct LibraryList: View {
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
