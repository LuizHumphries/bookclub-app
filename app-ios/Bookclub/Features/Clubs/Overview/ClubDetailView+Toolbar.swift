import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

extension ClubDetailView {
    /// The header used to carry three 44pt circles in its top-trailing corner, filled
    /// with `surface` on a `surface-container-lowest` card — depth pointing the wrong
    /// way — competing with the club's name for the same corner. Screen-level actions
    /// belong in the navigation bar.
    @ToolbarContentBuilder
    var clubToolbar: some ToolbarContent {
        ToolbarItem(placement: .topBarTrailing) {
            if club != nil && (!hasInlineClubBookCollection
                || surfaceCapabilities.hasActionMenuEntry
                || surfaceCapabilities.canAddClubBook
                || surfaceCapabilities.canAddPastRead
                || surfaceCapabilities.canViewSharedReadingDetails) {
                Menu {
                    if !hasInlineClubBookCollection {
                        Button(copy.sharedReadingViewAllBooks, systemImage: "books.vertical") {
                            isShowingAllClubBooks = true
                        }
                    }

                    if isSharedReadingMode && surfaceCapabilities.canViewSharedReadingDetails {
                        NavigationLink(value: AppRoute.sharedReading(clubID)) {
                            Label(copy.sharedReadingDetails, systemImage: "book.pages")
                        }
                    }

                    if lifecycle.phase == .refreshing {
                        Label(copy.clubLifecycleRefreshing, systemImage: "arrow.triangle.2.circlepath")
                    }

                    if surfaceCapabilities.canInvite {
                        Button(copy.clubInviteAction, systemImage: "person.badge.plus") {
                            isShowingInvite = true
                        }
                        .disabled(!surfaceCapabilities.allowsMutation(surfaceCapabilities.canInvite))
                    }

                    if club != nil {
                        Button(copy.safetyReportClubAction, systemImage: "flag") {
                            safetyReportTarget = .clubDetails(clubID: clubID)
                            isShowingSafetyReport = true
                        }
                    }

                    if surfaceCapabilities.canManageInvitations {
                        NavigationLink(
                            value: AppRoute.clubInvitations(clubID)
                        ) {
                            Label(copy.clubInvitationsAction, systemImage: "envelope.badge")
                        }
                    }

                    if surfaceCapabilities.canAddClubBook || surfaceCapabilities.canAddPastRead {
                        Button(copy.clubAddBookAction, systemImage: "plus") {
                            isShowingBookPicker = true
                        }
                        .disabled(!surfaceCapabilities.allowsMutation(surfaceCapabilities.canAddClubBook || surfaceCapabilities.canAddPastRead))
                    }

                    if surfaceCapabilities.canTransferOwnership {
                        Button(copy.clubTransferOwnershipAction, systemImage: "person.2") {
                            beginOwnershipTransfer()
                        }
                        .disabled(
                            !surfaceCapabilities.allowsMutation(surfaceCapabilities.canTransferOwnership)
                                || ownershipTransferCoordinator?.isRefreshing == true
                        )
                    }

                    if canStartLeave {
                        Button(
                            copy.clubLeaveAction,
                            systemImage: "rectangle.portrait.and.arrow.right",
                            role: .destructive
                        ) {
                            beginLeaveConfirmation()
                        }
                        .disabled(!surfaceCapabilities.allowsMutation(surfaceCapabilities.canLeaveClub))
                    }

                    if surfaceCapabilities.canManageClubSettings {
                        Button(copy.clubSettingsAction, systemImage: "gearshape") {
                            isShowingSettings = true
                        }
                        .disabled(
                            !surfaceCapabilities.allowsMutation(surfaceCapabilities.canManageClubSettings)
                        )
                    }

                    if surfaceCapabilities.canReopenClub {
                        Button(copy.clubReopenAction, systemImage: "lock.open") {
                            Task { await lifecycle.reopen() }
                        }
                        .disabled(
                            lifecycle.isWorking
                                || !surfaceCapabilities.allowsMutation(surfaceCapabilities.canReopenClub)
                        )
                    }

                    if surfaceCapabilities.canCloseClub {
                        Button(copy.clubCloseAction, systemImage: "lock", role: .destructive) {
                            lifecycle.requestCloseConfirmation()
                            isShowingClose = lifecycle.phase == .confirmingClose
                        }
                        .disabled(
                            lifecycle.isWorking
                                || !surfaceCapabilities.allowsMutation(surfaceCapabilities.canCloseClub)
                        )
                    }

                    if surfaceCapabilities.canDeleteClub {
                        Button(copy.clubDeleteAction, systemImage: "trash", role: .destructive) {
                            isShowingDelete = true
                        }
                        .disabled(!surfaceCapabilities.allowsMutation(surfaceCapabilities.canDeleteClub))
                    }

                } label: {
                    Image(systemName: "ellipsis")
                        .bookclubIcon(BookclubIcon.md)
                        .foregroundStyle(BookclubColor.primary)
                        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                }
                .menuOrder(.fixed)
                .disabled(
                    leaveCoordinator?.isBlockingClubMutations == true
                        || ownershipTransferCoordinator?.isRefreshing == true
                )
                .accessibilityLabel(copy.clubMoreActions)
                .accessibilityValue(
                    lifecycle.phase == .refreshing
                        ? copy.clubLifecycleRefreshing
                        : ""
                )
            }
        }
    }

