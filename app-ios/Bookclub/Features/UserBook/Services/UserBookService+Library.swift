import Foundation

extension UserBookService {
    /// Every book on the reader's shelf. Followed to the end of the pagination, because
    /// a library is a set the reader expects to be whole — capped so a runaway
    /// `hasNextPage` cannot spin forever.
    func listUserBooks(pageLimit: Int = 1_000) async throws -> [APIUserBook] {
        try await allPages(path: "v1/user-books", pageLimit: pageLimit)
    }

    /// Progress for every book that has been opened at least once. A book added and
    /// never started has no record here, which is exactly how "not started" is stored.
    func listReadingRecords(pageLimit: Int = 1_000) async throws -> [APIReadingRecord] {
        try await allPages(path: "v1/reading-records", pageLimit: pageLimit)
    }

    func userBook(id: String) async throws -> APIUserBook {
        try await client.get(
            path: "v1/user-books/\(id)",
            response: APIUserBook.self,
            authenticated: true
        ).value
    }

    func allPages<Item: Decodable & Sendable>(
        path: String,
        pageLimit: Int
    ) async throws -> [Item] {
        guard pageLimit > 0 else { throw APIPaginationError.invalidPageLimit }
        let maximumPages = min(pageLimit, 1_000)
        var collected: [Item] = []
        var page = 1

        while page <= maximumPages {
            let result: APIPage<Item> = try await client.get(
                path: path,
                query: [
                    URLQueryItem(name: "page", value: String(page)),
                    URLQueryItem(name: "limit", value: "100")
                ],
                response: APIPage<Item>.self,
                authenticated: true
            ).value

            guard result.page == page else {
                throw APIPaginationError.malformedPage(expected: page, received: result.page)
            }

            collected.append(contentsOf: result.items)
            guard result.hasNextPage else { break }
            guard !result.items.isEmpty else {
                throw APIPaginationError.nonProgressingPage
            }
            guard page < maximumPages else {
                throw APIPaginationError.safetyLimitExceeded
            }
            page += 1
        }

        return collected
    }

    // MARK: Writing

    /// The reader's own rating, 0…5. `nil` clears it.
    func updateRating(userBookId: String, rating: Double?, mutationID: String) async throws -> APIUserBook {
        try await client.patch(
            path: "v1/user-books/\(userBookId)",
            body: UpdateUserBookRequest(
                rating: .some(rating),
                clientMutationId: mutationID
            ),
            response: APIUserBook.self,
            authenticated: true
        ).value
    }

    /// The year a Want-to-read book is planned for. `nil` clears it.
    func updatePlannedYear(userBookId: String, year: Int?, mutationID: String) async throws -> APIUserBook {
        try await client.patch(
            path: "v1/user-books/\(userBookId)",
            body: UpdateUserBookRequest(
                plannedYear: .some(year),
                clientMutationId: mutationID
            ),
            response: APIUserBook.self,
            authenticated: true
        ).value
    }

    /// One page of the record's Progress Entries. The server owns the ordering.
    func progressHistory(
        recordID: String,
        order: ProgressHistorySort,
        page: Int,
        limit: Int = 20
    ) async throws -> APIProgressHistory {
        try await client.get(
            path: "v1/reading-records/\(recordID)",
            query: [
                URLQueryItem(name: "page", value: String(page)),
                URLQueryItem(name: "limit", value: String(limit)),
                URLQueryItem(name: "order", value: order.rawValue),
            ],
            response: APIProgressHistory.self,
            authenticated: true
        ).value
    }

    // MARK: PageReaction

    func removeFromLibrary(userBookId: String, mutationID: String) async throws {
        try await client.delete(
            path: "v1/user-books/\(userBookId)",
            body: MutationRequest(clientMutationId: mutationID),
            authenticated: true
        )
    }

    func deleteReadingRecord(recordID: String, mutationID: String) async throws {
        try await client.delete(
            path: "v1/reading-records/\(recordID)",
            body: MutationRequest(clientMutationId: mutationID),
            authenticated: true
        )
    }

    /// Confirms an imported Club completion. The caller retains the mutation ID so a
    /// transport retry is an exact replay of the same confirmation intent.
    func confirmImportedReadingRecord(recordID: String, mutationID: String) async throws -> APIReadingRecord {
        try await client.post(
            path: "v1/reading-records/\(recordID)/confirm-import",
            body: MutationRequest(clientMutationId: mutationID),
            response: APIReadingRecord.self,
            authenticated: true
        ).value
    }

    // MARK: Progress

    /// Opens a reading record: the reader has started the book. There is no page on this
    /// call — a new record starts at zero and moves with `setPage`.
    func startReading(userBookId: String, mutationID: String) async throws -> APIReadingRecord {
        try await client.post(
            path: "v1/user-books/\(userBookId)/reading-records",
            body: StartReadingRequest(clientMutationId: mutationID),
            response: APIReadingRecord.self,
            authenticated: true
        ).value
    }

    func setPage(
        recordId: String,
        page: Int,
        readAt: PartialDate? = nil,
        mutationID: String
    ) async throws -> APIReadingRecord {
        try await client.post(
            path: "v1/reading-records/\(recordId)/progress",
            body: ProgressRequest(page: page, readAt: readAt, clientMutationId: mutationID),
            response: APIReadingRecord.self,
            authenticated: true
        ).value
    }

    /// `complete`, `pause`, `resume`, `abandon` and `reset` paths are the whole state machine.
    /// The server rejects an illegal move with `INVALID_READING_RECORD_TRANSITION`, so the
    /// screen offers only the moves the current status allows.
    func transition(recordId: String, to transition: ReadingTransition, mutationID: String) async throws -> APIReadingRecord {
        try await client.post(
            path: "v1/reading-records/\(recordId)/\(transition.rawValue)",
            body: MutationRequest(clientMutationId: mutationID),
            response: APIReadingRecord.self,
            authenticated: true
        ).value
    }

    // Compatibility seams for callers that are not command owners (including older
    // fixtures). Production stores use the overloads above and retain their IDs.
    func updateRating(userBookId: String, rating: Double?) async throws -> APIUserBook {
        try await updateRating(userBookId: userBookId, rating: rating, mutationID: UUID().uuidString)
    }

    func removeFromLibrary(userBookId: String) async throws {
        try await removeFromLibrary(userBookId: userBookId, mutationID: UUID().uuidString)
    }

    func deleteReadingRecord(recordID: String) async throws {
        try await deleteReadingRecord(recordID: recordID, mutationID: UUID().uuidString)
    }

    func startReading(userBookId: String) async throws -> APIReadingRecord {
        try await startReading(userBookId: userBookId, mutationID: UUID().uuidString)
    }

    func setPage(recordId: String, page: Int) async throws -> APIReadingRecord {
        try await setPage(recordId: recordId, page: page, mutationID: UUID().uuidString)
    }

    func transition(recordId: String, to transitionValue: ReadingTransition) async throws -> APIReadingRecord {
        try await transition(recordId: recordId, to: transitionValue, mutationID: UUID().uuidString)
    }
}
