import SwiftUI
struct AdvancedStatsRatingsSection: View {
    let items: [ReadingInsightRating]
    let copy: BookclubCopy
    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubSectionHeader(title: copy.advancedStatsRatings)
            ForEach(Array(items.enumerated()), id: \.offset) { _, item in
                LabeledContent(copy.readingGoalNumber(item.rating), value: String(item.count))
            }
        }.bookclubText(.bodyMd).accessibilityIdentifier("advanced-stats.ratings")
    }
}
