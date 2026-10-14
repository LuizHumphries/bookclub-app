import Foundation

/// The two derived numbers on the club stats strip.
enum ClubStatistics {
    /// Every page the club has read together, across all its books and members.
    ///
    /// The leaderboard counts open readings only, because a standing is about who is
    /// ahead right now. A stats card is the opposite: it is the club's record, so a
    /// finished book keeps its pages. Only `withdrawn` is dropped — withdrawing "ends
    /// only the Club context", so those pages leave the club's ledger and stay in the
    /// member's own.
    static func pages(in readings: [APIClubReading]) -> Int {
        readings.reduce(into: 0) { total, reading in
            guard reading.outcome != "withdrawn" else { return }
            total += reading.trackedPages ?? 0
        }
    }

    /// How long the club has existed, in calendar days.
    ///
    /// Calendar days rather than 24-hour blocks: a club started last night is on its
    /// second day this morning, which is how a reader counts. A club is on day one the
    /// moment it exists, so this floors at 1 — "0 days" next to three members and a
    /// book reads as a broken number, not a new club.
    static func days(since createdAt: String?) -> Int {
        guard let created = APITimestamp.parse(createdAt) else { return 1 }
        let calendar = Calendar.current
        let elapsed = calendar.dateComponents(
            [.day],
            from: calendar.startOfDay(for: created),
            to: calendar.startOfDay(for: Date())
        ).day ?? 0
        return max(1, elapsed + 1)
    }
}
