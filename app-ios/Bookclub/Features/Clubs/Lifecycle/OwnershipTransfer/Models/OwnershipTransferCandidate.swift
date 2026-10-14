import Foundation
import Observation
import SwiftUI

/// A candidate is a server-projected membership, not a locally inferred role.
/// Keeping the whole membership here means the later confirmation surface can
/// display the server's user/name/role/state projection without reconstructing it.
struct OwnershipTransferCandidate: Hashable, Identifiable, Sendable {
    let membership: APIClubMembership

    var id: String { membership.id }
    var membershipID: String { membership.id }
    var user: APIClubUser? { membership.user }
    var role: String { membership.role }
    var state: String { membership.state }
    var availableActions: [MembershipAction] { membership.typedAvailableActions }

    init(membership: APIClubMembership) {
        self.membership = membership
    }
}
