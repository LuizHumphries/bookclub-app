import Foundation
import Observation
import SwiftUI

// MARK: - Domain presentation

/// The invitation list deliberately keeps its status as a transport value plus a
/// forward-compatible domain case. The server, not a local clock, decides whether an
/// invitation is open and therefore revocable.
enum ClubInvitationBadgeTone: Equatable, Sendable {
    case neutral
    case primary
    case progress
    case error

    var bookclubTone: BookclubStatusBadge.Tone {
        switch self {
        case .neutral: .neutral
        case .primary: .primary
        case .progress: .progress
        case .error: .error
        }
    }
}

struct ClubInvitationStatusPresentation: Equatable, Sendable {
    let label: String
    let tone: ClubInvitationBadgeTone
    let explanation: String?

    static func make(
        status: InvitationStatus,
        copy: BookclubCopy
    ) -> ClubInvitationStatusPresentation {
        switch status {
        case .open:
            return ClubInvitationStatusPresentation(
                label: copy.clubInvitationStatusOpen,
                tone: .primary,
                explanation: nil
            )
        case .accepted:
            return ClubInvitationStatusPresentation(
                label: copy.clubInvitationStatusAccepted,
                tone: .neutral,
                explanation: copy.clubInvitationStatusAcceptedExplanation
            )
        case .revoked:
            return ClubInvitationStatusPresentation(
                label: copy.clubInvitationStatusRevoked,
                tone: .error,
                explanation: copy.clubInvitationStatusRevokedExplanation
            )
        case .capacityRejected:
            return ClubInvitationStatusPresentation(
                label: copy.clubInvitationStatusCapacityRejected,
                tone: .error,
                explanation: copy.clubInvitationStatusCapacityRejectedExplanation
            )
        case .creatorBlocked:
            return ClubInvitationStatusPresentation(
                label: copy.clubInvitationStatusCreatorBlocked,
                tone: .error,
                explanation: copy.clubInvitationStatusCreatorBlockedExplanation
            )
        case .expired:
            return ClubInvitationStatusPresentation(
                label: copy.clubInvitationStatusExpired,
                tone: .error,
                explanation: copy.clubInvitationStatusExpiredExplanation
            )
        case .unknown:
            return ClubInvitationStatusPresentation(
                label: copy.clubInvitationStatusUnavailable,
                tone: .neutral,
                explanation: nil
            )
        }
    }
}

extension APIClubInvitation {
    var createdDate: Date? { APITimestamp.parse(createdAt) }
    var expiryDate: Date? { APITimestamp.parse(expiresAt) }

    /// The contract does not promise response ordering. Invalid timestamps sort behind
    /// valid ones, and equal/invalid dates use the stable invitation id as a tie-breaker.
    static func newestFirst(_ invitations: [APIClubInvitation]) -> [APIClubInvitation] {
        let sorted = invitations.sorted { left, right in
            let leftDate = left.createdDate ?? .distantPast
            let rightDate = right.createdDate ?? .distantPast
            if leftDate != rightDate { return leftDate > rightDate }
            return left.id > right.id
        }
        var seenIDs = Set<String>()
        return sorted.filter { seenIDs.insert($0.id).inserted }
    }

    func localizedCreatedDate(copy: BookclubCopy) -> String {
        Self.localizedDate(createdDate, copy: copy)
    }

    func localizedExpiryDate(copy: BookclubCopy) -> String {
        Self.localizedDate(expiryDate, copy: copy)
    }

    private static func localizedDate(_ date: Date?, copy: BookclubCopy) -> String {
        guard let date else { return copy.clubInvitationDateUnavailable }
        let formatter = DateFormatter()
        formatter.locale = copy.language.locale
        formatter.dateStyle = .medium
        formatter.timeStyle = .none
        return formatter.string(from: date)
    }
}

// MARK: - Coordinator

enum ClubInvitationsNotice: Equatable, Sendable {
    case initialFailure
    case refreshFailure
    case lostAccess
    case notFound
    case expired
    case alreadyRevoked
    case alreadyAccepted
    case conflict
}

enum ClubInvitationRevokeFailure: Equatable, Sendable {
    case forbidden
    case notFound
    case expired
    case alreadyRevoked
    case alreadyAccepted
    case conflict
    case idempotency
    case connectivity
    case unexpected
}

enum ClubInvitationsPhase: Equatable, Sendable {
    case initialLoading
    case loaded
    case refreshing
    case initialFailure
    case refreshFailure
    case accessLost
    case revoking(String)
    case revokeFailure(String)
}

