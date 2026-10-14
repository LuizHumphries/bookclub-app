import Foundation
import Observation
import SwiftUI

extension AppLinkCoordinator {
    /// Starts at most one accept request for the current intent. The closure is injected
    /// so tests can hold request A open, stage B, and prove that A's callback cannot touch
    /// B. The real caller passes `ClubService.acceptInvitation` directly.
    @discardableResult
    func acceptCurrentInvitation(
        expectedIntentID: UUID,
        accept: @escaping (String, String) async throws -> APIClub,
        reload: @escaping () async -> Void,
        onRequiresAuthentication: @escaping () -> Void,
        onAccepted: @escaping (APIClub) -> Void,
        upsertAcceptedClub: @escaping (APIClub) -> Void = { _ in }
    ) -> Bool {
        guard let intent = pendingInvitation,
              intent.id == expectedIntentID,
              activeAcceptCount == 0,
              canAcceptCurrentInvitation else {
            return false
        }

        let mutationID: String
        if let existing = intent.clientMutationID {
            mutationID = existing
        } else {
            mutationID = UUID().uuidString
            pendingInvitation?.clientMutationID = mutationID
        }

        let token = intent.token
        acceptanceState = .accepting
        invitationFailure = nil
        activeAcceptCount = 1
        maxConcurrentAccepts = max(maxConcurrentAccepts, activeAcceptCount)

        activeAcceptTask = Task { [weak self] in
            do {
                let club = try await accept(token, mutationID)
                await self?.finishAcceptSuccess(
                    intentID: expectedIntentID,
                    club: club,
                    upsertAcceptedClub: upsertAcceptedClub,
                    reload: reload,
                    onAccepted: onAccepted
                )
            } catch {
                await self?.finishAcceptFailure(
                    intentID: expectedIntentID,
                    error: error,
                    onRequiresAuthentication: onRequiresAuthentication
                )
            }
        }
        return true
    }

    /// A 401 while accepting means the bearer session, not the invitation, is the
    /// problem. The marker belongs to this intent, so a second 401 cannot send the
    /// account through another login loop.
    func preserveInvitationForAuthentication() {
        guard pendingInvitation != nil else { return }
        pendingInvitation?.authenticationHandoffAlreadyAttempted = true
        preserveInvitationThroughAuthentication = true
        acceptanceState = .awaitingAuthentication
    }

    func consumeInvitationAuthenticationPreservation() -> Bool {
        defer { preserveInvitationThroughAuthentication = false }
        return pendingInvitation != nil && preserveInvitationThroughAuthentication
    }

    func clearAuthenticationPreservation() {
        preserveInvitationThroughAuthentication = false
    }

    /// Called when sign-in completes the one allowed handoff. Keep the same intent and
    /// mutation ID, but make the explicit Join button available again. A different link
    /// staged during sign-in is already `.pending` and is left untouched.
    func resumeInvitationAfterAuthentication() {
        guard pendingInvitation != nil,
              activeAcceptCount == 0,
              acceptanceState == .awaitingAuthentication else { return }
        preserveInvitationThroughAuthentication = false
        acceptanceState = .pending
    }

    func finishAcceptSuccess(
        intentID: UUID,
        club: APIClub,
        upsertAcceptedClub: @escaping (APIClub) -> Void,
        reload: @escaping () async -> Void,
        onAccepted: @escaping (APIClub) -> Void
    ) async {
        // The gate stays occupied through reload, identity validation, cleanup and the
        // route callback. Otherwise Cancel or a second Join can begin while the first
        // server success is still being applied locally.
        defer { finishActiveRequest() }

        // The network response is data only. Check identity before the first local effect
        // so an old acceptance cannot publish into a newer link's store or UI state.
        guard isCurrentIntent(intentID) else { return }
        upsertAcceptedClub(club)
        // A publication callback is synchronous today, but keep the boundary explicit:
        // a callback may synchronously stage a replacement intent in a test or future
        // implementation, and the old response must stop there.
        guard isCurrentIntent(intentID) else { return }
        await reload()
        guard isCurrentIntent(intentID) else { return }

        pendingInvitation = nil
        acceptanceState = .idle
        invitationFailure = nil
        onAccepted(club)
    }

    func finishAcceptFailure(
        intentID: UUID,
        error: Error,
        onRequiresAuthentication: @escaping () -> Void
    ) async {
        finishActiveRequest()

        // An old 401 is just as stale as an old success. It must not expire the session
        // or replace the current sheet's error.
        guard isCurrentIntent(intentID), let intent = pendingInvitation else { return }

        if let apiError = error as? APIClientError,
           apiError.isUnauthorized,
           !Self.terminalAcceptanceCodes.contains(apiError.errorCode?.rawValue ?? "") {
            if intent.authenticationHandoffAlreadyAttempted {
                pendingInvitation?.clientMutationID = nil
                let failure = InvitationFailure(
                    code: "UNAUTHORIZED_AFTER_HANDOFF",
                    category: .unauthorized,
                    isTerminal: true
                )
                invitationFailure = failure
                acceptanceState = .terminal(code: failure.code)
            } else {
                pendingInvitation?.authenticationHandoffAlreadyAttempted = true
                preserveInvitationThroughAuthentication = true
                acceptanceState = .awaitingAuthentication
                invitationFailure = nil
                guard isCurrentIntent(intentID) else { return }
                onRequiresAuthentication()
            }
            return
        }

        let failure = Self.failure(for: error)
        invitationFailure = failure

        // Only a response-less connectivity error is ambiguous. HTTP errors, decoding,
        // empty bodies, invalid responses, and all other deterministic failures end the
        // old mutation ID; the next explicit tap gets a fresh UUID.
        if failure.isTerminal {
            pendingInvitation?.clientMutationID = nil
            acceptanceState = .terminal(code: failure.code)
        } else if failure.category == .connectivity {
            acceptanceState = .failed(
                code: failure.code,
                retryKeepsMutationID: true
            )
        } else {
            pendingInvitation?.clientMutationID = nil
            acceptanceState = .failed(
                code: failure.code,
                retryKeepsMutationID: false
            )
        }
    }

    static func failure(for error: Error) -> InvitationFailure {
        if let apiError = error as? APIClientError {
            switch apiError {
            case .transport:
                return InvitationFailure(
                    code: nil,
                    category: .connectivity,
                    isTerminal: false
                )
            case let .http(_, code, _):
                let rawCode = code.rawValue
                return InvitationFailure(
                    code: rawCode,
                    category: .deterministic,
                    isTerminal: terminalAcceptanceCodes.contains(rawCode)
                )
            case .rateLimited:
                return InvitationFailure(
                    code: "TOO_MANY_REQUESTS",
                    category: .deterministic,
                    isTerminal: false
                )
            case .invalidURL, .invalidIdentifier, .invalidResponse, .emptyResponse, .decoding:
                return InvitationFailure(
                    code: nil,
                    category: .unexpectedResponse,
                    isTerminal: false
                )
            }
        }

        if case ClubServiceError.emptyInvitationToken = error {
            return InvitationFailure(
                code: "INVALID_TOKEN",
                category: .deterministic,
                isTerminal: true
            )
        }

        return InvitationFailure(
            code: nil,
            category: .unexpectedResponse,
            isTerminal: false
        )
    }

    func finishActiveRequest() {
        activeAcceptCount = max(0, activeAcceptCount - 1)
        activeAcceptTask = nil
    }
}
