import Foundation
import Observation
import SwiftUI

extension ClubInvitationsCoordinator {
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

    func performLoad() async {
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

    func beginLoad() -> UInt64 {
        loadGeneration &+= 1
        if rows.isEmpty {
            initialRequestInFlight = true
            phase = .initialLoading
        } else {
            phase = .refreshing
        }
        return loadGeneration
    }

    func converge(after notice: ClubInvitationsNotice) async {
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

    func isForbidden(_ error: Error) -> Bool {
        guard case let APIClientError.http(status, code, _) = error else { return false }
        return status == 403 || code.rawValue == "FORBIDDEN"
    }

    func isConflict(_ error: Error) -> Bool {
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

    func adoptClub(_ club: APIClub) {
        self.club = club
        onClubUpdated(club)
    }

    func isCancellation(_ error: Error) -> Bool {
        if error is CancellationError { return true }
        guard case let APIClientError.transport(underlying) = error else { return false }
        if underlying is CancellationError { return true }
        return (underlying as NSError).code == URLError.cancelled.rawValue
    }
}
