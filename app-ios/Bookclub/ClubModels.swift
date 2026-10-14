import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit


enum ClubState: String, Hashable, Sendable {
    case open
    case closed
    case unknown

    /// Unknown is intentionally read-only. A new server state can stay browsable
    /// without silently making every existing mutation control writable.
    var isReadOnly: Bool {
        self != .open
    }
}

/// Club permissions stay in one place so a role can never accidentally gain access
/// to the shared reading history just because a section was moved in the layout.
enum ClubAccess {
    static func canManage(role: String?) -> Bool {
        role == "owner" || role == "admin"
    }

    /// Invitation history has its own capability instead of inheriting the toolbar's
    /// broad role check. A missing viewer projection and any non-active membership fail
    /// closed; the server remains authoritative if access changes while the screen is open.
    static func canManageInvitations(club: APIClub?) -> Bool {
        guard let club,
              let membership = club.viewerMembership,
              membership.state == "active" else {
            return false
        }
        return canManage(role: membership.role)
    }

    static func canViewReadingHistory(role: String?) -> Bool {
        canManage(role: role)
    }

    /// Invitation issuance is an authorization capability, not a capacity
    /// forecast. The pinned contract exposes no invitation-specific
    /// `ClubAction` (its club actions are edit, delete, close, and reopen), so
    /// there is no action value to invent or gate on here. Capacity is checked
    /// by the server when the invitation is accepted because invitations do not
    /// reserve a membership seat.
    static func canIssueInvitation(club: APIClub?) -> Bool {
        guard let club,
              club.state == .open,
              let viewerMembership = club.viewerMembership,
              viewerMembership.state == "active",
              canManage(role: viewerMembership.role) else {
            return false
        }

        return true
    }
}

enum ClubServiceError: Error {
    case emptyInvitationToken
    case unavailable
    case withdrawalTargetUnavailable
    case withdrawalResponseMismatch
    case clubBookResponseMismatch
    case malformedAnnotationsPage(expected: Int, received: Int)
    case nonProgressingAnnotationsPage
    case annotationPaginationLimitExceeded
}

extension ClubState: Decodable {
    init(from decoder: any Decoder) throws {
        let raw = try decoder.singleValueContainer().decode(String.self)
        self = ClubState(rawValue: raw) ?? .unknown
    }
}

struct APIClubUser: Decodable, Hashable, Sendable {
    let id: String
    let name: String?
    let image: String?
    /// The server may omit this for older projections. A restricted profile keeps
    /// its roster identity while shared content is withheld.
    let isRestricted: Bool

    init(id: String, name: String?, image: String?, isRestricted: Bool = false) {
        self.id = id
        self.name = isRestricted ? nil : name
        self.image = isRestricted ? nil : image
        self.isRestricted = isRestricted
    }

    private enum CodingKeys: String, CodingKey { case id, name, image, isRestricted }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        id = try container.decode(String.self, forKey: .id)
        let decodedName = try container.decodeIfPresent(String.self, forKey: .name)
        let decodedImage = try container.decodeIfPresent(String.self, forKey: .image)
        let restricted = try container.decodeIfPresent(Bool.self, forKey: .isRestricted) ?? false
        // A masking response must retire the old public identity from every fresh
        // projection. Views can then use localized placeholders without accidentally
        // retaining a name or image that the server just withheld.
        name = restricted ? nil : decodedName
        image = restricted ? nil : decodedImage
        isRestricted = restricted
    }
}

struct APIClubMembership: Decodable, Hashable, Sendable, Identifiable {
    let id: String
    let role: String
    let state: String
    let joinedAt: String?
    let blockedAt: String?
    let createdAt: String
    let updatedAt: String
    let user: APIClubUser?
    let availableActions: [MembershipAction]?
}

/// Normalized club state used by the UI. Endpoint decoders below keep the
/// transport-required fields strict before converting into this optional view
/// model, because `createClub` has a different projection from every other
/// Club response.
struct APIClub: Hashable, Sendable, Identifiable {
    let id: String
    let name: String
    let description: String?
    /// The API stores the club artwork as the same string image reference used by accounts.
    let image: String?
    let state: ClubState
    let allowsReadingImport: Bool?
    let readingMode: String?
    let sharedReadingDurationDays: Int?
    let lateJoinPolicy: String?
    let closedAt: String?
    let createdAt: String?
    let updatedAt: String?
    let viewerMembership: APIClubMembership?
    let availableActions: [ClubAction]
    let isRestricted: Bool

