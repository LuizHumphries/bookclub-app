import Foundation

/// The reader's own books and their progress. Every call is bearer-only.
///
/// Mutation identifiers are supplied by the owning command. A transport retry of one
/// logical command therefore replays the exact payload and identifier instead of
/// silently becoming a second command.
@MainActor
final class UserBookService {
    let client: APIClient
    private let prepareReadingTimeZone: @MainActor () async throws -> Void

    init(
        client: APIClient,
        prepareReadingTimeZone: @escaping @MainActor () async throws -> Void = {}
    ) {
        self.client = client
        self.prepareReadingTimeZone = prepareReadingTimeZone
    }

    func prepareForReadingProgress() async throws {
        try await prepareReadingTimeZone()
    }

    // MARK: Reading

}
