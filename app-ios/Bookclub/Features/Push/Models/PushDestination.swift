import Foundation

/// The allow-listed deep-link carried by a visible Firebase notification. The server's
/// current notification functions still emit their original event names, so those names
/// are normalized here into the app's stable destinations.
enum PushDestination: Equatable, Sendable {
    case home
    case club(clubID: String)
    case clubBook(clubID: String, clubBookID: String)
    case userBook(userBookID: String)
}
