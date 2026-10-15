import Foundation
import SwiftUI

struct SharedReadingHistoryRow: View {
    let title: String
    let finishedText: String

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            HStack(spacing: BookclubSpace.stackMd) {
                Image(systemName: "checkmark.circle")
                    .foregroundStyle(BookclubColor.primary)
                    .accessibilityHidden(true)
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(title)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurface)
                    Text(finishedText)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
                Spacer(minLength: 0)
            }
        }
    }
}
