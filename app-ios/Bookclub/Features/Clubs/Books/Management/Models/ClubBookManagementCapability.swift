import Foundation
import Observation
import SwiftUI

/// One capability helper for all ClubBook actions. The viewer projection is the
/// first authority; a matching roster row is a second authority when present. Any
/// contradictory state or role fails closed.
enum ClubBookManagementCapability {
    static func canManage(
        club: APIClub?,
        memberships: [APIClubMembership]
    ) -> Bool {
        guard let club,
              club.state == .open,
              let viewer = club.viewerMembership,
              viewer.state == "active",
              ClubAccess.canManage(role: viewer.role) else {
            return false
        }

        let rosterMatches = memberships.filter { $0.id == viewer.id }
        guard rosterMatches.count == 1,
              let roster = rosterMatches.first,
              roster.state == "active",
              roster.role == viewer.role else {
            return false
        }

        return true
    }

    static func canManage(snapshot: ClubSnapshot?) -> Bool {
        guard let snapshot else { return false }
        return canManage(club: snapshot.club, memberships: snapshot.memberships)
    }

    static func canArchive(book: APIClubBook, snapshot: ClubSnapshot?) -> Bool {
        guard let snapshot else { return false }
        return canManage(snapshot: snapshot)
            && book.clubId == snapshot.club.id
            && book.typedState == .available
    }

    static func canUnarchive(book: APIClubBook, snapshot: ClubSnapshot?) -> Bool {
        guard let snapshot else { return false }
        return canManage(snapshot: snapshot)
            && book.clubId == snapshot.club.id
            && book.typedState == .archived
    }

    static func canDelete(book: APIClubBook, snapshot: ClubSnapshot?) -> Bool {
        guard let snapshot else { return false }
        return canManage(snapshot: snapshot)
            && book.clubId == snapshot.club.id
            && book.typedState.isKnown
    }
}

// MARK: - Management coordinator