    init(
        id: String,
        name: String,
        description: String?,
        image: String?,
        state: ClubState,
        allowsReadingImport: Bool? = nil,
        readingMode: String? = nil,
        sharedReadingDurationDays: Int? = nil,
        lateJoinPolicy: String? = nil,
        closedAt: String?,
        createdAt: String?,
        updatedAt: String?,
        viewerMembership: APIClubMembership?,
        availableActions: [ClubAction],
        isRestricted: Bool = false
    ) {
        self.id = id
        self.name = name
        self.description = description
        self.image = image
        self.state = state
        self.allowsReadingImport = allowsReadingImport
        self.readingMode = readingMode
        self.sharedReadingDurationDays = sharedReadingDurationDays
        self.lateJoinPolicy = lateJoinPolicy
        self.closedAt = closedAt
        self.createdAt = createdAt
        self.updatedAt = updatedAt
        self.viewerMembership = viewerMembership
        self.availableActions = availableActions
        self.isRestricted = isRestricted
    }
}

/// `viewerMembership` in a Club response is a deliberately small projection.
/// It does not contain the `user` or `availableActions` fields returned by the
/// membership-management endpoints. Keep those fields optional on
/// `APIClubMembership` for the other projection, but do not make them part of
/// this response's required shape.
struct APIClubViewerMembershipResponse: Decodable, Hashable, Sendable {
    let id: String
    let role: String
    let state: String
    let joinedAt: String
    let blockedAt: String?
    let createdAt: String
    let updatedAt: String

    private enum CodingKeys: String, CodingKey {
        case id, role, state, joinedAt, blockedAt, createdAt, updatedAt
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        id = try container.decode(String.self, forKey: .id)
        role = try container.decode(String.self, forKey: .role)
        state = try container.decode(String.self, forKey: .state)
        joinedAt = try container.decode(String.self, forKey: .joinedAt)
        // The key is required by OpenAPI even when its value is null. Using
        // `decode(String?.self, forKey:)` rejects omission while accepting null.
        blockedAt = try container.decode(String?.self, forKey: .blockedAt)
        createdAt = try container.decode(String.self, forKey: .createdAt)
        updatedAt = try container.decode(String.self, forKey: .updatedAt)
    }

    func asAPIClubMembership() -> APIClubMembership {
        APIClubMembership(
            id: id,
            role: role,
            state: state,
            joinedAt: joinedAt,
            blockedAt: blockedAt,
            createdAt: createdAt,
            updatedAt: updatedAt,
            user: nil,
            availableActions: nil
        )
    }
}

/// Strict response projection shared by list/get/update/close/reopen/accept and
/// the Club nested inside ownership-transfer. Its non-null fields intentionally
/// are not Optional: the OpenAPI contract requires both presence and a value.
struct APIClubSuccessResponse: Decodable, Hashable, Sendable {
    let id: String
    let name: String
    let description: String?
    let image: String?
    let state: ClubState
    let allowsReadingImport: Bool
    let readingMode: String?
    let sharedReadingDurationDays: Int?
    let lateJoinPolicy: String?
    let closedAt: String?
    let createdAt: String
    let updatedAt: String
    let viewerMembership: APIClubViewerMembershipResponse
    let availableActions: [ClubAction]
    let isRestricted: Bool

    private enum CodingKeys: String, CodingKey {
        case id, name, description, image, state
        case allowsReadingImport
        case readingMode, sharedReadingDurationDays, lateJoinPolicy
        case closedAt, createdAt, updatedAt, viewerMembership, availableActions, isRestricted
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        id = try container.decode(String.self, forKey: .id)
        name = try container.decode(String.self, forKey: .name)
        // Required-nullable fields reject omission but accept an explicit null.
        let decodedDescription = try container.decode(String?.self, forKey: .description)
        let decodedImage = try container.decode(String?.self, forKey: .image)
        state = try container.decode(ClubState.self, forKey: .state)
        allowsReadingImport = try container.decode(Bool.self, forKey: .allowsReadingImport)
        readingMode = try container.decodeIfPresent(String.self, forKey: .readingMode)
        sharedReadingDurationDays = try container.decodeIfPresent(Int.self, forKey: .sharedReadingDurationDays)
        lateJoinPolicy = try container.decodeIfPresent(String.self, forKey: .lateJoinPolicy)
        closedAt = try container.decode(String?.self, forKey: .closedAt)
        createdAt = try container.decode(String.self, forKey: .createdAt)
        updatedAt = try container.decode(String.self, forKey: .updatedAt)
        viewerMembership = try container.decode(APIClubViewerMembershipResponse.self, forKey: .viewerMembership)
        availableActions = try container.decode([ClubAction].self, forKey: .availableActions)
        let restricted = try container.decodeIfPresent(Bool.self, forKey: .isRestricted) ?? false
        description = restricted ? nil : decodedDescription
        image = restricted ? nil : decodedImage
        isRestricted = restricted
    }

