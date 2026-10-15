import SwiftUI

/// The reader's earlier passes at this book, newest first, each with a delete control.
struct PersonalBookHistorySection: View {
    let title: String
    let items: [PersonalBookHistoryItem]
    let onDelete: (String) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubSectionHeader(title: title)

            BookclubCard {
                VStack(spacing: 0) {
                    ForEach(Array(items.enumerated()), id: \.element.id) { index, item in
                        PersonalBookHistoryRow(item: item) { onDelete(item.id) }

                        if index < items.count - 1 {
                            BookclubRowDivider()
                        }
                    }
                }
            }
        }
    }
}
