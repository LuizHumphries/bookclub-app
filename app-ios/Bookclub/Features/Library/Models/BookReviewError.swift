import Foundation

enum BookReviewError: Error {
    case notesChanged
    case unavailable
    /// The reader already has a review for this book; they should edit it instead.
    case reviewAlreadyExists
}
