import Foundation
import Observation
import SwiftUI

extension ClubInvitationsCoordinator {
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

    func classifyRevokeFailure(_ error: Error) -> ClubInvitationRevokeFailure {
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
