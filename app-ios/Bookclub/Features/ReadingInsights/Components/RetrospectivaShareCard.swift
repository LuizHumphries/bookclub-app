import SwiftUI
/// Preview and export render this same fixed logical-size card; identity is nil unless opted in.
struct RetrospectivaShareCard: View {
    let snapshot: RetrospectivaSnapshot
    let identity: String?
    let copy: BookclubCopy
    var body: some View {
        let includedIdentity = identity.flatMap { $0.isEmpty ? nil : $0 }
        VStack(alignment: .leading, spacing: includedIdentity == nil ? BookclubSpace.stackLg : BookclubSpace.stackSm) {
            Text(String(snapshot.year)).bookclubText(.headlineLg).foregroundStyle(BookclubColor.primary)
            Text(copy.retrospectivaTotals).bookclubText(.headlineMd)
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                LabeledContent(copy.advancedStatsBooks, value: String(snapshot.totals.booksFinished))
                LabeledContent(copy.advancedStatsPages, value: String(snapshot.totals.pagesFinished))
            }.bookclubText(.headlineSm)
            if let genre = snapshot.topGenres.first { Text(genre.name).bookclubText(.bodyMd).lineLimit(1) }
            Spacer(minLength: 0)
            if let includedIdentity { Text(includedIdentity).bookclubText(.labelBold).lineLimit(2) }
            Text(copy.retrospectivaShareBrand).bookclubText(.headlineSm).foregroundStyle(BookclubColor.primary)
        }
        .padding(BookclubSpace.s3)
        .frame(width: BookclubPerksMetric.shareWidth, height: BookclubPerksMetric.shareHeight, alignment: .topLeading)
        .foregroundStyle(BookclubColor.onSurface).background(BookclubColor.primaryFixed)
        .dynamicTypeSize(.large)
    }
}
