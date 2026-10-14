import Foundation
import Observation
import SwiftUI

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
