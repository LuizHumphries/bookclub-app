import SwiftUI

struct BookclubCompletionStatsRow: View {
    let stats: BookclubCompletionStats
    let copy: BookclubCopy

    var body: some View {
        HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
            BookclubStatTile(
                value: stats.pagesRead,
                label: copy.bookCompletionPages,
                ink: BookclubColor.tertiary
            )
            if let durationDays = stats.durationDays {
                BookclubStatTile(value: durationDays, label: copy.bookCompletionDays)
            }
            if let dayStreak = stats.dayStreak {
                BookclubStatTile(value: dayStreak, label: copy.bookCompletionStreak)
            }
        }
        .frame(maxWidth: .infinity)
        .padding(.top, BookclubSpace.s3)
    }
}
