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
    /// Bookclub readers' rating of this book, absent until someone has rated it.
    var communityRating: CommunityRating? = nil
    var isbn10: String? = nil
    var isbn13: String? = nil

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

/// A note is a short aside (200 characters, may be a bare reaction); a review is the reader's one
/// longer verdict on a book (2,000 characters, text required). The kind is fixed at creation.
/// Older payloads omit it and unknown values read as a note.
enum UserBookAnnotationKind: String, Decodable, Hashable, Sendable {
    case note
    case review

    static let noteLimit = 200
    static let reviewLimit = 2_000

    init(from decoder: any Decoder) throws {
        let raw = try decoder.singleValueContainer().decode(String.self)
        self = Self(rawValue: raw) ?? .note
    }

    var characterLimit: Int {
        switch self {
        case .note: Self.noteLimit
        case .review: Self.reviewLimit
        }
    }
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
    /// Whether the note also appears, anonymously, under "Notes from readers" on the
    /// book. Only meaningful for `all_clubs` and `club` notes; the server clears it when
    /// a note becomes private. Older payloads omit it, which reads as not shared.
    let sharedWithCommunity: Bool
    let kind: UserBookAnnotationKind

    var id: String { annotationId }

    init(
        annotationId: String,
        ownerUserBookId: String,
        readingRecordId: String?,
        text: String?,
        reaction: String?,
        visibility: String,
        clubBookIds: [String],
        page: Int?,
        totalPagesSnapshot: Int?,
        createdAt: String,
        updatedAt: String,
        sharedWithCommunity: Bool = false,
        kind: UserBookAnnotationKind = .note
    ) {
        self.annotationId = annotationId
        self.ownerUserBookId = ownerUserBookId
        self.readingRecordId = readingRecordId
        self.text = text
        self.reaction = reaction
        self.visibility = visibility
        self.clubBookIds = clubBookIds
        self.page = page
        self.totalPagesSnapshot = totalPagesSnapshot
        self.createdAt = createdAt
        self.updatedAt = updatedAt
        self.sharedWithCommunity = sharedWithCommunity
        self.kind = kind
    }

    private enum CodingKeys: String, CodingKey {
        case annotationId, ownerUserBookId, readingRecordId, text, reaction, visibility
        case clubBookIds, page, totalPagesSnapshot, createdAt, updatedAt, sharedWithCommunity, kind
    }

    init(from decoder: any Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        annotationId = try c.decode(String.self, forKey: .annotationId)
        ownerUserBookId = try c.decode(String.self, forKey: .ownerUserBookId)
        readingRecordId = try c.decodeIfPresent(String.self, forKey: .readingRecordId)
        text = try c.decodeIfPresent(String.self, forKey: .text)
        reaction = try c.decodeIfPresent(String.self, forKey: .reaction)
        visibility = try c.decode(String.self, forKey: .visibility)
        clubBookIds = try c.decode([String].self, forKey: .clubBookIds)
        page = try c.decodeIfPresent(Int.self, forKey: .page)
        totalPagesSnapshot = try c.decodeIfPresent(Int.self, forKey: .totalPagesSnapshot)
        createdAt = try c.decode(String.self, forKey: .createdAt)
        updatedAt = try c.decode(String.self, forKey: .updatedAt)
        sharedWithCommunity = try c.decodeIfPresent(Bool.self, forKey: .sharedWithCommunity) ?? false
        kind = try c.decodeIfPresent(UserBookAnnotationKind.self, forKey: .kind) ?? .note
    }

    /// The switch is only offered where the server accepts it: a note an audience of
    /// clubs can already see. A private note can never be shared with the community.
    var canShareWithCommunity: Bool {
        UserBookAnnotationVisibility.isSharable(UserBookAnnotationVisibility(rawValue: visibility))
    }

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
    /// Imported records carry their entry provenance so the personal book screen can
    /// distinguish a pending Club import from a reader-started pass.
    let entryMode: String
    let origin: String
    let status: ReadingStatus
    let currentPage: Int
    /// The page count as it was when the record was opened. A catalogue correction later
    /// must not move the finish line the reader has been counting towards.
    let totalPagesSnapshot: Int
    let startedAt: String?
    let pausedAt: String?
    let completedAt: String?
    let abandonedAt: String?
    let declaredCompletionDate: String?
    let confirmationPending: Bool
    let createdAt: String?
    let updatedAt: String
    let book: APIBook
    /// Only the progress response carries the activity-day verdict (API `activityDayReason`);
    /// every other record payload leaves it nil.
    let activityDayCounted: Bool?
    let activityDayReason: ActivityDayReason?

