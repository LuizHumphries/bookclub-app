import SwiftUI

extension UserBookView {
    func progressPanel(_ entry: LibraryBook) -> some View {
        PersonalBookProgressCard(
            hasStarted: entry.hasStarted,
            currentPage: entry.currentPage,
            pageCount: entry.pageCount,
            updatePrompt: copy.bookUpdatePrompt,
            startPrompt: copy.bookStartPrompt,
            pageOfText: copy.homePageOf(entry.currentPage, entry.pageCount),
            isWorking: isWorking,
            onOpen: { isEditingPage = true }
        )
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

    /// One pick from the actions menu. "Did not finish" only asks for confirmation; the
    /// rest run now, and finishing is the one that celebrates.
    func performMenuAction(_ action: BookMenuAction) {
        if action == .didNotFinish {
            isConfirmingDidNotFinish = true
            return
        }
        run(confirming: action != .transition(.complete)) {
            switch action {
            case .transition(let move):
                let updated = try await store.transition(id: bookID, to: move)
                if move == .complete, updated?.isFinished == true {
                    isShowingFinishCelebration = true
                }
            case .readAgain, .startAgain:
                try await store.startReading(id: bookID)
            case .didNotFinish:
                break
            }
        }
    }

    func ratingSection(_ entry: LibraryBook) -> some View {
        PersonalBookRatingSection(
            title: copy.bookRatingTitle,
            rating: entry.rating,
            onChange: isWorking ? nil : { value in
                run(confirming: true) { try await store.setRating(value, for: bookID) }
            }
        )
    }
}
