import SwiftUI

extension ClubMembersView {
    var body: some View {
        BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.zero) {
            Text(copy.clubMembersTitle)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)
                .accessibilityAddTraits(.isHeader)

            if let loadError = projection.loadError {
                BookclubNotice(text: loadError, tone: .error)
            }

            if projection.club == nil, projection.loadError == nil {
                ClubDetailLoadingState(label: copy.clubLoading)
            } else if projection.memberships.isEmpty {
                Text(copy.clubNoMembers)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            } else {
                ClubMembersList(
                    memberships: projection.memberships,
                    copy: copy,
                    isManageable: surfaceCapabilities.allowsMutation(
                        surfaceCapabilities.canManageMembers
                    ),
                    canReport: canReportMembership,
                    onSelect: { selectedMembership = $0 }
                )
            }
        }
        .navigationTitle("")
        .navigationBarTitleDisplayMode(.inline)
        .accessibilityIdentifier("club.members.screen")
        .task(id: clubID) { await refresh() }
        .refreshable { await refresh() }
        .modifier(ClubMembersSheets(
            clubID: clubID,
            service: service,
            copy: copy,
            isClubWritable: surfaceCapabilities.allowsMutation(
                surfaceCapabilities.canManageMembers
            ),
            canReport: canReportMembership,
            selectedMembership: $selectedMembership,
            pendingSafetyReportTarget: $pendingSafetyReportTarget,
            safetyReportTarget: $safetyReportTarget,
            isShowingSafetyReport: $isShowingSafetyReport,
            onMemberChanged: applyMemberChange
        ))
    }

    private func applyMemberChange(from membership: APIClubMembership, to updatedMembership: APIClubMembership?) {
        if let published = service.applyMemberChange(
            clubID: clubID,
            membershipID: membership.id,
            updated: updatedMembership
        ) {
            projection.memberships = published.memberships
            projection.membershipPolicy = published.membershipPolicy
            onMemberCountChanged(published.activeMemberCount)
        }
        if let message = ClubMemberChange.toast(from: membership, to: updatedMembership, copy: copy) {
            toasts.show(message)
        }
    }
}
