import SwiftUI

struct SharedReadingCompletionFact: View {
    let label: String
    let value: String

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            Text(label)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
            Text(value)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)
        }
    }
}
