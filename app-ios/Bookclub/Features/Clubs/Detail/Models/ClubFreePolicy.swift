import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

/// The Clubs tab can make a local decision from the complete list already loaded for
/// the reader. Other entry points retain the server-side limit response as their final
/// authority.
///
/// The Free Policy gives each user two Open owned Clubs and two total Memberships. A
/// Closed Club frees an open-owned place but its Owner Membership still counts toward
/// the total, so the loaded list (every Membership, open or closed) is the input.
enum ClubFreePolicy {
    static let maxOpenOwnedClubs = 2
    static let maxTotalMemberships = 2
}

/// Creating a Club adds an owned Club and a Membership; either limit blocks it.
func isClubCreationBlockedByFreeLimit(clubs: [ClubSummary]) -> Bool {
    let openOwned = clubs.filter { $0.isOwner && $0.state == .open }.count
    return openOwned >= ClubFreePolicy.maxOpenOwnedClubs
        || clubs.count >= ClubFreePolicy.maxTotalMemberships
}

/// Entering a Club by invitation adds one Membership, so only the total limit applies.
func isClubEntryBlockedByFreeLimit(clubs: [ClubSummary]) -> Bool {
    clubs.count >= ClubFreePolicy.maxTotalMemberships
}