    /// Every page the club has read together, across all its books and members.
    ///
    /// The leaderboard counts open readings only, because a standing is about who is
    /// ahead right now. A stats card is the opposite: it is the club's record, so a
    /// finished book keeps its pages. Only `withdrawn` is dropped — withdrawing "ends
    /// only the Club context", so those pages leave the club's ledger and stay in the
    /// member's own.
    var clubPages: Int {
        readings.reduce(into: 0) { total, reading in
            guard reading.outcome != "withdrawn" else { return }
            total += reading.trackedPages ?? 0
        }
    }

    /// How long the club has existed, in calendar days.
    ///
    /// Calendar days rather than 24-hour blocks: a club started last night is on its
    /// second day this morning, which is how a reader counts. A club is on day one the
    /// moment it exists, so this floors at 1 — "0 days" next to three members and a
    /// book reads as a broken number, not a new club.
    func clubDays(since createdAt: String?) -> Int {
        guard let created = APITimestamp.parse(createdAt) else { return 1 }
        let calendar = Calendar.current
        let elapsed = calendar.dateComponents(
            [.day],
            from: calendar.startOfDay(for: created),
            to: calendar.startOfDay(for: Date())
        ).day ?? 0
        return max(1, elapsed + 1)
    }

    @ViewBuilder
    var lifecycleStatus: some View {
        if let loadError = projection.loadError, club != nil {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubNotice(text: loadError, tone: .error)
                    .accessibilityLabel(loadError)
                Button(copy.clubLifecycleRefresh) {
                    Task { await refreshClubDetail() }
                }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
            }
        }

        switch lifecycle.phase {
        case .reopening:
            BookclubNotice(
                text: copy.clubLifecycleReopening,
                tone: .info,
                leading: .progress
            )
                .accessibilityLabel(copy.clubLifecycleReopening)
        case .refreshing:
            BookclubNotice(
                text: copy.clubLifecycleRefreshing,
                tone: .info,
                leading: .progress
            )
                .accessibilityLabel(copy.clubLifecycleRefreshing)
        case .retryableFailure where lifecycle.failure == .connectivity:
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubNotice(text: copy.clubLifecycleConnectivityFailed, tone: .error)
                    .accessibilityLabel(copy.clubLifecycleConnectivityFailed)
                Button(copy.clubLifecycleRetry) {
                    Task { await lifecycle.retry() }
                }
                .buttonStyle(
                    BookclubButtonStyle(
                        variant: .text,
                        size: .md,
                        isLoading: lifecycle.isWorking
                    )
                )
            }
        case .retryableFailure where lifecycle.failure == .refresh:
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubNotice(text: copy.clubLifecycleRefreshFailed, tone: .error)
                    .accessibilityLabel(copy.clubLifecycleRefreshFailed)
                Button(copy.clubLifecycleRefresh) {
                    Task { await lifecycle.retry() }
                }
                .buttonStyle(
                    BookclubButtonStyle(
                        variant: .text,
                        size: .md,
                        isLoading: lifecycle.isWorking
                    )
                )
            }
        case .accessChanged:
            BookclubNotice(text: copy.clubLifecycleAccessChanged, tone: .error)
                .accessibilityLabel(copy.clubLifecycleAccessChanged)
        case .deterministicFailure:
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubNotice(text: copy.clubLifecycleFailed, tone: .error)
                    .accessibilityLabel(copy.clubLifecycleFailed)
                Button(copy.clubLifecycleRetry) {
                    Task { await lifecycle.retry() }
                }
                .buttonStyle(
                    BookclubButtonStyle(
                        variant: .text,
                        size: .md,
                        isLoading: lifecycle.isWorking
                    )
                )
            }
        default:
            EmptyView()
        }
    }
}
