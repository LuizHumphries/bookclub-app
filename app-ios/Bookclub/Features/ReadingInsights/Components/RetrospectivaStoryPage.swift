import SwiftUI
struct RetrospectivaStoryPage: View {
    let kind: RetrospectivaStoryPageKind
    let snapshot: RetrospectivaSnapshot
    let copy: BookclubCopy
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                Text(title).bookclubText(.headlineLg).foregroundStyle(BookclubColor.primary).accessibilityAddTraits(.isHeader)
                switch kind {
                case .totals:
                    Text(copy.advancedStatsMonthFacts(books: snapshot.totals.booksFinished, pages: snapshot.totals.pagesFinished)).bookclubText(.headlineMd)
                    LabeledContent(copy.advancedStatsDNF, value: String(snapshot.totals.dnfCount))
                    LabeledContent(copy.advancedStatsAverageDays, value: snapshot.totals.averageDaysToFinish.map(copy.readingGoalNumber) ?? copy.advancedStatsNoAverage)
                    if let book = snapshot.totals.longestBook { LabeledContent(copy.advancedStatsLongestBook, value: book.title) }
                    if let book = snapshot.totals.shortestBook { LabeledContent(copy.advancedStatsShortestBook, value: book.title) }
                case .goal:
                    if let goal = snapshot.goal {
                        Text(copy.readingGoalBooksCount(goal.finishedCount, of: goal.targetBooks))
                        if goal.reached { Text(copy.readingGoalReached) }
                    } else { Text(copy.retrospectivaEmpty) }
                case .books:
                    book(snapshot.bestRatedBook, title: copy.retrospectivaBestBook)
                    book(snapshot.firstBook, title: copy.retrospectivaFirstBook)
                    book(snapshot.lastBook, title: copy.retrospectivaLastBook)
                    if snapshot.bestRatedBook == nil, snapshot.firstBook == nil, snapshot.lastBook == nil { Text(copy.retrospectivaEmpty) }
                case .genres:
                    ForEach(Array(snapshot.topGenres.enumerated()), id: \.offset) { _, item in LabeledContent(item.name, value: String(item.books)) }
                    if snapshot.topGenres.isEmpty { Text(copy.retrospectivaEmpty) }
                case .authors:
                    ForEach(Array(snapshot.topAuthors.enumerated()), id: \.offset) { _, item in LabeledContent(item.name, value: String(item.books)) }
                    if snapshot.topAuthors.isEmpty { Text(copy.retrospectivaEmpty) }
                case .activity:
                    Text(copy.retrospectivaStreakDays(snapshot.streakRecord))
                    ForEach(snapshot.heatmap, id: \.month) { month in
                        LabeledContent(String(month.month), value: copy.retrospectivaActiveDays(month.activeDays) + " · \(month.pagesAdvanced)")
                    }
                case .clubs:
                    ForEach(snapshot.clubsReadWith, id: \.clubId) { club in LabeledContent(club.name, value: String(club.readings)) }
                    if snapshot.clubsReadWith.isEmpty { Text(copy.retrospectivaEmpty) }
                }
            }
            .bookclubText(.bodyMd).foregroundStyle(BookclubColor.onSurface)
            .frame(maxWidth: .infinity, alignment: .leading).padding(BookclubSpace.s2)
        }.background(BookclubColor.surfaceContainerLowest).clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card))
    }
    @ViewBuilder private func book(_ value: ReadingInsightBook?, title: String) -> some View {
        if let value {
            HStack(spacing: BookclubSpace.s2) {
                BookclubCover(title: value.title, url: value.coverImageUrl.flatMap(URL.init(string:)), size: .sm).accessibilityHidden(true)
                VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                    Text(title).bookclubText(.labelSm).foregroundStyle(BookclubColor.onSurfaceVariant)
                    Text(value.title).bookclubText(.labelBold)
                }
            }
        }
    }
    private var title: String {
        switch kind {
        case .totals: copy.retrospectivaTotals
        case .goal: copy.retrospectivaGoal
        case .books: copy.retrospectivaBooks
        case .genres: copy.retrospectivaGenres
        case .authors: copy.retrospectivaAuthors
        case .activity: copy.retrospectivaActivity
        case .clubs: copy.retrospectivaClubs
        }
    }
}
