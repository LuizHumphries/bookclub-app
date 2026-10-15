import SwiftUI

/// The address the verification mail went to, in a pill. Stateless leaf.
struct AuthEmailChip: View {
    let email: String

    var body: some View {
        Text(email)
            .bookclubText(.labelBold)
            .foregroundStyle(BookclubColor.onPrimaryFixedVariant)
            .padding(.horizontal, BookclubSpace.cardPadding)
            .padding(.vertical, BookclubSpace.stackSm)
            .background(BookclubColor.primaryFixed)
            .clipShape(Capsule())
    }
}
