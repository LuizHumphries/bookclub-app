import Foundation

/// Keep the confirmed text snapshot and server ID so a refresh cannot make an index
/// point at another annotation, including when two annotations have identical text.
struct BookNoteDeletion: Equatable {
    let index: Int
    let notes: [String]
    let annotationID: String?

    init(index: Int, notes: [String], annotationID: String? = nil) {
        self.index = index
        self.notes = notes
        self.annotationID = annotationID
    }

    func remainingNotes(in currentNotes: [String]) -> [String]? {
        guard currentNotes == notes, currentNotes.indices.contains(index) else { return nil }
        var remaining = currentNotes
        remaining.remove(at: index)
        return remaining
    }
}

enum BookNoteDeletionError: Error {
    case notesChanged
    case unavailable
    /// The reader already has a review for this book; they should edit it instead.
    case reviewAlreadyExists
}
