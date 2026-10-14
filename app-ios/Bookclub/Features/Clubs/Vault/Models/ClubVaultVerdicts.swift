import SwiftUI

/// Where the club landed, counted once.
///
/// The viewer's own rating is folded in: this is the club's number, and the reader is in
/// the club. Halves round to the nearest rung for the rail — a 3.5 is drawn on 4 — while
/// the average keeps them, because that is where the halves show up as anything.
struct ClubVaultVerdicts {
    /// Counts per rung, index 0 for one star through index 4 for five.
    let histogram: [Int]
    let count: Int
    let average: Double
    /// Highest rating minus lowest. Zero means the club agreed, which is news.
    let spread: Double

    init(shared: [APIClubBookShared], viewerRating: Double?) {
        var histogram = [Int](repeating: 0, count: 5)
        var total: Double = 0
        var count = 0
        var lowest = Double.greatestFiniteMagnitude
        var highest = -Double.greatestFiniteMagnitude

        for rating in shared.compactMap(\.rating) + [viewerRating].compactMap({ $0 }) {
            let rung = min(5, max(1, Int(rating.rounded())))
            histogram[rung - 1] += 1
            total += rating
            count += 1
            lowest = min(lowest, rating)
            highest = max(highest, rating)
        }

        self.histogram = histogram
        self.count = count
        average = count == 0 ? 0 : total / Double(count)
        spread = count == 0 ? 0 : highest - lowest
    }
}
