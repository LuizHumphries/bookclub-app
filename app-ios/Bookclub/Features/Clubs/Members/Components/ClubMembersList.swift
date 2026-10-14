import SwiftUI

/// The roster card: one row per membership, separated by dividers.
struct ClubMembersList: View {
    let memberships: [APIClubMembership]
    let copy: BookclubCopy
    let isManageable: Bool
    let canReport: (APIClubMembership) -> Bool
    let onSelect: (APIClubMembership) -> Void

    var body: some View {
        BookclubCard(padding: 0) {
            ForEach(Array(memberships.enumerated()), id: \.element.id) { index, membership in
                ClubMemberRow(
                    membership: membership,
                    copy: copy,
                    isManageable: isManageable,
                    canReport: canReport(membership),
                    onSelect: { onSelect(membership) }
                )
                if index < memberships.count - 1 { BookclubRowDivider() }
            }
        }
        .accessibilityIdentifier("club.members.list")
    }
}
