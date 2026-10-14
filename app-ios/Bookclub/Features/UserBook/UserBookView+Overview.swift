import SwiftUI

extension UserBookView {
    @ViewBuilder
    func coverArt(_ entry: LibraryBook) -> some View {
        let cover = BookclubCover(title: entry.title, url: entry.coverURL, size: .lg)

        if let namespace {
            cover.bookclubZoomSource(id: entry.id, in: namespace)
        } else {
            cover
        }
    }

    private func category(_ entry: LibraryBook) -> String? {
        let name = entry.book.mainCategory ?? entry.book.categories.first
        guard let name, !name.isEmpty else { return nil }
        // Google hands these over as a path — "Fiction / Fantasy / Epic". The leaf is the
        // part that says something, and it is the only part that fits on one badge.
        let leaf = name.split(separator: "/").last.map { $0.trimmingCharacters(in: .whitespaces) }
        let subject = (leaf?.isEmpty == false ? leaf : name) ?? name
        return copy.libraryCategoryLabel(for: subject)
    }

    func badges(_ entry: LibraryBook) -> some View {
        PersonalBookBadges(
            statusLabel: statusLabel(entry),
            isProgress: entry.status == .reading || entry.status == .completed,
            category: category(entry)
        )
    }

    private func statusLabel(_ entry: LibraryBook) -> String {
        switch entry.status {
        case .reading: copy.bookStatusReading
        case .paused: copy.bookStatusPaused
        case .completed: copy.bookStatusFinished
        case .abandoned: copy.bookStatusAbandoned
        case .none, .unknown: copy.bookStatusWantToRead
        }
    }

    // MARK: Progress

    func finishedPanel(_ entry: LibraryBook) -> some View {
        PersonalBookFinishedCard(
            title: copy.bookFinishedTitle,
            durationText: entry.record.flatMap { durationText(for: $0) }.map { copy.bookFinishedIn($0) },
            editableHint: copy.bookFinishedEditable,
            readAgainLabel: copy.bookReadAgain,
            didNotFinishLabel: copy.bookDidNotFinish,
            isWorking: isWorking,
            onReadAgain: {
                run(confirming: true) {
                    try await store.startReading(id: bookID)
                }
            },
            onDidNotFinish: { isConfirmingDidNotFinish = true }
        )
    }

    func readingHistorySection(_ entry: LibraryBook) -> some View {
        let records = entry.previousReadings
        return PersonalBookHistorySection(
            title: copy.bookReadingHistoryTitle,
            items: records.enumerated().map { index, record in
                let period = readingPeriod(for: record, fallbackIndex: index + 1)
                return PersonalBookHistoryItem(
                    id: record.id,
                    period: period,
                    detail: readingHistoryDetail(for: record),
                    deleteLabel: copy.bookDeleteReadingAction(period)
                )
            },
            onDelete: { id in
                guard let record = records.first(where: { $0.id == id }) else { return }
                readingRecordToDelete = record
                isConfirmingReadingDelete = true
            }
        )
    }

    var pendingReadingPeriod: String {
        guard let record = readingRecordToDelete else {
            return copy.bookReadingHistoryTitle
        }
        return readingPeriod(for: record, fallbackIndex: 1)
    }

    private func readingPeriod(for record: APIReadingRecord, fallbackIndex: Int) -> String {
        let date = APITimestamp.parse(record.startedAt)
            ?? APITimestamp.parse(record.completedAt)
            ?? APITimestamp.parse(record.updatedAt)
        guard let date else { return copy.bookPreviousReading(fallbackIndex) }
        return copy.bookReadingPeriod(date)
    }

    private func readingHistoryDetail(for record: APIReadingRecord) -> String {
        copy.bookReadingDetail(
            status: readingStatusLabel(for: record.status),
            duration: durationText(for: record),
            pages: copy.bookReadingPages(record.currentPage, record.pageCount)
        )
    }

    private func readingStatusLabel(for status: ReadingStatus) -> String {
        switch status {
        case .reading: return copy.bookStatusReading
        case .paused: return copy.bookStatusPaused
        case .completed: return copy.bookStatusFinished
        case .abandoned: return copy.bookStatusAbandoned
        case .unknown: return copy.bookStatusNotStarted
        }
    }

    private func durationText(for record: APIReadingRecord) -> String? {
        guard let duration = record.elapsedDuration else { return nil }
        let minutes = max(1, Int((duration / 60).rounded()))

        if minutes < 60 {
            return copy.bookDurationMinutes(minutes)
        }

        let hours = max(1, minutes / 60)
        if hours < 24 {
            return copy.bookDurationHours(hours)
        }

        return copy.bookDurationDays(max(1, hours / 24))
    }
}
