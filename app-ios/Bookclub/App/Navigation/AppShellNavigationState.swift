import SwiftUI
import UIKit

/// Owns the tab/path transition rules used by the authenticated shell. Keeping this
/// stateful router separate from SwiftUI lets acceptance callbacks exercise the exact
/// route that production uses instead of recreating the expected path in a test.
struct AppShellNavigationState: Equatable {
    var selectedTab: AppTab = .home
    var path: [AppRoute] = []
    /// The Library's status filter lives with the route that sets it, so a Home stat can
    /// choose it in the same transition that selects the tab. `isLibraryFilterRequested`
    /// marks the choice as the reader's, which keeps an empty result from being swapped
    /// for a more populated filter.
    var libraryFilter: LibraryFilter = .reading
    private(set) var isLibraryFilterRequested = false
    /// A successful departure invalidates every pending route for that Club. The set is
    /// cleared by a fresh invitation acceptance or by a later ClubStore projection that
    /// authoritatively publishes the membership again, so an old Home card or delayed
    /// deep-link callback cannot reopen the private detail with its stale snapshot.
    private(set) var departedClubIDs: Set<String> = []

    mutating func selectTab(_ tab: AppTab) {
        selectedTab = tab
        path.removeAll()
    }

    mutating func navigate(_ route: HomeRoute) {
        switch route {
        case .search:
            selectedTab = .search
            path.removeAll()
        case let .library(filter):
            selectedTab = .library
            path.removeAll()
            libraryFilter = filter
            isLibraryFilterRequested = true
        case .createClub:
            selectedTab = .clubs
            path = [.createClub]
        case let .club(id):
            guard !departedClubIDs.contains(id) else { return }
            selectedTab = .clubs
            path = [.club(id)]
        }
    }

    /// Removes the current detail, vault and invitation routes for a departed Club and
    /// remembers the invalidation for any event already queued by SwiftUI.
    mutating func markClubDeparted(_ id: String) {
        departedClubIDs.insert(id)
        path.removeAll { route in
            switch route {
            case let .club(clubID), let .clubInvitations(clubID), let .clubMembers(clubID):
                return clubID == id
            case let .clubBook(clubID, _):
                return clubID == id
            case let .sharedReading(clubID):
                return clubID == id
            case let .reactions(route):
                return route.clubID == id
            case .book, .searchBook, .bookDetails, .createClub, .badges, .readingGoal, .advancedStats, .retrospectiva, .libraryImport:
                return false
            }
        }
    }

    /// An invitation acceptance is a new intent. It may re-open a Club that an earlier
    /// membership removed, but never restores the old detail snapshot.
    mutating func allowClubInvitation(_ id: String) {
        departedClubIDs.remove(id)
    }

    /// Reconcile only against the LibraryStore's filtered projection. Stale list
    /// responses remain hidden by its removal tombstone; a Club that is actually
    /// published again (for example, a rejoin on another device) retires the route
    /// invalidation and can be navigated to normally.
    mutating func reconcilePublishedClubs(_ clubs: [ClubSummary]) {
        departedClubIDs.subtract(clubs.map(\.id))
    }

    mutating func open(bookID: String) {
        guard path.last != .book(bookID) else { return }
        path = [.book(bookID)]
    }
}
