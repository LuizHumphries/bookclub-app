import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit


/// The reading leaderboard, scoped by book.
///
/// It used to show exactly one board — the club's most-read book — titled with that
/// book's own name, so the standings for every other book in the club were unreachable
/// and the section header above it promised a leaderboard for the club. The scope is
/// now the reader's: everyone's pages added up, or one book at a time.
///
/// A swipeable carousel was the ask. `components.md` has no paged container and `Select`
/// is on the removed list, so neither a carousel nor a dropdown is available without
/// adding a component — a chip row is how this system already filters a list in place.
struct ClubLeaderboardProjection {
    struct Row: Identifiable {
        /// The membership, because a row is a person — in the "all books" scope one
        /// person's several readings collapse into one row.
        let id: String
        let pages: Int
        let membership: APIClubMembership?
    }

    var scopes: [APIClubBook] = []
    var rows: [Row] = []
    var hasActiveReaders = false

    func displayedRank(at index: Int) -> Int {
        hasActiveReaders ? index + 1 : 0
    }

    static func resolve(
        books: [APIClubBook],
        readings: [APIClubReading],
        memberships: [APIClubMembership],
        scope: String?
    ) -> ClubLeaderboardProjection {
        let open = Array(latestOpenClubReadingsByMembership(readings).values)

        // Pages per person over the readings this scope covers. "All books" adds a
        // member's books together, which is the only honest way to rank people across
        // boards of different lengths.
        var pagesByMember: [String: Int] = [:]
        for reading in open where scope == nil || reading.clubBookId == scope {
            pagesByMember[reading.clubMembershipId, default: 0] += reading.trackedPages ?? 0
        }

        let membersByID = Dictionary(
            memberships.map { ($0.id, $0) },
            uniquingKeysWith: { first, _ in first }
        )
        let rows: [Row]
        let hasActiveReaders = !pagesByMember.isEmpty
        if hasActiveReaders {
            rows = pagesByMember
                .map { Row(id: $0.key, pages: $0.value, membership: membersByID[$0.key]) }
                // The membership breaks a tie, so two members on nought pages hold
                // their places instead of trading them between renders.
                .sorted { $0.pages == $1.pages ? $0.id < $1.id : $0.pages > $1.pages }
        } else if books.isEmpty {
            rows = []
        } else {
            // A board with no active reader still represents the Club. Keep every active member
            // visible at zero while omitting blocked or otherwise inactive memberships.
            rows = memberships
                .filter { $0.state == "active" }
                .sorted { $0.id < $1.id }
                .map { Row(id: $0.id, pages: 0, membership: $0) }
        }

        return ClubLeaderboardProjection(
            // Filters describe the Club collection, independent of current activity.
            // A book with no active reader remains reachable and renders a neutral zero board.
            scopes: books,
            rows: rows,
            hasActiveReaders: hasActiveReaders
        )
    }
}

struct ClubCompetition: View {
    let books: [APIClubBook]
    let readings: [APIClubReading]
    let memberships: [APIClubMembership]
    let copy: BookclubCopy

    /// `nil` is every book at once.
    @State private var scope: String?

    /// Derived once per render. SwiftUI does not memoise a computed property, and the
    /// version this replaced had `body` read one four times over.
    private var standings: ClubLeaderboardProjection {
        ClubLeaderboardProjection.resolve(
            books: books,
            readings: readings,
            memberships: memberships,
            scope: scope
        )
    }

    var body: some View {
        let standings = standings

        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            if standings.scopes.count > 1 {
                scopePicker(standings.scopes)
            }

            if standings.scopes.isEmpty {
                ClubDetailEmptyRow(glyph: "trophy", text: copy.clubCompetitionEmpty)
            }

            if !standings.rows.isEmpty {
                BookclubCard(padding: 0) {
                    VStack(alignment: .leading, spacing: 0) {
                        // One book and therefore no chips: the card names the board
                        // itself. With chips above it, the selected one already does —
                        // printing it twice is the same words 40pt apart.
                        if standings.scopes.count == 1, let only = standings.scopes.first {
                            Text(only.book.title)
                                .bookclubText(.headlineSm)
                                .foregroundStyle(BookclubColor.onSurface)
                                .fixedSize(horizontal: false, vertical: true)
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .padding(BookclubSpace.cardPaddingLg)
                        }

                        ForEach(Array(standings.rows.enumerated()), id: \.element.id) { index, row in
                            ClubCompetitionRow(
                                rank: standings.displayedRank(at: index),
                                pages: row.pages,
                                membership: row.membership,
                                highlightsLeader: standings.hasActiveReaders,
                                copy: copy
                            )
                            if index < standings.rows.count - 1 {
                                BookclubRowDivider()
                            }
                        }
                    }
                }
            }
        }
        // A book can be archived, removed, or finished by its last reader while this is
        // on screen. The scope falls back to every book rather than to an empty card
        // whose chip is gone.
        .onChange(of: standings.scopes.map(\.id)) { _, ids in
            if let scope, !ids.contains(scope) { self.scope = nil }
        }
    }

    private func scopePicker(_ scopes: [APIClubBook]) -> some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: BookclubSpace.s1) {
                BookclubChip(label: copy.clubLeaderboardAll, isSelected: scope == nil) {
                    scope = nil
                }

                ForEach(scopes) { book in
                    BookclubChip(label: book.book.title, isSelected: scope == book.id) {
                        scope = book.id
                    }
                }
            }
            .padding(.horizontal, BookclubSpace.containerMargin)
        }
        // The row scrolls the full width of the screen and re-applies the page's own
        // margin inside, so the first chip lines up with the cards under it and the
        // last one runs off the edge instead of stopping short of it.
        .padding(.horizontal, -BookclubSpace.containerMargin)
        .accessibilityLabel(copy.clubLeaderboardScope)
    }
}

