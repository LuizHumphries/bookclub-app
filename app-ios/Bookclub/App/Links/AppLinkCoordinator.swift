import Foundation
import Observation
import SwiftUI

/// Owns both the pending link and the side effect that consumes it. Views do not call
/// `ClubService.acceptInvitation` themselves: that would let an old sheet keep a POST
/// alive after a newer link replaced it. Keeping the request here gives us one global
/// gate and one identity check for every callback.
@MainActor
@Observable
final class AppLinkCoordinator {
    var pendingInvitation: PendingInvitationIntent?
    var acceptanceState: InvitationAcceptanceState = .idle
    var invitationFailure: InvitationFailure?
    var activeAcceptCount = 0
    var maxConcurrentAccepts = 0
    var isManualPresentationActive = false
    var preserveInvitationThroughAuthentication = false
    var activeAcceptTask: Task<Void, Never>?

    static let terminalAcceptanceCodes: Set<String> = [
        "INVITATION_EXPIRED",
        "TOKEN_EXPIRED",
        "INVITATION_REVOKED",
        "INVITATION_ALREADY_ACCEPTED",
        "INVITATION_NOT_FOUND",
        "INVALID_TOKEN",
        "MEMBERSHIP_ALREADY_EXISTS",
        "CLUB_CAPACITY_REACHED",
        "CLUB_CLOSED",
        "USER_CLUB_LIMIT_REACHED",
        "FORBIDDEN",
        "MEMBERSHIP_NOT_ACTIVE",
        "MEMBERSHIP_NOT_FOUND",
        "CLUB_NOT_FOUND",
        "NOT_FOUND",
        "BAD_REQUEST",
        "INVALID_BODY",
        "INVALID_PARAMS",
        "UNPROCESSABLE_ENTITY"
    ]

    var pendingInvitationToken: String? { pendingInvitation?.token }
    var pendingInvitationIntentID: UUID? { pendingInvitation?.id }
    var pendingClientMutationID: String? { pendingInvitation?.clientMutationID }
    var authenticationHandoffAlreadyAttempted: Bool {
        pendingInvitation?.authenticationHandoffAlreadyAttempted ?? false
    }
    var isAccepting: Bool { activeAcceptCount > 0 }
    var shouldPresentRootInvitation: Bool {
        pendingInvitation != nil && !isManualPresentationActive
    }
    var canAdoptManualInvitation: Bool {
        activeAcceptCount == 0
    }
    var canAcceptCurrentInvitation: Bool {
        guard pendingInvitation != nil, activeAcceptCount == 0 else { return false }
        switch acceptanceState {
        case .pending, .failed:
            return true
        case .idle, .accepting, .awaitingAuthentication, .terminal:
            return false
        }
    }
    var invitationErrorCode: String? {
        switch acceptanceState {
        case let .failed(code, _), let .terminal(code):
            return code
        case .idle, .pending, .accepting, .awaitingAuthentication:
            return nil
        }
    }

}
