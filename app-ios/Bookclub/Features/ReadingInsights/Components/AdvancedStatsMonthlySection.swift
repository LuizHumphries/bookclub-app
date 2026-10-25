import SwiftUI
struct AdvancedStatsMonthlySection: View {
    let items: [ReadingInsightMonth]
    let copy: BookclubCopy
    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubSectionHeader(title: copy.advancedStatsMonthly)
            ForEach(items, id: \.month) { item in
                LabeledContent(item.month, value: copy.advancedStatsMonthFacts(books: item.books, pages: item.pages))
            }
        }.bookclubText(.bodyMd).accessibilityIdentifier("advanced-stats.monthly")
    }
}
