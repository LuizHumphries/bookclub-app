import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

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
