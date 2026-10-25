import SwiftUI
struct AdvancedStatsSummaryCard: View {
    let snapshot: AdvancedStatsSnapshot
    let copy: BookclubCopy
    var body: some View {
        BookclubCard(padding: BookclubSpace.s2) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                LabeledContent(copy.advancedStatsBooks, value: String(snapshot.booksFinished))
                LabeledContent(copy.advancedStatsPages, value: String(snapshot.pagesFinished))
                LabeledContent(copy.advancedStatsDNF, value: String(snapshot.dnfCount))
                LabeledContent(copy.advancedStatsAverageDays, value: snapshot.averageDaysToFinish.map(copy.readingGoalNumber) ?? copy.advancedStatsNoAverage)
                if let book = snapshot.longestBook { LabeledContent(copy.advancedStatsLongestBook, value: book.title) }
                if let book = snapshot.shortestBook { LabeledContent(copy.advancedStatsShortestBook, value: book.title) }
                if snapshot.booksFinished == 0 { Text(copy.advancedStatsEmpty).foregroundStyle(BookclubColor.onSurfaceVariant) }
            }
            .bookclubText(.bodyMd)
            .foregroundStyle(BookclubColor.onSurface)
        }.accessibilityIdentifier("advanced-stats.summary")
    }
}
