import SwiftUI

/// The sheets behind the club's overflow menu: invite, settings, close, delete and
/// ownership transfer.
///
/// The coordinators are passed as objects, and read inside each sheet, so a sheet
/// follows its coordinator's phase live.
struct ClubManagementSheets: ViewModifier {
    let club: APIClub
    let service: ClubService
    let copy: BookclubCopy
    let capabilities: ClubDetailSurfaceCapabilities
    let lifecycle: ClubLifecycleCoordinator
    let ownershipTransferCoordinator: ClubOwnershipTransferCoordinator?
    @Binding var isShowingInvite: Bool
    @Binding var isShowingSettings: Bool
    @Binding var isShowingClose: Bool
    @Binding var isShowingDelete: Bool
    @Binding var isShowingOwnershipTransfer: Bool
    let onSettingsSaved: (APIClub) -> Void
    let onInvitationsClubUpdated: (APIClub) -> Void
    let onClubDeleted: () -> Void
    let onOwnershipTransferDismissed: () -> Void

    func body(content: Content) -> some View {
        content
            .sheet(isPresented: $isShowingInvite) {
                ClubInviteSheet(
                    clubID: club.id,
                    clubName: club.visibleName(restrictedFallback: copy.clubRestrictedFallback),
                    service: service,
                    canIssueInvitation: capabilities.allowsMutation(capabilities.canInvite)
                )
            }
            .sheet(isPresented: $isShowingSettings) {
                ClubSettingsView(
                    club: club,
                    service: service,
                    onSaved: onSettingsSaved,
                    onInvitationsClubUpdated: onInvitationsClubUpdated,
                    onDeleted: onClubDeleted
                )
            }
            .sheet(isPresented: $isShowingClose) {
                ClubCloseSheet(
                    clubName: club.visibleName(restrictedFallback: copy.clubRestrictedFallback),
                    copy: copy,
                    phase: lifecycle.phase,
                    failure: lifecycle.failure,
                    onConfirm: {
                        await lifecycle.confirmClose()
                    },
                    onRetry: {
                        await lifecycle.retry()
                    },
                    onCancel: {
                        lifecycle.cancel()
                        isShowingClose = false
                    }
                )
            }
            .sheet(isPresented: $isShowingDelete) {
                ClubDeleteSheet(
                    clubID: club.id,
                    clubName: club.visibleName(restrictedFallback: copy.clubRestrictedFallback),
                    service: service,
                    copy: copy,
                    canDelete: capabilities.allowsMutation(capabilities.canDeleteClub),
                    onDeleted: onClubDeleted
                )
            }
            .sheet(
                isPresented: $isShowingOwnershipTransfer,
                onDismiss: onOwnershipTransferDismissed
            ) {
                if let ownershipTransferCoordinator {
                    ClubOwnershipTransferView(
                        coordinator: ownershipTransferCoordinator,
                        copy: copy
                    )
                } else {
                    EmptyView()
                }
            }
    }
}

extension View {
    func clubManagementSheets(_ sheets: ClubManagementSheets) -> some View {
        modifier(sheets)
    }
}
