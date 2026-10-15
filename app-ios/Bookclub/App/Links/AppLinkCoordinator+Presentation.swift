import Foundation
import Observation
import SwiftUI

extension AppLinkCoordinator {
    func stageInvitation(token: String) {
        guard InvitationTokenPolicy.isValid(token) else { return }
        // Reopening the exact same link is the same intent, even after a deterministic
        // error. A different link replaces the pending intent, but never cancels the
        // request already occupying the global gate.
        guard pendingInvitation?.token != token else { return }
        let intentID = UUID()
        pendingInvitation = PendingInvitationIntent(
            id: intentID,
            token: token,
            // The intent ID is the first mutation ID. It remains stable for a
            // response-less retry and for the one authentication handoff.
            clientMutationID: intentID.uuidString,
            authenticationHandoffAlreadyAttempted: false
        )
        acceptanceState = .pending
        invitationFailure = nil
    }

    /// Adopts a token typed into the manual form before any asynchronous work starts.
    /// The manual form and a received link therefore share the same immutable token,
    /// intent identity and client mutation ID. A request already occupying the global
    /// gate cannot be replaced by a manual tap.
    @discardableResult
    func adoptManualInvitation(token: String) -> PendingInvitationIntent? {
        guard let token = InvitationTokenPolicy.normalizedManualValue(token), canAdoptManualInvitation else {
            return nil
        }

        if let pendingInvitation, pendingInvitation.token == token {
            if case .terminal = acceptanceState {
                return pendingInvitation
            }
            acceptanceState = .pending
            invitationFailure = nil
            return pendingInvitation
        }

        let intentID = UUID()
        let intent = PendingInvitationIntent(
            id: intentID,
            token: token,
            clientMutationID: intentID.uuidString,
            authenticationHandoffAlreadyAttempted: false
        )
        pendingInvitation = intent
        acceptanceState = .pending
        invitationFailure = nil
        return intent
    }

    func beginManualPresentation() {
        isManualPresentationActive = true
    }

    func endManualPresentation() {
        isManualPresentationActive = false
    }

    /// The manual sheet is going away because the session is being handed to auth. The
    /// pending intent remains, but the authenticated shell must be free to present it
    /// again after sign-in.
    func releaseManualPresentationForAuthentication() {
        isManualPresentationActive = false
    }

    /// Explicit account-boundary cleanup. The active request is deliberately not
    /// cancelled; its eventual callback sees no matching intent and becomes harmless.
    func clearInvitation() {
        pendingInvitation = nil
        acceptanceState = .idle
        invitationFailure = nil
        preserveInvitationThroughAuthentication = false
    }

    /// A sheet may cancel only after the ambiguous request has finished. Session
    /// boundaries use `clearInvitation()` above, which is intentionally forceful.
    @discardableResult
    func cancelInvitation() -> Bool {
        guard activeAcceptCount == 0, acceptanceState != .awaitingAuthentication else {
            return false
        }
        clearInvitation()
        return true
    }

    /// Called by the real invitation sheet when it disappears without an explicit
    /// acceptance. The sheet supplies the intent it displayed, so a dismissal from an
    /// old sheet can never clear a newer link that replaced it. Post-success work keeps
    /// `activeAcceptCount` occupied, and authentication handoff keeps the preservation
    /// marker set; both paths deliberately retain the pending secret.
    @discardableResult
    func handleInvitationSheetDismiss(expectedIntentID: UUID) -> Bool {
        guard isCurrentIntent(expectedIntentID),
              activeAcceptCount == 0,
              acceptanceState != .awaitingAuthentication,
              !preserveInvitationThroughAuthentication else {
            return false
        }

        switch acceptanceState {
        case .pending, .failed, .terminal:
            return cancelInvitation()
        case .idle, .accepting, .awaitingAuthentication:
            return false
        }
    }

    /// Production lifecycle hook used by ContentView. Returning whether an invitation
    /// was intentionally retained makes the auth-boundary behavior directly testable.
    @discardableResult
    func sessionDidSignOut() -> Bool {
        if consumeInvitationAuthenticationPreservation() {
            isManualPresentationActive = false
            return true
        }
        clearInvitation()
        isManualPresentationActive = false
        return false
    }

    /// Production lifecycle hook used after a successful sign-in or session restore.
    func sessionDidBecomeAuthenticated() {
        clearAuthenticationPreservation()
        resumeInvitationAfterAuthentication()
    }

    /// Explicit account sign-out is different from the one auth handoff caused by a
    /// stale bearer token: it always discards the pending intent before the session ends.
    func explicitSignOut() {
        clearInvitation()
        isManualPresentationActive = false
    }

    func isCurrentIntent(_ intentID: UUID) -> Bool {
        pendingInvitation?.id == intentID
    }
}