    private enum CodingKeys: String, CodingKey {
        case id, userBookId, entryMode, origin, status, currentPage, totalPagesSnapshot
        case startedAt, pausedAt, completedAt, abandonedAt, declaredCompletionDate
        case confirmationPending, createdAt, updatedAt, book
        case activityDayCounted, activityDayReason
    }

    init(
        id: String,
        userBookId: String,
        entryMode: String = "direct",
        origin: String = "direct",
        status: ReadingStatus,
        currentPage: Int,
        totalPagesSnapshot: Int,
        startedAt: String?,
        pausedAt: String? = nil,
        completedAt: String?,
        abandonedAt: String? = nil,
        declaredCompletionDate: String? = nil,
        confirmationPending: Bool = false,
        createdAt: String? = nil,
        updatedAt: String,
        book: APIBook,
        activityDayCounted: Bool? = nil,
        activityDayReason: ActivityDayReason? = nil
    ) {
        self.activityDayCounted = activityDayCounted
        self.activityDayReason = activityDayReason
        self.id = id
        self.userBookId = userBookId
        self.entryMode = entryMode
        self.origin = origin
        self.status = status
        self.currentPage = currentPage
        self.totalPagesSnapshot = totalPagesSnapshot
        self.startedAt = startedAt
        self.pausedAt = pausedAt
        self.completedAt = completedAt
        self.abandonedAt = abandonedAt
        self.declaredCompletionDate = declaredCompletionDate
        self.confirmationPending = confirmationPending
        self.createdAt = createdAt
        self.updatedAt = updatedAt
        self.book = book
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        id = try container.decode(String.self, forKey: .id)
        userBookId = try container.decode(String.self, forKey: .userBookId)
        entryMode = try container.decodeIfPresent(String.self, forKey: .entryMode) ?? "direct"
        origin = try container.decodeIfPresent(String.self, forKey: .origin) ?? "direct"
        status = try container.decode(ReadingStatus.self, forKey: .status)
        currentPage = try container.decode(Int.self, forKey: .currentPage)
        totalPagesSnapshot = try container.decode(Int.self, forKey: .totalPagesSnapshot)
        startedAt = try container.decodeIfPresent(String.self, forKey: .startedAt)
        pausedAt = try container.decodeIfPresent(String.self, forKey: .pausedAt)
        completedAt = try container.decodeIfPresent(String.self, forKey: .completedAt)
        abandonedAt = try container.decodeIfPresent(String.self, forKey: .abandonedAt)
        declaredCompletionDate = try container.decodeIfPresent(String.self, forKey: .declaredCompletionDate)
        confirmationPending = try container.decodeIfPresent(Bool.self, forKey: .confirmationPending) ?? false
        createdAt = try container.decodeIfPresent(String.self, forKey: .createdAt)
        updatedAt = try container.decode(String.self, forKey: .updatedAt)
        book = try container.decode(APIBook.self, forKey: .book)
        activityDayCounted = try container.decodeIfPresent(Bool.self, forKey: .activityDayCounted)
        activityDayReason = try container.decodeIfPresent(ActivityDayReason.self, forKey: .activityDayReason)
    }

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
    /// The server echoes the requested page size. Older list fixtures omitted it,
    /// so the client keeps this optional while still retaining the transport field.
    let limit: Int?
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

struct APIProgressEntry: Decodable, Identifiable, Hashable, Sendable {
    let id: String
    let page: Int
    let recordedAt: String
    let readAt: String?
    let readAtPrecision: String

    var readDate: PartialDate? {
        guard let readAt, let precision = DatePrecision(rawValue: readAtPrecision) else { return nil }
        return PartialDate(wire: readAt, precision: precision)
    }
}

/// The Progress Entries of a Reading Record. The record's own fields are not needed here.
struct APIProgressHistory: Decodable, Sendable {
    let progressEntries: [APIProgressEntry]
    let hasMoreProgress: Bool
}

// MARK: - Requests

private struct MutationRequest: Encodable {
    let clientMutationId: String
}

private struct CreateAnnotationRequest: Encodable {
    let kind: UserBookAnnotationKind
    let text: String?
    let reaction: String?
    let visibility: String
    let clubBookIds: [String]
    let page: Int?
    let readingRecordId: String?
    let sharedWithCommunity: Bool?
    let clientMutationId: String

