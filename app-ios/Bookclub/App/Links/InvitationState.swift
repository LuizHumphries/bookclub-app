import Foundation
import Observation
import SwiftUI

enum InvitationFailureCategory: Equatable, Sendable {
    case connectivity
    case unexpectedResponse
    case deterministic
    case unauthorized
}

struct InvitationFailure: Equatable, Sendable {
    let code: String?
    let category: InvitationFailureCategory
    let isTerminal: Bool
}

/// The view uses this projection instead of inspecting `code` as an optional signal.
/// A transport or malformed response therefore still has localized visible copy.
func invitationFailureMessage(_ failure: InvitationFailure, copy: BookclubCopy) -> String {
    copy.clubEnterFailed(code: failure.code, category: failure.category)
}

enum InvitationAcceptanceState: Equatable, Sendable {
    case idle
    case pending
    case accepting
    case awaitingAuthentication
    case failed(code: String?, retryKeepsMutationID: Bool)
    case terminal(code: String?)
}

/// The only in-memory record for a received invitation. The token is immutable for the
/// lifetime of this intent. A replacement link creates a new record, including a new
/// mutation ID on its first explicit accept.
struct PendingInvitationIntent: Equatable, Sendable {
    let id: UUID
    let token: String
    var clientMutationID: String?
    var authenticationHandoffAlreadyAttempted: Bool
}
