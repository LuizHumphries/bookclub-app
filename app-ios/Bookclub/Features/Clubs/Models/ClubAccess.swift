import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

/// Club permissions stay in one place so a role can never accidentally gain access
/// to the shared reading history just because a section was moved in the layout.
enum ClubAccess {
    static func canManage(role: String?) -> Bool {
        role == "owner" || role == "admin"
    }

    /// Invitation history has its own capability instead of inheriting the toolbar's
    /// broad role check. A missing viewer projection and any non-active membership fail
    /// closed; the server remains authoritative if access changes while the screen is open.
    static func canManageInvitations(club: APIClub?) -> Bool {
        guard let club,
              let membership = club.viewerMembership,
              membership.state == "active" else {
            return false
        }
        return canManage(role: membership.role)
    }

    static func canViewReadingHistory(role: String?) -> Bool {
        canManage(role: role)
    }

    /// Invitation issuance is an authorization capability, not a capacity
    /// forecast. The pinned contract exposes no invitation-specific
    /// `ClubAction` (its club actions are edit, delete, close, and reopen), so
    /// there is no action value to invent or gate on here. Capacity is checked
    /// by the server when the invitation is accepted because invitations do not
    /// reserve a membership seat.
    static func canIssueInvitation(club: APIClub?) -> Bool {
        guard let club,
              club.state == .open,
              let viewerMembership = club.viewerMembership,
              viewerMembership.state == "active",
              canManage(role: viewerMembership.role) else {
            return false
        }

        return true
    }
}
