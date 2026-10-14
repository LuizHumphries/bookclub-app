import SwiftUI

/// "Notes and Reviews": heading, the Notes | Reviews switch, and whichever card the switch
/// selects. The cards are slots; the host owns the data behind them.
struct PersonalBookNotesSection<NotesCard: View, ReviewCard: View>: View {
    let heading: String
    let notesTabLabel: String
    let reviewsTabLabel: String
    @Binding var selectedTab: UserBookAnnotationKind
    @ViewBuilder let notesCard: () -> NotesCard
    @ViewBuilder let reviewCard: () -> ReviewCard

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            Text(heading)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)
                .accessibilityAddTraits(.isHeader)

            Picker(heading, selection: $selectedTab) {
                Text(notesTabLabel).tag(UserBookAnnotationKind.note)
                Text(reviewsTabLabel).tag(UserBookAnnotationKind.review)
            }
            .pickerStyle(.segmented)
            .accessibilityIdentifier("annotations.tab")

            if selectedTab == .review {
                reviewCard()
            } else {
                notesCard()
            }
        }
    }
}