    private enum CodingKeys: String, CodingKey {
        case kind, text, reaction, visibility, clubBookIds, page, readingRecordId, sharedWithCommunity, clientMutationId
    }

    func encode(to encoder: any Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encode(kind.rawValue, forKey: .kind)
        try container.encodeIfPresent(text, forKey: .text)
        try container.encodeIfPresent(reaction, forKey: .reaction)
        try container.encode(visibility, forKey: .visibility)
        try container.encode(clubBookIds, forKey: .clubBookIds)
        try container.encodeIfPresent(page, forKey: .page)
        try container.encodeIfPresent(readingRecordId, forKey: .readingRecordId)
        try container.encodeIfPresent(sharedWithCommunity, forKey: .sharedWithCommunity)
        try container.encode(clientMutationId, forKey: .clientMutationId)
    }
}

/// A PATCH field has three meanings in the annotation contract. `omit` leaves the
/// server value untouched, `null` clears it, and `value` replaces it. Keeping this
/// distinction in the typed service prevents reaction management from smuggling a
/// sentinel string (or accidentally clearing commentary while changing audience).
enum AnnotationPatch<Value: Encodable>: Encodable {
    case omit
    case null
    case value(Value)

    func encode(to encoder: any Encoder) throws {
        switch self {
        case .omit:
            // The enclosing request owns the keyed container and intentionally does
            // not call this case. Encoding it directly is a programmer error.
            var container = encoder.singleValueContainer()
            try container.encodeNil()
        case .null:
            var container = encoder.singleValueContainer()
            try container.encodeNil()
        case let .value(value):
            try value.encode(to: encoder)
        }
    }
}

private struct UpdateAnnotationRequest: Encodable {
    let text: AnnotationPatch<String>
    let reaction: AnnotationPatch<String>
    let visibility: String?
    let clubBookIds: [String]?
    let sharedWithCommunity: Bool?
    let clientMutationId: String

    private enum CodingKeys: String, CodingKey {
        case text, reaction, visibility, clubBookIds, sharedWithCommunity, clientMutationId
    }

    func encode(to encoder: any Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encode(clientMutationId, forKey: .clientMutationId)
        switch text {
        case .omit: break
        case .null: try container.encodeNil(forKey: .text)
        case let .value(value): try container.encode(value, forKey: .text)
        }
        switch reaction {
        case .omit: break
        case .null: try container.encodeNil(forKey: .reaction)
        case let .value(value): try container.encode(value, forKey: .reaction)
        }
        try container.encodeIfPresent(visibility, forKey: .visibility)
        try container.encodeIfPresent(clubBookIds, forKey: .clubBookIds)
        try container.encodeIfPresent(sharedWithCommunity, forKey: .sharedWithCommunity)
    }
}

struct ProgressRequest: Encodable {
    let page: Int
    let readAt: String?
    let readAtPrecision: String?
    let clientMutationId: String

    init(page: Int, readAt: PartialDate?, clientMutationId: String) {
        self.page = page
        self.readAt = readAt?.wireValue
        self.readAtPrecision = readAt?.precision.rawValue
        self.clientMutationId = clientMutationId
    }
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

// MARK: PageReaction transport

/// PageReaction is separate from the legacy annotation projection. Its content is a tagged
/// union so a free text/emoji/media value can never be silently coerced into an old mood.
enum PageReactionVisibility: String, Codable, Hashable, Sendable {
    case allClubs = "all_clubs"
    case `private`
    case club
}

enum PageReactionContent: Codable, Hashable, Sendable {
    case text(String)
    case emoji(String)
    case image(dataURL: String, altText: String, caption: String?)
    case gif(dataURL: String, altText: String, caption: String?)

    private enum CodingKeys: String, CodingKey {
        case kind, text, emoji, dataUrl, mediaUrl, mimeType, byteSize, altText
    }

