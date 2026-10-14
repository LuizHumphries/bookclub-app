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

    /// The shared neutral badge keeps the category fact on the same geometry as
    /// the status badge without adding a meaning-bearing stroke.
    private func categoryBadge(_ name: String) -> some View {
        BookclubStatusBadge(label: name, tone: .neutral)
    }

    @ViewBuilder
    func badges(_ entry: LibraryBook) -> some View {
        statusPill(entry)

        if let category = category(entry) {
            categoryBadge(category)
        }
    }

    /// The shared Badge, not a capsule typeset here. This screen used to draw its own at
    /// 26pt while the club member row drew one at 40pt and the club book row drew none at
    /// all — three surfaces, three answers.
    private func statusPill(_ entry: LibraryBook) -> some View {
        let mint = entry.status == .reading || entry.status == .completed

        return BookclubStatusBadge(label: statusLabel(entry), tone: mint ? .progress : .neutral)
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

    @ViewBuilder
    func finishedPanel(_ entry: LibraryBook) -> some View {
        BookclubCard(padding: BookclubSpace.cardPadding, fill: BookclubColor.tertiaryTint10) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                    Image(systemName: "checkmark.circle.fill")
                        .bookclubIcon(BookclubIcon.xl)
                        .foregroundStyle(BookclubColor.tertiary)

                    VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                        Text(copy.bookFinishedTitle)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .fixedSize(horizontal: false, vertical: true)

                        if let record = entry.record, let duration = durationText(for: record) {
                            Text(copy.bookFinishedIn(duration))
                                .bookclubText(.bodyMd)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }

                Text(copy.bookFinishedEditable)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)

                VStack(spacing: BookclubSpace.stackSm) {
                    Button {
                        run(confirming: true) {
                            try await store.startReading(id: bookID)
                        }
                    } label: {
                        HStack(spacing: BookclubSpace.s1) {
                            Image(systemName: "book.closed")
                            Text(copy.bookReadAgain)
                        }
                    }
                    .buttonStyle(
                        BookclubButtonStyle(variant: .solid, size: .md)
                    )

                    Button {
                        isConfirmingDidNotFinish = true
                    } label: {
                        HStack(spacing: BookclubSpace.s1) {
                            Image(systemName: "arrow.counterclockwise")
                            Text(copy.bookDidNotFinish)
                        }
                    }
                    .buttonStyle(
                        BookclubButtonStyle(variant: .ghost, size: .md)
                    )
                }
                .disabled(isWorking)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    @ViewBuilder
    func readingHistorySection(_ entry: LibraryBook) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubSectionHeader(title: copy.bookReadingHistoryTitle)

            BookclubCard {
                VStack(spacing: 0) {
                    ForEach(Array(entry.previousReadings.enumerated()), id: \.element.id) { index, record in
                        let period = readingPeriod(for: record, fallbackIndex: index + 1)

                        HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
                            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                                Text(period)
                                    .bookclubText(.labelBold)
                                    .foregroundStyle(BookclubColor.onSurface)

                                Text(readingHistoryDetail(for: record))
                                    .bookclubText(.labelSm)
                                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                                    .lineLimit(2)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)

                            Button {
                                readingRecordToDelete = record
                                isConfirmingReadingDelete = true
                            } label: {
                                Image(systemName: "xmark")
                                    .bookclubIcon(BookclubIcon.sm)
                                    .foregroundStyle(BookclubColor.error)
                                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                                    .contentShape(Rectangle())
                            }
                            .buttonStyle(BookclubPressStyle())
                            .accessibilityLabel(copy.bookDeleteReadingAction(period))
                        }
                        .padding(.horizontal, BookclubSpace.cardPadding)
                        .padding(.vertical, BookclubSpace.stackSm)

                        if index < entry.previousReadings.count - 1 {
                            BookclubRowDivider()
                        }
                    }
                }
            }
        }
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
