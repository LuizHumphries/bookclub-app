import SwiftUI

/// The navigation-bar actions of the club detail screen: one overflow menu.
///
/// The header used to carry three 44pt circles in its top-trailing corner, filled
/// with `surface` on a `surface-container-lowest` card — depth pointing the wrong
/// way — competing with the club's name for the same corner. Screen-level actions
/// belong in the navigation bar.
///
/// Stateless: every entry is derived from the capability snapshot and reports through
/// a closure, so the screen keeps every mutation. Android counterpart: `ClubDetailTopBar`.
struct ClubDetailTopBar: ToolbarContent {
    let clubID: String
    let hasClub: Bool
    let copy: BookclubCopy
    let capabilities: ClubDetailSurfaceCapabilities
    let hasInlineBookCollection: Bool
    let isSharedReadingMode: Bool
    let isRefreshing: Bool
    let isLifecycleWorking: Bool
    let canStartLeave: Bool
    let isOwnershipTransferRefreshing: Bool
    let isLeaveBlockingClubMutations: Bool
    let onViewAllBooks: () -> Void
    let onInvite: () -> Void
    let onReportClub: () -> Void
    let onAddBook: () -> Void
    let onTransferOwnership: () -> Void
    let onLeave: () -> Void
    let onOpenSettings: () -> Void
    let onReopen: () -> Void
    let onClose: () -> Void
    let onDelete: () -> Void

    var body: some ToolbarContent {
        ToolbarItem(placement: .topBarTrailing) {
            if hasClub && (!hasInlineBookCollection
                || capabilities.hasActionMenuEntry
                || capabilities.canAddClubBook
                || capabilities.canAddPastRead
                || capabilities.canViewSharedReadingDetails) {
                Menu {
                    if !hasInlineBookCollection {
                        Button(copy.sharedReadingViewAllBooks, systemImage: "books.vertical") {
                            onViewAllBooks()
                        }
                    }

                    if isSharedReadingMode && capabilities.canViewSharedReadingDetails {
                        NavigationLink(value: AppRoute.sharedReading(clubID)) {
                            Label(copy.sharedReadingDetails, systemImage: "book.pages")
                        }
                    }

                    if isRefreshing {
                        Label(copy.clubLifecycleRefreshing, systemImage: "arrow.triangle.2.circlepath")
                    }

                    if capabilities.canInvite {
                        Button(copy.clubInviteAction, systemImage: "person.badge.plus") {
                            onInvite()
                        }
                        .disabled(!capabilities.allowsMutation(capabilities.canInvite))
                    }

                    Button(copy.safetyReportClubAction, systemImage: "flag") {
                        onReportClub()
                    }

                    if capabilities.canManageInvitations {
                        NavigationLink(
                            value: AppRoute.clubInvitations(clubID)
                        ) {
                            Label(copy.clubInvitationsAction, systemImage: "envelope.badge")
                        }
                    }

                    if capabilities.canAddClubBook || capabilities.canAddPastRead {
                        Button(copy.clubAddBookAction, systemImage: "plus") {
                            onAddBook()
                        }
                        .disabled(!capabilities.allowsMutation(capabilities.canAddClubBook || capabilities.canAddPastRead))
                    }

                    if capabilities.canTransferOwnership {
                        Button(copy.clubTransferOwnershipAction, systemImage: "person.2") {
                            onTransferOwnership()
                        }
                        .disabled(
                            !capabilities.allowsMutation(capabilities.canTransferOwnership)
                                || isOwnershipTransferRefreshing
                        )
                    }

                    if canStartLeave {
                        Button(
                            copy.clubLeaveAction,
                            systemImage: "rectangle.portrait.and.arrow.right",
                            role: .destructive
                        ) {
                            onLeave()
                        }
                        .disabled(!capabilities.allowsMutation(capabilities.canLeaveClub))
                    }

                    if capabilities.canManageClubSettings {
                        Button(copy.clubSettingsAction, systemImage: "gearshape") {
                            onOpenSettings()
                        }
                        .disabled(
                            !capabilities.allowsMutation(capabilities.canManageClubSettings)
                        )
                    }

                    if capabilities.canReopenClub {
                        Button(copy.clubReopenAction, systemImage: "lock.open") {
                            onReopen()
                        }
                        .disabled(
                            isLifecycleWorking
                                || !capabilities.allowsMutation(capabilities.canReopenClub)
                        )
                    }

                    if capabilities.canCloseClub {
                        Button(copy.clubCloseAction, systemImage: "lock", role: .destructive) {
                            onClose()
                        }
                        .disabled(
                            isLifecycleWorking
                                || !capabilities.allowsMutation(capabilities.canCloseClub)
                        )
                    }

                    if capabilities.canDeleteClub {
                        Button(copy.clubDeleteAction, systemImage: "trash", role: .destructive) {
                            onDelete()
                        }
                        .disabled(!capabilities.allowsMutation(capabilities.canDeleteClub))
                    }

                } label: {
                    Image(systemName: "ellipsis")
                        .bookclubIcon(BookclubIcon.md)
                        .foregroundStyle(BookclubColor.primary)
                        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                }
                .menuOrder(.fixed)
                .disabled(isLeaveBlockingClubMutations || isOwnershipTransferRefreshing)
                .accessibilityLabel(copy.clubMoreActions)
                .accessibilityValue(isRefreshing ? copy.clubLifecycleRefreshing : "")
            }
        }
    }
}