    init(from decoder: any Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        switch try container.decode(String.self, forKey: .kind) {
        case "text": self = .text(try container.decode(String.self, forKey: .text))
        case "emoji": self = .emoji(try container.decode(String.self, forKey: .emoji))
        case "image":
            self = .image(
                // Requests use dataUrl; responses deliberately return a protected
                // mediaUrl. Decode both into the same presentation value so a
                // response can never be mistaken for an upload payload.
                dataURL: try container.decodeIfPresent(String.self, forKey: .mediaUrl)
                    ?? (try container.decodeIfPresent(String.self, forKey: .dataUrl)) ?? "",
                altText: try container.decode(String.self, forKey: .altText),
                caption: try container.decodeIfPresent(String.self, forKey: .text)
            )
        case "gif":
            self = .gif(
                dataURL: try container.decodeIfPresent(String.self, forKey: .mediaUrl)
                    ?? (try container.decodeIfPresent(String.self, forKey: .dataUrl)) ?? "",
                altText: try container.decode(String.self, forKey: .altText),
                caption: try container.decodeIfPresent(String.self, forKey: .text)
            )
        default:
            throw DecodingError.dataCorruptedError(
                forKey: .kind,
                in: container,
                debugDescription: "Unknown PageReaction content kind"
            )
        }
    }

    func encode(to encoder: any Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        switch self {
        case let .text(value):
            try container.encode("text", forKey: .kind)
            try container.encode(value, forKey: .text)
        case let .emoji(value):
            try container.encode("emoji", forKey: .kind)
            try container.encode(value, forKey: .emoji)
        case let .image(dataURL, altText, caption):
            try encodeMedia(kind: "image", dataURL: dataURL, altText: altText, caption: caption, into: &container)
        case let .gif(dataURL, altText, caption):
            try encodeMedia(kind: "gif", dataURL: dataURL, altText: altText, caption: caption, into: &container)
        }
    }

    private func encodeMedia(
        kind: String,
        dataURL: String,
        altText: String,
        caption: String?,
        into container: inout KeyedEncodingContainer<CodingKeys>
    ) throws {
        try container.encode(kind, forKey: .kind)
        try container.encode(dataURL, forKey: .dataUrl)
        try container.encode(altText, forKey: .altText)
        try container.encodeIfPresent(caption, forKey: .text)
    }

    var caption: String? {
        switch self {
        case .image(_, _, let value), .gif(_, _, let value): value
        default: nil
        }
    }
}

struct APIPageReaction: Decodable, Hashable, Sendable, Identifiable {
    let reactionId: String
    let ownerUserBookId: String?
    let bookPage: Int
    let bookPageEnd: Int?
    let content: PageReactionContent?
    let visibility: PageReactionVisibility
    let clubBookIds: [String]
    let author: APIPageReactionAuthor?
    let createdAt: String
    let updatedAt: String
    let contentRestricted: Bool
    let profileRestricted: Bool

    var id: String { reactionId }
    var isRange: Bool { bookPageEnd != nil && bookPageEnd != bookPage }

    private enum CodingKeys: String, CodingKey {
        case reactionId, ownerUserBookId, bookPage, bookPageEnd, content, visibility, clubBookIds
        case author, createdAt, updatedAt, contentRestricted, profileRestricted
    }

    init(from decoder: any Decoder) throws {
        let values = try decoder.container(keyedBy: CodingKeys.self)
        reactionId = try values.decode(String.self, forKey: .reactionId)
        ownerUserBookId = try values.decodeIfPresent(String.self, forKey: .ownerUserBookId)
        bookPage = try values.decode(Int.self, forKey: .bookPage)
        bookPageEnd = try values.decodeIfPresent(Int.self, forKey: .bookPageEnd)
        content = try values.decodeIfPresent(PageReactionContent.self, forKey: .content)
        visibility = try values.decode(PageReactionVisibility.self, forKey: .visibility)
        clubBookIds = try values.decodeIfPresent([String].self, forKey: .clubBookIds) ?? []
        author = try values.decodeIfPresent(APIPageReactionAuthor.self, forKey: .author)
        createdAt = try values.decode(String.self, forKey: .createdAt)
        updatedAt = try values.decode(String.self, forKey: .updatedAt)
        contentRestricted = try values.decodeIfPresent(Bool.self, forKey: .contentRestricted) ?? false
        profileRestricted = try values.decodeIfPresent(Bool.self, forKey: .profileRestricted) ?? false
    }
}

struct APIPageReactionAuthor: Decodable, Hashable, Sendable {
    let membershipId: String
    let profile: APIPageReactionProfile?
}

struct APIPageReactionProfile: Decodable, Hashable, Sendable {
    let userId: String
    let displayName: String
    let image: String?
}

struct CreatePageReactionRequest: Encodable {
    let content: PageReactionContent
    let bookPageEnd: Int?
    let visibility: PageReactionVisibility
    let clubBookIds: [String]
    let clientMutationId: String
}

struct UpdatePageReactionRequest: Encodable {
    let content: PageReactionContent?
    let visibility: PageReactionVisibility?
    let clubBookIds: [String]?
    let clientMutationId: String
}

struct PageReactionDeleteRequest: Encodable { let clientMutationId: String }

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