/// Production state machine for the invitation screen. It is intentionally independent
/// from SwiftUI view state: tests drive this coordinator through the same list/revoke
/// operations the screen uses, including stale responses and retry behavior.
@MainActor
@Observable
final class ClubInvitationsCoordinator {
    typealias ListOperation = @MainActor () async throws -> [APIClubInvitation]
    typealias RevokeOperation = @MainActor (String, String) async throws -> APIClubInvitation
    typealias ClubOperation = @MainActor () async throws -> APIClub

    let clubID: String
    private let listOperation: ListOperation
    private let revokeOperation: RevokeOperation
    private let clubOperation: ClubOperation?
    private let onClubUpdated: @MainActor (APIClub) -> Void

    private(set) var rows: [APIClubInvitation] = []
    private(set) var club: APIClub?
    private(set) var phase: ClubInvitationsPhase = .initialLoading
    private(set) var notice: ClubInvitationsNotice?
    private(set) var revokingInvitationID: String?
    private(set) var revokeFailure: ClubInvitationRevokeFailure?
    /// A conflict invalidates the cached Club and invitation row together. Revoke stays
    /// suspended until one successful load has fetched both authoritative resources.
    private(set) var convergenceSuspended = false

    private var loadGeneration: UInt64 = 0
    /// A mutation advances this fence before its POST starts. Every list read captures
    /// the fence at start, so an older GET can never overwrite the returned mutation.
    private var mutationFence: UInt64 = 0
    private var initialRequestInFlight = false
    private var mutationIDs: [String: String] = [:]
    private var isDismissed = false

    init(
        clubID: String,
        list: @escaping ListOperation,
        revoke: @escaping RevokeOperation,
        club: ClubOperation? = nil,
        onClubUpdated: @escaping @MainActor (APIClub) -> Void = { _ in }
    ) {
        self.clubID = clubID
        self.listOperation = list
        self.revokeOperation = revoke
        self.clubOperation = club
        self.onClubUpdated = onClubUpdated
    }

    convenience init(
        clubID: String,
        service: ClubService,
        onClubUpdated: @escaping @MainActor (APIClub) -> Void = { _ in }
    ) {
        self.init(
            clubID: clubID,
            list: {
                try await service.listInvitations(clubID: clubID)
            },
            revoke: { invitationID, mutationID in
                try await service.revokeInvitation(
                    clubID: clubID,
                    invitationID: invitationID,
                    clientMutationID: mutationID
                )
            },
            club: {
                try await service.club(id: clubID)
            },
            onClubUpdated: onClubUpdated
        )
    }

    var isInitialLoading: Bool { phase == .initialLoading }

    var isRefreshing: Bool { phase == .refreshing }

    /// A production coordinator cannot revoke from a stale open row. The Club response is
    /// authoritative for both state and the temporary owner/admin capability.
    var canManageInvitations: Bool {
        guard !convergenceSuspended else { return false }
        guard clubOperation != nil else { return true }
        guard let club else { return false }
        return club.state == .open && ClubAccess.canManageInvitations(club: club)
    }

    func isRevoking(_ invitationID: String) -> Bool {
        revokingInvitationID == invitationID
    }

    func mutationID(for invitationID: String) -> String? {
        mutationIDs[invitationID]
    }

    func markVisible() {
        isDismissed = false
    }

    /// Distinguishes navigation dismissal from a cancellation while the screen remains
    /// alive (for example a task replacement). A dismissed screen must not publish state;
    /// a visible screen gets a real retryable failure state instead of a dead spinner.
    func markDismissed() {
        isDismissed = true
        loadGeneration &+= 1
        initialRequestInFlight = false
    }

    /// The initial `.task` is idempotent. Explicit pull-to-refresh is allowed to overlap
    /// a prior refresh; the generation fence below makes response order irrelevant.
    func load() async {
        guard !isDismissed, revokingInvitationID == nil else { return }
        if rows.isEmpty, initialRequestInFlight { return }
        await performLoad()
    }

    func refresh() async {
        guard !isDismissed, revokingInvitationID == nil else { return }
        await performLoad()
    }

