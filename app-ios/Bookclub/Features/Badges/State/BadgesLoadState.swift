import Foundation

enum BadgesLoadState: Equatable, Sendable {
    case idle
    case loading
    case loaded
    case refreshing
    case failed
    case sessionLost
}