    // MARK: Progress history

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

    func listUserBookReactions(userBookId: String, pageLimit: Int = 1_000) async throws -> [APIPageReaction] {
        try await allPageReactions(path: "v1/user-books/\(userBookId)/reactions", pageLimit: pageLimit)
    }

    func listUserBookPageReactions(userBookId: String, page: Int, pageLimit: Int = 100) async throws -> [APIPageReaction] {
        guard page > 0 else { throw UserBookAnnotationServiceError.invalidContent }
        return try await allPageReactions(
            path: "v1/user-books/\(userBookId)/pages/\(page)/reactions",
            pageLimit: pageLimit
        )
    }

    private func allPageReactions(
        path: String,
        pageLimit: Int
    ) async throws -> [APIPageReaction] {
        guard pageLimit > 0 else { throw APIPaginationError.invalidPageLimit }
        let maximumPages = min(pageLimit, 1_000)
        var page = 1
        var collected: [APIPageReaction] = []
        var seenIDs = Set<String>()
        while page <= maximumPages {
            let pageResponse = try await client.get(
                path: path,
                query: [
                    URLQueryItem(name: "page", value: String(page)),
                    URLQueryItem(name: "limit", value: "100")
                ],
                response: APIPage<APIPageReaction>.self,
                authenticated: true
            )
            guard pageResponse.response.statusCode == 200 else {
                throw APIClientError.invalidResponse
            }
            let response = pageResponse.value
            guard response.page == page else {
                throw APIPaginationError.malformedPage(expected: page, received: response.page)
            }
            let ids = response.items.map(\.reactionId)
            guard ids.allSatisfy({ !$0.isEmpty }),
                  Set(ids).count == ids.count,
                  ids.allSatisfy({ seenIDs.insert($0).inserted }) else {
                throw APIPaginationError.nonProgressingPage
            }
            collected.append(contentsOf: response.items)
            guard response.hasNextPage else { return collected }
            guard !response.items.isEmpty else { throw APIPaginationError.nonProgressingPage }
            guard page < maximumPages else { throw APIPaginationError.safetyLimitExceeded }
            page += 1
        }
        throw APIPaginationError.safetyLimitExceeded
    }

