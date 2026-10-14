import SwiftUI

struct SharedReadingSelectedBookDetails: View {
    let title: String
    let author: String?
    let stateLabel: String?
    let timingLabel: String
    var pendingHint: String?
    var titleLineLimit: Int? = 3

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            if let stateLabel {
                Text(stateLabel)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            }

            Text(title)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)
                .lineLimit(titleLineLimit)
                .fixedSize(horizontal: false, vertical: true)

            if let author, !author.isEmpty {
                Text(author)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .lineLimit(2)
            }

            Text(timingLabel)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)

            if let pendingHint {
                Text(pendingHint)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.primary)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
    }
}
