import SwiftUI

enum ClubMemberChange {
    /// A deleted Club or revoked membership is terminal, as it is on the Club detail.
    static func isClubGone(_ error: Error) -> Bool {
        (error as? APIClientError)?.errorCode?.rawValue == "NOT_FOUND"
    }

    /// Four actions return through one callback, and only the row that was tapped says
    /// which one it was: promote and demote move the role, block and unblock the state.
    static func toast(
        from previous: APIClubMembership,
        to updated: APIClubMembership?,
        copy: BookclubCopy
    ) -> String? {
        guard let updated else { return copy.clubMemberRemovedToast }
        if updated.role != previous.role {
            return ClubAccess.canManage(role: updated.role)
                ? copy.clubMemberPromotedToast
                : copy.clubMemberDemotedToast
        }
        if updated.state != previous.state {
            return updated.state == "blocked" ? copy.clubMemberBlockedToast : copy.clubMemberUnblockedToast
        }
        return nil
    }
}
