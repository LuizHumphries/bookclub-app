import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct APIClubMembershipsResponse: Decodable, Sendable {
    let memberships: [APIClubMembership]
    let policy: ClubMembershipPolicy?
}

struct ClubMembershipPolicy: Decodable, Sendable {
    let maxMembershipsPerClub: Int?
    let totalMemberships: Int?
}

struct ClubMembershipsResult: Sendable {
    let memberships: [APIClubMembership]
    let policy: ClubMembershipPolicy?
}