    func asAPIClub() -> APIClub {
        APIClub(
            id: id,
            name: name,
            description: description,
            image: image,
            state: state,
            allowsReadingImport: allowsReadingImport,
            readingMode: readingMode,
            sharedReadingDurationDays: sharedReadingDurationDays,
            lateJoinPolicy: lateJoinPolicy,
            closedAt: closedAt,
            createdAt: createdAt,
            updatedAt: updatedAt,
            viewerMembership: viewerMembership.asAPIClubMembership(),
            availableActions: availableActions,
            isRestricted: isRestricted
        )
    }
}

/// Authenticated Club artwork transport. The response carries the original data URL
/// so the caller can decode the exact bytes selected on another device.
struct APIClubImageResponse: Decodable, Hashable, Sendable {
    let image: String
}

/// The list endpoint has the same Club identity as a detail response plus a bounded,
/// server-computed summary. Keeping this as a separate transport projection prevents a
/// list summary from being mistaken for a complete ClubSnapshot.
struct APIClubListSummaryResponse: Decodable, Sendable {
    struct BookConnection: Decodable, Sendable {
        let bookId: String
        let externalId: String?
        let hasViewerReading: Bool
    }

    struct ViewerReading: Decodable, Sendable {
        let clubBookId: String
        let book: APIBook
        let trackedPages: Int
        let readerCount: Int
    }

    let memberCount: Int
    let bookCount: Int
    let bookConnections: [BookConnection]
    let viewerReading: ViewerReading?
}

struct APIClubListItemResponse: Decodable, Sendable {
    let club: APIClubSuccessResponse
    let summary: APIClubListSummaryResponse

    init(from decoder: Decoder) throws {
        club = try APIClubSuccessResponse(from: decoder)
        let container = try decoder.container(keyedBy: CodingKeys.self)
        summary = try container.decode(APIClubListSummaryResponse.self, forKey: .summary)
    }

    private enum CodingKeys: String, CodingKey {
        case summary
    }

    func asSummary() -> ClubSummary {
        let apiClub = club.asAPIClub()
        let reading = summary.viewerReading.map { value in
            ClubReading(
                book: BookSummary(value.book),
                targetPage: max(0, value.book.pageCount),
                readerPage: max(0, value.trackedPages),
                readerCount: max(1, value.readerCount)
            )
        }
        return ClubSummary(
            apiClub: apiClub,
            memberCount: summary.memberCount,
            reading: reading,
            bookCount: summary.bookCount,
            bookConnections: summary.bookConnections.map {
                ClubBookConnection(
                    bookID: $0.bookId,
                    externalID: $0.externalId,
                    hasViewerReading: $0.hasViewerReading
                )
            }
        )
    }
}

/// `createClub` legitimately omits `availableActions`; every other required
/// Club key has the same strict/nullability rules as `APIClubSuccessResponse`.
struct APICreateClubResponse: Decodable {
    let id: String
    let name: String
    let description: String?
    let image: String?
    let state: ClubState
    let allowsReadingImport: Bool
    let readingMode: String?
    let sharedReadingDurationDays: Int?
    let lateJoinPolicy: String?
    let closedAt: String?
    let createdAt: String
    let updatedAt: String
    let viewerMembership: APIClubViewerMembershipResponse
    let isRestricted: Bool

