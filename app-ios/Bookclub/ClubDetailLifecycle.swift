import Foundation
import Observation
import SwiftUI

/// The one capability projection consumed by ClubDetailView and lifecycle seams.
/// Every implemented write is independent: state and its exact server-returned
/// action are checked at the field that renders it.
struct ClubDetailSurfaceCapabilities: Equatable, Sendable {
    let canInvite: Bool
    let canManageInvitations: Bool
    let canAddClubBook: Bool
    let canStartClubReading: Bool
    let canEditSettings: Bool
    let canManageMembers: Bool
    let canDeleteClubBook: Bool
    let canDeleteClub: Bool
    let canCloseClub: Bool
    let canReopenClub: Bool
    let canLeaveClub: Bool
    let canTransferOwnership: Bool
    let readableContentVisible: Bool

    /// A Club menu is useful whenever at least one server-backed command can be
    /// rendered. `leave_club` belongs to the viewer Membership rather than to the
    /// Club action array, but it is still a real command and must keep the menu alive
    /// for members who cannot manage the Club.
    var hasRenderableMenuAction: Bool {
        canInvite || canManageInvitations || canEditSettings || canDeleteClub
            || canCloseClub || canReopenClub || canLeaveClub || canTransferOwnership
    }

    /// Compatibility name for callers that ask whether the toolbar should exist.
    var hasActionMenuEntry: Bool {
        hasRenderableMenuAction
    }

    /// Derived projections retain the previously agreed public vocabulary without
    /// introducing another resolver or another source of authorization truth.
    var hasVisibleActions: Bool { hasRenderableMenuAction }
    var canEditClub: Bool { canEditSettings }
    var canManageClubSettings: Bool {
        canEditSettings || canDeleteClub
    }
    var canDelete: Bool { canDeleteClub }
    var canClose: Bool { canCloseClub }
    var canReopen: Bool { canReopenClub }
    var canEdit: Bool { canEditSettings }
    var canLeave: Bool { canLeaveClub }

    static func empty() -> ClubDetailSurfaceCapabilities {
        ClubDetailSurfaceCapabilities(
            canInvite: false,
            canManageInvitations: false,
            canAddClubBook: false,
            canStartClubReading: false,
            canEditSettings: false,
            canManageMembers: false,
            canDeleteClubBook: false,
            canDeleteClub: false,
            canCloseClub: false,
            canReopenClub: false,
            canLeaveClub: false,
            canTransferOwnership: false,
            readableContentVisible: false
        )
    }

    static func resolve(
        club: APIClub?,
        memberships: [APIClubMembership] = [],
        isRefreshing: Bool = false
    ) -> ClubDetailSurfaceCapabilities {
        guard let club else {
            return .empty()
        }

        let viewerMembership = memberships.first { $0.id == club.viewerMembership?.id }
            ?? club.viewerMembership
        let isOpen = club.state == .open
        return ClubDetailSurfaceCapabilities(
            canInvite: isOpen && ClubAccess.canIssueInvitation(club: club),
            canManageInvitations: isOpen && ClubAccess.canManageInvitations(club: club),
            canAddClubBook: isOpen,
            canStartClubReading: isOpen,
            canEditSettings: isOpen && club.can(.edit),
            canManageMembers: isOpen && ClubAccess.canManage(role: club.viewerMembership?.role),
            canDeleteClubBook: isOpen,
            canDeleteClub: isOpen && club.can(.delete),
            canCloseClub: club.canLifecycle(.close),
            canReopenClub: club.canLifecycle(.reopen),
            canLeaveClub: club.state != .unknown && viewerMembership?.can(.leaveClub) == true,
            // Visibility follows the last server-backed projection. The caller
            // disables this row while a refresh is in flight; a refresh must not
            // make the capability disappear and collapse the menu.
            canTransferOwnership: !OwnershipTransferCandidateResolver.resolve(
                club: club,
                memberships: memberships
            ).isEmpty,
            readableContentVisible: true
        )
    }
}

/// Distinguishes a presentation dismissal caused by an accepted mutation from a
/// user's dismissal of a pending confirmation. The detail view consumes this once
/// when SwiftUI publishes the Sheet's `isPresented == false` transition.
enum ClubCloseSheetDismissal: Equatable, Sendable {
    case acceptedMutation
    case manual
}

struct ClubCloseSheetPresentationPolicy: Equatable, Sendable {
    private var acceptedMutationDismissalPending = false

    mutating func markAcceptedMutationDismissal() {
        acceptedMutationDismissalPending = true
    }

    mutating func consumeDismissal() -> ClubCloseSheetDismissal {
        defer { acceptedMutationDismissalPending = false }
        return acceptedMutationDismissalPending ? .acceptedMutation : .manual
    }
}

