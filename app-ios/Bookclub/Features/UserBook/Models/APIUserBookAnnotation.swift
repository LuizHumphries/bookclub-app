import Foundation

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
