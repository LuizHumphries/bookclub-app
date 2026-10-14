import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

/// The reading leaderboard, scoped by book.
///
/// It used to show exactly one board — the club's most-read book — titled with that
/// book's own name, so the standings for every other book in the club were unreachable
/// and the section header above it promised a leaderboard for the club. The scope is
/// now the reader's: everyone's pages added up, or one book at a time.
///
/// A swipeable carousel was the ask. `components.md` has no paged container and `Select`
/// is on the removed list, so neither a carousel nor a dropdown is available without
/// adding a component — a chip row is how this system already filters a list in place.
struct ClubLeaderboardProjection {
    struct Row: Identifiable {
        /// The membership, because a row is a person — in the "all books" scope one
        /// person's several readings collapse into one row.
        let id: String
        let pages: Int
        let membership: APIClubMembership?
    }

    var scopes: [APIClubBook] = []
    var rows: [Row] = []
    var hasActiveReaders = false

    func displayedRank(at index: Int) -> Int {
        hasActiveReaders ? index + 1 : 0
    }

    static func resolve(
        books: [APIClubBook],
        readings: [APIClubReading],
        memberships: [APIClubMembership],
        scope: String?
    ) -> ClubLeaderboardProjection {
        let open = Array(latestOpenClubReadingsByMembership(readings).values)

        // Pages per person over the readings this scope covers. "All books" adds a
        // member's books together, which is the only honest way to rank people across
        // boards of different lengths.
        var pagesByMember: [String: Int] = [:]
        for reading in open where scope == nil || reading.clubBookId == scope {
            pagesByMember[reading.clubMembershipId, default: 0] += reading.trackedPages ?? 0
        }

        let membersByID = Dictionary(
            memberships.map { ($0.id, $0) },
            uniquingKeysWith: { first, _ in first }
        )
        let rows: [Row]
        let hasActiveReaders = !pagesByMember.isEmpty
        if hasActiveReaders {
            rows = pagesByMember
                .map { Row(id: $0.key, pages: $0.value, membership: membersByID[$0.key]) }
                // The membership breaks a tie, so two members on nought pages hold
                // their places instead of trading them between renders.
                .sorted { $0.pages == $1.pages ? $0.id < $1.id : $0.pages > $1.pages }
        } else if books.isEmpty {
            rows = []
        } else {
            // A board with no active reader still represents the Club. Keep every active member
            // visible at zero while omitting blocked or otherwise inactive memberships.
            rows = memberships
                .filter { $0.state == "active" }
                .sorted { $0.id < $1.id }
                .map { Row(id: $0.id, pages: 0, membership: $0) }
        }

        return ClubLeaderboardProjection(
            // Filters describe the Club collection, independent of current activity.
            // A book with no active reader remains reachable and renders a neutral zero board.
            scopes: books,
            rows: rows,
            hasActiveReaders: hasActiveReaders
        )
    }
}
