import SwiftUI
struct AdvancedStatsView: View {
    let store: ReadingInsightsStore
    @Environment(AppSettings.self) private var settings
    @State private var isChoosingRange = false
    private var copy: BookclubCopy { .init(language: settings.language) }
    var body: some View {
        BookclubPage(flow: .page, backdrop: .none) {
            if let stats = store.stats {
                Button(copy.advancedStatsRangeLabel(from: stats.from, to: stats.to)) { isChoosingRange = true }
                    .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md))
                    .accessibilityLabel(copy.advancedStatsRangeAction).accessibilityIdentifier("advanced-stats.range.open")
                if store.statsFailed { retry }
                AdvancedStatsSummaryCard(snapshot: stats, copy: copy)
                AdvancedStatsMonthlySection(items: stats.monthly, copy: copy)
                ReadingInsightRankSection(title: copy.advancedStatsGenres, items: stats.genres, emptyText: copy.advancedStatsNoBreakdown, copy: copy, identifier: "advanced-stats.genres")
                ReadingInsightRankSection(title: copy.advancedStatsAuthors, items: stats.authors, emptyText: copy.advancedStatsNoBreakdown, copy: copy, identifier: "advanced-stats.authors")
                AdvancedStatsRatingsSection(items: stats.ratingDistribution, copy: copy)
                AdvancedStatsGoalsSection(items: stats.goalHistory, copy: copy)
            } else if store.statsFailed { retry } else {
                BookclubSkeletonLine(.headlineSm).bookclubSkeleton(label: copy.advancedStatsLoading)
            }
        }
        .accessibilityIdentifier("advanced-stats.content")
        .navigationTitle(copy.advancedStatsTitle).navigationBarTitleDisplayMode(.inline).toolbar(.visible, for: .navigationBar)
        .task { await store.refreshStats() }.refreshable { await store.refreshStats() }
        .sheet(isPresented: $isChoosingRange) {
            if let range = store.stats?.range {
                AdvancedStatsRangeSheet(range: range, copy: copy, onApply: { value in
                    isChoosingRange = false; Task { await store.loadStats(range: value) }
                }, onCancel: { isChoosingRange = false })
            }
        }
    }
    private var retry: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubNotice(text: copy.advancedStatsLoadFailed, isError: true)
            Button(copy.retryAction) { Task { await store.refreshStats() } }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md)).accessibilityIdentifier("advanced-stats.retry")
        }
    }
}
