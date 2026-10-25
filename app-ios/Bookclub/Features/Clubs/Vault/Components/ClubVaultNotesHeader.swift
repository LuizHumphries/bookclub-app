import SwiftUI

/// The "Review" title of the club vault block.
struct ClubVaultNotesHeader: View {
    let copy: BookclubCopy

    var body: some View {
        HStack(alignment: .firstTextBaseline, spacing: BookclubSpace.stackSm) {
            Image(systemName: "quote.bubble")
                .bookclubIcon(BookclubIcon.lg)
                .foregroundStyle(BookclubGrade.goldDeep)
                .accessibilityHidden(true)

            Text(copy.bookReviewSectionTitle)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)
                .accessibilityAddTraits(.isHeader)

        }
    }
}
