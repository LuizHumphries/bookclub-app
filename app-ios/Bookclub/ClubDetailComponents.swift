import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit


/// A club's identity, typeset. Original Club artwork is hydrated through the
/// authenticated Club image endpoint before this header renders it.
///
/// It is also **not a card**. The old version was a card that cancelled the page margin
/// with negative padding while keeping `radius-card` and `level-1`, so its corners were
/// rounded off the edge of the screen and its shadow fell sideways into nothing. A
/// screen's title block is page content, left-aligned, with no chrome at all.
struct ClubIdentityHeader: View {
    let club: APIClub
    let copy: BookclubCopy
    let memberCount: Int

    private var displayName: String {
        club.isRestricted ? copy.clubRestrictedFallback : club.name
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            ClubMark(name: displayName, image: markImage, url: markImageURL, size: .lg)

            Text(displayName)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)

            // State and member count are one fact about the club, so they are one line
            // of secondary text. Closed is also a textual badge so assistive technology
            // receives the state without relying on colour, lock artwork, or saturation.
            HStack(spacing: BookclubSpace.s1) {
                Image(systemName: club.state == .open ? "lock.open" : "lock")
                    .bookclubIcon(BookclubIcon.xs)

                if club.state == .closed {
                    BookclubStatusBadge(label: copy.clubClosed, tone: .neutral)
                        .accessibilityLabel(copy.clubClosed)
                } else {
                    Text(club.state == .open ? copy.clubOpen : copy.clubStateUnavailable)
                        .bookclubText(.labelSm)
                }

                Text(verbatim: "·")

                Text(copy.clubMemberCount(memberCount))
                    .bookclubText(.labelSm)
            }
            .foregroundStyle(BookclubColor.onSurfaceVariant)

            if club.isRestricted {
                BookclubNotice(text: copy.clubRestrictedNotice, tone: .info)
            } else if let description = club.description, !description.isEmpty {
                Text(description)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
                    .padding(.top, BookclubSpace.s1)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private var markImage: UIImage? {
        guard !club.isRestricted else { return nil }
        return ClubImageCache.shared.image(for: club.id, version: club.updatedAt)
            ?? club.image?.bookclubImage
    }

    private var markImageURL: URL? { club.isRestricted ? nil : club.image?.bookclubImageURL }
}

/// The club's mark: its picked image if there is one, otherwise its initials on an
/// accent pair hashed from the name — so the same club is the same colour on every
/// screen and after every relaunch, and no two clubs in a list look alike.
///
/// Deliberately small. At 40–72pt the 64px image the API can carry is at or above
/// native resolution, which is the only size at which it is not a defect.
struct ClubMark: View {
    enum Size {
        /// A club's own screen.
        case lg
        /// A row or a card about one club.
        case md

        var side: CGFloat {
            switch self {
            case .lg: return 72
            case .md: return BookclubSpace.s6
            }
        }

        var initialsStyle: BookclubTextStyle {
            switch self {
            case .lg: return .headlineMd
            case .md: return .headlineSm
            }
        }
    }

    let name: String
    var image: UIImage?
    var url: URL?
    var size: Size = .md

    private var accent: BookclubAccent { BookclubAccent.forKey(name) }

    /// Up to two initials, from the first and last meaningful word. Portuguese club
    /// names are full of "do"/"da"/"de", which are not initials.
    private var initials: String {
        let skipped: Set<String> = ["do", "da", "de", "dos", "das", "e", "of", "the", "and"]
        let words = name
            .split(whereSeparator: { !$0.isLetter && !$0.isNumber })
            .filter { !skipped.contains($0.lowercased()) }

        guard let first = words.first else { return "?" }
        guard let last = words.last, words.count > 1 else {
            return String(first.prefix(2)).uppercased()
        }
        return (String(first.prefix(1)) + String(last.prefix(1))).uppercased()
    }

    var body: some View {
        art
            .frame(width: size.side, height: size.side)
            .background(accent.fill)
            .clipShape(Circle())
            .accessibilityHidden(true)
    }

    @ViewBuilder
    private var art: some View {
        if let image {
            Image(uiImage: image)
                .resizable()
                .scaledToFill()
        } else if let url {
            BookclubCachedRemoteImage(url: url) { image in
                Image(uiImage: image)
                    .resizable()
                    .scaledToFill()
            } placeholder: {
                typeset
            } failure: {
                typeset
            }
        } else {
            typeset
        }
    }

    private var typeset: some View {
        Text(initials)
            .bookclubText(size.initialsStyle)
            .foregroundStyle(accent.ink)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}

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
