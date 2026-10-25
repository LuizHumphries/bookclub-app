import SwiftUI
struct AdvancedStatsGoalsSection: View {
    let items: [ReadingInsightGoal]
    let copy: BookclubCopy
    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubSectionHeader(title: copy.advancedStatsGoals)
            if items.isEmpty { Text(copy.advancedStatsNoBreakdown).foregroundStyle(BookclubColor.onSurfaceVariant) }
            ForEach(items, id: \.year) { item in
                LabeledContent(String(item.year), value: copy.readingGoalBooksCount(item.finishedCount, of: item.targetBooks) + (item.reached ? " · \(copy.readingGoalReached)" : ""))
            }
        }.bookclubText(.bodyMd).accessibilityIdentifier("advanced-stats.goals")
    }
}
