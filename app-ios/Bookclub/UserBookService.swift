import Foundation

// MARK: - Transport
//
// The API keeps a book, the reader's copy of it, and the reader's progress through it in
// three separate places:
//
//   Book           the catalogue entry — title, cover, page count. Shared by everyone.
//   UserBook       the reader's copy. Holds the rating and annotation projection, and nothing else.
//   ReadingRecord  one pass through the book. Holds the status and the current page.
//
// Nothing here flattens them; that is the store's job. What matters is which one a given
// mutation belongs to: a rating is a PATCH on the UserBook, a page is a POST on the
// ReadingRecord, and confusing the two is the easiest mistake to make in this file.

/// A catalogue book. The same shape arrives inside a `UserBook` and inside a
/// `ReadingRecord`, so it is decoded once.
struct APIBook: Decodable, Hashable, Sendable {
    let id: String
    let source: String
    let externalId: String?
    let title: String
    let subtitle: String?
    let description: String?
    let authors: [String]
    let pageCount: Int
    let publisher: String
    let publishedDate: String?
    let mainCategory: String?
    let categories: [String]
    let coverImageUrl: String?
    let language: String?
    let averageRating: BookSearchItem.Rating?
    let ratingsCount: Int?

    var authorLine: String {
        authors.isEmpty ? publisher : authors.joined(separator: ", ")
    }

    /// Google serves some rows over http, which App Transport Security drops. Same
    /// upgrade the search rows do — without it a book loses its art on the way in.
    var coverURL: URL? {
        guard let coverImageUrl, !coverImageUrl.isEmpty else { return nil }
        if coverImageUrl.hasPrefix("http://") {
            return URL(string: "https://" + coverImageUrl.dropFirst("http://".count))
        }
        return URL(string: coverImageUrl)
    }

    /// The year alone. `publishedDate` arrives as `2019`, `2019-04` or `2019-04-23`
    /// depending on what Google knows, and no screen here shows more than the year.
    var publishedYear: String? {
        guard let publishedDate, publishedDate.count >= 4 else { return nil }
        return String(publishedDate.prefix(4))
    }
}

struct APIUserBook: Decodable, Hashable, Sendable, Identifiable {
    let id: String
    let origin: String
    let rating: Double?
    /// List summaries omit notes. Only detail and mutation responses can establish
    /// an empty list; missing notes must never authorize replacing the saved array.
    var notes: [String]?
    /// Compatibility projection for older local fixtures. The wire API no longer
    /// includes this field; annotations are loaded through their dedicated endpoint.
    var annotations: [APIUserBookAnnotation]? = nil
    let createdAt: String
    let updatedAt: String
    let book: APIBook
}

/// An audience-scoped annotation attached to a UserBook. The API deliberately keeps
/// these separate from the UserBook response so each note has a stable identity and
/// can be changed or deleted without replacing a whole array.
struct APIUserBookAnnotation: Decodable, Hashable, Sendable, Identifiable {
    let annotationId: String
    let ownerUserBookId: String
    let readingRecordId: String?
    let text: String?
    let reaction: String?
    let visibility: String
    let clubBookIds: [String]
    let page: Int?
    let totalPagesSnapshot: Int?
    let createdAt: String
    let updatedAt: String

    var id: String { annotationId }

    var audience: UserBookAnnotationAudience {
        UserBookAnnotationAudience(
            visibility: UserBookAnnotationVisibility(rawValue: visibility),
            clubBookIDs: clubBookIds
        )
    }
}

/// The audience is an explicit part of an annotation mutation. `all_clubs` is
/// intentionally represented without IDs: the server resolves every eligible
/// ClubBook for this edition at read time, so joining a new Club is enough to
/// make an existing note visible there.
enum UserBookAnnotationVisibility: Hashable, Sendable {
    case allClubs
    case `private`
    case club
    case unknown(String)

    init(rawValue: String) {
        switch rawValue {
        case "all_clubs": self = .allClubs
        case "private": self = .private
        case "club": self = .club
        default: self = .unknown(rawValue)
        }
    }

    var rawValue: String {
        switch self {
        case .allClubs: "all_clubs"
        case .private: "private"
        case .club: "club"
        case let .unknown(value): value
        }
    }
}

/// The notes-section policy is presentation state, not a server audience.
///
/// `perClub` deliberately carries no ClubBook IDs. Those IDs belong only to an
/// annotation's explicit `club` audience and are selected in the per-note editor.
enum UserBookNotePrivacyMode: Hashable, Sendable {
    case allClubs
    case allPrivate
    case perClub

