import SwiftUI

/// Every reading the club has recorded, as one card of rows. Android counterpart:
/// `ClubReadingsSection`.
struct ClubReadingsSection: View {
    let readings: [APIClubReading]
    let books: [APIClubBook]
    let memberships: [APIClubMembership]
    let copy: BookclubCopy

    var body: some View {
        ClubDetailSection(title: copy.clubReadingsTitle, count: readings.count) {
            if readings.isEmpty {
                ClubDetailEmptyRow(glyph: "book.pages", text: copy.clubNoReadings)
            } else {
                // One pass over the roster and the shelf, rather than a linear
                // scan of each per row.
                let booksByID = Dictionary(
                    books.map { ($0.id, $0) },
                    uniquingKeysWith: { first, _ in first }
                )
                let membersByID = Dictionary(
                    memberships.map { ($0.id, $0) },
                    uniquingKeysWith: { first, _ in first }
                )

                // One card with dividers, the same idiom as Members above. This
                // was a `spacing: s1` stack of individually-backgrounded rows —
                // near-touching mini-cards that read as neither a list nor cards.
                BookclubCard(padding: 0) {
                    ForEach(Array(readings.enumerated()), id: \.element.id) { index, reading in
                        ClubReadingRow(
                            reading: reading,
                            book: booksByID[reading.clubBookId],
                            memberName: membersByID[reading.clubMembershipId]?.user.map { user in
                                user.isRestricted
                                    ? copy.clubMemberRestrictedFallback
                                    : user.name
                            } ?? nil,
                            copy: copy
                        )
                        if index < readings.count - 1 { BookclubRowDivider() }
                    }
                }
            }
        }
    }
}
