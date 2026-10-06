import SwiftUI

enum ClubMemberChange {
    /// A deleted Club or revoked membership is terminal, as it is on the Club detail.
    static func isClubGone(_ error: Error) -> Bool {
        (error as? APIClientError)?.errorCode?.rawValue == "NOT_FOUND"
    }

    /// Four actions return through one callback, and only the row that was tapped says
    /// which one it was: promote and demote move the role, block and unblock the state.
    static func toast(
        from previous: APIClubMembership,
        to updated: APIClubMembership?,
        copy: BookclubCopy
    ) -> String? {
        guard let updated else { return copy.clubMemberRemovedToast }
        if updated.role != previous.role {
            return ClubAccess.canManage(role: updated.role)
                ? copy.clubMemberPromotedToast
                : copy.clubMemberDemotedToast
        }
        if updated.state != previous.state {
            return updated.state == "blocked" ? copy.clubMemberBlockedToast : copy.clubMemberUnblockedToast
        }
        return nil
    }
}

/// The Club's whole roster on its own screen, with the same rows and the same member
/// actions as the roster section of the Club detail.
struct ClubMembersView: View {
    let clubID: String
    let service: ClubService
    let onDeparted: () -> Void
    let onMemberCountChanged: (Int) -> Void

    @Environment(AppSettings.self) private var settings
    @Environment(BookclubToastCenter.self) private var toasts
    @Environment(AuthService.self) private var authService
    @Environment(\.dismiss) private var dismiss
    @State private var projection: ClubDetailProjection
    @State private var isRefreshing = false
    @State private var selectedMembership: APIClubMembership?
    @State private var pendingSafetyReportTarget: SafetyReportTarget?
    @State private var safetyReportTarget: SafetyReportTarget?
    @State private var isShowingSafetyReport = false

    init(clubID: String, service: ClubService, onDeparted: @escaping () -> Void = {},
         onMemberCountChanged: @escaping (Int) -> Void = { _ in }) {
        self.clubID = clubID
        self.service = service
        self.onDeparted = onDeparted
        self.onMemberCountChanged = onMemberCountChanged
        _projection = State(initialValue: ClubDetailProjection(snapshot: service.snapshot(for: clubID)))
    }

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }

    private var surfaceCapabilities: ClubDetailSurfaceCapabilities {
        ClubDetailSurfaceCapabilities.resolve(
            club: projection.club,
            memberships: projection.memberships,
            clubBookPolicy: projection.clubBookPolicy,
            isRefreshing: isRefreshing
        )
    }

    private func canReportMembership(_ membership: APIClubMembership) -> Bool {
        guard let viewerMembershipID = projection.club?.viewerMembership?.id,
              membership.id != viewerMembershipID else {
            return false
        }
        if let viewerUserID = authService.currentUser?.id, membership.user?.id == viewerUserID {
            return false
        }
        return true
    }

    private func refresh() async {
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
                BookclubCard(padding: 0) {
                    ForEach(Array(projection.memberships.enumerated()), id: \.element.id) { index, membership in
                        ClubMemberRow(
                            membership: membership,
                            copy: copy,
                            isManageable: surfaceCapabilities.allowsMutation(
                                surfaceCapabilities.canManageMembers
                            ),
                            canReport: canReportMembership(membership),
                            onSelect: { selectedMembership = membership }
                        )
                        if index < projection.memberships.count - 1 { BookclubRowDivider() }
                    }
                }
                .accessibilityIdentifier("club.members.list")
            }
        }
        .navigationTitle("")
        .navigationBarTitleDisplayMode(.inline)
        .accessibilityIdentifier("club.members.screen")
        .task(id: clubID) { await refresh() }
        .refreshable { await refresh() }
        .sheet(item: $selectedMembership, onDismiss: {
            guard let target = pendingSafetyReportTarget else { return }
            pendingSafetyReportTarget = nil
            DispatchQueue.main.async {
                safetyReportTarget = target
                isShowingSafetyReport = true
            }
        }) { membership in
            ClubMemberActionsSheet(
                clubID: clubID,
                membership: membership,
                service: service,
                copy: copy,
                isClubWritable: surfaceCapabilities.allowsMutation(
                    surfaceCapabilities.canManageMembers
                ),
                canReport: canReportMembership(membership),
                onReport: {
                    pendingSafetyReportTarget = .memberProfile(
                        clubID: clubID,
                        membershipID: membership.id
                    )
                    selectedMembership = nil
                }
            ) { updatedMembership in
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
        .sheet(isPresented: $isShowingSafetyReport, onDismiss: { safetyReportTarget = nil }) {
            if let target = safetyReportTarget {
                SafetyReportSheet(target: target, service: service.contractService)
            }
        }
    }
}
