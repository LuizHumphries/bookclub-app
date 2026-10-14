import SwiftUI

extension UserBookView {
    /// The dial and the sentence beside it. Mint, full width, and the only thing on the
    /// screen that is a call to action — so the whole panel takes the tap, not the circle.
    ///
    /// The dial carries the progress on its own. A bar under it drew the same fraction a
    /// second time, which read as two different measurements of one book.
    @ViewBuilder
    func progressPanel(_ entry: LibraryBook) -> some View {
        Button {
            isEditingPage = true
        } label: {
            BookclubCard(padding: BookclubSpace.cardPadding, fill: BookclubColor.tertiaryTint10) {
                HStack(spacing: BookclubSpace.gutter) {
                    BookclubReadingDial(
                        page: entry.hasStarted ? entry.currentPage : nil,
                        pageCount: entry.pageCount,
                        label: copy.bookUpdatePrompt,
                        showsPercent: true
                    )

                    VStack(alignment: .leading, spacing: 2) {
                        Text(entry.hasStarted ? copy.bookUpdatePrompt : copy.bookStartPrompt)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .multilineTextAlignment(.leading)
                            .fixedSize(horizontal: false, vertical: true)

                        if entry.hasStarted {
                            Text(copy.homePageOf(entry.currentPage, entry.pageCount))
                                .bookclubText(.bodyMd)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                                .monospacedDigit()
                                .contentTransition(.numericText(value: Double(entry.currentPage)))
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)

                    Image(systemName: "chevron.right")
                        .bookclubIcon(BookclubIcon.sm)
                        .foregroundStyle(BookclubColor.tertiary)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityIdentifier("reading.progress.open")
        .disabled(isWorking)
    }

    /// A completed record has two intentionally separate exits: a new pass that belongs
    /// in history, or correction of an accidental completion that does not.
    func actions(for entry: LibraryBook) -> [BookMenuAction] {
        switch entry.status {
        case .reading: [.transition(.pause), .transition(.complete), .transition(.abandon)]
        case .paused: [.transition(.resume), .transition(.complete), .transition(.abandon)]
        case .completed: [.readAgain, .didNotFinish]
        case .abandoned: [.startAgain]
        case .none, .unknown:
            store.hasPendingCompletionCorrection(for: bookID) ? [.didNotFinish] : []
        }
    }

    func label(for action: BookMenuAction) -> String {
        switch action {
        case .transition(let move): label(for: move)
        case .readAgain: copy.bookReadAgain
        case .didNotFinish: copy.bookDidNotFinish
        case .startAgain: copy.bookStartAgain
        }
    }

    func symbol(for action: BookMenuAction) -> String {
        switch action {
        case .transition(let move):
            switch move {
            case .complete: "checkmark"
            case .pause: "pause"
            case .resume: "play"
            case .abandon: "xmark"
            case .reset: "arrow.counterclockwise"
            }
        case .readAgain: "book.closed"
        case .didNotFinish: "arrow.counterclockwise"
        case .startAgain: "book.closed"
        }
    }

    func label(for move: ReadingTransition) -> String {
        switch move {
        case .complete: copy.bookFinishAction
        case .pause: copy.bookPause
        case .resume: copy.bookResume
        case .abandon: copy.bookAbandon
        case .reset: copy.bookRestart
        }
    }

    // MARK: Rating

    @ViewBuilder
    func ratingSection(_ entry: LibraryBook) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubSectionHeader(title: copy.bookRatingTitle)

            BookclubRatingStars(
                rating: entry.rating,
                onChange: isWorking ? nil : { value in
                    run(confirming: true) { try await store.setRating(value, for: bookID) }
                },
                accessibilityLabel: copy.bookRatingTitle
            )
        }
    }

    // MARK: Notes
}
