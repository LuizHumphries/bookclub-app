import SwiftUI

/// The status badge and, when the book has one, the neutral category badge. The shared
/// Badge, not a capsule typeset here: this screen used to draw its own at 26pt while the
/// club member row drew one at 40pt and the club book row drew none at all.
struct PersonalBookBadges: View {
    let statusLabel: String
    let isProgress: Bool
    let category: String?

    var body: some View {
        BookclubStatusBadge(label: statusLabel, tone: isProgress ? .progress : .neutral)

        if let category {
            // The shared neutral badge keeps the category fact on the same geometry as
            // the status badge without adding a meaning-bearing stroke.
            BookclubStatusBadge(label: category, tone: .neutral)
        }
    }
}
