import Foundation
import Observation
import SwiftUI

/// The one capability projection consumed by ClubDetailView and lifecycle seams.
/// Every implemented write is independent: state and its exact server-returned
/// action are checked at the field that renders it.
struct ClubDetailSurfaceCapabilities: Equatable, Sendable {
    private struct CoherentViewerMembership {
        let projection: APIClubMembership
        let roster: APIClubMembership

        var isActive: Bool {
            projection.state == "active" && roster.state == "active"
        }
    }

    let canInvite: Bool
    let canManageInvitations: Bool
    let canAddClubBook: Bool
    let canAddPastRead: Bool
    let canStartClubReading: Bool
    let canManageSharedReading: Bool
    let canViewSharedReadingDetails: Bool
    let canEditSettings: Bool
    let canManageMembers: Bool
    let canDeleteClubBook: Bool
    let canDeleteClub: Bool
    let canCloseClub: Bool
    let canReopenClub: Bool
    let canLeaveClub: Bool
    let canTransferOwnership: Bool
    let readableContentVisible: Bool
    let isRefreshing: Bool

    /// Authorization comes from the last coherent server projection. A refresh may
    /// leave that projection visible, but it must not make a mutation entry point act
    /// on stale capability data. Read-only routes deliberately do not use this gate.
    func allowsMutation(_ capability: Bool) -> Bool {
        capability && !isRefreshing
    }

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
            canAddPastRead: false,
            canStartClubReading: false,
            canManageSharedReading: false,
            canViewSharedReadingDetails: false,
            canEditSettings: false,
            canManageMembers: false,
            canDeleteClubBook: false,
            canDeleteClub: false,
            canCloseClub: false,
            canReopenClub: false,
            canLeaveClub: false,
            canTransferOwnership: false,
            readableContentVisible: false,
            isRefreshing: false
        )
    }

    static func resolve(
        club: APIClub?,
        memberships: [APIClubMembership]? = nil,
        clubBookPolicy: ClubBookPolicy? = nil,
        isRefreshing: Bool = false
    ) -> ClubDetailSurfaceCapabilities {
        guard let club else {
            return .empty()
        }

        // Callers that only hold the nested Club projection (the lifecycle
        // coordinator is one) retain compatibility with older/full membership-
        // shaped inputs. An explicit empty roster remains different: the detail
        // surface can represent an unloaded roster and must fail closed until it
        // receives one.
        let effectiveMemberships = memberships
            ?? club.viewerMembership.map { [$0] }
            ?? []
        let isOpen = club.state == .open
        let coherentViewer = coherentViewerMembership(club: club, memberships: effectiveMemberships)
        let hasActiveViewer = coherentViewer?.isActive == true
        let canManage = hasActiveViewer
            && ClubAccess.canManage(role: coherentViewer?.projection.role)
        let canManageClubBooks = ClubBookManagementCapability.canManage(
            club: club,
            memberships: effectiveMemberships
        )
        return ClubDetailSurfaceCapabilities(
            canInvite: hasActiveViewer && isOpen && ClubAccess.canIssueInvitation(club: club),
            canManageInvitations: hasActiveViewer
                && isOpen
                && ClubAccess.canManageInvitations(club: club),
            canAddClubBook: hasActiveViewer
                && canManageClubBooks
                && clubBookPolicy?.isAtCapacity != true,
            canAddPastRead: hasActiveViewer && canManageClubBooks,
            canStartClubReading: hasActiveViewer && isOpen,
            canManageSharedReading: hasActiveViewer && isOpen && canManage,
            canViewSharedReadingDetails: hasActiveViewer
                && club.state != .unknown
                && coherentViewer?.projection.role == "member",
            canEditSettings: hasActiveViewer && isOpen && club.can(.edit),
            canManageMembers: canManage && isOpen,
            canDeleteClubBook: hasActiveViewer && canManageClubBooks,
            canDeleteClub: hasActiveViewer && isOpen && club.can(.delete),
            canCloseClub: hasActiveViewer && club.canLifecycle(.close),
            canReopenClub: hasActiveViewer && club.canLifecycle(.reopen),
            // Leave is the self-service exception: use the exact matching roster
            // Membership because the nested viewer projection has no actions.
            canLeaveClub: canSelfLeave(club: club, coherentViewer: coherentViewer),
            // Visibility follows the last server-backed projection. The caller
            // disables this row while a refresh is in flight; a refresh must not
            // make the capability disappear and collapse the menu.
            canTransferOwnership: hasActiveViewer
                && !OwnershipTransferCandidateResolver.resolve(
                    club: club,
                    memberships: effectiveMemberships
                ).isEmpty,
            readableContentVisible: true,
            isRefreshing: isRefreshing
        )
    }

    /// The nested viewer Membership and the roster are independent server
    /// projections. Every privileged write requires exactly one matching roster row,
    /// with agreeing role/state; unknown role values fail closed as well.
    private static func coherentViewerMembership(
        club: APIClub,
        memberships: [APIClubMembership]
    ) -> CoherentViewerMembership? {
        guard let projection = club.viewerMembership,
              ["owner", "admin", "member"].contains(projection.role) else {
            return nil
        }

        var roster: APIClubMembership?
        for candidate in memberships where candidate.id == projection.id {
            guard roster == nil else { return nil }
            roster = candidate
        }

        guard let roster,
              roster.role == projection.role,
              roster.state == projection.state else {
            return nil
        }
        return CoherentViewerMembership(projection: projection, roster: roster)
    }

    /// Leave remains available to an active or blocked viewer when the exact
    /// matching roster Membership advertises `leave_club`, including on a closed
    /// Club. The roster is authoritative for membership actions; the nested Club
    /// projection intentionally omits them.
    private static func canSelfLeave(
        club: APIClub,
        coherentViewer: CoherentViewerMembership?
    ) -> Bool {
        guard club.state != .unknown,
              let coherentViewer,
              ["active", "blocked"].contains(coherentViewer.projection.state) else {
            return false
        }
        return coherentViewer.roster.can(.leaveClub)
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
            flow: .form,
            backdrop: .none,
            topPadding: BookclubSpace.stackMd,
            bottomPadding: BookclubSpace.stackLg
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
        .bookclubSheet([.medium])
    }
}
