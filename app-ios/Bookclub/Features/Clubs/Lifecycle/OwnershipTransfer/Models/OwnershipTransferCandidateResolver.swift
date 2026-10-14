import Foundation
import Observation
import SwiftUI

/// Candidate entry is intentionally narrow: the viewer must be the active owner,
/// and the roster must expose at least one *other* membership with the exact action
/// value. A role on the candidate is presentation data; the preview remains the
/// authority for eligibility.
enum OwnershipTransferCandidateResolver {
    static func resolve(
        club: APIClub,
        memberships: [APIClubMembership]
    ) -> [OwnershipTransferCandidate] {
        guard let viewerMembership = club.viewerMembership,
              viewerMembership.role == "owner",
              viewerMembership.state == "active" else {
            return []
        }

        return memberships
            .filter { membership in
                membership.id != viewerMembership.id
                    && membership.availableActions?.contains(.transferOwnership) == true
            }
            .map(OwnershipTransferCandidate.init)
    }

    static func candidates(
        for club: APIClub,
        memberships: [APIClubMembership]
    ) -> [OwnershipTransferCandidate] {
        resolve(club: club, memberships: memberships)
    }
}

typealias ClubOwnershipTransferCandidateResolver = OwnershipTransferCandidateResolver