    func createUserBookPageReaction(
        userBookId: String,
        page: Int,
        pageEnd: Int? = nil,
        content: PageReactionContent,
        visibility: PageReactionVisibility,
        clubBookIDs: [String] = [],
        mutationID: String
    ) async throws -> APIPageReaction {
        try validatePageReactionInput(
            page: page,
            pageEnd: pageEnd,
            content: content,
            visibility: visibility,
            clubBookIDs: clubBookIDs
        )
        let response = try await client.post(
            path: "v1/user-books/\(userBookId)/pages/\(page)/reactions",
            body: CreatePageReactionRequest(
                content: content,
                bookPageEnd: pageEnd,
                visibility: visibility,
                clubBookIds: clubBookIDs,
                clientMutationId: mutationID
            ),
            response: APIPageReaction.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 || response.response.statusCode == 201 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    func updateUserBookPageReaction(
        userBookId: String,
        page: Int,
        reactionID: String,
        content: PageReactionContent? = nil,
        visibility: PageReactionVisibility? = nil,
        clubBookIDs: [String]? = nil,
        mutationID: String
    ) async throws -> APIPageReaction {
        guard page > 0 else { throw UserBookAnnotationServiceError.invalidContent }
        guard content != nil || visibility != nil || clubBookIDs != nil else {
            throw UserBookAnnotationServiceError.invalidContent
        }
        try validatePageReactionPatch(
            content: content,
            visibility: visibility,
            clubBookIDs: clubBookIDs
        )
        let response = try await client.patch(
            path: "v1/user-books/\(userBookId)/pages/\(page)/reactions/\(reactionID)",
            body: UpdatePageReactionRequest(
                content: content,
                visibility: visibility,
                clubBookIds: clubBookIDs,
                clientMutationId: mutationID
            ),
            response: APIPageReaction.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else { throw APIClientError.invalidResponse }
        return response.value
    }

    func deleteUserBookPageReaction(userBookId: String, page: Int, reactionID: String, mutationID: String) async throws {
        guard page > 0 else { throw UserBookAnnotationServiceError.invalidContent }
        let response = try await client.delete(
            path: "v1/user-books/\(userBookId)/pages/\(page)/reactions/\(reactionID)",
            body: PageReactionDeleteRequest(clientMutationId: mutationID),
            authenticated: true
        )
        guard response.statusCode == 204 else { throw APIClientError.invalidResponse }
    }

    func getUserBookPageReactionMedia(userBookId: String, page: Int, reactionID: String) async throws -> APIResponse<Data> {
        guard page > 0 else { throw UserBookAnnotationServiceError.invalidContent }
        return try await client.getData(
            path: "v1/user-books/\(userBookId)/pages/\(page)/reactions/\(reactionID)/media",
            authenticated: true
        )
    }

    /// Creates a text annotation. New notes are visible in every currently
    /// eligible Club for this book unless the caller chooses another audience.
    func createAnnotation(
        userBookId: String,
        kind: UserBookAnnotationKind = .note,
        text: String? = nil,
        reaction: String? = nil,
        mutationID: String,
        audience: UserBookAnnotationAudience = .allClubs,
        page: Int? = nil,
        readingRecordID: String? = nil,
        sharedWithCommunity: Bool? = nil
    ) async throws -> APIUserBookAnnotation {
        guard audience.isValid else {
            throw UserBookAnnotationServiceError.invalidAudience
        }
        let trimmedText = text?.trimmingCharacters(in: .whitespacesAndNewlines)
        guard trimmedText?.isEmpty == false || (kind == .note && reaction != nil) else {
            throw UserBookAnnotationServiceError.invalidContent
        }
        guard (trimmedText?.unicodeScalars.count ?? 0) <= kind.characterLimit else {
            throw UserBookAnnotationServiceError.invalidContent
        }
        // Mirrors the server rule so a private note never even asks to be shared.
        if sharedWithCommunity == true, audience.visibility == .private {
            throw UserBookAnnotationServiceError.invalidAudience
        }
        return try await client.post(
            path: "v1/user-books/\(userBookId)/annotations",
            body: CreateAnnotationRequest(
                kind: kind,
                text: trimmedText,
                reaction: reaction,
                visibility: audience.visibility.rawValue,
                clubBookIds: audience.clubBookIDs,
                page: page,
                readingRecordId: readingRecordID,
                sharedWithCommunity: sharedWithCommunity,
                clientMutationId: mutationID
            ),
            response: APIUserBookAnnotation.self,
            authenticated: true
        ).value
    }

    func createReaction(
        userBookId: String,
        reaction: String,
        page: Int? = nil,
        readingRecordID: String? = nil,
        commentary: String? = nil,
        audience: UserBookAnnotationAudience = .private,
        mutationID: String
    ) async throws -> APIUserBookAnnotation {
        try await createAnnotation(
            userBookId: userBookId,
            text: commentary,
            reaction: reaction,
            mutationID: mutationID,
            audience: audience,
            page: page,
            readingRecordID: readingRecordID
        )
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
        try await updateAnnotation(
            userBookId: userBookId,
            annotationID: annotationID,
            text: .value(text),
            reaction: .omit,
            mutationID: mutationID,
            audience: audience
        )
    }

    /// PATCHes only the fields the caller owns. In particular, reaction-only changes
    /// leave text omitted, while removing a reaction sends an explicit JSON null.
    func updateAnnotation(
        userBookId: String,
        annotationID: String,
        text: AnnotationPatch<String> = .omit,
        reaction: AnnotationPatch<String> = .omit,
        mutationID: String,
        audience: UserBookAnnotationAudience? = nil,
        sharedWithCommunity: Bool? = nil
    ) async throws -> APIUserBookAnnotation {
        if let audience, !audience.isValid {
            throw UserBookAnnotationServiceError.invalidAudience
        }
        if sharedWithCommunity == true, audience?.visibility == .private {
            throw UserBookAnnotationServiceError.invalidAudience
        }
        return try await client.patch(
            path: "v1/user-books/\(userBookId)/annotations/\(annotationID)",
            body: UpdateAnnotationRequest(
                text: text,
                reaction: reaction,
                visibility: audience?.visibility.rawValue,
                clubBookIds: audience?.clubBookIDs,
                sharedWithCommunity: sharedWithCommunity,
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