    private enum CodingKeys: String, CodingKey {
        case id, name, description, image, state
        case allowsReadingImport
        case readingMode, sharedReadingDurationDays, lateJoinPolicy
        case closedAt, createdAt, updatedAt, viewerMembership, isRestricted
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        id = try container.decode(String.self, forKey: .id)
        name = try container.decode(String.self, forKey: .name)
        // `createClub` omits only `availableActions`; every other property is still a
        // required response key, including keys whose value is allowed to be null.
        let decodedDescription = try container.decode(String?.self, forKey: .description)
        let decodedImage = try container.decode(String?.self, forKey: .image)
        state = try container.decode(ClubState.self, forKey: .state)
        allowsReadingImport = try container.decode(Bool.self, forKey: .allowsReadingImport)
        readingMode = try container.decodeIfPresent(String.self, forKey: .readingMode)
        sharedReadingDurationDays = try container.decodeIfPresent(Int.self, forKey: .sharedReadingDurationDays)
        lateJoinPolicy = try container.decodeIfPresent(String.self, forKey: .lateJoinPolicy)
        closedAt = try container.decode(String?.self, forKey: .closedAt)
        createdAt = try container.decode(String.self, forKey: .createdAt)
        updatedAt = try container.decode(String.self, forKey: .updatedAt)
        viewerMembership = try container.decode(APIClubViewerMembershipResponse.self, forKey: .viewerMembership)
        let restricted = try container.decodeIfPresent(Bool.self, forKey: .isRestricted) ?? false
        description = restricted ? nil : decodedDescription
        image = restricted ? nil : decodedImage
        isRestricted = restricted
    }

    func asAPIClub() -> APIClub {
        APIClub(
            id: id,
            name: name,
            description: description,
            image: image,
            state: state,
            allowsReadingImport: allowsReadingImport,
            readingMode: readingMode,
            sharedReadingDurationDays: sharedReadingDurationDays,
            lateJoinPolicy: lateJoinPolicy,
            closedAt: closedAt,
            createdAt: createdAt,
            updatedAt: updatedAt,
            viewerMembership: viewerMembership.asAPIClubMembership(),
            availableActions: [],
            isRestricted: isRestricted
        )
    }
}

struct APIClubMembershipsResponse: Decodable, Sendable {
    let memberships: [APIClubMembership]
    let policy: ClubMembershipPolicy?
}

struct ClubMembershipPolicy: Decodable, Sendable {
    let maxMembershipsPerClub: Int?
    let totalMemberships: Int?
}

struct ClubMembershipsResult: Sendable {
    let memberships: [APIClubMembership]
    let policy: ClubMembershipPolicy?
}

struct APIClubBook: Decodable, Hashable, Sendable, Identifiable {
    let id: String
    let clubId: String
    let state: String
    let registeredAt: String?
    let archivedAt: String?
    let pastReadAt: String?
    let readOn: String?
    let pastReadMembers: [APIPastReadMember]
    let shelfGraceEndsAt: String?
    let createdAt: String?
    let updatedAt: String?
    let book: APIBook

    init(
        id: String,
        clubId: String,
        state: String,
        registeredAt: String? = nil,
        archivedAt: String? = nil,
        pastReadAt: String? = nil,
        readOn: String? = nil,
        pastReadMembers: [APIPastReadMember] = [],
        shelfGraceEndsAt: String? = nil,
        createdAt: String? = nil,
        updatedAt: String? = nil,
        book: APIBook
    ) {
        self.id = id
        self.clubId = clubId
        self.state = state
        self.registeredAt = registeredAt
        self.archivedAt = archivedAt
        self.pastReadAt = pastReadAt
        self.readOn = readOn
        self.pastReadMembers = pastReadMembers
        self.shelfGraceEndsAt = shelfGraceEndsAt
        self.createdAt = createdAt
        self.updatedAt = updatedAt
        self.book = book
    }

    private enum CodingKeys: String, CodingKey {
        case id, clubId, state, registeredAt, archivedAt, pastReadAt, readOn, pastReadMembers, shelfGraceEndsAt
        case createdAt, updatedAt, book
    }

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        id = try c.decode(String.self, forKey: .id)
        clubId = try c.decode(String.self, forKey: .clubId)
        state = try c.decode(String.self, forKey: .state)
        registeredAt = try c.decodeIfPresent(String.self, forKey: .registeredAt)
        archivedAt = try c.decodeIfPresent(String.self, forKey: .archivedAt)
        pastReadAt = try c.decodeIfPresent(String.self, forKey: .pastReadAt)
        readOn = try c.decodeIfPresent(String.self, forKey: .readOn)
        pastReadMembers = try c.decodeIfPresent([APIPastReadMember].self, forKey: .pastReadMembers) ?? []
        shelfGraceEndsAt = try c.decodeIfPresent(String.self, forKey: .shelfGraceEndsAt)
        createdAt = try c.decodeIfPresent(String.self, forKey: .createdAt)
        updatedAt = try c.decodeIfPresent(String.self, forKey: .updatedAt)
        book = try c.decode(APIBook.self, forKey: .book)
    }
}