struct ClubCompetitionRow: View {
    let rank: Int
    let pages: Int
    let membership: APIClubMembership?
    let highlightsLeader: Bool
    let copy: BookclubCopy

    private var memberName: String {
        guard let user = membership?.user else { return copy.clubMemberFallback }
        return user.isRestricted ? copy.clubMemberRestrictedFallback : (user.name ?? copy.clubMemberFallback)
    }

    private var memberImage: String? {
        guard let user = membership?.user, !user.isRestricted else { return nil }
        return user.image
    }

    var body: some View {
        HStack(spacing: BookclubSpace.gutter) {
            ClubAvatarSlot(
                rank: rank,
                image: nil,
                remoteImage: memberImage?.bookclubImage,
                remoteURL: memberImage?.bookclubImageURL,
                name: memberName,
                rankLabel: copy.clubLeaderboardRank(rank),
                highlightsLeader: highlightsLeader
            )

            Text(memberName)
                .bookclubText(.bodyMd)
                .foregroundStyle(highlightsLeader && rank == 1 ? BookclubGrade.goldDeep : BookclubColor.onSurface)
                .frame(maxWidth: .infinity, alignment: .leading)

            Text(copy.clubPages(pages))
                .bookclubText(.labelBold)
                .foregroundStyle(highlightsLeader && rank == 1 ? BookclubGrade.goldDeep : BookclubColor.onSurface)
                .monospacedDigit()
        }
        .padding(.horizontal, BookclubSpace.cardPaddingLg)
        .padding(.vertical, BookclubSpace.stackSm)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(alignment: .trailing) {
            if highlightsLeader && rank == 1 {
                // The illustration belongs to the leaderboard's first-place row, not to
                // the most-active book card. It is attached after the row padding so the
                // art can run to the card edge without sitting inside the content inset.
                // GeometryReader gives the image exactly this row's height, so it cannot
                // bleed through the divider into the next standing.
                GeometryReader { proxy in
                    BookclubClubBookArtwork()
                        .frame(width: BookclubSpace.clubArtworkWidth, height: proxy.size.height)
                        .frame(maxWidth: .infinity, alignment: .trailing)
                }
            }
        }
        .clipped()
    }
}

/// The rank belongs to the avatar's visual field, never a separate column that
/// shifts the leaderboard circle away from the Members roster. Every rank stays visible
/// close to the avatar, then recedes behind it as an atmospheric mark.
struct ClubAvatarSlot: View {
    let rank: Int?
    let image: UIImage?
    let remoteImage: UIImage?
    let remoteURL: URL?
    let name: String
    let rankLabel: String?
    let highlightsLeader: Bool

    var body: some View {
        ZStack(alignment: .leading) {
            if let rank {
                // The numeral is an atmospheric corner mark. Draw it first so the avatar
                // masks it, like the leaderboard artwork masks into the card behind it.
                Text(rank.formatted())
                    .bookclubText(.headlineMd)
                    .foregroundStyle(
                        highlightsLeader && rank == 1
                            ? BookclubColor.leaderboardFirstRank
                            : BookclubColor.leaderboardRank
                    )
                    .lineLimit(1)
                    .fixedSize(horizontal: true, vertical: false)
                    .frame(width: BookclubSpace.stackMd, alignment: .leading)
                    .scaleEffect(BookclubTypeScale.leaderboardRank, anchor: .leading)
                    .offset(x: -BookclubSpace.stackSm)
                    .accessibilityLabel(rankLabel ?? "")
            }

            BookclubAvatar(
                image: image,
                remoteImage: remoteImage,
                remoteURL: remoteURL,
                name: name,
                size: BookclubSpace.tapTarget
            )
        }
        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
    }
}
