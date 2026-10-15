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
                ClubMembersList(
                    memberships: memberships,
                    copy: copy,
                    isManageable: isManageable,
                    canReport: canReport,
                    onSelect: onSelect
                )
            }
        }
    }
}
