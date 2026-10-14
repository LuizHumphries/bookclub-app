import Foundation

extension SharedReadingModel {
    func eligibleImportRecords(
        for round: APISharedReadingRound,
        deadlinePassed: Bool
    ) -> [APIReadingRecord] {
        sharedReadingEligibleImportRecords(
            round: round,
            clubBook: displayedBooks.first { $0.id == round.clubBookId },
            club: club,
            store: store,
            deadlinePassed: deadlinePassed
        )
    }

    func preferredImportRecordID(for round: APISharedReadingRound) -> String? {
        sharedReadingPreferredImportRecordID(
            clubBook: displayedBooks.first { $0.id == round.clubBookId },
            store: store
        )
    }

    func hasDeadlinePassed(_ round: APISharedReadingRound) -> Bool {
        sharedReadingDeadlinePassed(round)
    }

    func formattedDate(_ value: String) -> String {
        guard let date = APITimestamp.parse(value) else { return value }
        let formatter = DateFormatter()
        formatter.locale = locale
        formatter.dateStyle = .medium
        formatter.timeStyle = .short
        return formatter.string(from: date)
    }
}
