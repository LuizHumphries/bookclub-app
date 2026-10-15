import SwiftUI

/// Revoke confirmation sheet and the observers that keep its intent honest
/// when the coordinator's rows, phase or notice change underneath it.
struct ClubInvitationsSheets: ViewModifier {
    let coordinator: ClubInvitationsCoordinator
    let copy: BookclubCopy
    @Binding var confirmation: APIClubInvitation?
    let onToast: (String) -> Void
    let onReconcile: () -> Void

    func body(content: Content) -> some View {
        content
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
                            onToast(copy.clubInvitationRevokedToast)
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
                onReconcile()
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
                onReconcile()
            }
            .onChange(of: coordinator.revokingInvitationID) { _, invitationID in
                guard invitationID == nil else { return }
                onReconcile()
            }
            .onChange(of: confirmation) { oldValue, newValue in
                guard newValue == nil, let oldValue else { return }
                // A swipe-to-dismiss is still a cancellation. Without this fence an
                // ambiguous retry ID could leak into a later confirmation for a new intent.
                coordinator.cancelRevoke(invitationID: oldValue.id)
            }
    }
}
