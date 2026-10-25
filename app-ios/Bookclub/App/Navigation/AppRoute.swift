import SwiftUI
import UIKit

enum AppRoute: Hashable {
    case book(String)
    case searchBook(String)
    /// The shared book-details page for a library book (its user-book id).
    case bookDetails(String)
    case createClub
    case club(String)
    /// A club book's vault: what the club said about one of its books. Carries the club
    /// id as well as the club book's, because the shared read is scoped to the club and a
    /// club book id alone cannot address it.
    case clubBook(club: String, book: String)
    case reactions(ReactionsRoute)
    case clubInvitations(String)
    case sharedReading(String)
    case badges
    case readingGoal
    case advancedStats
    case retrospectiva
    case libraryImport
    case clubMembers(String)
}