    /// The safe audience to use when creating a new annotation under this policy.
    /// Per-club notes must not accidentally become visible to every Club before a
    /// reader has chosen explicit ClubBook targets.
    var defaultNewNoteAudience: UserBookAnnotationAudience {
        switch self {
        case .allClubs: .allClubs
        case .allPrivate, .perClub: .private
        }
    }
}

struct UserBookAnnotationAudience: Hashable, Sendable {
    let visibility: UserBookAnnotationVisibility
    let clubBookIDs: [String]

    init(
        visibility: UserBookAnnotationVisibility,
        clubBookIDs: [String] = []
    ) {
        self.visibility = visibility
        self.clubBookIDs = Array(Set(clubBookIDs)).sorted()
    }

    static let allClubs = UserBookAnnotationAudience(visibility: .allClubs)
    static let `private` = UserBookAnnotationAudience(visibility: .private)

    static func selectedClubs(_ clubBookIDs: [String]) -> UserBookAnnotationAudience {
        UserBookAnnotationAudience(visibility: .club, clubBookIDs: clubBookIDs)
    }

    /// Starts the per-club audience editor without changing the current
    /// annotation value until the editor is applied. Existing per-club IDs are preserved;
    /// other audiences intentionally start with no Club targets selected.
    static func perClubDraft(from audience: UserBookAnnotationAudience) -> UserBookAnnotationAudience {
        switch audience.visibility {
        case .club: audience
        case .allClubs, .private, .unknown: .selectedClubs([])
        }
    }

    var isValid: Bool {
        switch visibility {
        case .allClubs, .private: clubBookIDs.isEmpty
        case .club: !clubBookIDs.isEmpty
        case .unknown: false
        }
    }

    var mutationKey: String {
        "\(visibility.rawValue):\(clubBookIDs.sorted().joined(separator: ","))"
    }
}

/// Where the reader is in one pass through a book.
enum ReadingStatus: String, Hashable, Sendable {
    case reading
    case paused
    case completed
    case abandoned
    /// A status this build does not know. The server may grow one; a shelf that fails to
    /// decode because of it would be a worse outcome than a row with no badge.
    case unknown
}

extension ReadingStatus: Decodable {
    init(from decoder: any Decoder) throws {
        let raw = try decoder.singleValueContainer().decode(String.self)
        self = ReadingStatus(rawValue: raw) ?? .unknown
    }
}

struct APIReadingRecord: Decodable, Hashable, Sendable, Identifiable {
    let id: String
    let userBookId: String
    let status: ReadingStatus
    let currentPage: Int
    /// The page count as it was when the record was opened. A catalogue correction later
    /// must not move the finish line the reader has been counting towards.
    let totalPagesSnapshot: Int
    let startedAt: String?
    let completedAt: String?
    let updatedAt: String
    let book: APIBook

    /// The page count to measure against: the snapshot, unless it is missing.
    var pageCount: Int {
        totalPagesSnapshot > 0 ? totalPagesSnapshot : book.pageCount
    }

    /// Elapsed calendar time for a completed pass. The API exposes the two timestamps but
    /// does not persist a separate duration field.
    var elapsedDuration: TimeInterval? {
        guard status == .completed,
              let started = APITimestamp.parse(startedAt),
              let completed = APITimestamp.parse(completedAt) else {
            return nil
        }
        return max(0, completed.timeIntervalSince(started))
    }
}

struct APIPage<Item: Decodable & Sendable>: Decodable, Sendable {
    let items: [Item]
    let page: Int
    let hasNextPage: Bool
}

enum APIPaginationError: Error, Equatable {
    case invalidPageLimit
    case malformedPage(expected: Int, received: Int)
    case nonProgressingPage
    case safetyLimitExceeded
}

/// The API sends timestamps with or without fractional seconds. One formatter handles
/// only one of those, so both are kept.
enum APITimestamp {
    /// Formatters are read-only after this closure and `ISO8601DateFormatter` parses on
    /// the calling thread, so sharing one is safe — the compiler cannot see that.
    nonisolated(unsafe) private static let withFraction: ISO8601DateFormatter = {
        let formatter = ISO8601DateFormatter()
        formatter.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
        return formatter
    }()

    nonisolated(unsafe) private static let plain = ISO8601DateFormatter()

    static func parse(_ text: String?) -> Date? {
        guard let text else { return nil }
        return withFraction.date(from: text) ?? plain.date(from: text)
    }
}

// MARK: - Requests

private struct MutationRequest: Encodable {
    let clientMutationId: String
}

