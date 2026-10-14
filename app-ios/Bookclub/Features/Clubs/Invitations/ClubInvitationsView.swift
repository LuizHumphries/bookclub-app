import Foundation
import Observation
import SwiftUI

/// Lists a club's invitations and lets owners/admins revoke open ones.
/// State, init and confirmation reconciliation live here.
/// Android counterpart: `ClubInvitationsScreen`.
struct ClubInvitationsView: View {
    let clubID: String
    let service: ClubService

    @Environment(AppSettings.self) var settings
    @Environment(BookclubToastCenter.self) var toasts
    @Environment(\.dismiss) var dismiss
    @Environment(\.accessibilityReduceMotion) var reduceMotion
    @State var coordinator: ClubInvitationsCoordinator
    @State var confirmation: APIClubInvitation?

    init(
        clubID: String,
        service: ClubService,
        onClubUpdated: @escaping @MainActor (APIClub) -> Void = { _ in }
    ) {
        self.clubID = clubID
        self.service = service
        _coordinator = State(
            initialValue: ClubInvitationsCoordinator(
                clubID: clubID,
                service: service,
                onClubUpdated: onClubUpdated
            )
        )
    }

    var copy: BookclubCopy { BookclubCopy(language: settings.language) }

    var convergenceNotice: String? {
        switch coordinator.notice {
        case .notFound: return copy.clubInvitationNoLongerAvailable
        case .expired: return copy.clubInvitationExpiredNotice
        case .alreadyRevoked: return copy.clubInvitationAlreadyRevokedNotice
        case .alreadyAccepted: return copy.clubInvitationAlreadyAcceptedNotice
        case .conflict: return copy.clubInvitationConflictNotice
        case .initialFailure, .refreshFailure, .lostAccess, nil: return nil
        }
    }

    func reconcileConfirmation() {
        guard !coordinator.convergenceSuspended,
              coordinator.revokingInvitationID == nil,
              let current = confirmation else { return }
        let currentID = current.id
        guard let replacement = coordinator.rows.first(where: { $0.id == currentID }) else {
            confirmation = nil
            return
        }
        if replacement.typedStatus == .open && coordinator.canManageInvitations {
            confirmation = replacement
        } else {
            confirmation = nil
        }
    }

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
