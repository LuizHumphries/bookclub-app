import Foundation
import Observation
import SwiftUI

/// The detail projection shared by the view and lifecycle coordinator. Installing a
/// returned Club changes only the Club projection; memberships, books, readings, and
/// personal-library data remain visible until the coordinated refresh replaces them.
@MainActor
@Observable
final class ClubDetailProjection {
    var club: APIClub?
    var memberships: [APIClubMembership]
    var membershipPolicy: ClubMembershipPolicy?
    var clubBookPolicy: ClubBookPolicy?
    var books: [APIClubBook]
    var readings: [APIClubReading]
    var isLoading = false
    var loadError: String?
    var lastLifecycleEvent: ClubLifecycleEvent?
    var lifecycleEventRevision = 0

    init(snapshot: ClubSnapshot? = nil) {
        club = snapshot?.club
        memberships = snapshot?.memberships ?? []
        membershipPolicy = snapshot?.membershipPolicy
        clubBookPolicy = snapshot?.clubBookPolicy
        books = snapshot?.books ?? []
        readings = snapshot?.readings ?? []
    }

    func apply(_ snapshot: ClubSnapshot) {
        club = snapshot.club
        memberships = snapshot.memberships
        membershipPolicy = snapshot.membershipPolicy
        clubBookPolicy = snapshot.clubBookPolicy
        books = snapshot.books
        readings = snapshot.readings
        isLoading = false
        loadError = nil
    }

    /// The POST response is authoritative immediately. Do not synthesize or alter any
    /// nested ClubReading while the full GET refresh is still in flight.
    func applyReturnedClub(_ club: APIClub) {
        self.club = club
        isLoading = false
        loadError = nil
    }

    func recordLifecycleEvent(_ event: ClubLifecycleEvent) {
        lastLifecycleEvent = event
        lifecycleEventRevision &+= 1
    }
}
