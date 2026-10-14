import SwiftUI

/// The "Notes" title with the add action beside it. The action only exists once the
/// reader has the book on their own shelf.
struct ClubVaultNotesHeader: View {
    let copy: BookclubCopy
    let tab: UserBookAnnotationKind
    let canAdd: Bool
    let addLabel: String
    let isPreparing: Bool
    let onAdd: () -> Void

    var body: some View {
        HStack(alignment: .firstTextBaseline, spacing: BookclubSpace.stackSm) {
            Image(systemName: "quote.bubble")
                .bookclubIcon(BookclubIcon.lg)
                .foregroundStyle(BookclubGrade.goldDeep)
                .accessibilityHidden(true)

            Text(copy.bookNotesTitle)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)
                .accessibilityAddTraits(.isHeader)

            Spacer(minLength: 0)

            if canAdd {
                Button {
                    onAdd()
                } label: {
                    Text(addLabel)
                }
                .buttonStyle(
                    BookclubButtonStyle(
                        variant: .text,
                        size: .sm,
                        fullWidth: false,
                        isLoading: isPreparing
                    )
                )
                .accessibilityHint(copy.bookNoteAudienceTitle)
                .accessibilityIdentifier(tab == .review ? "club.review.create" : "club.note.create")
            }
        }
    }
}
