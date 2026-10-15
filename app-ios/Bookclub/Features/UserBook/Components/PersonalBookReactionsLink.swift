import SwiftUI

/// "Reactions" section: a single card that opens the reader's own reactions to the book.
struct PersonalBookReactionsLink: View {
    let userBookID: String
    let title: String
    let seeAllLabel: String

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubSectionHeader(title: title)

            NavigationLink(value: AppRoute.reactions(
                ReactionsRoute(userBookID: userBookID, initialScope: .yours)
            )) {
                ClubReactionsCard(label: seeAllLabel)
            }
            .buttonStyle(BookclubPressStyle())
            .accessibilityLabel(seeAllLabel)
            .accessibilityIdentifier("reactions.open")

        }
    }
}