    private func performLoad() async {
        let generation = beginLoad()
        let requestFence = mutationFence
        do {
            let incoming: [APIClubInvitation]
            let loadedClub: APIClub?
            if let clubOperation {
                do {
                    incoming = try await listOperation()
                } catch {
                    if isConflict(error) { convergenceSuspended = true }
                    // Even when the list itself reports a state conflict, retrieve the
                    // Club projection and make one bounded invitation-list retry so the
                    // detail screen, capability gate, and rows converge together.
                    guard isConflict(error),
                          let authoritative = try? await clubOperation(),
                          generation == loadGeneration,
                          requestFence == mutationFence,
                          !isDismissed,
                          revokingInvitationID == nil else {
                        throw error
                    }
                    adoptClub(authoritative)
                    incoming = try await listOperation()
                }
                loadedClub = try await clubOperation()
            } else {
                incoming = try await listOperation()
                loadedClub = nil
            }

            guard generation == loadGeneration,
                  requestFence == mutationFence,
                  !isDismissed,
                  revokingInvitationID == nil else { return }
            initialRequestInFlight = false
            if let loadedClub { adoptClub(loadedClub) }
            rows = APIClubInvitation.newestFirst(incoming)
            if convergenceSuspended, clubOperation != nil, loadedClub != nil {
                // The list and Club were fetched in this same fenced load. Clearing the
                // suspension is safe even when the Club is closed: capability gating
                // below still decides whether a revoke can be shown or sent.
                convergenceSuspended = false
            }
            notice = nil
            phase = .loaded
        } catch {
            guard generation == loadGeneration, requestFence == mutationFence, !isDismissed else { return }
            initialRequestInFlight = false
            if isCancellation(error) {
                notice = rows.isEmpty ? .initialFailure : nil
                phase = rows.isEmpty ? .initialFailure : .loaded
            } else if isForbidden(error) {
                notice = .lostAccess
                phase = .accessLost
            } else if isConflict(error) {
                convergenceSuspended = true
                notice = .conflict
                // A conflict can still return a perfectly valid list. Keep it visible,
                // but the adopted Club above has already disabled stale actions.
                phase = .loaded
            } else if rows.isEmpty {
                notice = .initialFailure
                phase = .initialFailure
            } else {
                notice = .refreshFailure
                phase = .refreshFailure
            }
        }
    }

    private func beginLoad() -> UInt64 {
        loadGeneration &+= 1
        if rows.isEmpty {
            initialRequestInFlight = true
            phase = .initialLoading
        } else {
            phase = .refreshing
        }
        return loadGeneration
    }

    /// Revocation is called only after the custom confirmation sheet confirms. The
    /// mutation ID is created once, outside the transport retry closure, and retained
    /// only while the outcome is ambiguous or the reader explicitly chooses retry.
    @discardableResult
    func revoke(invitationID: String) async -> ClubInvitationRevokeFailure? {
        guard !isDismissed,
              revokingInvitationID == nil,
              canManageInvitations,
              let invitation = rows.first(where: { $0.id == invitationID }),
              invitation.typedStatus == .open else {
            return nil
        }

        let mutationID = mutationIDs[invitationID] ?? UUID().uuidString
        mutationIDs[invitationID] = mutationID
        // Invalidate every read already in flight before the POST begins. The returned
        // Invitation (or the conflict convergence read) now owns the newest version.
        mutationFence &+= 1
        loadGeneration &+= 1
        revokingInvitationID = invitationID
        revokeFailure = nil
        phase = .revoking(invitationID)

        do {
            let returned = try await revokeOperation(invitationID, mutationID)
            if let index = rows.firstIndex(where: { $0.id == invitationID }) {
                // The response is authoritative. Replace only the matching row and do
                // not resort: the list's visible ordering must not jump under the user.
                rows[index] = returned
            }
            mutationIDs.removeValue(forKey: invitationID)
            revokingInvitationID = nil
            revokeFailure = nil
            phase = .loaded
            notice = nil
            return nil
        } catch {
            let failure = classifyRevokeFailure(error)
            revokeFailure = failure

            switch failure {
            case .forbidden:
                revokingInvitationID = nil
                mutationIDs.removeValue(forKey: invitationID)
                notice = .lostAccess
                phase = .accessLost
                return failure
            case .notFound:
                mutationIDs.removeValue(forKey: invitationID)
                revokingInvitationID = nil
                await converge(after: .notFound)
                return failure
            case .expired:
                mutationIDs.removeValue(forKey: invitationID)
                revokingInvitationID = nil
                await converge(after: .expired)
                return failure
            case .alreadyRevoked:
                mutationIDs.removeValue(forKey: invitationID)
                revokingInvitationID = nil
                await converge(after: .alreadyRevoked)
                return failure
            case .alreadyAccepted:
                mutationIDs.removeValue(forKey: invitationID)
                revokingInvitationID = nil
                await converge(after: .alreadyAccepted)
                return failure
            case .conflict:
                convergenceSuspended = true
                mutationIDs.removeValue(forKey: invitationID)
                revokingInvitationID = nil
                await converge(after: .conflict)
                return failure
            case .idempotency:
                // This is a deterministic server/client defect, not an ambiguous
                // outcome. Do not retain the key or silently issue a new one from the
                // same sheet; the reader must dismiss and start a fresh intent.
                mutationIDs.removeValue(forKey: invitationID)
                revokingInvitationID = nil
                phase = .revokeFailure(invitationID)
                return failure
            case .connectivity, .unexpected:
                // The same ID is deliberately retained for an explicit retry. A new
                // UUID would turn an ambiguous command into a second user intent.
                revokingInvitationID = nil
                phase = .revokeFailure(invitationID)
                return failure
            }
        }
    }

