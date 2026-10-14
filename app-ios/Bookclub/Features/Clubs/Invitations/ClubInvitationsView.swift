import Foundation
import Observation
import SwiftUI

struct ClubInvitationsView: View {
    let clubID: String
    let service: ClubService

    @Environment(AppSettings.self) private var settings
    @Environment(BookclubToastCenter.self) private var toasts
    @Environment(\.dismiss) private var dismiss
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var coordinator: ClubInvitationsCoordinator
    @State private var confirmation: APIClubInvitation?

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

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }

    private var convergenceNotice: String? {
        switch coordinator.notice {
        case .notFound: return copy.clubInvitationNoLongerAvailable
        case .expired: return copy.clubInvitationExpiredNotice
        case .alreadyRevoked: return copy.clubInvitationAlreadyRevokedNotice
        case .alreadyAccepted: return copy.clubInvitationAlreadyAcceptedNotice
        case .conflict: return copy.clubInvitationConflictNotice
        case .initialFailure, .refreshFailure, .lostAccess, nil: return nil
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
                    VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                        BookclubNotice(text: copy.clubInvitationsLostAccess, isError: true)

                        Button(copy.backAction) {
                            dismiss()
                        }
                        .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                        .accessibilityLabel(copy.backAction)
                    }
                    .transition(.opacity)
                } else if coordinator.rows.isEmpty {
                    if coordinator.phase == .initialFailure {
                        BookclubEmptyState(
                            title: copy.clubInvitationsInitialFailed,
                            message: copy.clubInvitationsInitialFailureBody,
                            glyph: "envelope",
                            accent: .lagoon
                        ) {
                            Button(copy.clubRetry) {
                                Task { await coordinator.load() }
                            }
                            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                        }
                        .transition(.opacity)
                    } else if coordinator.phase == .refreshFailure {
                        BookclubEmptyState(
                            title: copy.clubInvitationsRefreshFailedTitle,
                            message: copy.clubInvitationsRefreshFailed,
                            glyph: "envelope",
                            accent: .lagoon
                        ) {
                            Button(copy.clubRetry) {
                                Task { await coordinator.refresh() }
                            }
                            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                        }
                        .transition(.opacity)
                    } else {
                        // intentionally no CTA: invitation creation stays in the Club detail Invite action; this screen only lists and revokes invitations.
                        BookclubEmptyState(
                            title: copy.clubInvitationsEmptyTitle,
                            message: copy.clubInvitationsEmptyBody,
                            glyph: "envelope",
                            accent: .lagoon
                        ) { EmptyView() }
                        .transition(.opacity)
                    }
                } else {
                    VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                        if coordinator.notice == .refreshFailure {
                            BookclubNotice(text: copy.clubInvitationsRefreshFailed, isError: true)
                        }

                        BookclubCard(padding: 0) {
                            ForEach(Array(coordinator.rows.enumerated()), id: \.element.id) { index, invitation in
                                ClubInvitationRow(
                                    invitation: invitation,
                                    copy: copy,
                                    canRevoke: coordinator.canManageInvitations,
                                    isRevoking: coordinator.isRevoking(invitation.id),
                                    onRevoke: {
                                        guard coordinator.canManageInvitations,
                                              invitation.typedStatus == .open,
                                              coordinator.revokingInvitationID == nil else { return }
                                        confirmation = invitation
                                    }
                                )

                                if index < coordinator.rows.count - 1 {
                                    BookclubRowDivider()
                                }
                            }
                        }
                    }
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
        .sheet(item: $confirmation) { invitation in
            ClubInvitationRevokeSheet(
                invitation: invitation,
                copy: copy,
                isWorking: coordinator.isRevoking(invitation.id),
                failure: coordinator.revokeFailure,
                onConfirm: {
                    let failure = await coordinator.revoke(invitationID: invitation.id)
                    if failure == nil {
                        confirmation = nil
                        toasts.show(copy.clubInvitationRevokedToast)
                    } else if failure == .forbidden {
                        confirmation = nil
                    }
                },
                onCancel: {
                    coordinator.cancelRevoke(invitationID: invitation.id)
                    confirmation = nil
                }
            )
            .bookclubSheet([.medium])
        }
        .onChange(of: coordinator.rows) { _, _ in
            reconcileConfirmation()
        }
        .onChange(of: coordinator.phase) { _, phase in
            if phase == .accessLost { confirmation = nil }
        }
        .onChange(of: coordinator.notice) { _, notice in
            // A state conflict invalidates the confirmation intent even if the
            // convergence read failed or returned the same open row. The next tap must
            // come from a newly refreshed, capability-gated screen state.
            if notice == .conflict { confirmation = nil }
        }
        .onChange(of: coordinator.convergenceSuspended) { _, suspended in
            if suspended { confirmation = nil }
        }
        .onChange(of: coordinator.club) { _, _ in
            reconcileConfirmation()
        }
        .onChange(of: coordinator.revokingInvitationID) { _, invitationID in
            guard invitationID == nil else { return }
            reconcileConfirmation()
        }
        .onChange(of: confirmation) { oldValue, newValue in
            guard newValue == nil, let oldValue else { return }
            // A swipe-to-dismiss is still a cancellation. Without this fence an
            // ambiguous retry ID could leak into a later confirmation for a new intent.
            coordinator.cancelRevoke(invitationID: oldValue.id)
        }
    }

    private func reconcileConfirmation() {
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
}
