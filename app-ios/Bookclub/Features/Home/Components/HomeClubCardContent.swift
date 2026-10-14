import SwiftUI

enum HomeClubCardContent: Equatable {
    case closed(canReopen: Bool)
    case reading
    case noBook

    static func resolve(_ club: ClubSummary) -> HomeClubCardContent {
        if club.state == .closed {
            return .closed(canReopen: club.canReopen)
        }
        return club.reading == nil ? .noBook : .reading
    }
}
