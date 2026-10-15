import Foundation

/// Every move the actions menu can offer. The host decides which apply to the current
/// status because the server rejects the rest.
enum BookMenuAction: Hashable {
    case transition(ReadingTransition)
    case readAgain
    case didNotFinish
    case startAgain
}

/// One menu row, already localized.
struct PersonalBookMenuItem: Identifiable {
    let action: BookMenuAction
    let label: String
    let symbol: String

    var id: BookMenuAction { action }
}

extension BookclubCopy {
    func label(for action: BookMenuAction) -> String {
        switch action {
        case .transition(let move): label(for: move)
        case .readAgain: bookReadAgain
        case .didNotFinish: bookDidNotFinish
        case .startAgain: bookStartAgain
        }
    }

    func label(for move: ReadingTransition) -> String {
        switch move {
        case .complete: bookFinishAction
        case .pause: bookPause
        case .resume: bookResume
        case .abandon: bookAbandon
        case .reset: bookRestart
        }
    }
}

extension BookMenuAction {
    var symbol: String {
        switch self {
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

    /// A completed record has two intentionally separate exits: a new pass that belongs
    /// in history, or correction of an accidental completion that does not.
    static func actions(for status: ReadingStatus?, hasPendingCompletionCorrection: Bool) -> [BookMenuAction] {
        switch status {
        case .reading: [.transition(.pause), .transition(.complete), .transition(.abandon)]
        case .paused: [.transition(.resume), .transition(.complete), .transition(.abandon)]
        case .completed: [.readAgain, .didNotFinish]
        case .abandoned: [.startAgain]
        case .none, .unknown: hasPendingCompletionCorrection ? [.didNotFinish] : []
        }
    }
}
