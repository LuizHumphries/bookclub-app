import SwiftUI

/// A titled value in the details row (publisher, year, pages).
struct SearchDetailFact: View {
    let title: String
    let value: String

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.micro) {
            Text(title)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
            Text(value)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}
