import SwiftUI
struct ReadingInsightRankSection: View {
    let title: String
    let items: [ReadingInsightRank]
    let emptyText: String
    let copy: BookclubCopy
    let identifier: String
    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubSectionHeader(title: title)
            if items.isEmpty { Text(emptyText).foregroundStyle(BookclubColor.onSurfaceVariant) }
            ForEach(Array(items.enumerated()), id: \.offset) { _, item in
                LabeledContent(item.name, value: String(item.books))
            }
        }.bookclubText(.bodyMd).accessibilityIdentifier(identifier)
    }
}