struct APIClubBooksResponse: Decodable, Sendable {
    let clubBooks: [APIClubBook]
    let policy: ClubBookPolicy?
}

struct APIClubBooksPage: Decodable, Sendable {
    let clubBooks: [APIClubBook]
    let policy: ClubBookPolicy?
    let page: Int
    let limit: Int
    let hasNextPage: Bool
}

struct ClubBookPolicy: Decodable, Sendable {
    let maxAvailableClubBooks: Int?
    let availableClubBooks: Int?

    /// Capacity is authoritative only when both values arrived together. An older
    /// server that omits either field keeps the existing server-enforced fallback;
    /// a complete policy at or above its limit removes the add entry points.
    var isAtCapacity: Bool {
        guard let maximum = maxAvailableClubBooks,
              let available = availableClubBooks else {
            return false
        }
        return available >= maximum
    }
}

/// The list endpoint's collection and capacity policy travel together. Keep the
/// policy at this boundary so a caller cannot accidentally throw away the server's
/// authoritative capacity values while projecting only the rows.
struct ClubBooksResult: Sendable {
    let clubBooks: [APIClubBook]
    let policy: ClubBookPolicy?
}

/// One member's public verdict on a club book: their stars, their notes, how far they
/// have got. Ratings and progress come from `listClubBookShared`; notes are merged from
/// the paginated `listClubBookAnnotations` projection below.
///
/// Three things the shape does not say and the screen depends on:
///
/// - The response is a **bare top-level array**, not an object with a key. Every other
///   club list arrives wrapped; this one does not, so it decodes as `[Self]`.
/// - **The viewer's metadata is not in it.** The endpoint answers member ratings and
///   progress without the viewer, while the separate annotations projection carries every
///   note the server authorizes in this ClubBook, including the viewer's shared notes.
/// - Only members with a ClubReading of this book appear in the metadata. Annotation-only
///   authors are joined by `ClubService.shared`, and `[]` means no member metadata rather
///   than no authorized notes.
///
/// It is ordered by the member's join date, which is stable across refreshes — a vault
/// that re-sorted itself by rating on every load would move a member's card out from
/// under a reader mid-scroll.
struct APIClubBookShared: Decodable, Hashable, Sendable, Identifiable {
    let membershipId: String
    let user: APIClubUser
    let rating: Double?
    let notes: [String]
    /// The source annotations are retained alongside the presentation strings so a
    /// report can carry the exact server annotation ID.
    let annotations: [APIClubBookAnnotation]
    let trackedPages: Int?
    let notesRestricted: Bool

    var id: String { membershipId }

    private enum CodingKeys: String, CodingKey {
        case membershipId, user, rating, notes, notesRestricted, trackedPages
    }

    init(
        membershipId: String,
        user: APIClubUser,
        rating: Double?,
        notes: [String],
        trackedPages: Int?,
        notesRestricted: Bool = false,
        annotations: [APIClubBookAnnotation] = []
    ) {
        self.membershipId = membershipId
        self.user = user
        self.rating = rating
        self.notes = notes
        self.annotations = annotations
        self.trackedPages = trackedPages
        self.notesRestricted = notesRestricted
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        membershipId = try container.decode(String.self, forKey: .membershipId)
        user = try container.decode(APIClubUser.self, forKey: .user)
        rating = try container.decode(Double?.self, forKey: .rating)
        let decodedNotes = try container.decodeIfPresent([String].self, forKey: .notes) ?? []
        let restricted = try container.decodeIfPresent(Bool.self, forKey: .notesRestricted) ?? false
        notes = restricted ? [] : decodedNotes
        annotations = []
        notesRestricted = restricted
        trackedPages = try container.decodeIfPresent(Int.self, forKey: .trackedPages)
    }
}

/// One public annotation returned by `listClubBookAnnotations`. The endpoint carries
/// author/profile and restriction metadata, but deliberately does not repeat the
/// member's rating or club progress; ClubService joins it to `APIClubBookShared`.
struct APIClubBookAnnotation: Decodable, Hashable, Sendable, Identifiable {
    struct Author: Decodable, Hashable, Sendable {
        struct Profile: Decodable, Hashable, Sendable {
            let userId: String
            let displayName: String
            let image: String?
        }

