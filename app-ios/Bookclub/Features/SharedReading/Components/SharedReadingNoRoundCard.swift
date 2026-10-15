import Foundation
import SwiftUI

struct SharedReadingNoRoundCard: View {
    let label: String

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            Label(label, systemImage: "books.vertical")
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
        }
    }
}
