import SwiftUI

/// The entry to the club's reactions for this book. Android counterpart:
/// `ClubVaultReactionsLink`.
struct ClubVaultReactionsLink: View {
    let clubID: String
    let clubBookID: String
    let userBookID: String?
    let copy: BookclubCopy

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubSectionHeader(title: copy.clubReactionsTitle)
            NavigationLink(value: AppRoute.reactions(
                ReactionsRoute(
                    userBookID: userBookID,
                    clubID: clubID,
                    clubBookID: clubBookID,
                    initialScope: .club
                )
            )) {
                ClubReactionsCard(label: copy.reactionsSeeAll)
            }
            .buttonStyle(BookclubPressStyle())
            .accessibilityLabel(copy.reactionsSeeAll)
            .accessibilityHint(copy.reactionsOpenBody)
        }
    }
}