private struct CreateAnnotationRequest: Encodable {
    let text: String
    let visibility: String
    let clubBookIds: [String]
    let clientMutationId: String
}

private struct UpdateAnnotationRequest: Encodable {
    let text: String?
    let visibility: String?
    let clubBookIds: [String]?
    let clientMutationId: String
}

private struct ProgressRequest: Encodable {
    let page: Int
    let clientMutationId: String
}

/// Both fields are optional on the wire, and omitting one leaves it alone. Sending
/// `rating: nil` explicitly is how a reader takes a rating back off, so the encoder has
/// to tell "absent" and "null" apart — which `encodeIfPresent` cannot.
private struct UpdateUserBookRequest: Encodable {
    let rating: Double??
    let notes: [String]?
    let clientMutationId: String

    private enum CodingKeys: String, CodingKey {
        case rating, notes, clientMutationId
    }

    func encode(to encoder: any Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encode(clientMutationId, forKey: .clientMutationId)
        try container.encodeIfPresent(notes, forKey: .notes)
        if let rating {
            try container.encode(rating, forKey: .rating)
        }
    }
}

private struct StartReadingRequest: Encodable {
    /// `live` means the reader is starting the book now. `historical` is for a book they
    /// finished before the app existed, which nothing here offers yet.
    let entryMode = "live"
    let clientMutationId: String
}

// MARK: - Service

/// The reader's own books and their progress. Every call is bearer-only.
///
/// Mutation identifiers are supplied by the owning command. A transport retry of one
/// logical command therefore replays the exact payload and identifier instead of
/// silently becoming a second command.
@MainActor
final class UserBookService {
    private let client: APIClient

    init(client: APIClient) {
        self.client = client
    }

    // MARK: Reading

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

    private func allPages<Item: Decodable & Sendable>(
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
                notes: nil,
                clientMutationId: mutationID
            ),
            response: APIUserBook.self,
            authenticated: true
        ).value
    }

    func listAnnotations(userBookId: String, pageLimit: Int = 1_000) async throws -> [APIUserBookAnnotation] {
        try await allPages(
            path: "v1/user-books/\(userBookId)/annotations",
            pageLimit: pageLimit
        )
    }

    /// Creates a text annotation. New notes are visible in every currently
    /// eligible Club for this book unless the caller chooses another audience.
    func createAnnotation(
        userBookId: String,
        text: String,
        mutationID: String,
        audience: UserBookAnnotationAudience = .allClubs
    ) async throws -> APIUserBookAnnotation {
        guard audience.isValid else { throw UserBookAnnotationServiceError.invalidAudience }
        return try await client.post(
            path: "v1/user-books/\(userBookId)/annotations",
            body: CreateAnnotationRequest(
                text: text,
                visibility: audience.visibility.rawValue,
                clubBookIds: audience.clubBookIDs,
                clientMutationId: mutationID
            ),
            response: APIUserBookAnnotation.self,
            authenticated: true
        ).value
    }

    /// Compatibility seam for callers that intentionally create a private note.
    func createPrivateAnnotation(
        userBookId: String,
        text: String,
        mutationID: String
    ) async throws -> APIUserBookAnnotation {
        try await createAnnotation(
            userBookId: userBookId,
            text: text,
            mutationID: mutationID,
            audience: .private
        )
    }

    func updateAnnotation(
        userBookId: String,
        annotationID: String,
        text: String,
        mutationID: String,
        audience: UserBookAnnotationAudience? = nil
    ) async throws -> APIUserBookAnnotation {
        if let audience, !audience.isValid {
            throw UserBookAnnotationServiceError.invalidAudience
        }
        return try await client.patch(
            path: "v1/user-books/\(userBookId)/annotations/\(annotationID)",
            body: UpdateAnnotationRequest(
                text: text,
                visibility: audience?.visibility.rawValue,
                clubBookIds: audience?.clubBookIDs,
                clientMutationId: mutationID
            ),
            response: APIUserBookAnnotation.self,
            authenticated: true
        ).value
    }

    func deleteAnnotation(userBookId: String, annotationID: String, mutationID: String) async throws {
        try await client.delete(
            path: "v1/user-books/\(userBookId)/annotations/\(annotationID)",
            body: MutationRequest(clientMutationId: mutationID),
            authenticated: true
        )
    }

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

    func setPage(recordId: String, page: Int, mutationID: String) async throws -> APIReadingRecord {
        try await client.post(
            path: "v1/reading-records/\(recordId)/progress",
            body: ProgressRequest(page: page, clientMutationId: mutationID),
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

enum UserBookAnnotationServiceError: Error, Equatable {
    case invalidAudience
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
