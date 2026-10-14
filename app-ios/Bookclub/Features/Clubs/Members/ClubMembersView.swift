import SwiftUI

/// The Club's whole roster on its own screen, with the same rows and the same member
/// actions as the roster section of the Club detail.
/// State, init and refresh live here.
/// Android counterpart: `ClubMembersScreen`.
struct ClubMembersView: View {
    let clubID: String
    let service: ClubService
    let onDeparted: () -> Void
    let onMemberCountChanged: (Int) -> Void

    @Environment(AppSettings.self) var settings
    @Environment(BookclubToastCenter.self) var toasts
    @Environment(AuthService.self) var authService
    @Environment(\.dismiss) var dismiss
    @State var projection: ClubDetailProjection
    @State var isRefreshing = false
    @State var selectedMembership: APIClubMembership?
    @State var pendingSafetyReportTarget: SafetyReportTarget?
    @State var safetyReportTarget: SafetyReportTarget?
    @State var isShowingSafetyReport = false

    init(clubID: String, service: ClubService, onDeparted: @escaping () -> Void = {},
         onMemberCountChanged: @escaping (Int) -> Void = { _ in }) {
        self.clubID = clubID
        self.service = service
        self.onDeparted = onDeparted
        self.onMemberCountChanged = onMemberCountChanged
        _projection = State(initialValue: ClubDetailProjection(snapshot: service.snapshot(for: clubID)))
    }

    var copy: BookclubCopy { BookclubCopy(language: settings.language) }

    var surfaceCapabilities: ClubDetailSurfaceCapabilities {
        ClubDetailSurfaceCapabilities.resolve(
            club: projection.club,
            memberships: projection.memberships,
            clubBookPolicy: projection.clubBookPolicy,
            isRefreshing: isRefreshing
        )
    }

    func canReportMembership(_ membership: APIClubMembership) -> Bool {
        guard let viewerMembershipID = projection.club?.viewerMembership?.id,
              membership.id != viewerMembershipID else {
            return false
        }
        if let viewerUserID = authService.currentUser?.id, membership.user?.id == viewerUserID {
            return false
        }
        return true
    }

    func refresh() async {
        isRefreshing = true
        defer { isRefreshing = false }
        do {
            let fetched = try await service.fetchSnapshot(for: clubID)
            projection.apply(service.store(fetched))
        } catch is CancellationError {
            return
        } catch {
            if ClubMemberChange.isClubGone(error) {
                service.forgetSnapshot(for: clubID)
                onDeparted()
                dismiss()
                return
            }
            projection.loadError = copy.clubLoadFailedTitle
        }
    }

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
                .accessibilityIdentifier("club.members.list")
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