        let membershipId: String
        let profile: Profile?
    }

    let annotationId: String
    let author: Author
    let text: String?
    let reaction: String?
    let page: Int?
    let totalPagesSnapshot: Int?
    let createdAt: String
    let updatedAt: String
    let visibility: String
    let notesRestricted: Bool
    let profileRestricted: Bool
    /// Absent on older payloads, which only ever carried notes.
    var kind: UserBookAnnotationKind? = nil

    var id: String { annotationId }

    var isReview: Bool { kind == .review }

    var membershipId: String { author.membershipId }

    var user: APIClubUser {
        guard !profileRestricted, let profile = author.profile else {
            return APIClubUser(
                id: author.profile?.userId ?? "restricted-\(author.membershipId)",
                name: nil,
                image: nil,
                isRestricted: true
            )
        }
        return APIClubUser(
            id: profile.userId,
            name: profile.displayName,
            image: profile.image
        )
    }
}

struct APIClubBookAnnotationsPage: Decodable, Sendable {
    let items: [APIClubBookAnnotation]
    let page: Int
    let hasNextPage: Bool
}

struct APIClubReading: Decodable, Hashable, Sendable, Identifiable {
    let id: String
    let clubMembershipId: String
    let clubBookId: String
    let sharedReadingRoundId: String?
    let lifecycle: String?
    let trackedPages: Int?
    let outcome: String?
    let startedAt: String?
    let resolvedAt: String?

    private enum CodingKeys: String, CodingKey { case id, clubMembershipId, clubBookId, sharedReadingRoundId, lifecycle, trackedPages, outcome, startedAt, resolvedAt }

    init(id: String, clubMembershipId: String, clubBookId: String, trackedPages: Int?, outcome: String?, startedAt: String?, resolvedAt: String?, sharedReadingRoundId: String? = nil, lifecycle: String? = nil) {
        self.id = id; self.clubMembershipId = clubMembershipId; self.clubBookId = clubBookId
        self.sharedReadingRoundId = sharedReadingRoundId; self.lifecycle = lifecycle
        self.trackedPages = trackedPages; self.outcome = outcome
        self.startedAt = startedAt; self.resolvedAt = resolvedAt
    }

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        id = try c.decode(String.self, forKey: .id)
        clubMembershipId = try c.decode(String.self, forKey: .clubMembershipId)
        clubBookId = try c.decode(String.self, forKey: .clubBookId)
        sharedReadingRoundId = try c.decodeIfPresent(String.self, forKey: .sharedReadingRoundId)
        lifecycle = try c.decodeIfPresent(String.self, forKey: .lifecycle)
        trackedPages = try c.decodeIfPresent(Int.self, forKey: .trackedPages)
        outcome = try c.decodeIfPresent(String.self, forKey: .outcome)
        startedAt = try c.decodeIfPresent(String.self, forKey: .startedAt)
        resolvedAt = try c.decodeIfPresent(String.self, forKey: .resolvedAt)
    }
}

/// Keeps a selected Club image available through the current server revision while
/// leaving the API projection compact. A revisioned key retires stale artwork after
/// another device changes the image.
@MainActor
final class ClubImageCache {
    static let shared = ClubImageCache()

    private let storage = NSCache<NSString, UIImage>()
    private var keyByClubID: [String: NSString] = [:]

    private init() {
        storage.countLimit = 12
        storage.totalCostLimit = 12_000_000
    }

    func image(for clubID: String, version: String? = nil) -> UIImage? {
        let key = version.map { "\(clubID):\($0)" } ?? clubID
        return storage.object(forKey: key as NSString)
    }

    func insert(_ image: UIImage, for clubID: String, version: String? = nil) {
        if let oldKey = keyByClubID[clubID] {
            storage.removeObject(forKey: oldKey)
        }
        let key = version.map { "\(clubID):\($0)" } ?? clubID
        let pixelCost = (image.cgImage.map { $0.width * $0.height * 4 }) ?? 0
        storage.setObject(image, forKey: key as NSString, cost: pixelCost)
        keyByClubID[clubID] = key as NSString
    }

    func remove(for clubID: String) {
        if let key = keyByClubID.removeValue(forKey: clubID) {
            storage.removeObject(forKey: key)
        }
        storage.removeObject(forKey: clubID as NSString)
    }
}

struct APIClubReadingsResponse: Decodable, Sendable {
    let readings: [APIClubReading]
}