    /// Dismissal after an ambiguous failure abandons the retry context. A caller that
    /// taps Retry instead calls `revoke` and reuses the existing ID.
    func cancelRevoke(invitationID: String) {
        guard revokingInvitationID == nil else { return }
        mutationIDs.removeValue(forKey: invitationID)
        revokeFailure = nil
        if phase == .revokeFailure(invitationID) { phase = .loaded }
    }

    private func converge(after notice: ClubInvitationsNotice) async {
        self.notice = notice
        await refresh()
        // A successful refresh is a converged state, not a fatal revoke error. If that
        // refresh fails, its own refreshFailure notice and preserved rows remain visible.
        if phase == .loaded {
            self.notice = notice
            revokeFailure = nil
        } else if phase == .refreshFailure {
            // The race was known, but the convergence read was not. Keep an explicit
            // retry/cancel affordance in the sheet instead of hiding that second error.
            revokeFailure = .connectivity
        } else {
            revokeFailure = nil
        }
    }

    private func isForbidden(_ error: Error) -> Bool {
        guard case let APIClientError.http(status, code, _) = error else { return false }
        return status == 403 || code.rawValue == "FORBIDDEN"
    }

    private func isConflict(_ error: Error) -> Bool {
        guard case let APIClientError.http(status, code, _) = error else { return false }
        switch code.rawValue {
        case "CLUB_CLOSED",
             "CLUB_OWNERSHIP_TRANSFER_REQUIRED",
             "MEMBERSHIP_ROLE_CONFLICT",
             "MEMBERSHIP_NOT_ACTIVE",
             "MEMBERSHIP_NOT_FOUND",
             "OWNERSHIP_TRANSFER_REQUIRED":
            return true
        default:
            return status == 409
        }
    }

    private func adoptClub(_ club: APIClub) {
        self.club = club
        onClubUpdated(club)
    }

    private func isCancellation(_ error: Error) -> Bool {
        if error is CancellationError { return true }
        guard case let APIClientError.transport(underlying) = error else { return false }
        if underlying is CancellationError { return true }
        return (underlying as NSError).code == URLError.cancelled.rawValue
    }

    private func classifyRevokeFailure(_ error: Error) -> ClubInvitationRevokeFailure {
        guard case let APIClientError.http(status, code, _) = error else {
            if error is CancellationError { return .connectivity }
            if case APIClientError.transport = error { return .connectivity }
            return .unexpected
        }

        switch code.rawValue {
        case "FORBIDDEN": return .forbidden
        case "INVITATION_NOT_FOUND": return .notFound
        case "INVITATION_EXPIRED": return .expired
        case "INVITATION_REVOKED": return .alreadyRevoked
        case "INVITATION_ALREADY_ACCEPTED": return .alreadyAccepted
        case "IDEMPOTENCY_KEY_REUSED": return .idempotency
        case "CLUB_CLOSED",
             "CLUB_OWNERSHIP_TRANSFER_REQUIRED",
             "MEMBERSHIP_ROLE_CONFLICT",
             "MEMBERSHIP_NOT_ACTIVE",
             "MEMBERSHIP_NOT_FOUND",
             "OWNERSHIP_TRANSFER_REQUIRED": return .conflict
        default:
            if status == 404 { return .notFound }
            if status == 403 { return .forbidden }
            if status == 409 { return .conflict }
            return .unexpected
        }
    }
}

// MARK: - Screen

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
                        .buttonStyle(BookclubButtonStyle(variant: .text, size: .md, fullWidth: false))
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
                            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md, fullWidth: false))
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
                            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md, fullWidth: false))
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

private struct ClubInvitationRow: View {
    let invitation: APIClubInvitation
    let copy: BookclubCopy
    let canRevoke: Bool
    let isRevoking: Bool
    let onRevoke: () -> Void

    private var presentation: ClubInvitationStatusPresentation {
        .make(status: invitation.typedStatus, copy: copy)
    }

