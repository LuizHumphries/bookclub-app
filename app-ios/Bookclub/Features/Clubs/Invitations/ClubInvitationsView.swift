import Foundation
import Observation
import SwiftUI

/// Lists a club's invitations and lets owners/admins revoke open ones.
/// State, init and confirmation reconciliation live here; composition is in `+Body`.
/// Android counterpart: `ClubInvitationsScreen`.
struct ClubInvitationsView: View {
    let clubID: String
    let service: ClubService

    @Environment(AppSettings.self) var settings
    @Environment(BookclubToastCenter.self) var toasts
    @Environment(\.dismiss) var dismiss
    @Environment(\.accessibilityReduceMotion) var reduceMotion
    @State var coordinator: ClubInvitationsCoordinator
    @State var confirmation: APIClubInvitation?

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

    var copy: BookclubCopy { BookclubCopy(language: settings.language) }

    var convergenceNotice: String? {
        switch coordinator.notice {
        case .notFound: return copy.clubInvitationNoLongerAvailable
        case .expired: return copy.clubInvitationExpiredNotice
        case .alreadyRevoked: return copy.clubInvitationAlreadyRevokedNotice
        case .alreadyAccepted: return copy.clubInvitationAlreadyAcceptedNotice
        case .conflict: return copy.clubInvitationConflictNotice
        case .initialFailure, .refreshFailure, .lostAccess, nil: return nil
        }
    }

    func reconcileConfirmation() {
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
