import SwiftUI

extension ClubInvitationsView {
    var body: some View {
        BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.zero) {
            Text(copy.clubInvitationsTitle)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)

            if let convergenceNotice {
                BookclubNotice(text: convergenceNotice, isError: false)
            }

            Group {
                if coordinator.isInitialLoading {
                    ClubInvitationsLoadingState(label: copy.clubInvitationsLoading)
                        .transition(.opacity)
                } else if coordinator.phase == .accessLost {
                    ClubInvitationsAccessLost(copy: copy, onBack: { dismiss() })
                        .transition(.opacity)
                } else if coordinator.rows.isEmpty {
                    emptyState
                        .transition(.opacity)
                } else {
                    ClubInvitationsList(
                        rows: coordinator.rows,
                        copy: copy,
                        showsRefreshFailure: coordinator.notice == .refreshFailure,
                        canRevoke: coordinator.canManageInvitations,
                        isRevoking: coordinator.isRevoking,
                        onRevoke: requestRevoke
                    )
                    .transition(.opacity)
                }
            }
            .animation(reduceMotion ? nil : BookclubMotion.standard, value: coordinator.isInitialLoading)
            .animation(reduceMotion ? nil : BookclubMotion.standard, value: coordinator.phase)
            .animation(reduceMotion ? nil : BookclubMotion.standard, value: coordinator.rows.map(\.id))
        }
        .navigationTitle("")
        .navigationBarTitleDisplayMode(.inline)
        .task(id: clubID) {
            await coordinator.load()
        }
        .onAppear { coordinator.markVisible() }
        .onDisappear { coordinator.markDismissed() }
        .refreshable {
            await coordinator.refresh()
        }
        .modifier(ClubInvitationsSheets(
            coordinator: coordinator,
            copy: copy,
            confirmation: $confirmation,
            onToast: { toasts.show($0) },
            onReconcile: reconcileConfirmation
        ))
    }

    @ViewBuilder
    private var emptyState: some View {
        if coordinator.phase == .initialFailure {
            ClubInvitationsEmptyState(
                title: copy.clubInvitationsInitialFailed,
                message: copy.clubInvitationsInitialFailureBody,
                retryLabel: copy.clubRetry,
                onRetry: { Task { await coordinator.load() } }
            )
        } else if coordinator.phase == .refreshFailure {
            ClubInvitationsEmptyState(
                title: copy.clubInvitationsRefreshFailedTitle,
                message: copy.clubInvitationsRefreshFailed,
                retryLabel: copy.clubRetry,
                onRetry: { Task { await coordinator.refresh() } }
            )
        } else {
            // intentionally no CTA: invitation creation stays in the Club detail Invite action; this screen only lists and revokes invitations.
            ClubInvitationsEmptyState(
                title: copy.clubInvitationsEmptyTitle,
                message: copy.clubInvitationsEmptyBody,
                retryLabel: copy.clubRetry,
                onRetry: nil
            )
        }
    }

    private func requestRevoke(_ invitation: APIClubInvitation) {
        guard coordinator.canManageInvitations,
              invitation.typedStatus == .open,
              coordinator.revokingInvitationID == nil else { return }
        confirmation = invitation
    }
}
