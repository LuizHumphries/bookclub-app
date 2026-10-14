import SwiftUI

/// The roster as one card of member rows, or the empty row when nobody is listed.
/// Android counterpart: `ClubMembersSection`.
struct ClubMembersSection: View {
    let memberships: [APIClubMembership]
    let copy: BookclubCopy
    let isManageable: Bool
    let canReport: (APIClubMembership) -> Bool
    let onSelect: (APIClubMembership) -> Void

    var body: some View {
        ClubDetailSection(title: copy.clubMembersTitle) {
            if memberships.isEmpty {
                ClubDetailEmptyRow(glyph: "person.2", text: copy.clubNoMembers)
            } else {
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
            }
        }
    }
}