    private var canRevokeRow: Bool { canRevoke && invitation.typedStatus == .open }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                BookclubStatusBadge(label: presentation.label, tone: presentation.tone.bookclubTone)
                Spacer(minLength: 0)
                if isRevoking {
                    ProgressView()
                        .tint(BookclubColor.primary)
                        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                        .accessibilityLabel(copy.clubInvitationRevokeAction)
                }
            }

            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                Text(copy.clubInvitationCreated(invitation.localizedCreatedDate(copy: copy)))
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurface)

                if invitation.typedStatus == .open || invitation.typedStatus == .expired {
                    Text(copy.clubInvitationExpires(invitation.localizedExpiryDate(copy: copy)))
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
            }

            if let explanation = presentation.explanation {
                Text(explanation)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
            }

            if canRevokeRow {
                Button(action: onRevoke) {
                    Text(copy.clubInvitationRevokeAction)
                        .frame(minHeight: BookclubSpace.tapTarget, alignment: .leading)
                }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
                .disabled(isRevoking)
                .accessibilityLabel(copy.clubInvitationRevokeAction)
            }
        }
        .padding(BookclubSpace.cardPadding)
        .frame(maxWidth: .infinity, alignment: .leading)
        .accessibilityElement(children: .contain)
    }
}

struct ClubInvitationsLoadingState: View {
    let label: String

    var body: some View {
        BookclubCard(padding: 0) {
            ForEach(0..<3, id: \.self) { index in
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Capsule().fill(BookclubColor.surfaceContainerHigh)
                        .frame(width: BookclubSpace.s6 * 2, height: BookclubSpace.badgeHeight)
                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        BookclubSkeletonLine(.bodyMd)
                        BookclubSkeletonLine(.labelBold, width: BookclubSpace.s6 * 3)
                    }
                    BookclubSkeletonLine(.labelBold, width: BookclubSpace.s6 * 2)
                        .frame(minHeight: BookclubSpace.tapTarget)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(BookclubSpace.cardPadding)
                if index < 2 { BookclubRowDivider() }
            }
        }
        .bookclubSkeleton(label: label)
    }
}

// MARK: - Confirmation sheet

private struct ClubInvitationRevokeSheet: View {
    let invitation: APIClubInvitation
    let copy: BookclubCopy
    let isWorking: Bool
    let failure: ClubInvitationRevokeFailure?
    let onConfirm: () async -> Void
    let onCancel: () -> Void

    private var createdDate: String {
        invitation.localizedCreatedDate(copy: copy)
    }

    private var failureMessage: String? {
        switch failure {
        case nil: return nil
        case .forbidden: return copy.clubInvitationsLostAccess
        case .notFound: return copy.clubInvitationNoLongerAvailable
        case .expired: return copy.clubInvitationExpiredNotice
        case .alreadyRevoked: return copy.clubInvitationAlreadyRevokedNotice
        case .alreadyAccepted: return copy.clubInvitationAlreadyAcceptedNotice
        case .conflict: return copy.clubInvitationConflictNotice
        case .idempotency: return copy.clubInvitationIdempotencyFailed
        case .connectivity, .unexpected: return copy.clubInvitationRevokeFailed
        }
    }

    private var confirmLabel: String {
        failure == nil ? copy.clubInvitationRevokeConfirm : copy.clubInvitationRetry
    }

    private var canRetry: Bool {
        switch failure {
        case nil, .connectivity, .unexpected: true
        case .forbidden, .notFound, .expired, .alreadyRevoked, .alreadyAccepted, .conflict, .idempotency: false
        }
    }

    var body: some View {
        BookclubPage(
            flow: .form,
            backdrop: .none,
            topPadding: BookclubSpace.stackMd,
            bottomPadding: BookclubSpace.stackLg
        ) {
            Text(copy.clubInvitationRevokeTitle(createdDate))
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)

            Text(copy.clubInvitationRevokeBody)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)

            if let failureMessage {
                BookclubNotice(text: failureMessage, isError: true)
            }

            if canRetry {
                Button {
                    Task { await onConfirm() }
                } label: {
                    Text(confirmLabel)
                    .frame(maxWidth: .infinity)
                }
                .buttonStyle(
                    BookclubButtonStyle(
                        variant: .danger,
                        size: .lg,
                        isLoading: isWorking
                    )
                )
                .disabled(isWorking)
            }

            Button(canRetry ? copy.cancelAction : copy.backAction, action: onCancel)
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                .disabled(isWorking)
        }
        .interactiveDismissDisabled(isWorking)
    }
}