/// The old names are type projections, not independent resolvers. Production and
/// tests now resolve all action gates through `ClubDetailSurfaceCapabilities`.
typealias ClubDetailToolbarCapabilities = ClubDetailSurfaceCapabilities
typealias ClubLifecycleCapabilities = ClubDetailSurfaceCapabilities


/// The detail projection shared by the view and lifecycle coordinator. Installing a
/// returned Club changes only the Club projection; memberships, books, readings, and
/// personal-library data remain visible until the coordinated refresh replaces them.
@MainActor
@Observable
final class ClubDetailProjection {
    var club: APIClub?
    var memberships: [APIClubMembership]
    var membershipPolicy: ClubMembershipPolicy?
    var clubBookPolicy: ClubBookPolicy?
    var books: [APIClubBook]
    var readings: [APIClubReading]
    var isLoading = false
    var loadError: String?
    var lastLifecycleEvent: ClubLifecycleEvent?
    var lifecycleEventRevision = 0

    init(snapshot: ClubSnapshot? = nil) {
        club = snapshot?.club
        memberships = snapshot?.memberships ?? []
        membershipPolicy = snapshot?.membershipPolicy
        clubBookPolicy = snapshot?.clubBookPolicy
        books = snapshot?.books ?? []
        readings = snapshot?.readings ?? []
    }

    func apply(_ snapshot: ClubSnapshot) {
        club = snapshot.club
        memberships = snapshot.memberships
        membershipPolicy = snapshot.membershipPolicy
        clubBookPolicy = snapshot.clubBookPolicy
        books = snapshot.books
        readings = snapshot.readings
        isLoading = false
        loadError = nil
    }

    /// The POST response is authoritative immediately. Do not synthesize or alter any
    /// nested ClubReading while the full GET refresh is still in flight.
    func applyReturnedClub(_ club: APIClub) {
        self.club = club
        isLoading = false
        loadError = nil
    }

    func recordLifecycleEvent(_ event: ClubLifecycleEvent) {
        lastLifecycleEvent = event
        lifecycleEventRevision &+= 1
    }
}

struct ClubCloseSheet: View {
    let clubName: String
    let copy: BookclubCopy
    let phase: ClubLifecyclePhase
    let failure: ClubLifecycleFailure?
    let onConfirm: () async -> Void
    let onRetry: () async -> Void
    let onCancel: () -> Void

    private var isWorking: Bool {
        phase == .closing || phase == .refreshing
    }

    private var failureMessage: String? {
        guard phase == .retryableFailure || phase == .deterministicFailure else {
            return nil
        }

        switch failure {
        case .connectivity:
            return copy.clubLifecycleConnectivityFailed
        case .refresh:
            return copy.clubLifecycleRefreshFailed
        case .idempotencyKeyReused, .unknown, .forbidden, .notFound, .conflict:
            return copy.clubLifecycleFailed
        case nil:
            return copy.clubLifecycleFailed
        }
    }

    private var confirmTitle: String {
        if isWorking {
            return phase == .closing ? copy.clubLifecycleClosing : copy.clubLifecycleRefreshing
        }
        if failureMessage != nil { return copy.clubLifecycleRetry }
        return copy.clubCloseAction
    }

    var body: some View {
        BookclubPage(
            topPadding: BookclubSpace.stackMd,
            bottomPadding: BookclubSpace.stackLg,
            showsPattern: false
        ) {
            Text(copy.clubCloseTitle(clubName))
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityAddTraits(.isHeader)

            Text(copy.clubCloseBody(clubName))
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)

            if let failureMessage {
                BookclubNotice(text: failureMessage, isError: true)
                    .accessibilityLabel(failureMessage)
            }

            Button {
                Task {
                    if failureMessage == nil {
                        await onConfirm()
                    } else {
                        await onRetry()
                    }
                }
            } label: {
                HStack(spacing: BookclubSpace.stackSm) {
                    if isWorking {
                        ProgressView()
                            .tint(BookclubColor.onErrorContainer)
                            .accessibilityLabel(copy.clubLifecycleClosing)
                    }
                    Text(confirmTitle)
                }
                .frame(maxWidth: .infinity)
            }
            .buttonStyle(BookclubButtonStyle(variant: .danger, size: .lg))
            .disabled(isWorking)
            .accessibilityLabel(confirmTitle)

            Button(copy.cancelAction, action: onCancel)
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                .disabled(isWorking)
        }
        .interactiveDismissDisabled(isWorking)
        .presentationDetents([.medium])
        .presentationDragIndicator(.visible)
    }
}
