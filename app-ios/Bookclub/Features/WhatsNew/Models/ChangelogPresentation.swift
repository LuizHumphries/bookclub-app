import Foundation

/// Release sequence bundled by the clients. Server state stores the greatest sequence
/// actually presented, which keeps this check monotonic across devices.
enum ChangelogPresentation {
    static let currentSequence = 3
}
