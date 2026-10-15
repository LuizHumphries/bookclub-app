import SwiftUI

/// Routing lives in the shell, so this view stays presentational.
enum HomeRoute: Hashable {
    case search
    case library(filter: LibraryFilter)
    case createClub
    case club(String)
}
