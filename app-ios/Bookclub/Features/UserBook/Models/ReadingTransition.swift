import Foundation

enum UserBookAnnotationServiceError: Error, Equatable {
    case invalidAudience
    case invalidContent
}

enum ReadingTransition: String, Hashable, Sendable {
    case complete
    case pause
    case resume
    case abandon
    /// Replaces an active record with a fresh page-zero record. Completed and abandoned
    /// records are final; rereading either one uses the create-reading-record endpoint.
    case reset
}
