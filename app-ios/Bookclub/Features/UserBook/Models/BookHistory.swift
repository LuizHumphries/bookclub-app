import Foundation

/// Display text for a reading record and the entry's status, in the reader's language.
extension BookclubCopy {
    func statusLabel(for status: ReadingStatus?) -> String {
        switch status {
        case .reading: bookStatusReading
        case .paused: bookStatusPaused
        case .completed: bookStatusFinished
        case .abandoned: bookStatusAbandoned
        case .none, .unknown: bookStatusWantToRead
        }
    }

    func bookCategory(for entry: LibraryBook) -> String? {
        let name = entry.book.mainCategory ?? entry.book.categories.first
        guard let name, !name.isEmpty else { return nil }
        // Google hands these over as a path — "Fiction / Fantasy / Epic". The leaf is the
        // part that says something, and it is the only part that fits on one badge.
        let leaf = name.split(separator: "/").last.map { $0.trimmingCharacters(in: .whitespaces) }
        let subject = (leaf?.isEmpty == false ? leaf : name) ?? name
        return libraryCategoryLabel(for: subject)
    }

    func readingPeriod(for record: APIReadingRecord, fallbackIndex: Int) -> String {
        let date = APITimestamp.parse(record.startedAt)
            ?? APITimestamp.parse(record.completedAt)
            ?? APITimestamp.parse(record.updatedAt)
        guard let date else { return bookPreviousReading(fallbackIndex) }
        return bookReadingPeriod(date)
    }

    func readingHistoryDetail(for record: APIReadingRecord) -> String {
        bookReadingDetail(
            status: historyStatusLabel(for: record.status),
            duration: readingDurationText(for: record),
            pages: bookReadingPages(record.currentPage, record.pageCount)
        )
    }

    private func historyStatusLabel(for status: ReadingStatus) -> String {
        switch status {
        case .reading: bookStatusReading
        case .paused: bookStatusPaused
        case .completed: bookStatusFinished
        case .abandoned: bookStatusAbandoned
        case .unknown: bookStatusNotStarted
        }
    }

    func readingDurationText(for record: APIReadingRecord) -> String? {
        guard let duration = record.elapsedDuration else { return nil }
        let minutes = max(1, Int((duration / 60).rounded()))

        if minutes < 60 {
            return bookDurationMinutes(minutes)
        }

        let hours = max(1, minutes / 60)
        if hours < 24 {
            return bookDurationHours(hours)
        }

        return bookDurationDays(max(1, hours / 24))
    }
}
