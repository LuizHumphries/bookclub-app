import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

/// Four numbers about the club, in the same shape Home uses for the reader's own
/// strip. The club's data had no home before this: it was written as `ClubPulseCard`
/// and never rendered, so member and book counts were scattered through the header and
/// the section rows instead.
/// Members, books, pages, days.
///
/// "Reading now" used to hold the fourth slot and it was the wrong number for a stats
/// card: it counts people mid-book, so it falls as the club finishes things. A club that
/// read four books together and is between books reported nought — the strip said the
/// club was empty at its best moment. Pages and days only ever go up, which is what a
/// stats card is for; who is reading right now is already on every book row and in the
/// leaderboard.
struct ClubStatsStrip: View {
    let memberCount: Int
    let bookCount: Int
    let pageCount: Int
    let dayCount: Int
    let copy: BookclubCopy
    let onOpenMembers: () -> Void
    let onOpenBooks: () -> Void

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            BookclubStatStrip {
                BookclubStatTile(
                    value: memberCount,
                    label: copy.clubStatsMembers,
                    hint: copy.clubStatsOpensMembers,
                    accessibilityID: "club.stat.members",
                    action: onOpenMembers
                )
                BookclubStatTile(
                    value: bookCount,
                    label: copy.clubStatsBooks,
                    hint: copy.clubStatsOpensBooks,
                    accessibilityID: "club.stat.books",
                    action: onOpenBooks
                )
                // Pages are the club's own progress, so mint — the same ink that draws
                // reading progress everywhere else. Days are context, not achievement.
                BookclubStatTile(
                    value: pageCount,
                    label: copy.clubStatsPages,
                    ink: BookclubColor.tertiary,
                    accessibilityID: "club.stat.pages"
                )
                BookclubStatTile(
                    value: dayCount,
                    label: copy.clubStatsDays,
                    accessibilityID: "club.stat.days"
                )
            }
        }
    }
}
