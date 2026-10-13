import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

// MARK: - Club transport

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

private struct APIClubBooksPage: Decodable, Sendable {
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

private struct APIClubBookAnnotationsPage: Decodable, Sendable {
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
private final class ClubImageCache {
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

/// One club identity plus the bounded list summary. Built once by
/// `ClubService.fetchClubSummaries`; the detail screen loads its complete snapshot separately.
struct ClubSnapshot: Sendable {
    let club: APIClub
    let memberships: [APIClubMembership]
    let membershipPolicy: ClubMembershipPolicy?
    let clubBookPolicy: ClubBookPolicy?
    /// Epoch captured when the ClubBook collection request began. A response from
    /// before a confirmed mutation is fenced by that mutation's overlay; a response
    /// from the same or newer epoch may reconcile it, including an externally newer
    /// state.
    let clubBookLoadEpoch: UInt64?
    /// Monotonic identity of the collection load that produced this snapshot. A
    /// response from an older load is ignored even when it shares the same mutation
    /// epoch as a newer concurrent load.
    let clubBookLoadGeneration: UInt64?
    let books: [APIClubBook]
    let readings: [APIClubReading]

    init(
        club: APIClub,
        memberships: [APIClubMembership],
        membershipPolicy: ClubMembershipPolicy?,
        clubBookPolicy: ClubBookPolicy? = nil,
        clubBookLoadEpoch: UInt64? = nil,
        clubBookLoadGeneration: UInt64? = nil,
        books: [APIClubBook],
        readings: [APIClubReading]
    ) {
        self.club = club
        self.memberships = memberships
        self.membershipPolicy = membershipPolicy
        self.clubBookPolicy = clubBookPolicy
        self.clubBookLoadEpoch = clubBookLoadEpoch
        self.clubBookLoadGeneration = clubBookLoadGeneration
        self.books = books
        self.readings = readings
    }

    var activeMemberCount: Int {
        memberships.lazy.filter { $0.state == "active" }.count
    }

    /// Returns only the viewer's own active ClubReading for the ClubBook currently
    /// shown. Every predicate is deliberately fail-closed: the viewer projection,
    /// the membership state, the open Club state, and the nullable outcome all have
    /// to be known before a withdrawal control can exist.
    func viewerActiveReading(for clubBookID: String) -> APIClubReading? {
        guard club.state == .open,
              let viewerMembership = club.viewerMembership,
              ["owner", "admin", "member"].contains(viewerMembership.role),
              viewerMembership.state == "active" else {
            return nil
        }

        // The nested viewer projection and the roster are independent authority
        // projections. Withdrawal is safe only with exactly one roster row whose
        // known role agrees with the viewer projection and whose state is active;
        // neither projection may override a contradictory or unknown roster value.
        let rosterMemberships = memberships.filter { $0.id == viewerMembership.id }
        guard rosterMemberships.count == 1,
              let rosterMembership = rosterMemberships.first,
              ["owner", "admin", "member"].contains(rosterMembership.role),
              rosterMembership.role == viewerMembership.role,
              rosterMembership.state == "active" else { return nil }

        return readings.first {
            $0.clubBookId == clubBookID
                && $0.clubMembershipId == viewerMembership.id
                // `nil` is the only active state. `read`, `abandoned`, `withdrawn`,
                // and every unknown non-null value are terminal/non-actionable.
                && $0.outcome == nil && $0.isLifecycleActive
                && $0.typedOutcome == nil
        }
    }

    /// Replaces one ClubReading only when all three contract identities agree. A
    /// response for another member or another ClubBook must never alter this
    /// snapshot, even if the reading ID happens to collide with stale local data.
    func replacingClubReading(
        _ returned: APIClubReading,
        matching expected: APIClubReading
    ) -> ClubSnapshot? {
        guard returned.id == expected.id,
              returned.clubMembershipId == expected.clubMembershipId,
              returned.clubBookId == expected.clubBookId,
              let index = readings.firstIndex(where: {
                  $0.id == expected.id
                      && $0.clubMembershipId == expected.clubMembershipId
                      && $0.clubBookId == expected.clubBookId
              }) else {
            return nil
        }

        var updatedReadings = readings
        updatedReadings[index] = returned
        return ClubSnapshot(
            club: club,
            memberships: memberships,
            membershipPolicy: membershipPolicy,
            clubBookPolicy: clubBookPolicy,
            clubBookLoadEpoch: clubBookLoadEpoch,
            clubBookLoadGeneration: clubBookLoadGeneration,
            books: books,
            readings: updatedReadings
        )
    }

    /// Installs a confirmed pending-selection response in the cached Club detail.
    /// The selection endpoint returns the complete ClubReading, while the following
    /// Club GET can still be eventually consistent. Keep the returned row visible
    /// immediately and allow a missing row in an older cache to be appended.
    func installingClubReading(
        _ returned: APIClubReading,
        matching expected: APIClubReading
    ) -> ClubSnapshot? {
        guard returned.id == expected.id,
              returned.clubMembershipId == expected.clubMembershipId,
              returned.clubBookId == expected.clubBookId else {
            return nil
        }

        var updatedReadings = readings
        if let index = updatedReadings.firstIndex(where: {
            $0.id == expected.id &&
                $0.clubMembershipId == expected.clubMembershipId &&
                $0.clubBookId == expected.clubBookId
        }) {
            updatedReadings[index] = returned
        } else {
            updatedReadings.append(returned)
        }

        return ClubSnapshot(
            club: club,
            memberships: memberships,
            membershipPolicy: membershipPolicy,
            clubBookPolicy: clubBookPolicy,
            clubBookLoadEpoch: clubBookLoadEpoch,
            clubBookLoadGeneration: clubBookLoadGeneration,
            books: books,
            readings: updatedReadings
        )
    }

    /// Applies a confirmed ClubBook response without touching ClubReadings. The
    /// identities are checked before replacing so a response for another book or
    /// Club cannot overwrite a visible vault.
    func replacingClubBook(
        _ returned: APIClubBook,
        matching expectedID: String
    ) -> ClubSnapshot? {
        guard returned.id == expectedID,
              returned.clubId == club.id,
              let index = books.firstIndex(where: { $0.id == expectedID }) else {
            return nil
        }

        var updatedBooks = books
        let current = updatedBooks[index]
        updatedBooks[index] = returned
        let updatedPolicy: ClubBookPolicy?
        if current.state == returned.state {
            updatedPolicy = clubBookPolicy
        } else {
            let wasAvailable = current.state == "available"
            let isAvailable = returned.state == "available"
            updatedPolicy = wasAvailable == isAvailable
                ? clubBookPolicy
                : clubBookPolicy.map { policy in
                    guard let available = policy.availableClubBooks else { return policy }
                    let delta = isAvailable ? 1 : -1
                    return ClubBookPolicy(
                        maxAvailableClubBooks: policy.maxAvailableClubBooks,
                        availableClubBooks: max(0, available + delta)
                    )
                }
        }
        return ClubSnapshot(
            club: club,
            memberships: memberships,
            membershipPolicy: membershipPolicy,
            clubBookPolicy: updatedPolicy,
            clubBookLoadEpoch: clubBookLoadEpoch,
            clubBookLoadGeneration: clubBookLoadGeneration,
            books: updatedBooks,
            readings: readings
        )
    }

    /// Installs a newly created ClubBook in the cached snapshot immediately. The POST
    /// response is authoritative for the new row, while the capacity projection stays
    /// locally coherent until the next collection response arrives.
    func insertingClubBook(_ returned: APIClubBook) -> ClubSnapshot? {
        guard returned.clubId == club.id,
              !books.contains(where: { $0.id == returned.id }) else {
            return nil
        }

        let updatedPolicy = clubBookPolicy.map { policy in
            guard returned.state == "available",
                  let available = policy.availableClubBooks else {
                return policy
            }

            let nextAvailable = available + 1
            return ClubBookPolicy(
                maxAvailableClubBooks: policy.maxAvailableClubBooks,
                availableClubBooks: policy.maxAvailableClubBooks
                    .map { min(nextAvailable, $0) }
                    ?? nextAvailable
            )
        }

        return ClubSnapshot(
            club: club,
            memberships: memberships,
            membershipPolicy: membershipPolicy,
            clubBookPolicy: updatedPolicy,
            clubBookLoadEpoch: clubBookLoadEpoch,
            clubBookLoadGeneration: clubBookLoadGeneration,
            books: [returned] + books,
            readings: readings
        )
    }

    /// Removes only the ClubBook row after a confirmed 204. Personal library data
    /// is intentionally outside this snapshot and is therefore untouched.
    func removingClubBook(id: String) -> ClubSnapshot {
        ClubSnapshot(
            club: club,
            memberships: memberships,
            membershipPolicy: membershipPolicy,
            clubBookPolicy: clubBookPolicy,
            clubBookLoadEpoch: clubBookLoadEpoch,
            clubBookLoadGeneration: clubBookLoadGeneration,
            books: books.filter { $0.id != id },
            readings: readings
        )
    }

    /// The club book the viewer is reading right now, if any.
    var viewerReading: APIClubReading? {
        guard let membershipID = club.viewerMembership?.id else { return nil }
        return latestOpenReadingByMember[membershipID]
    }

    /// A member can have several unresolved club readings in the response while the
    /// server is moving them between books. Attribute that member to their latest open
    /// reading so the Home count matches the book rows in the club detail.
    private var latestOpenReadingByMember: [String: APIClubReading] {
        var latest: [String: APIClubReading] = [:]
        for reading in readings where reading.outcome == nil && reading.isLifecycleActive {
            let held = latest[reading.clubMembershipId]
            if held == nil || (reading.startedAt ?? "") > (held?.startedAt ?? "") {
                latest[reading.clubMembershipId] = reading
            }
        }
        return latest
    }

    var summary: ClubSummary {
        let reading = viewerReading
        let book = reading.flatMap { reading in books.first { $0.id == reading.clubBookId } }
        let activeReaderCount = book.map { book in
            max(1, latestOpenReadingByMember.values.filter { $0.clubBookId == book.id }.count)
        } ?? 1
        let viewerReadingBookIDs: Set<String>
        if let viewerMembershipID = club.viewerMembership?.id {
            viewerReadingBookIDs = Set(readings.lazy.compactMap { reading -> String? in
                guard reading.clubMembershipId == viewerMembershipID,
                      reading.lifecycle != "pending",
                      reading.outcome != "withdrawn" else {
                    return nil
                }
                return reading.clubBookId
            })
        } else {
            viewerReadingBookIDs = []
        }
        let bookConnections = books.map { clubBook in
            ClubBookConnection(
                bookID: clubBook.book.id,
                externalID: clubBook.book.externalId,
                hasViewerReading: viewerReadingBookIDs.contains(clubBook.id)
            )
        }

        return ClubSummary(
            apiClub: club,
            memberCount: activeMemberCount,
            reading: book.map {
                ClubReading(
                    book: BookSummary($0.book),
                    targetPage: $0.book.pageCount,
                    readerPage: reading?.trackedPages ?? 0,
                    readerCount: activeReaderCount
                )
            },
            bookCount: books.count,
            bookConnections: bookConnections
        )
    }
}

/// The result of one club-list request. The summaries are the projection shown in the
/// list; snapshots are the detail data that may be cached only after the caller has
/// validated that this request still belongs to the current LibraryStore generation.
struct ClubSummaryFetch: Sendable {
    let summaries: [ClubSummary]
    let snapshots: [String: ClubSnapshot]
}

enum ClubLateJoinPolicy: String, CaseIterable, Codable, Hashable, Identifiable, Sendable {
    case waitForNext = "wait_for_next"
    case joinCurrent = "join_current"
    var id: String { rawValue }
}

private struct ClubMutationRequest: Encodable {
    let name: String
    let description: String?
    let image: String?
    let clientMutationId: String
    let allowsReadingImport: Bool?
    let readingMode: String?
    let sharedReadingDurationDays: Int?
    let lateJoinPolicy: String?

    init(name: String, description: String?, image: String?, clientMutationId: String, readingMode: String? = nil, sharedReadingDurationDays: Int? = nil, lateJoinPolicy: String? = nil, allowsReadingImport: Bool? = nil) {
        self.name = name
        self.description = description
        self.image = image
        self.clientMutationId = clientMutationId
        self.allowsReadingImport = allowsReadingImport
        self.readingMode = readingMode
        self.sharedReadingDurationDays = sharedReadingDurationDays
        self.lateJoinPolicy = lateJoinPolicy
    }
}

private struct ClubBookMutationRequest: Encodable {
    let source = "google_books"
    let externalId: String
    let clientMutationId: String
}

private struct ClubInvitationRequest: Encodable {
    let clientMutationId: String
}

private struct ClubCommandRequest: Encodable {
    let clientMutationId: String
}

struct APIClubInvitation: Decodable, Hashable, Sendable, Identifiable {
    let id: String
    let clubId: String
    let creatorMembershipId: String
    let acceptedMembershipId: String?
    let expiresAt: String
    let closedAt: String?
    let closeReason: String?
    let createdAt: String
    let status: String

    private enum CodingKeys: String, CodingKey {
        case id, clubId, creatorMembershipId, acceptedMembershipId
        case expiresAt, closedAt, closeReason, createdAt, status
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        id = try container.decode(String.self, forKey: .id)
        clubId = try container.decode(String.self, forKey: .clubId)
        creatorMembershipId = try container.decode(String.self, forKey: .creatorMembershipId)
        acceptedMembershipId = try container.decode(String?.self, forKey: .acceptedMembershipId)
        expiresAt = try container.decode(String.self, forKey: .expiresAt)
        closedAt = try container.decode(String?.self, forKey: .closedAt)
        closeReason = try container.decode(String?.self, forKey: .closeReason)
        createdAt = try container.decode(String.self, forKey: .createdAt)
        status = try container.decode(String.self, forKey: .status)
    }
}

struct APIIssuedClubInvitation: Decodable, Hashable, Sendable {
    let invitation: APIClubInvitation
    let token: String
    let shareUrl: URL?

    private enum CodingKeys: String, CodingKey {
        case invitation, token, shareUrl
    }

    init(invitation: APIClubInvitation, token: String, shareUrl: URL?) {
        self.invitation = invitation
        self.token = token
        self.shareUrl = shareUrl
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        invitation = try container.decode(APIClubInvitation.self, forKey: .invitation)
        token = try container.decode(String.self, forKey: .token)
        // `decode(URL?.self, forKey:)` distinguishes the required nullable key from
        // an omitted key: `null` is the supported fallback, while a malformed envelope
        // remains a decoding error instead of silently becoming a token-only invite.
        shareUrl = try container.decode(URL?.self, forKey: .shareUrl)
    }
}

/// The only two values the share sheet may receive. A missing backend URL is a
/// token fallback, never an URL reconstructed from the API transport origin.
enum ClubInviteSharePayload: Equatable, Sendable {
    case url(URL)
    case token(String)

    init(invitation: APIIssuedClubInvitation) {
        if let shareURL = invitation.shareUrl {
            self = .url(shareURL)
        } else {
            self = .token(invitation.token)
        }
    }
}

/// Reserves invitation issuance synchronously on the main actor. The view must not rely
/// on a SwiftUI `@State` write that lands after a second tap has already scheduled another
/// Task: one reservation owns one mutation ID and one request for the whole intent.
@MainActor
@Observable
final class InvitationIssueCoordinator {
    private(set) var isCreating = false
    private(set) var clientMutationID: String?

    var canDismiss: Bool { !isCreating }

    @discardableResult
    func reserve() -> String? {
        guard !isCreating else { return nil }
        let mutationID = clientMutationID ?? UUID().uuidString
        clientMutationID = mutationID
        isCreating = true
        return mutationID
    }

    /// Runs the operation reserved by the synchronous tap. A response-less transport
    /// failure releases the spinner but keeps the ID for an explicit replay. A
    /// CancellationError releases the busy state after the awaited operation has
    /// actually returned. The same mutation ID remains attached to the intent so a
    /// response-less or canceled attempt can be explicitly replayed without inventing
    /// a second server mutation.
    func execute<Value>(
        _ operation: @escaping (String) async throws -> Value
    ) async throws -> Value {
        guard isCreating, let mutationID = clientMutationID else {
            throw CancellationError()
        }

        do {
            let value = try await operation(mutationID)
            isCreating = false
            clientMutationID = nil
            return value
        } catch is CancellationError {
            isCreating = false
            throw CancellationError()
        } catch let error as APIClientError {
            isCreating = false
            if case APIClientError.transport = error {
                // The server may have committed the issue without a response. Keep the
                // same ID so the next explicit tap can safely replay it.
            } else {
                clientMutationID = nil
            }
            throw error
        } catch {
            isCreating = false
            clientMutationID = nil
            throw error
        }
    }
}

private struct ClubUpdateRequest: Encodable {
    let name: String?
    let description: String??
    let image: String??
    let allowsReadingImport: Bool?
    let readingMode: ClubReadingMode?
    let sharedReadingDurationDays: Int?
    let lateJoinPolicy: ClubLateJoinPolicy?
    let clientMutationId: String

    init(name: String?, description: String??, image: String??, allowsReadingImport: Bool?, clientMutationId: String, readingMode: ClubReadingMode? = nil, sharedReadingDurationDays: Int? = nil, lateJoinPolicy: ClubLateJoinPolicy? = nil) {
        self.name = name; self.description = description; self.image = image
        self.allowsReadingImport = allowsReadingImport
        self.clientMutationId = clientMutationId; self.readingMode = readingMode
        self.sharedReadingDurationDays = sharedReadingDurationDays; self.lateJoinPolicy = lateJoinPolicy
    }

    private enum CodingKeys: String, CodingKey {
        case name
        case description
        case image
        case allowsReadingImport
        case readingMode, sharedReadingDurationDays, lateJoinPolicy
        case clientMutationId
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encodeIfPresent(name, forKey: .name)
        if let description {
            try container.encode(description, forKey: .description)
        }
        if let image {
            try container.encode(image, forKey: .image)
        }
        try container.encodeIfPresent(allowsReadingImport, forKey: .allowsReadingImport)
        try container.encodeIfPresent(readingMode, forKey: .readingMode)
        try container.encodeIfPresent(sharedReadingDurationDays, forKey: .sharedReadingDurationDays)
        try container.encodeIfPresent(lateJoinPolicy, forKey: .lateJoinPolicy)
        try container.encode(clientMutationId, forKey: .clientMutationId)
    }
}

@MainActor
final class ClubService {
    private let client: APIClient
    /// Invitation list/revoke transport lives in the contract adapter so this feature
    /// cannot accidentally drift from the pinned OpenAPI response shape. ClubService
    /// still owns capability gates, duplicate-command suppression, and snapshot state.
    let contractService: ClubContractService
    /// Keyed by club id. A list request returns snapshots to `LibraryStore`; only that
    /// store may publish them after its generation fence accepts the response.
    private var snapshots: [String: ClubSnapshot] = [:]
    /// A confirmed ClubBook response is stronger than any collection load that
    /// started before it. Keep the returned row as an overlay until a post-mutation
    /// authoritative list agrees, so an older load cannot revert archive state.
    private var clubBookOverlays: [String: APIClubBook] = [:]
    /// An accepted member action is stronger than a roster GET that may lag behind it.
    /// The row stays overlaid (`nil` = removed) until a fetched roster agrees. Keyed by
    /// "clubID:membershipID".
    private var memberOverlays: [String: APIClubMembership?] = [:]
    /// A confirmed delete tombstones the row until a newer list confirms absence.
    /// This prevents an older list response from re-inserting a deleted ClubBook.
    private var clubBookTombstones: Set<String> = []
    /// Monotonic per-club mutation epochs let a collection response identify whether
    /// it began before or after the mutation that installed an overlay/tombstone.
    private var clubBookMutationEpochs: [String: UInt64] = [:]
    /// Every collection load gets its own generation, even when two loads begin in
    /// the same mutation epoch. Only the newest started generation may publish.
    private var clubBookLoadGenerations: [String: UInt64] = [:]
    private var clubBookOverlayEpochs: [String: UInt64] = [:]
    private var clubBookTombstoneEpochs: [String: UInt64] = [:]
    /// A detail request can outlive a leave/delete mutation. Keep its result from
    /// repopulating the cache after the mutation invalidated this club. An explicit
    /// invitation acceptance calls `allowSnapshot` before publishing the rejoin.
    private var invalidatedSnapshotIDs: Set<String> = []
    /// Detail entry points can arrive from both a list tap and a deep link. One task per
    /// Club/session keeps those paths from issuing duplicate authoritative fan-outs.
    private var snapshotTasks: [String: Task<ClubSnapshot, Error>] = [:]
    /// Commands in flight, and commands that have just landed, keyed by what they do to
    /// what. See `command(_:_:)`.
    private var inFlight: Set<String> = []
    private var settled: [String: Date] = [:]
    private let hydratedClubImages = NSCache<NSString, NSString>()
    /// Invitation acceptance is the one mutation whose view can be replaced by an
    /// incoming link while a request is unresolved. Keep a service-wide gate as a
    /// second line of defence so the manual token form and the received-link sheet
    /// cannot create two accept POSTs on the same session.
    private(set) var activeAccepts = 0
    private(set) var maxConcurrentAccepts = 0
    /// A force refresh cancels the coalesced request that was already in flight, then
    /// installs a replacement. The generation check keeps the canceled request from
    /// removing the replacement when its outer await resumes later.
    private var snapshotTaskGenerations: [String: UInt64] = [:]
    private var nextSnapshotTaskGeneration: UInt64 = 0
    /// Long enough to cover a double tap and a refresh landing under the thumb, short
    /// enough that a reader who genuinely meant it twice is not told no.
    private static let commandCooldown: TimeInterval = 1.2

    init(client: APIClient) {
        self.client = client
        self.contractService = ClubContractService(client: client)
        hydratedClubImages.countLimit = 12
        hydratedClubImages.totalCostLimit = 12_000_000
    }

    /// Resolves only the API's compact Club image reference. External artwork remains
    /// an unauthenticated URL and therefore never receives the app bearer token.
    private func hydrateClubImage(_ club: APIClub) async throws -> APIClub {
        guard !club.isRestricted,
              let reference = club.image,
              let components = URLComponents(string: reference),
              components.path == "/v1/clubs/\(club.id)/image" else {
            return club
        }

        let cacheKey = reference as NSString
        if let cached = hydratedClubImages.object(forKey: cacheKey) {
            return club.replacingImage(cached as String)
        }

        do {
            let revision = URLComponents(string: reference)?.queryItems?.first {
                $0.name == "v"
            }?.value
            let image = try await contractService.clubImage(
                clubID: club.id,
                revision: revision
            ).image
            hydratedClubImages.setObject(
                image as NSString,
                forKey: cacheKey,
                cost: image.utf8.count
            )
            return club.replacingImage(image)
        } catch {
            // The Club projection remains authoritative if optional artwork is down.
            // Its managed reference cannot become an unauthenticated URL, so the view
            // falls back to initials and a later normal reload can try again.
            return club
        }
    }

    private func hydrateClubImages(_ clubs: [APIClub]) async throws -> [APIClub] {
        var hydrated: [APIClub] = []
        for start in stride(from: 0, to: clubs.count, by: 2) {
            let end = min(start + 2, clubs.count)
            let chunk = Array(clubs[start..<end].enumerated())
            let values = try await withThrowingTaskGroup(of: (Int, APIClub).self) { group in
                for (offset, club) in chunk {
                    group.addTask { (offset, try await self.hydrateClubImage(club)) }
                }
                var results: [(Int, APIClub)] = []
                for try await result in group { results.append(result) }
                return results.sorted { $0.0 < $1.0 }.map(\.1)
            }
            hydrated.append(contentsOf: values)
        }
        return hydrated
    }

    /// Every mutation runs through here.
    ///
    /// Nothing debounced these: "Promote to admin" had no in-flight guard at all, so two
    /// taps were two POSTs, and a reader taps again when a button has not visibly moved
    /// yet. A key already in flight — or one that landed a moment ago — is dropped
    /// instead of sent.
    ///
    /// Dropped throws `CancellationError`, which every club call site already swallows in
    /// silence. That is deliberate: a repeat the app chose not to send is not a failure
    /// and must not raise a notice, and it must not fire a success toast either.
    func command<Value>(
        _ key: String,
        _ work: () async throws -> Value
    ) async throws -> Value {
        guard !inFlight.contains(key) else { throw CancellationError() }
        if let landed = settled[key], Date().timeIntervalSince(landed) < Self.commandCooldown {
            throw CancellationError()
        }

        inFlight.insert(key)
        defer {
            inFlight.remove(key)
            let now = Date()
            // A cooldown, not a history: anything past it is dropped on the way through.
            settled = settled.filter { now.timeIntervalSince($0.value) < Self.commandCooldown }
        }

        let value = try await work()
        settled[key] = Date()
        return value
    }

    private func acceptCommand<Value>(_ work: () async throws -> Value) async throws -> Value {
        guard activeAccepts == 0 else { throw CancellationError() }
        activeAccepts = 1
        maxConcurrentAccepts = max(maxConcurrentAccepts, activeAccepts)
        defer { activeAccepts = 0 }
        return try await work()
    }

    func listClubs() async throws -> [APIClub] {
        let responses = try await listClubItems()
        return try await hydrateClubImages(responses.map { $0.club.asAPIClub() })
    }

    private func listClubItems() async throws -> [APIClubListItemResponse] {
        try await client.get(
            path: "v1/clubs",
            response: [APIClubListItemResponse].self,
            authenticated: true
        ).value
    }

    /// The list endpoint carries the bounded member/book/reader summary needed by the
    /// collection surfaces. Full memberships, ClubBooks, and readings remain a detail-only
    /// fetch, so entering a Club can reconcile its complete snapshot without making the list
    /// fan out once per Club.
    func fetchClubSummaries() async throws -> ClubSummaryFetch {
        let items = try await listClubItems()
        return ClubSummaryFetch(
            summaries: items.map { $0.asSummary() },
            snapshots: [:]
        )
    }

    /// Compatibility wrapper for callers that only need the list projection. It is
    /// intentionally cache-free: a caller that is not holding the LibraryStore
    /// generation cannot publish stale detail snapshots.
    func listClubSummaries() async throws -> [ClubSummary] {
        let result = try await fetchClubSummaries()
        return result.summaries
    }

    /// Everything one club's detail screen shows, in one concurrent fetch.
    private func snapshot(of club: APIClub) async -> ClubSnapshot {
        let loadEpoch = clubBookMutationEpochs[club.id] ?? 0
        let loadGeneration = beginClubBookCollectionLoad(for: club.id)
        async let membershipRequest = memberships(clubID: club.id)
        async let booksRequest = clubBooksResult(
            clubID: club.id,
            loadGeneration: loadGeneration
        )
        async let readingsRequest = readings(clubID: club.id)

        let membershipResult = try? await membershipRequest
        let booksResult = try? await booksRequest

        return ClubSnapshot(
            club: club,
            memberships: membershipResult?.memberships ?? [],
            membershipPolicy: membershipResult?.policy,
            clubBookPolicy: booksResult?.policy,
            clubBookLoadEpoch: loadEpoch,
            clubBookLoadGeneration: loadGeneration,
            books: booksResult?.clubBooks ?? [],
            readings: (try? await readingsRequest) ?? []
        )
    }

    /// What the club list already paid for. The detail screen seeds from this and refreshes
    /// behind it, rather than opening on a skeleton over data the app is holding already.
    func snapshot(for clubID: String) -> ClubSnapshot? { snapshots[clubID] }

    /// Returns detail projections that already contain this catalogue book. Personal
    /// library mutations use this small index to reconcile only the Club screens that can
    /// be affected, while the list projection is refreshed separately.
    func loadedSnapshotIDs(matching book: APIBook) -> [String] {
        snapshots.compactMap { clubID, snapshot in
            guard !invalidatedSnapshotIDs.contains(clubID) else { return nil }
            return snapshot.books.contains(where: { clubBook in
                clubBook.book.id == book.id ||
                    (clubBook.book.source == book.source &&
                        clubBook.book.externalId?.isEmpty == false &&
                        clubBook.book.externalId == book.externalId)
            }) ? clubID : nil
        }
        .sorted()
    }

    /// Fetches one coherent Club projection for a detail surface or a mutation
    /// reconciliation. Unlike the list fan-out, any failed request is surfaced so a
    /// caller cannot mistake a partial snapshot for authoritative state.
    func fetchSnapshot(for clubID: String, force: Bool = false) async throws -> ClubSnapshot {
        if force {
            snapshotTasks[clubID]?.cancel()
            snapshotTasks.removeValue(forKey: clubID)
            snapshotTaskGenerations.removeValue(forKey: clubID)
        } else if let task = snapshotTasks[clubID] {
            return try await task.value
        }

        nextSnapshotTaskGeneration &+= 1
        let taskGeneration = nextSnapshotTaskGeneration
        let loadGeneration = beginClubBookCollectionLoad(for: clubID)
        let task = Task { @MainActor [weak self] in
            guard let self else { throw ClubServiceError.unavailable }
            return try await self.fetchSnapshotUncoalesced(
                for: clubID,
                requestedLoadGeneration: loadGeneration
            )
        }
        snapshotTasks[clubID] = task
        snapshotTaskGenerations[clubID] = taskGeneration
        do {
            let snapshot = try await task.value
            if snapshotTaskGenerations[clubID] == taskGeneration {
                snapshotTasks.removeValue(forKey: clubID)
                snapshotTaskGenerations.removeValue(forKey: clubID)
            }
            return snapshot
        } catch {
            if snapshotTaskGenerations[clubID] == taskGeneration {
                snapshotTasks.removeValue(forKey: clubID)
                snapshotTaskGenerations.removeValue(forKey: clubID)
            }
            throw error
        }
    }

    private func fetchSnapshotUncoalesced(
        for clubID: String,
        requestedLoadGeneration: UInt64? = nil
    ) async throws -> ClubSnapshot {
        let loadEpoch = clubBookMutationEpochs[clubID] ?? 0
        let loadGeneration = requestedLoadGeneration ?? beginClubBookCollectionLoad(for: clubID)
        async let clubRequest = club(id: clubID)
        async let membershipRequest = memberships(clubID: clubID)
        async let booksRequest = clubBooksResult(
            clubID: clubID,
            loadGeneration: loadGeneration
        )
        async let readingsRequest = readings(clubID: clubID)

        let membershipResult = try await membershipRequest
        let booksResult = try await booksRequest
        return ClubSnapshot(
            club: try await clubRequest,
            memberships: membershipResult.memberships,
            membershipPolicy: membershipResult.policy,
            clubBookPolicy: booksResult.policy,
            clubBookLoadEpoch: loadEpoch,
            clubBookLoadGeneration: loadGeneration,
            books: booksResult.clubBooks,
            readings: try await readingsRequest
        )
    }

    /// Refreshes one cached detail projection. `force` is used after a personal mutation
    /// so a request that began before the mutation cannot be returned from the coalescing
    /// dictionary as if it were the post-mutation state.
    func refreshSnapshot(for clubID: String, force: Bool = false) async throws -> ClubSnapshot? {
        guard !invalidatedSnapshotIDs.contains(clubID) else { return nil }
        let fetched = try await fetchSnapshot(for: clubID, force: force)
        guard !invalidatedSnapshotIDs.contains(clubID) else { return nil }
        return store(fetched)
    }

    func clubBookLoadEpoch(for clubID: String) -> UInt64 {
        clubBookMutationEpochs[clubID] ?? 0
    }

    func clubBookLoadGeneration(for clubID: String) -> UInt64 {
        clubBookLoadGenerations[clubID] ?? 0
    }

    /// Marks the instant a ClubBook collection load begins. The caller passes this
    /// token through to the eventual snapshot so completion order cannot determine
    /// which concurrent response is published.
    @discardableResult
    func beginClubBookCollectionLoad(for clubID: String) -> UInt64 {
        let next = (clubBookLoadGenerations[clubID] ?? 0) &+ 1
        clubBookLoadGenerations[clubID] = next
        return next
    }

    private func acceptsClubBookLoad(_ snapshot: ClubSnapshot) -> Bool {
        guard let generation = snapshot.clubBookLoadGeneration,
              let latestGeneration = clubBookLoadGenerations[snapshot.club.id] else {
            return true
        }
        return generation >= latestGeneration
    }

    @discardableResult
    func store(_ snapshot: ClubSnapshot) -> ClubSnapshot {
        guard acceptsClubBookLoad(snapshot),
              !invalidatedSnapshotIDs.contains(snapshot.club.id) else {
            return snapshots[snapshot.club.id] ?? snapshot
        }

        if snapshot.club.isRestricted {
            // A fresh masking response retires any locally selected artwork. The
            // restricted projection must win over an image loaded before access changed.
            ClubImageCache.shared.remove(for: snapshot.club.id)
        }

        reconcilePostMutationCollection(snapshot)
        let reconciled = applyingMemberOverlays(to: applyingClubBookOverlays(to: snapshot))
        snapshots[snapshot.club.id] = reconciled
        return reconciled
    }

    /// Stores a list response while allowing a caller that just completed a
    /// mutation to retire the matching overlay/tombstone when the server agrees.
    /// A response that still contains the old row remains fenced by the overlay.
    @discardableResult
    func storeAuthoritative(
        _ snapshot: ClubSnapshot,
        reconciledClubBookID: String? = nil,
        deletedClubBookID: String? = nil
    ) -> ClubSnapshot {
        guard acceptsClubBookLoad(snapshot),
              !invalidatedSnapshotIDs.contains(snapshot.club.id) else {
            return snapshots[snapshot.club.id] ?? snapshot
        }

        if let reconciledClubBookID,
           snapshot.books.contains(where: { $0.id == reconciledClubBookID }) {
            let key = bookKey(snapshot.club.id, reconciledClubBookID)
            clubBookOverlays.removeValue(forKey: key)
            clubBookOverlayEpochs.removeValue(forKey: key)
        }

        if let deletedClubBookID,
           clubBookTombstones.contains(bookKey(snapshot.club.id, deletedClubBookID)),
           !snapshot.books.contains(where: { $0.id == deletedClubBookID }) {
            let key = bookKey(snapshot.club.id, deletedClubBookID)
            clubBookTombstones.remove(key)
            clubBookTombstoneEpochs.removeValue(forKey: key)
            clubBookOverlays.removeValue(forKey: key)
            clubBookOverlayEpochs.removeValue(forKey: key)
        }

        return store(snapshot)
    }

    /// Installs the exact object returned by archive/unarchive and records the
    /// overlay before any follow-up refresh begins.
    @discardableResult
    func adoptReturnedClubBook(_ returned: APIClubBook, clubID: String) -> ClubSnapshot? {
        guard returned.clubId == clubID,
              let current = snapshots[clubID],
              let replaced = current.replacingClubBook(returned, matching: returned.id) else {
            return nil
        }

        let key = bookKey(clubID, returned.id)
        clubBookTombstones.remove(key)
        clubBookTombstoneEpochs.removeValue(forKey: key)
        clubBookOverlays[key] = returned
        clubBookOverlayEpochs[key] = advanceClubBookMutationEpoch(for: clubID)
        snapshots[clubID] = replaced
        return replaced
    }

    /// Installs the exact response from a successful create command and fences older
    /// collection responses with the same overlay mechanism as archive/unarchive.
    @discardableResult
    func adoptCreatedClubBook(_ returned: APIClubBook, clubID: String) -> ClubSnapshot? {
        guard returned.clubId == clubID,
              let current = snapshots[clubID],
              let inserted = current.insertingClubBook(returned) else {
            return nil
        }

        let key = bookKey(clubID, returned.id)
        let mutationEpoch = advanceClubBookMutationEpoch(for: clubID)
        clubBookTombstones.remove(key)
        clubBookTombstoneEpochs.removeValue(forKey: key)
        clubBookOverlays[key] = returned
        clubBookOverlayEpochs[key] = mutationEpoch
        snapshots[clubID] = inserted
        return inserted
    }

    /// Installs the exact response from pending Shared Reading selection before the
    /// eventual-consistency refresh begins. A later successful GET may replace it;
    /// callers re-apply this response after that GET so the accepted selection cannot
    /// regress to the old pending state.
    @discardableResult
    func adoptReturnedClubReading(
        _ returned: APIClubReading,
        matching expected: APIClubReading,
        clubID: String
    ) -> ClubSnapshot? {
        guard let current = snapshots[clubID],
              let installed = current.installingClubReading(returned, matching: expected) else {
            return nil
        }

        snapshots[clubID] = installed
        return installed
    }

    /// Marks a ClubBook deleted only after the transport has accepted its 204.
    /// The tombstone remains until a newer collection response confirms absence.
    @discardableResult
    func adoptDeletedClubBook(clubID: String, clubBookID: String) -> ClubSnapshot? {
        let mutationEpoch = advanceClubBookMutationEpoch(for: clubID)
        let key = bookKey(clubID, clubBookID)
        guard let current = snapshots[clubID] else {
            clubBookTombstones.insert(key)
            clubBookTombstoneEpochs[key] = mutationEpoch
            return nil
        }

        clubBookOverlays.removeValue(forKey: key)
        clubBookOverlayEpochs.removeValue(forKey: key)
        clubBookTombstones.insert(key)
        clubBookTombstoneEpochs[key] = mutationEpoch
        let removed = current.removingClubBook(id: clubBookID)
        snapshots[clubID] = removed
        return removed
    }

    private func bookKey(_ clubID: String, _ clubBookID: String) -> String {
        "\(clubID):\(clubBookID)"
    }

    private func advanceClubBookMutationEpoch(for clubID: String) -> UInt64 {
        let next = (clubBookMutationEpochs[clubID] ?? 0) &+ 1
        clubBookMutationEpochs[clubID] = next
        return next
    }

    /// A request carrying an epoch from before a mutation is fenced by the
    /// overlay/tombstone. A request carrying the current epoch started after the
    /// mutation and is allowed to reconcile it, including an external opposite state.
    private func reconcilePostMutationCollection(_ snapshot: ClubSnapshot) {
        guard let requestEpoch = snapshot.clubBookLoadEpoch else { return }
        let clubID = snapshot.club.id
        let prefix = "\(clubID):"

        let overlayKeys = clubBookOverlayEpochs.keys.filter { $0.hasPrefix(prefix) }
        for key in overlayKeys {
            guard let overlayEpoch = clubBookOverlayEpochs[key],
                  overlayEpoch <= requestEpoch,
                  let bookID = key.split(separator: ":", maxSplits: 1).last,
                  snapshot.books.contains(where: { $0.id == String(bookID) }) else { continue }
            clubBookOverlays.removeValue(forKey: key)
            clubBookOverlayEpochs.removeValue(forKey: key)
        }

        let tombstoneKeys = clubBookTombstoneEpochs.keys.filter { $0.hasPrefix(prefix) }
        for key in tombstoneKeys {
            guard let tombstoneEpoch = clubBookTombstoneEpochs[key],
                  tombstoneEpoch <= requestEpoch,
                  let bookID = key.split(separator: ":", maxSplits: 1).last,
                  !snapshot.books.contains(where: { $0.id == String(bookID) }) else { continue }
            clubBookTombstones.remove(key)
            clubBookTombstoneEpochs.removeValue(forKey: key)
        }
    }

    private func applyingClubBookOverlays(to snapshot: ClubSnapshot) -> ClubSnapshot {
        var books = snapshot.books.filter {
            !clubBookTombstones.contains(bookKey(snapshot.club.id, $0.id))
        }

        for (key, overlay) in clubBookOverlays {
            let parts = key.split(separator: ":", maxSplits: 1).map(String.init)
            guard parts.first == snapshot.club.id,
                  let index = books.firstIndex(where: { $0.id == overlay.id }) else { continue }
            books[index] = overlay
        }

        return ClubSnapshot(
            club: snapshot.club,
            memberships: snapshot.memberships,
            membershipPolicy: snapshot.membershipPolicy,
            clubBookPolicy: snapshot.clubBookPolicy,
            clubBookLoadEpoch: snapshot.clubBookLoadEpoch,
            clubBookLoadGeneration: snapshot.clubBookLoadGeneration,
            books: books,
            readings: snapshot.readings
        )
    }

    /// Publishes an authoritative Club mutation without discarding the detail data that
    /// is still visible while memberships, ClubBooks, and ClubReadings refresh.
    func applyUpdatedClub(_ club: APIClub) {
        let existing = snapshots[club.id]
        store(
            ClubSnapshot(
                club: club,
                memberships: existing?.memberships ?? [],
                membershipPolicy: existing?.membershipPolicy,
                clubBookPolicy: existing?.clubBookPolicy,
                clubBookLoadEpoch: existing?.clubBookLoadEpoch,
                clubBookLoadGeneration: existing?.clubBookLoadGeneration,
                books: existing?.books ?? [],
                readings: existing?.readings ?? []
            )
        )
    }

    /// Publishes a list's detail cache only after `LibraryStore` has accepted the same
    /// request generation. Invalidated clubs stay absent even if an old response lands.
    func storeSnapshots(_ snapshots: [String: ClubSnapshot]) {
        for snapshot in snapshots.values {
            store(snapshot)
        }
    }

    /// Publishes an accepted member action to the cached Club so every screen that reads
    /// the snapshot agrees, even when the follow-up refresh fails. `nil` means removed.
    @discardableResult
    func applyMemberChange(
        clubID: String,
        membershipID: String,
        updated: APIClubMembership?
    ) -> ClubSnapshot? {
        guard let snapshot = snapshots[clubID] else { return nil }
        if let updated, !snapshot.memberships.contains(where: { $0.id == updated.id }) {
            return snapshot
        }
        memberOverlays["\(clubID):\(membershipID)"] = .some(updated)
        let next = applyingMemberOverlays(to: snapshot)
        snapshots[clubID] = next
        return next
    }

    /// Re-applies every unretired member action to a roster, retiring the ones the
    /// roster already agrees with.
    private func applyingMemberOverlays(to snapshot: ClubSnapshot) -> ClubSnapshot {
        let clubID = snapshot.club.id
        let prefix = "\(clubID):"
        var memberships = snapshot.memberships
        var policy = snapshot.membershipPolicy
        for (key, overlay) in memberOverlays where key.hasPrefix(prefix) {
            let membershipID = String(key.dropFirst(prefix.count))
            guard let index = memberships.firstIndex(where: { $0.id == membershipID }) else {
                memberOverlays.removeValue(forKey: key)
                continue
            }
            if let overlay {
                if memberships[index].role == overlay.role, memberships[index].state == overlay.state {
                    memberOverlays.removeValue(forKey: key)
                } else {
                    memberships[index] = overlay
                }
            } else {
                memberships.remove(at: index)
                if let current = policy, let total = current.totalMemberships {
                    policy = ClubMembershipPolicy(
                        maxMembershipsPerClub: current.maxMembershipsPerClub,
                        totalMemberships: max(0, total - 1)
                    )
                }
            }
        }
        return ClubSnapshot(
            club: snapshot.club,
            memberships: memberships,
            membershipPolicy: policy,
            clubBookPolicy: snapshot.clubBookPolicy,
            clubBookLoadEpoch: snapshot.clubBookLoadEpoch,
            clubBookLoadGeneration: snapshot.clubBookLoadGeneration,
            books: snapshot.books,
            readings: snapshot.readings
        )
    }

    func forgetSnapshot(for clubID: String) {
        snapshotTasks[clubID]?.cancel()
        snapshotTasks.removeValue(forKey: clubID)
        snapshotTaskGenerations.removeValue(forKey: clubID)
        snapshots[clubID] = nil
        memberOverlays = memberOverlays.filter { !$0.key.hasPrefix("\(clubID):") }
        invalidatedSnapshotIDs.insert(clubID)
        let prefix = "\(clubID):"
        clubBookOverlays = clubBookOverlays.filter { !$0.key.hasPrefix(prefix) }
        clubBookTombstones = clubBookTombstones.filter { !$0.hasPrefix(prefix) }
        clubBookOverlayEpochs = clubBookOverlayEpochs.filter { !$0.key.hasPrefix(prefix) }
        clubBookTombstoneEpochs = clubBookTombstoneEpochs.filter { !$0.key.hasPrefix(prefix) }
        clubBookMutationEpochs[clubID] = nil
        clubBookLoadGenerations[clubID] = nil
    }

    /// A successful, explicit invitation acceptance is the only operation allowed to
    /// make a removed club eligible for the cache again.
    func allowSnapshot(for clubID: String) {
        invalidatedSnapshotIDs.remove(clubID)
    }

    /// Lifecycle mutations retain their caller-owned id all the way to the contract
    /// adapter. Close and reopen deliberately use separate command keys so a stale
    /// close cannot suppress a later, explicit reopen intent.
    func closeClub(id: String, mutationID: String) async throws -> APIClub {
        try await command("closeClub:\(id)") {
            try await self.hydrateClubImage(
                self.contractService.closeClub(
                    clubID: id,
                    clientMutationId: mutationID
                )
            )
        }
    }

    func reopenClub(id: String, mutationID: String) async throws -> APIClub {
        try await command("reopenClub:\(id)") {
            try await self.hydrateClubImage(
                self.contractService.reopenClub(
                    clubID: id,
                    clientMutationId: mutationID
                )
            )
        }
    }

    /// Label-compatible aliases for callers that use the transport vocabulary. The
    /// public lifecycle seam remains `id`/`mutationID`, while older feature seams can
    /// migrate without generating a second mutation key or UUID.
    func closeClub(clubID: String, clientMutationId: String) async throws -> APIClub {
        try await closeClub(id: clubID, mutationID: clientMutationId)
    }

    func reopenClub(clubID: String, clientMutationId: String) async throws -> APIClub {
        try await reopenClub(id: clubID, mutationID: clientMutationId)
    }

    /// Permanent departure is keyed only by Club ID. The caller owns the mutation ID
    /// so a connectivity retry can replay the exact same intent; `command` suppresses
    /// duplicate taps while the request is active without manufacturing a replacement
    /// UUID.
    func leaveClub(id: String, mutationID: String) async throws {
        try await command("leaveClub:\(id)") {
            try await self.contractService.leaveClub(
                clubID: id,
                clientMutationId: mutationID
            )
        }
    }

    /// Operation-ID-shaped spelling retained for transport-facing callers.
    func leaveClub(clubID: String, clientMutationId: String) async throws {
        try await leaveClub(id: clubID, mutationID: clientMutationId)
    }

    /// Ownership preview is read-only evidence at one point in time. It must not
    /// share the mutation cooldown: selecting a different candidate needs an
    /// independent request even when another preview just completed.
    func previewOwnershipTransfer(
        clubID: String,
        candidateMembershipID: String
    ) async throws -> OwnershipTransferPreview {
        try await contractService.previewOwnershipTransfer(
            clubID: clubID,
            candidateMembershipID: candidateMembershipID
        )
    }

    /// The caller owns the mutation ID so an ambiguous connectivity retry can
    /// replay the same intent. Duplicate suppression is scoped to Club/candidate,
    /// while a different candidate remains a distinct command.
    func transferOwnership(
        clubID: String,
        candidateMembershipID: String,
        mutationID: String
    ) async throws -> OwnershipTransferResult {
        try await command("ownershipTransfer:\(clubID):\(candidateMembershipID)") {
            try await self.contractService.transferOwnership(
                clubID: clubID,
                candidateMembershipID: candidateMembershipID,
                mutationID: mutationID
            )
        }
    }

    /// Operation-ID aliases for feature callers that still use the contract's
    /// `previewClubOwnershipTransfer` / `transferClubOwnership` naming.
    func previewClubOwnershipTransfer(
        clubID: String,
        candidateMembershipID: String
    ) async throws -> OwnershipTransferPreview {
        try await previewOwnershipTransfer(
            clubID: clubID,
            candidateMembershipID: candidateMembershipID
        )
    }

    func transferClubOwnership(
        clubID: String,
        candidateMembershipID: String,
        clientMutationId: String
    ) async throws -> OwnershipTransferResult {
        try await transferOwnership(
            clubID: clubID,
            candidateMembershipID: candidateMembershipID,
            mutationID: clientMutationId
        )
    }

    func createClub(name: String, description: String?, image: String? = nil, readingMode: ClubReadingMode = .freeChoice, sharedReadingDurationDays: Int? = nil, lateJoinPolicy: ClubLateJoinPolicy? = nil, allowsReadingImport: Bool? = nil) async throws -> APIClub {
        try await command("createClub:\(name)") {
            let response = try await client.post(
                path: "v1/clubs",
                body: ClubMutationRequest(
                    name: name,
                    description: description,
                    image: image,
                    clientMutationId: UUID().uuidString,
                    readingMode: readingMode.rawValue,
                    sharedReadingDurationDays: sharedReadingDurationDays,
                    lateJoinPolicy: lateJoinPolicy?.rawValue,
                    allowsReadingImport: allowsReadingImport
                ),
                response: APICreateClubResponse.self,
                authenticated: true
            )
            return try await self.hydrateClubImage(response.value.asAPIClub())
        }
    }

    func updateClub(
        id: String,
        name: String? = nil,
        description: String?? = nil,
        image: String?? = nil,
        allowsReadingImport: Bool? = nil,
        readingMode: ClubReadingMode? = nil,
        sharedReadingDurationDays: Int? = nil,
        lateJoinPolicy: ClubLateJoinPolicy? = nil
    ) async throws -> APIClub {
        try await command("updateClub:\(id)") {
            let updated = try await client.patch(
                path: "v1/clubs/\(id)",
                body: ClubUpdateRequest(
                    name: name,
                    description: description,
                    image: image,
                    allowsReadingImport: allowsReadingImport,
                    clientMutationId: UUID().uuidString,
                    readingMode: readingMode,
                    sharedReadingDurationDays: sharedReadingDurationDays,
                    lateJoinPolicy: lateJoinPolicy
                ),
                response: APIClubSuccessResponse.self,
                authenticated: true
            ).value.asAPIClub()
            return try await self.hydrateClubImage(updated)
        }
    }

    func club(id: String) async throws -> APIClub {
        let response = try await client.get(
            path: "v1/clubs/\(id)",
            response: APIClubSuccessResponse.self,
            authenticated: true
        )
        return try await hydrateClubImage(response.value.asAPIClub())
    }

    func memberships(clubID: String) async throws -> ClubMembershipsResult {
        let response = try await client.get(
            path: "v1/clubs/\(clubID)/memberships",
            response: APIClubMembershipsResponse.self,
            authenticated: true
        ).value

        return ClubMembershipsResult(
            memberships: response.memberships,
            policy: response.policy
        )
    }

    func clubBooksResult(
        clubID: String,
        loadGeneration: UInt64? = nil
    ) async throws -> ClubBooksResult {
        if loadGeneration == nil {
            _ = beginClubBookCollectionLoad(for: clubID)
        }
        var page = 1
        var clubBooks: [APIClubBook] = []
        var policy: ClubBookPolicy?
        while true {
            let response = try await client.get(
                path: "v1/clubs/\(clubID)/club-books",
                query: [
                    URLQueryItem(name: "page", value: String(page)),
                    URLQueryItem(name: "limit", value: "100")
                ],
                response: APIClubBooksPage.self,
                authenticated: true
            ).value
            clubBooks.append(contentsOf: response.clubBooks)
            if let responsePolicy = response.policy {
                policy = responsePolicy
            }
            guard response.hasNextPage else { break }
            page += 1
        }

        return ClubBooksResult(
            clubBooks: clubBooks,
            policy: policy
        )
    }

    /// Compatibility projection for existing callers that only render rows.
    func books(clubID: String) async throws -> [APIClubBook] {
        let result = try await clubBooksResult(clubID: clubID)
        return result.clubBooks
    }

    /// Operation-shaped compatibility alias for callers that only render rows.
    func listClubBooks(clubID: String) async throws -> [APIClubBook] {
        try await books(clubID: clubID)
    }

    /// What the Club said about one of its books.
    ///
    /// Ratings and progress come from `listClubBookShared`; the current contract keeps
    /// public note text on its own paginated `listClubBookAnnotations` operation. Join
    /// the two projections here so the view remains independent of transport details.
    func shared(clubID: String, clubBookID: String) async throws -> [APIClubBookShared] {
        let shared = try await client.get(
            path: "v1/clubs/\(clubID)/club-books/\(clubBookID)/shared",
            response: [APIClubBookShared].self,
            authenticated: true
        ).value

        let annotations = try await listClubBookAnnotations(
            clubID: clubID,
            clubBookID: clubBookID
        )
        let sharedMemberships = Set(shared.map(\.membershipId))
        let annotationsByMembership = Dictionary(grouping: annotations) { $0.membershipId }

        var merged = shared.map { member in
            // The annotations endpoint may carry a fresher restriction projection than
            // the shared metadata response. Once the server masks a profile, discard
            // the identity that may still be present in the other response.
            let memberAnnotations = annotationsByMembership[member.membershipId] ?? []
            let profile = memberAnnotations.first(where: { $0.profileRestricted })?.user
                ?? memberAnnotations.first?.user
            let notesRestricted = member.notesRestricted
                || memberAnnotations.contains(where: { $0.notesRestricted })
            let notes = memberAnnotations
                .filter { !$0.notesRestricted }
                .compactMap(\.text)

            return APIClubBookShared(
                membershipId: member.membershipId,
                user: profile ?? member.user,
                rating: member.rating,
                notes: notes,
                trackedPages: member.trackedPages,
                notesRestricted: notesRestricted,
                annotations: memberAnnotations
            )
        }

        // An annotation author can be absent from the shared metadata projection
        // (for example, a restricted member with no active reading). Keep that public
        // note visible with the identity carried by the annotation, while leaving
        // rating/progress unknown instead of manufacturing values.
        var unknownMembershipOrder: [String] = []
        for annotation in annotations where !sharedMemberships.contains(annotation.membershipId)
            && !unknownMembershipOrder.contains(annotation.membershipId) {
            unknownMembershipOrder.append(annotation.membershipId)
        }
        for membershipID in unknownMembershipOrder {
            guard let memberAnnotations = annotationsByMembership[membershipID] else { continue }
            guard let first = memberAnnotations.first else { continue }
            let notes = memberAnnotations
                .filter { !$0.notesRestricted }
                .compactMap(\.text)
            merged.append(APIClubBookShared(
                membershipId: membershipID,
                user: memberAnnotations.first(where: { $0.profileRestricted })?.user ?? first.user,
                rating: nil,
                notes: notes,
                trackedPages: nil,
                notesRestricted: memberAnnotations.contains(where: { $0.notesRestricted }),
                annotations: memberAnnotations
            ))
        }

        return merged
    }

    /// Public note annotations for one ClubBook. Follow every page because the vault
    /// renders the complete server order and the endpoint defaults to only twenty rows.
    func listClubBookAnnotations(
        clubID: String,
        clubBookID: String,
        pageLimit: Int = 1_000
    ) async throws -> [APIClubBookAnnotation] {
        guard pageLimit > 0 else { throw APIPaginationError.invalidPageLimit }
        let maximumPages = min(pageLimit, 1_000)
        var page = 1
        var collected: [APIClubBookAnnotation] = []

        while page <= maximumPages {
            let response = try await client.get(
                path: "v1/clubs/\(clubID)/club-books/\(clubBookID)/annotations",
                query: [
                    URLQueryItem(name: "page", value: String(page)),
                    URLQueryItem(name: "limit", value: "100")
                ],
                response: APIClubBookAnnotationsPage.self,
                authenticated: true
            ).value

            guard response.page == page else {
                throw ClubServiceError.malformedAnnotationsPage(
                    expected: page,
                    received: response.page
                )
            }
            let identities = response.items.map(\.annotationId)
            guard identities.allSatisfy({ !$0.isEmpty }),
                  Set(identities).count == identities.count,
                  collected.allSatisfy({ !identities.contains($0.annotationId) }) else {
                throw APIPaginationError.nonProgressingPage
            }
            collected.append(contentsOf: response.items)
            guard response.hasNextPage else { break }
            guard !response.items.isEmpty else {
                throw ClubServiceError.nonProgressingAnnotationsPage
            }
            guard page < maximumPages else {
                throw ClubServiceError.annotationPaginationLimitExceeded
            }
            page += 1
        }

        return collected
    }

    // MARK: PageReaction

    /// Club reactions use the same complete, bounded pagination contract as personal
    /// reactions. The route returns public projections; restricted content stays nil and
    /// is never reconstructed from the legacy annotation endpoint.
    func listClubBookReactions(
        clubID: String,
        clubBookID: String,
        pageLimit: Int = 1_000
    ) async throws -> [APIPageReaction] {
        guard pageLimit > 0 else { throw APIPaginationError.invalidPageLimit }
        let maximumPages = min(pageLimit, 1_000)
        var page = 1
        var collected: [APIPageReaction] = []
        var seenIDs = Set<String>()
        while page <= maximumPages {
            let pageResponse = try await client.get(
                path: "v1/clubs/\(clubID)/club-books/\(clubBookID)/reactions",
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
            guard response.hasNextPage else { break }
            guard !response.items.isEmpty else { throw APIPaginationError.nonProgressingPage }
            guard page < maximumPages else { throw APIPaginationError.safetyLimitExceeded }
            page += 1
        }
        return collected
    }

    func createClubBookPageReaction(
        clubID: String,
        clubBookID: String,
        page: Int,
        pageEnd: Int? = nil,
        content: PageReactionContent,
        visibility: PageReactionVisibility = .club,
        clubBookIDs: [String] = [],
        mutationID: String
    ) async throws -> APIPageReaction {
        guard page > 0, pageEnd.map({ $0 >= page && $0 > 0 }) ?? true else {
            throw UserBookAnnotationServiceError.invalidContent
        }
        let targets = visibility == .club && clubBookIDs.isEmpty ? [clubBookID] : clubBookIDs
        try validatePageReactionInput(
            page: page,
            pageEnd: pageEnd,
            content: content,
            visibility: visibility,
            clubBookIDs: targets
        )
        let response = try await client.post(
            path: "v1/clubs/\(clubID)/club-books/\(clubBookID)/pages/\(page)/reactions",
            body: CreatePageReactionRequest(
                content: content,
                bookPageEnd: pageEnd,
                visibility: visibility,
                clubBookIds: targets,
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

    func listClubBookPageReactions(
        clubID: String,
        clubBookID: String,
        page: Int,
        pageLimit: Int = 100
    ) async throws -> [APIPageReaction] {
        guard page > 0 else { throw UserBookAnnotationServiceError.invalidContent }
        guard pageLimit > 0 else { throw APIPaginationError.invalidPageLimit }
        let maximumPages = min(pageLimit, 1_000)
        var requestPage = 1
        var collected: [APIPageReaction] = []
        while requestPage <= maximumPages {
            let pageResponse = try await client.get(
                path: "v1/clubs/\(clubID)/club-books/\(clubBookID)/pages/\(page)/reactions",
                query: [
                    URLQueryItem(name: "page", value: String(requestPage)),
                    URLQueryItem(name: "limit", value: "100")
                ],
                response: APIPage<APIPageReaction>.self,
                authenticated: true
            )
            guard pageResponse.response.statusCode == 200 else {
                throw APIClientError.invalidResponse
            }
            let response = pageResponse.value
            guard response.page == requestPage else {
                throw APIPaginationError.malformedPage(expected: requestPage, received: response.page)
            }
            let ids = response.items.map(\.reactionId)
            guard ids.allSatisfy({ !$0.isEmpty }),
                  Set(ids).count == ids.count,
                  collected.allSatisfy({ !ids.contains($0.reactionId) }) else {
                throw APIPaginationError.nonProgressingPage
            }
            collected.append(contentsOf: response.items)
            guard response.hasNextPage else { break }
            guard !response.items.isEmpty else { throw APIPaginationError.nonProgressingPage }
            guard requestPage < maximumPages else { throw APIPaginationError.safetyLimitExceeded }
            requestPage += 1
        }
        return collected
    }

    func updateClubBookPageReaction(
        clubID: String,
        clubBookID: String,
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
            path: "v1/clubs/\(clubID)/club-books/\(clubBookID)/pages/\(page)/reactions/\(reactionID)",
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

    func deleteClubBookPageReaction(
        clubID: String,
        clubBookID: String,
        page: Int,
        reactionID: String,
        mutationID: String
    ) async throws {
        guard page > 0 else { throw UserBookAnnotationServiceError.invalidContent }
        let response = try await client.delete(
            path: "v1/clubs/\(clubID)/club-books/\(clubBookID)/pages/\(page)/reactions/\(reactionID)",
            body: PageReactionDeleteRequest(clientMutationId: mutationID),
            authenticated: true
        )
        guard response.statusCode == 204 else { throw APIClientError.invalidResponse }
    }

    func getClubBookPageReactionMedia(
        clubID: String,
        clubBookID: String,
        page: Int,
        reactionID: String
    ) async throws -> APIResponse<Data> {
        guard page > 0 else { throw UserBookAnnotationServiceError.invalidContent }
        return try await client.getData(
            path: "v1/clubs/\(clubID)/club-books/\(clubBookID)/pages/\(page)/reactions/\(reactionID)/media",
            authenticated: true
        )
    }

    func createClubBook(clubID: String, externalID: String) async throws -> APIClubBook {
        try await command("createClubBook:\(clubID):\(externalID)") {
            try await client.post(
                path: "v1/clubs/\(clubID)/club-books",
                body: ClubBookMutationRequest(
                    externalId: externalID,
                    clientMutationId: UUID().uuidString
                ),
                response: APIClubBook.self,
                authenticated: true
            ).value
        }
    }

    func createInvitation(
        clubID: String,
        clientMutationID: String? = nil
    ) async throws -> APIIssuedClubInvitation {
        let mutationID = clientMutationID ?? UUID().uuidString
        return try await command("createInvitation:\(clubID):\(mutationID)") {
            let response = try await client.post(
                path: "v1/clubs/\(clubID)/invitations",
                body: ClubInvitationRequest(clientMutationId: mutationID),
                response: APIIssuedClubInvitation.self,
                authenticated: true
            )
            guard response.response.statusCode == 200 || response.response.statusCode == 201 else {
                throw APIClientError.invalidResponse
            }
            return response.value
        }
    }

    func listInvitations(clubID: String) async throws -> [APIClubInvitation] {
        try await contractService.listClubInvitations(clubID: clubID)
    }

    /// One user intent owns one mutation ID. The command key is deliberately scoped to
    /// both club and invitation, so two different clubs can revoke independently while
    /// a second tap for the same row is suppressed until the first command settles.
    func revokeInvitation(
        clubID: String,
        invitationID: String,
        clientMutationID: String
    ) async throws -> APIClubInvitation {
        try await command("revokeInvitation:\(clubID):\(invitationID)") {
            try await self.contractService.revokeClubInvitation(
                clubID: clubID,
                invitationID: invitationID,
                clientMutationId: clientMutationID
            )
        }
    }

    func acceptInvitation(
        token: String,
        clientMutationID: String? = nil
    ) async throws -> APIClub {
        let token = token.trimmingCharacters(in: .whitespacesAndNewlines)
        guard InvitationTokenPolicy.isValid(token) else {
            throw ClubServiceError.emptyInvitationToken
        }

        let mutationID = clientMutationID ?? UUID().uuidString
        return try await acceptCommand {
            try await command("acceptInvitation:\(mutationID)") {
                let response = try await client.post(
                    path: "v1/club-invitations/\(token)/accept",
                    body: ClubCommandRequest(clientMutationId: mutationID),
                    response: APIClubSuccessResponse.self,
                    authenticated: true
                )
                guard response.response.statusCode == 200 || response.response.statusCode == 201 else {
                    throw APIClientError.invalidResponse
                }
                return try await self.hydrateClubImage(response.value.asAPIClub())
            }
        }
    }

    func readings(clubID: String) async throws -> [APIClubReading] {
        try await client.get(
            path: "v1/clubs/\(clubID)/readings",
            response: APIClubReadingsResponse.self,
            authenticated: true
        ).value.readings
    }

    /// Withdraws only the Club context. The caller owns the mutation ID so a
    /// connectivity retry repeats the same intent. The command gate is scoped to
    /// Club + reading, allowing unrelated Clubs/readings to proceed independently.
    /// The cached target supplies the expected membership and ClubBook identities;
    /// all three identities are checked before a response can reach a caller.
    func withdrawReading(
        clubID: String,
        readingID: String,
        mutationID: String
    ) async throws -> APIClubReading {
        try await command("withdrawClubReading:\(clubID):\(readingID)") {
            guard let snapshot = self.snapshots[clubID],
                  snapshot.club.id == clubID,
                  let expected = snapshot.readings.first(where: { $0.id == readingID }),
                  snapshot.viewerActiveReading(for: expected.clubBookId)?.id == readingID else {
                throw ClubServiceError.withdrawalTargetUnavailable
            }

            let returned = try await self.contractService.withdrawClubReading(
                clubID: clubID,
                readingID: readingID,
                clientMutationId: mutationID
            )

            guard returned.id == expected.id,
                  returned.clubMembershipId == expected.clubMembershipId,
                  returned.clubBookId == expected.clubBookId else {
                throw ClubServiceError.withdrawalResponseMismatch
            }
            return returned
        }
    }

    func deleteClub(id: String) async throws {
        try await command("deleteClub:\(id)") {
            _ = try await client.delete(
                path: "v1/clubs/\(id)",
                body: ClubCommandRequest(clientMutationId: UUID().uuidString),
                authenticated: true
            )
        }
    }

    func promoteMembership(clubID: String, membershipID: String) async throws -> APIClubMembership {
        try await changeMembership(
            clubID: clubID,
            membershipID: membershipID,
            action: .promote
        )
    }

    func demoteMembership(clubID: String, membershipID: String) async throws -> APIClubMembership {
        try await changeMembership(
            clubID: clubID,
            membershipID: membershipID,
            action: .demote
        )
    }

    /// Blocking keeps the seat. The server withdraws the member's open club readings and
    /// closes any invite they sent, then hands back the same membership with `state`
    /// flipped — which is why this returns a row and `removeMembership` does not.
    func blockMembership(clubID: String, membershipID: String) async throws -> APIClubMembership {
        try await changeMembership(
            clubID: clubID,
            membershipID: membershipID,
            action: .block
        )
    }

    func unblockMembership(clubID: String, membershipID: String) async throws -> APIClubMembership {
        try await changeMembership(
            clubID: clubID,
            membershipID: membershipID,
            action: .unblock
        )
    }

    func removeMembership(clubID: String, membershipID: String) async throws {
        try await command("membership:remove:\(clubID):\(membershipID)") {
            _ = try await client.post(
                path: "v1/clubs/\(clubID)/memberships/\(membershipID)/remove",
                body: ClubCommandRequest(clientMutationId: UUID().uuidString),
                authenticated: true
            )
        }
    }

    private func changeMembership(
        clubID: String,
        membershipID: String,
        action: MembershipAction
    ) async throws -> APIClubMembership {
        try await command("membership:\(action.rawValue):\(clubID):\(membershipID)") {
            try await client.post(
                path: "v1/clubs/\(clubID)/memberships/\(membershipID)/\(action.rawValue)",
                body: ClubCommandRequest(clientMutationId: UUID().uuidString),
                response: APIClubMembership.self,
                authenticated: true
            ).value
        }
    }

    func createClubReading(
        clubID: String,
        clubBookID: String,
        selection: ClubReadingSelection,
        readingRecordID: String? = nil
    ) async throws -> APIClubReading {
        try await command("createClubReading:\(clubID):\(clubBookID)") {
            try await client.post(
                path: "v1/clubs/\(clubID)/readings",
                body: ClubReadingRequest(
                    selection: selection.rawValue,
                    clubBookId: clubBookID,
                    readingRecordId: readingRecordID,
                    clientMutationId: UUID().uuidString
                ),
                response: APIClubReading.self,
                authenticated: true
            ).value
        }
    }
}

enum ClubReadingSelection: String, Hashable, Sendable {
    case startNew = "start_new"
    case importExisting = "import_existing"
}

private struct ClubReadingRequest: Encodable {
    let selection: String
    let clubBookId: String
    let readingRecordId: String?
    let clientMutationId: String

    private enum CodingKeys: String, CodingKey {
        case selection, clubBookId, readingRecordId, clientMutationId
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encode(selection, forKey: .selection)
        try container.encode(clubBookId, forKey: .clubBookId)
        try container.encodeIfPresent(readingRecordId, forKey: .readingRecordId)
        try container.encode(clientMutationId, forKey: .clientMutationId)
    }
}

// MARK: - Club list

/// The Clubs tab can make a local decision from the complete list already loaded for
/// the reader. Other entry points retain the server-side limit response as their final
/// authority.
func isClubCreationBlockedByFreeLimit(clubCount: Int) -> Bool {
    clubCount >= 2
}

/// The native, content-sized explanation shown when a Clubs-tab create or enter action
/// reaches the Free-tier limit. Artwork is decorative; all copy and the Coming soon tag
/// remain native so they can follow language, Dynamic Type, and accessibility settings.
struct ClubCreationLimitSheet: View {
    let copy: BookclubCopy

    @Environment(\.dismiss) private var dismiss
    @State private var contentHeight: CGFloat = 0

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: BookclubSpace.relatedSiblings) {
                ZStack(alignment: .topTrailing) {
                    Image("ClubLimitComingSoon")
                        .resizable()
                        .scaledToFit()
                        .frame(maxWidth: .infinity)
                        .accessibilityHidden(true)

                    HStack(spacing: BookclubSpace.micro) {
                        Image(systemName: "sparkles")
                            .bookclubIcon(BookclubIcon.xs)
                            .accessibilityHidden(true)
                        Text(copy.clubLimitSheetTag)
                            .bookclubText(.labelSm)
                    }
                    .foregroundStyle(BookclubColor.onPrimaryFixedVariant)
                    .padding(.horizontal, BookclubSpace.s1)
                    .padding(.vertical, BookclubSpace.tightGap)
                    .background(BookclubColor.primaryFixed, in: Capsule())
                    .padding(BookclubSpace.s1)
                    .accessibilityElement(children: .combine)
                }

                Text(copy.clubLimitSheetTitle)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .fixedSize(horizontal: false, vertical: true)
                    .accessibilityAddTraits(.isHeader)

                Text(copy.clubLimitSheetBody)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                Text(copy.clubLimitSheetTiming)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                Button {
                    dismiss()
                } label: {
                    Text(copy.clubLimitSheetCTA)
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
                .accessibilityLabel(copy.clubLimitSheetCTA)
            }
            .padding(.horizontal, BookclubSpace.pageHorizontalInset)
            .padding(.top, BookclubSpace.stackMd)
            .padding(.bottom, BookclubSpace.stackLg)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background {
                GeometryReader { proxy in
                    Color.clear.preference(
                        key: ClubCreationLimitSheetContentHeightKey.self,
                        value: proxy.size.height
                    )
                }
            }
        }
        .scrollIndicators(.hidden)
        .background(BookclubColor.surface.ignoresSafeArea())
        .onPreferenceChange(ClubCreationLimitSheetContentHeightKey.self) { height in
            contentHeight = height
        }
        .bookclubContentSizedSheet(contentHeight: contentHeight)
    }
}

private struct ClubCreationLimitSheetContentHeightKey: PreferenceKey {
    static let defaultValue: CGFloat = 0

    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) {
        value = max(value, nextValue())
    }
}

/// The in-picker explanation shown when a Club has reached its available-book limit.
/// The artwork is decorative; the localized tag and copy remain native and readable
/// with Dynamic Type and VoiceOver.
private struct ClubBookLimitExplanation: View {
    let copy: BookclubCopy

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.relatedSiblings) {
            ZStack(alignment: .topTrailing) {
                Image("ClubBookLimitComingSoon")
                    .resizable()
                    .scaledToFit()
                    .frame(maxWidth: .infinity)
                    .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.cover, style: .continuous))
                    .accessibilityHidden(true)

                HStack(spacing: BookclubSpace.micro) {
                    Image(systemName: "sparkles")
                        .bookclubIcon(BookclubIcon.xs)
                        .accessibilityHidden(true)
                    Text(copy.clubLimitSheetTag)
                        .bookclubText(.labelSm)
                }
                .foregroundStyle(BookclubColor.onPrimaryFixedVariant)
                .padding(.horizontal, BookclubSpace.s1)
                .padding(.vertical, BookclubSpace.tightGap)
                .background(BookclubColor.primaryFixed, in: Capsule())
                .padding(BookclubSpace.s1)
                .accessibilityElement(children: .combine)
            }

            Text(copy.clubBookLimitTitle)
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityAddTraits(.isHeader)

            Text(copy.clubBookLimitBody)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)

            Text(copy.clubBookLimitTiming)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

/// Clubs the reader belongs to. There is no public directory: this is the reader's own
/// small reading room, with creation and invite-driven membership handled separately.
struct ClubsView: View {
    let store: LibraryStore
    let invitationCoordinator: AppLinkCoordinator
    let onRequiresAuthentication: () -> Void
    let onEntered: (APIClub) -> Void

    @Environment(AppSettings.self) private var settings
    @Environment(BookclubToastCenter.self) private var toasts
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @State private var isShowingEnterClub = false
    @State private var isShowingClubLimit = false

    init(
        store: LibraryStore,
        invitationCoordinator: AppLinkCoordinator,
        onRequiresAuthentication: @escaping () -> Void = {},
        onEntered: @escaping (APIClub) -> Void = { _ in }
    ) {
        self.store = store
        self.invitationCoordinator = invitationCoordinator
        self.onRequiresAuthentication = onRequiresAuthentication
        self.onEntered = onEntered
    }

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    /// The two ways into a club, read as one lockup on a single baseline: the tonal pill
    /// for a link someone sent you, then the prominent create action. The pill carries the
    /// resting floating elevation so it separates from the scrolling list the way the
    /// squircle does instead of looking pasted on. Accessibility text sizes stack them,
    /// because by then the label needs more width than the row can spare.
    private var floatingActions: some View {
        HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
            Spacer(minLength: 0)

            if dynamicTypeSize.isBookclubAccessibilitySize {
                VStack(alignment: .trailing, spacing: BookclubSpace.stackSm) {
                    enterClubAction
                    createClubAction
                }
            } else {
                enterClubAction
                createClubAction
            }
        }
        .zIndex(1)
    }

    private var enterClubAction: some View {
        Button {
            if isClubCreationBlockedByFreeLimit(clubCount: store.clubs.count) {
                isShowingClubLimit = true
            } else {
                isShowingEnterClub = true
            }
        } label: {
            Label(copy.clubEnterAction, systemImage: "link")
        }
        .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md, fullWidth: false))
        .bookclubShadow(BookclubShadow.level1)
        .accessibilityLabel(copy.clubsEnterAccessibility)
    }

    private var createClubAction: some View {
        Group {
            if isClubCreationBlockedByFreeLimit(clubCount: store.clubs.count) {
                Button {
                    isShowingClubLimit = true
                } label: {
                    createClubActionLabel
                }
            } else {
                NavigationLink(value: AppRoute.createClub) {
                    createClubActionLabel
                }
            }
        }
        .buttonStyle(BookclubFloatingActionStyle(size: .prominent))
        .accessibilityLabel(copy.clubsCreateAccessibility)
        .accessibilityIdentifier("club.create.open")
    }

    private var createClubActionLabel: some View {
        BookclubFloatingActionLabel(
            systemImage: "plus",
            size: .prominent
        )
    }

    var body: some View {
        BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.zero) {
            HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                Text(copy.clubsTitle)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.onSurface)

                Spacer(minLength: 0)
            }

            Group {
                if store.clubs.isEmpty && store.isInitialLoad {
                    ClubsLoadingState(label: copy.clubsLoading)
                        .transition(.opacity)
                } else if store.loadFailed && store.clubs.isEmpty {
                    BookclubEmptyState(
                        title: copy.clubsLoadFailed,
                        message: copy.clubLoadFailed,
                        glyph: "wifi.exclamationmark",
                        accent: .sunset
                    ) {
                        Button(copy.clubRetry) { Task { await store.reload() } }
                            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                    }
                    .transition(.opacity)
                } else if store.clubs.isEmpty {
                    BookclubEmptyState(
                        title: copy.noClubsTitle,
                        message: copy.noClubsBody,
                        glyph: "person.2",
                        accent: .lagoon
                    ) {
                        NavigationLink(value: AppRoute.createClub) {
                            Text(copy.clubsCreateAction)
                        }
                        .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md, fullWidth: false))
                    }
                    .transition(.opacity)
                } else {
                    VStack(spacing: BookclubSpace.gutter) {
                        ForEach(store.clubs) { club in
                            NavigationLink(value: AppRoute.club(club.id)) {
                                ClubRow(
                                    club: club,
                                    copy: copy,
                                    joinFeedbackToken: store.clubJoinFeedback?.clubID == club.id
                                        ? store.clubJoinFeedback?.token
                                        : nil,
                                    onJoinFeedbackConsumed: { token in
                                        guard let feedback = store.clubJoinFeedback,
                                              feedback.token == token else { return }
                                        store.consumeClubJoinFeedback(feedback)
                                    }
                                )
                            }
                            .buttonStyle(.plain)
                        }
                    }
                    .transition(.opacity)
                }
            }
            .animation(reduceMotion ? nil : BookclubMotion.standard, value: store.isInitialLoad || store.isLoading)
            .animation(reduceMotion ? nil : BookclubMotion.standard, value: store.loadFailed)
            .animation(reduceMotion ? nil : BookclubMotion.standard, value: store.clubs.map(\.id))
        }
        .sheet(isPresented: $isShowingEnterClub) {
            EnterClubView(
                store: store,
                invitationCoordinator: invitationCoordinator,
                onCancelled: {
                    if let intentID = invitationCoordinator.pendingInvitationIntentID {
                        _ = invitationCoordinator.handleInvitationSheetDismiss(
                            expectedIntentID: intentID
                        )
                    }
                    invitationCoordinator.endManualPresentation()
                },
                onRequiresAuthentication: {
                    invitationCoordinator.releaseManualPresentationForAuthentication()
                    onRequiresAuthentication()
                }
            ) { club in
                invitationCoordinator.endManualPresentation()
                toasts.show(copy.clubJoinedToast(club.name))
                onEntered(club)
            }
            .onAppear { invitationCoordinator.beginManualPresentation() }
            .onDisappear {
                invitationCoordinator.endManualPresentation()
            }
        }
        .sheet(isPresented: $isShowingClubLimit) {
            ClubCreationLimitSheet(copy: copy)
        }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            floatingActions
                .padding(.trailing, BookclubSpace.containerMargin)
                .padding(.top, BookclubSpace.gutter)
                .padding(.bottom, BookclubSpace.stackSm)
        }
        .task { await store.loadIfNeeded() }
    }
}

struct EnterClubView: View {
    let store: LibraryStore
    let initialToken: String
    let expectedIntentID: UUID?
    let invitationCoordinator: AppLinkCoordinator
    let onCancelled: () -> Void
    let onRequiresAuthentication: () -> Void
    let onEntered: (APIClub) -> Void

    @Environment(AppSettings.self) private var settings
    @Environment(\.dismiss) private var dismiss
    @FocusState private var tokenIsFocused: Bool
    @State private var token = ""
    @State private var errorMessage: String?
    @State private var manualIntentID: UUID?
    @State private var isShowingClubLimit = false

    init(
        store: LibraryStore,
        initialToken: String = "",
        expectedIntentID: UUID? = nil,
        invitationCoordinator: AppLinkCoordinator,
        onCancelled: @escaping () -> Void = {},
        onRequiresAuthentication: @escaping () -> Void = {},
        onEntered: @escaping (APIClub) -> Void
    ) {
        self.store = store
        self.initialToken = initialToken
        self.expectedIntentID = expectedIntentID
        self.invitationCoordinator = invitationCoordinator
        self.onCancelled = onCancelled
        self.onRequiresAuthentication = onRequiresAuthentication
        self.onEntered = onEntered
        _token = State(initialValue: initialToken)
    }

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    private var trimmedToken: String {
        token.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    private var coordinatorIntentID: UUID? {
        expectedIntentID ?? manualIntentID
    }

    private var isRequestInFlight: Bool {
        invitationCoordinator.isAccepting
    }

    private var canEnter: Bool {
        guard !isRequestInFlight else { return false }
        guard InvitationTokenPolicy.normalizedManualValue(trimmedToken) != nil else {
            return false
        }
        if let coordinatorIntentID {
            return invitationCoordinator.isCurrentIntent(coordinatorIntentID)
                && invitationCoordinator.canAcceptCurrentInvitation
        }
        // A manual entry has not been adopted yet. Adoption and mutation-ID reservation
        // happen synchronously in `enterClub()` before a request can start.
        return invitationCoordinator.canAdoptManualInvitation && !trimmedToken.isEmpty
    }

    private var displayedErrorMessage: String? {
        if !trimmedToken.isEmpty,
           InvitationTokenPolicy.normalizedManualValue(trimmedToken) == nil,
           coordinatorIntentID == nil {
            return copy.clubEnterFailed(code: "INVALID_TOKEN")
        }

        if let coordinatorIntentID,
           invitationCoordinator.isCurrentIntent(coordinatorIntentID) {
            if let failure = invitationCoordinator.invitationFailure {
                return invitationFailureMessage(failure, copy: copy)
            }
            if case .failed = invitationCoordinator.acceptanceState {
                return copy.clubEnterFailed(code: nil, category: .unexpectedResponse)
            }
            if case .terminal = invitationCoordinator.acceptanceState {
                return copy.clubEnterFailed(
                    code: invitationCoordinator.invitationErrorCode,
                    category: .unexpectedResponse
                )
            }
        }
        return errorMessage
    }

    var body: some View {
        NavigationStack {
            BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
                Text(copy.clubEnterTitle)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(initialToken.isEmpty ? copy.clubEnterSubtitle : copy.clubInviteJoinBody)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                BookclubField(
                    label: copy.clubEnterTokenLabel,
                    placeholder: copy.clubEnterTokenPlaceholder,
                    text: $token,
                    isFocused: tokenIsFocused,
                    errorMessage: displayedErrorMessage,
                    keyboardType: .asciiCapable,
                    submitLabel: .go,
                    inputAutocapitalization: .never,
                    onSubmit: { enterClub() }
                )
                .focused($tokenIsFocused)
                .disabled(coordinatorIntentID != nil)

                Button {
                    enterClub()
                } label: {
                    ZStack {
                        Text(initialToken.isEmpty ? copy.clubEnterAction : copy.clubInviteJoinAction)
                            .opacity(isRequestInFlight ? 0 : 1)

                        if isRequestInFlight {
                            ProgressView()
                                .tint(BookclubColor.onPrimary)
                                .accessibilityLabel(copy.clubEntering)
                        }
                    }
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                .accessibilityLabel(
                    isRequestInFlight
                        ? copy.clubEntering
                        : (initialToken.isEmpty ? copy.clubEnterAction : copy.clubInviteJoinAction)
                )
                .disabled(!canEnter)
            }
            .navigationTitle(copy.clubEnterTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(copy.cancelAction) {
                        guard !isRequestInFlight else { return }
                        onCancelled()
                        dismiss()
                    }
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.primary)
                        .disabled(isRequestInFlight)
                }
            }
        }
        .onAppear { tokenIsFocused = true }
        .interactiveDismissDisabled(
            isRequestInFlight
                || invitationCoordinator.acceptanceState == .awaitingAuthentication
        )
        .onChange(of: invitationCoordinator.pendingInvitationIntentID) { _, _ in
            dismissIfManualIntentWasReplaced()
        }
        .onChange(of: invitationCoordinator.isAccepting) { _, _ in
            dismissIfManualIntentWasReplaced()
        }
        .onDisappear {
            if let intentID = coordinatorIntentID {
                _ = invitationCoordinator.handleInvitationSheetDismiss(
                    expectedIntentID: intentID
                )
            }
        }
        .onChange(of: invitationCoordinator.invitationErrorCode) { _, code in
            guard code == "USER_CLUB_LIMIT_REACHED",
                  let intentID = coordinatorIntentID,
                  invitationCoordinator.isCurrentIntent(intentID) else {
                return
            }
            isShowingClubLimit = true
        }
        .bookclubSheet([.medium, .large])
        .sheet(isPresented: $isShowingClubLimit) {
            ClubCreationLimitSheet(copy: copy)
        }
    }

    private func dismissIfManualIntentWasReplaced() {
        guard expectedIntentID == nil else { return }

        if let manualIntentID {
            guard invitationCoordinator.pendingInvitationIntentID != manualIntentID else {
                return
            }
        } else {
            guard invitationCoordinator.pendingInvitationIntentID != nil else { return }
        }

        guard !invitationCoordinator.isAccepting else { return }
        invitationCoordinator.endManualPresentation()
        dismiss()
    }

    private func enterClub() {
        guard InvitationTokenPolicy.normalizedManualValue(trimmedToken) != nil else {
            errorMessage = copy.clubEnterFailed(code: "INVALID_TOKEN")
            return
        }
        guard canEnter else { return }

        if isClubCreationBlockedByFreeLimit(clubCount: store.clubs.count) {
            isShowingClubLimit = true
            return
        }

        errorMessage = nil
        let intentID: UUID
        if let coordinatorIntentID {
            intentID = coordinatorIntentID
        } else {
            // Adoption and mutation-ID reservation happen synchronously in the same
            // main-actor turn as the button tap, before the coordinator can start a POST.
            guard let adopted = invitationCoordinator.adoptManualInvitation(token: trimmedToken) else {
                return
            }
            manualIntentID = adopted.id
            intentID = adopted.id
        }

        _ = invitationCoordinator.acceptCurrentInvitation(
            expectedIntentID: intentID,
            accept: { [store] token, mutationID in
                try await store.acceptClubInvitation(
                    token: token,
                    clientMutationID: mutationID
                )
            },
            reload: { [store] in
                // Accepting an invitation also triggers the backend's automatic
                // past-read imports. Refresh the whole product so the new member's
                // personal books and reading records are visible immediately.
                _ = await store.reload()
            },
            onRequiresAuthentication: onRequiresAuthentication,
            onAccepted: { club in
                onEntered(club)
                dismiss()
            },
            upsertAcceptedClub: { [store] club in
                store.upsertAcceptedClub(club)
            }
        )
    }
}

struct ClubsLoadingState: View {
    let label: String

    var body: some View {
        VStack(spacing: BookclubSpace.gutter) {
            ForEach(0..<3, id: \.self) { _ in
                BookclubCard(padding: BookclubSpace.cardPadding) {
                    HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                        BookclubSkeletonCover()
                        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                            BookclubSkeletonLine(.headlineSm)
                            BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6 * 2)
                            BookclubSkeletonLine(.bodyMd)
                                .padding(.top, BookclubSpace.s1)
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                    }
                }
            }
        }
        .bookclubSkeleton(label: label)
    }
}

private struct ClubRow: View {
    let club: ClubSummary
    let copy: BookclubCopy
    let joinFeedbackToken: UUID?
    let onJoinFeedbackConsumed: (UUID) -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var joinScale: CGFloat = 1

    private var displayName: String {
        club.isRestricted ? copy.clubRestrictedFallback : club.name
    }

    private var stateLabel: String {
        switch club.state {
        case .open: return copy.clubOpen
        case .closed, .unknown: return copy.clubClosed
        }
    }

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                if let reading = club.reading {
                    BookclubCover(title: reading.book.title, url: reading.book.coverURL, size: .sm)
                } else {
                    BookclubCoverPlaceholder(size: .sm)
                }

                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(displayName)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)
                        .fixedSize(horizontal: false, vertical: true)

                    Text(
                        club.memberCount > 0
                            ? (club.isOwner
                                ? "\(copy.clubMemberCount(club.memberCount)) · \(copy.clubOwnerBadge)"
                                : copy.clubMemberCount(club.memberCount))
                            : stateLabel
                    )
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)

                    if let reading = club.reading {
                        Text(reading.book.title)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .lineLimit(1)
                            .padding(.top, BookclubSpace.s1)
                    } else {
                        Text(club.bookCount == 0 ? copy.clubNoBooksYet : copy.clubNoBookYet)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .padding(.top, BookclubSpace.s1)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)

            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .scaleEffect(joinScale)
        .task(id: joinFeedbackToken) {
            guard let joinFeedbackToken else { return }
            if reduceMotion {
                joinScale = 1
                onJoinFeedbackConsumed(joinFeedbackToken)
                return
            }

            joinScale = BookclubMotion.clubJoinInitialScale
            withAnimation(BookclubMotion.burst) {
                joinScale = 1
            }
            try? await Task.sleep(for: .seconds(BookclubMotion.durationBurst))
            guard !Task.isCancelled else { return }
            onJoinFeedbackConsumed(joinFeedbackToken)
        }
    }
}

// MARK: - Create

struct CreateClubView: View {
    let store: LibraryStore
    var onCreated: ((String) -> Void)?

    @Environment(AppSettings.self) private var settings
    @Environment(\.dismiss) private var dismiss
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @FocusState private var focusedField: Field?
    @State private var name = ""
    @State private var description = ""
    @State private var pickedPhoto: PhotosPickerItem?
    @State private var clubImage: UIImage?
    @State private var clubImageReference: String?
    @State private var clubImageErrorMessage: String?
    @State private var isShowingRulesInfo = false
    @State private var allowsReadingImport = true
    @State private var readingMode = ClubReadingMode.sharedReading
    @State private var sharedReadingDurationDays = 30
    @State private var lateJoinPolicy = ClubLateJoinPolicy.joinCurrent
    @State private var isSaving = false
    @State private var errorMessage: String?

    private enum Field { case name, description }
    private typealias PolicyOption = ClubRuleChoiceOption

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        BookclubPage(flow: .form, backdrop: .none) {
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                Text(copy.clubCreateTitle)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(copy.clubCreateSubtitle)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
            }

            ClubImagePicker(
                copy: copy,
                selectedItem: $pickedPhoto,
                localImage: clubImage,
                remoteImage: nil,
                errorMessage: clubImageErrorMessage,
                onRemove: {
                    clubImage = nil
                    clubImageReference = nil
                    clubImageErrorMessage = nil
                }
            )

            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                BookclubField(
                    label: copy.clubNameLabel,
                    placeholder: copy.clubNamePlaceholder,
                    text: $name,
                    isFocused: focusedField == .name,
                    errorMessage: name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
                        && errorMessage != nil ? copy.enterName : nil,
                    textContentType: .name,
                    submitLabel: .next,
                    inputAutocapitalization: .sentences,
                    onSubmit: { focusedField = .description }
                )
                .focused($focusedField, equals: .name)
                .accessibilityIdentifier("club.create.name")

                BookclubField(
                    label: copy.clubDescriptionLabel,
                    placeholder: copy.clubDescriptionPlaceholder,
                    text: $description,
                    isFocused: focusedField == .description,
                    submitLabel: .return,
                    inputAutocapitalization: .sentences,
                    axis: .vertical,
                    lineLimit: 4...6,
                    minHeight: BookclubSpace.controlHeight * 2,
                    fieldAlignment: .topLeading
                )
                .focused($focusedField, equals: .description)
            }

            clubRules

            if let errorMessage {
                BookclubNotice(text: errorMessage, isError: true)
            }

            Button {
                Task { await save() }
            } label: {
                Text(copy.clubCreateSubmit)
            }
            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg, isLoading: isSaving))
            .accessibilityIdentifier("club.create.submit")
            .disabled(isSaving)
        }
        .navigationTitle(copy.clubCreateTitle)
        .navigationBarTitleDisplayMode(.inline)
        .sheet(isPresented: $isShowingRulesInfo) {
            ClubRulesInfoSheet(copy: copy)
        }
        .onChange(of: pickedPhoto) { _, item in
            guard item != nil else { return }
            Task { await loadClubImage(item) }
        }
    }

    private var clubRules: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.sectionContent) {
            VStack(alignment: .leading, spacing: BookclubSpace.tightGap) {
                HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                    Text(copy.clubRulesTitle)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)
                        .frame(maxWidth: .infinity, alignment: .leading)

                    Button {
                        isShowingRulesInfo = true
                    } label: {
                        Image(systemName: "info.circle")
                            .bookclubIcon(BookclubIcon.md)
                            .foregroundStyle(BookclubColor.primary)
                            .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    }
                    .buttonStyle(BookclubPressStyle())
                    .accessibilityLabel(copy.clubRulesInfoTitle)
                }

                Text(copy.clubRulesSubtitle)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
            }

            VStack(alignment: .leading, spacing: BookclubSpace.relatedSiblings) {
                policyPicker(
                    title: copy.sharedReadingModeLabel,
                    options: ClubReadingMode.allCases.map {
                        PolicyOption(
                            id: $0.rawValue,
                            label: $0 == .sharedReading ? copy.sharedReadingModeShared : copy.sharedReadingModeFree
                        )
                    },
                    selectedID: readingMode.rawValue
                ) { id in
                    if let value = ClubReadingMode(rawValue: id) { readingMode = value }
                }

                if readingMode == .sharedReading {
                    VStack(alignment: .leading, spacing: BookclubSpace.relatedSiblings) {
                        ClubDurationField(days: $sharedReadingDurationDays, copy: copy)
                        policyPicker(
                            title: copy.sharedReadingLateJoinLabel,
                            options: ClubLateJoinPolicy.allCases.map {
                                PolicyOption(
                                    id: $0.rawValue,
                                    label: $0 == .joinCurrent ? copy.sharedReadingLateJoinCurrent : copy.sharedReadingLateJoinNext
                                )
                            },
                            selectedID: lateJoinPolicy.rawValue
                        ) { id in
                            if let value = ClubLateJoinPolicy(rawValue: id) { lateJoinPolicy = value }
                        }
                    }
                    .transition(.opacity.combined(with: .move(edge: .top)))
                }

                policyPicker(
                    title: copy.clubRuleImportLabel,
                    options: [
                        PolicyOption(id: "yes", label: copy.clubRuleImportAllowed),
                        PolicyOption(id: "no", label: copy.clubRuleImportNotAllowed)
                    ],
                    selectedID: allowsReadingImport ? "yes" : "no"
                ) { id in
                    allowsReadingImport = id == "yes"
                }
            }
            .animation(
                reduceMotion ? nil : BookclubMotion.standard,
                value: readingMode
            )
        }
    }

    private func policyPicker(
        title: String,
        options: [PolicyOption],
        selectedID: String,
        onSelect: @escaping (String) -> Void
    ) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            Text(title)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            ClubRuleChoiceGrid(
                options: options,
                selectedID: selectedID,
                copy: copy,
                onSelect: onSelect
            )
        }
    }

    private func save() async {
        let trimmedName = name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmedName.isEmpty else {
            errorMessage = copy.enterName
            focusedField = .name
            return
        }

        isSaving = true
        errorMessage = nil
        defer { isSaving = false }

        do {
            let summary = try await store.createClub(
                name: trimmedName,
                description: description.trimmingCharacters(in: .whitespacesAndNewlines).nilIfEmpty,
                image: clubImageReference,
                readingMode: readingMode,
                sharedReadingDurationDays: readingMode == .sharedReading ? sharedReadingDurationDays : nil,
                lateJoinPolicy: readingMode == .sharedReading ? lateJoinPolicy : nil,
                allowsReadingImport: allowsReadingImport
            )
            guard let summary else {
                errorMessage = copy.clubCreateFailed
                return
            }
            if let onCreated {
                // The shell owns the navigation path. Updating it directly avoids a
                // dismiss-and-push race that can leave the detail screen empty.
                onCreated(summary.id)
            } else {
                dismiss()
            }
        } catch {
            errorMessage = clubCreateErrorMessage(for: error, copy: copy)
        }
    }

    private func loadClubImage(_ item: PhotosPickerItem?) async {
        defer { pickedPhoto = nil }
        guard let item else { return }

        do {
            guard let data = try await item.loadTransferable(type: Data.self) else {
                clubImageErrorMessage = copy.clubImageFailed
                return
            }
            guard let image = UIImage(data: data) else {
                clubImageErrorMessage = copy.clubImageFailed
                return
            }
            clubImageReference = try settings.imageReference(data)
            clubImage = image
            clubImageErrorMessage = nil
        } catch let error as ProfileImageError {
            switch error {
            case .tooLarge:
                clubImageErrorMessage = copy.clubImageTooLarge
            case .unreadable:
                clubImageErrorMessage = copy.clubImageFailed
            }
        } catch {
            clubImageErrorMessage = copy.clubImageFailed
        }
    }
}

private struct ClubImagePicker: View {
    let copy: BookclubCopy
    @Binding var selectedItem: PhotosPickerItem?
    let localImage: UIImage?
    let remoteImage: String?
    let errorMessage: String?
    let onRemove: () -> Void

    private var remoteUIImage: UIImage? { remoteImage?.bookclubImage }
    private var remoteURL: URL? { remoteImage?.bookclubImageURL }
    private var hasImage: Bool { localImage != nil || remoteImage != nil }

    var body: some View {
        let pickerTitle = hasImage ? copy.clubImageChange : copy.clubImageAdd

        BookclubCard(padding: BookclubSpace.cardPadding) {
            HStack(alignment: .center, spacing: BookclubSpace.gutter) {
                preview
                    .frame(width: BookclubSpace.controlHeight, height: BookclubSpace.controlHeight)
                    .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))

                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(copy.clubImageLabel)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)

                    HStack(spacing: BookclubSpace.stackSm) {
                        PhotosPicker(
                            selection: $selectedItem,
                            matching: .images,
                            preferredItemEncoding: .current,
                            photoLibrary: .shared()
                        ) {
                            ClubPhotoPickerLabel(
                                title: pickerTitle
                            )
                        }

                        if hasImage {
                            Button(copy.clubImageRemove, action: onRemove)
                                .bookclubText(.labelSm)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                                .frame(minHeight: BookclubSpace.tapTarget)
                        }
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }

            if let errorMessage {
                Text(errorMessage)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.error)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.top, BookclubSpace.stackSm)
            }
        }
    }

    @ViewBuilder
    private var preview: some View {
        if let localImage {
            Image(uiImage: localImage)
                .resizable()
                .scaledToFill()
        } else if let remoteUIImage {
            Image(uiImage: remoteUIImage)
                .resizable()
                .scaledToFill()
        } else if let remoteURL {
            BookclubCachedRemoteImage(url: remoteURL) { image in
                Image(uiImage: image)
                    .resizable()
                    .scaledToFill()
            } placeholder: {
                previewPlaceholder
            } failure: {
                previewPlaceholder
            }
        } else {
            previewPlaceholder
        }
    }

    private var previewPlaceholder: some View {
        Image(systemName: "photo.on.rectangle.angled")
            .bookclubIcon(BookclubIcon.md)
            .foregroundStyle(BookclubColor.primary)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(BookclubColor.primaryTint10)
    }
}

private struct ClubDurationField: View {
    @Binding var days: Int
    let copy: BookclubCopy

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            Text(copy.sharedReadingDurationLabel)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            Stepper(value: $days, in: 1...365) {
                Text(copy.sharedReadingDays(days))
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .monospacedDigit()
            }
        }
    }
}

private struct ClubPhotoPickerLabel: View {
    let title: String

    var body: some View {
        Text(title)
            .bookclubText(.labelBold)
            .foregroundStyle(BookclubColor.primary)
            .frame(minHeight: BookclubSpace.tapTarget)
            .contentShape(Rectangle())
    }
}

private struct ClubRuleChoiceOption: Identifiable, Hashable {
    let id: String
    let label: String
}

private struct ClubRuleInfoDetail: Identifiable {
    let id: String
    let label: String
    let explanation: String
}

/// Shared rule controls for Create and Settings. Choices stack one per row at full width, so a
/// label reads on a single line at any type size instead of wrapping inside a half-width cell,
/// and the two options of a rule are compared down a column the way a list is read. The mark
/// sits at the trailing edge on the row's centre line — where a list confirms the chosen row —
/// rather than beside the first line of a label that may wrap. The selected choice reads in
/// cobalt: `primary-fixed` behind `on-primary-fixed-variant`, the same pair the view-mode
/// toggle uses, because cobalt carries every active state.
private struct ClubRuleChoiceGrid: View {
    let options: [ClubRuleChoiceOption]
    let selectedID: String?
    let copy: BookclubCopy
    let onSelect: (String) -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        VStack(spacing: BookclubSpace.s1) {
            ForEach(options) { option in
                optionCell(option)
            }
        }
    }

    private func optionCell(_ option: ClubRuleChoiceOption) -> some View {
        let isSelected = selectedID == option.id

        return Button {
            guard !isSelected else { return }
            withAnimation(reduceMotion ? nil : BookclubMotion.standard) {
                onSelect(option.id)
            }
        } label: {
            HStack(spacing: BookclubSpace.stackSm) {
                Text(option.label)
                    .bookclubText(.labelBold)
                    .foregroundStyle(
                        isSelected
                            ? BookclubColor.onPrimaryFixedVariant
                            : BookclubColor.onSurface
                    )
                    .multilineTextAlignment(.leading)
                    .fixedSize(horizontal: false, vertical: true)
                    .frame(maxWidth: .infinity, alignment: .leading)

                Image(systemName: isSelected ? "checkmark.circle.fill" : "circle")
                    .bookclubIcon(BookclubIcon.md)
                    .foregroundStyle(
                        isSelected
                            ? BookclubColor.onPrimaryFixedVariant
                            : BookclubColor.outline
                    )
            }
            .padding(.horizontal, BookclubSpace.stackSm)
            .padding(.vertical, BookclubSpace.stackSm)
            .frame(maxWidth: .infinity, minHeight: BookclubSpace.controlHeight)
            .background(
                isSelected
                    ? BookclubColor.primaryFixed
                    : BookclubColor.surfaceContainerLowest
            )
            .overlay {
                RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                    .stroke(
                        isSelected ? BookclubColor.primary : BookclubColor.outlineVariant,
                        lineWidth: isSelected ? BookclubRadius.avatarRing : BookclubRadius.hairline
                    )
            }
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
            .contentShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(option.label)
        .accessibilityValue(isSelected ? copy.selectedOption : copy.unselectedOption)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }
}

struct ClubRulesInfoSheet: View {
    let copy: BookclubCopy

    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
                BookclubCard(
                    padding: BookclubSpace.cardPaddingLg
                ) {
                    VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                        Text(copy.clubRulesInfoTitle)
                            .bookclubText(.headlineMd)
                            .foregroundStyle(BookclubColor.onSurface)

                        Text(copy.clubRulesInfoIntro)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }

                ClubRulesInfoBlock(
                    icon: "book.closed",
                    title: copy.sharedReadingModeLabel,
                    description: copy.clubRuleModeInfoBody,
                    details: [
                        ClubRuleInfoDetail(
                            id: "free-choice",
                            label: copy.clubRuleModeFreeInfoLabel,
                            explanation: copy.clubRuleModeFreeInfoExplanation
                        ),
                        ClubRuleInfoDetail(
                            id: "shared-reading",
                            label: copy.clubRuleModeSharedInfoLabel,
                            explanation: copy.clubRuleModeSharedInfoExplanation
                        )
                    ]
                )

                ClubRulesInfoBlock(
                    icon: "calendar",
                    title: copy.sharedReadingDurationLabel,
                    description: copy.clubRuleDurationInfoBody,
                    details: [ClubRuleInfoDetail(id: "duration", label: copy.sharedReadingDurationLabel, explanation: copy.clubRuleDurationInfoDetail)]
                )

                ClubRulesInfoBlock(
                    icon: "person.2",
                    title: copy.sharedReadingLateJoinLabel,
                    description: copy.clubRuleLateJoinInfoBody,
                    details: [
                        ClubRuleInfoDetail(id: "join-current", label: copy.clubRuleLateJoinCurrentInfoLabel, explanation: copy.clubRuleLateJoinCurrentInfoExplanation),
                        ClubRuleInfoDetail(id: "wait-next", label: copy.clubRuleLateJoinNextInfoLabel, explanation: copy.clubRuleLateJoinNextInfoExplanation)
                    ]
                )

                ClubRulesInfoBlock(
                    icon: "arrow.down.to.line",
                    title: copy.clubRuleImportInfoTitle,
                    description: copy.clubRuleImportInfoBody,
                    details: [
                        ClubRuleInfoDetail(id: "imports-allowed", label: copy.clubRuleImportAllowedInfoLabel, explanation: copy.clubRuleImportAllowedInfoExplanation),
                        ClubRuleInfoDetail(id: "imports-not-allowed", label: copy.clubRuleImportNotAllowedInfoLabel, explanation: copy.clubRuleImportNotAllowedInfoExplanation)
                    ]
                )
            }
            .navigationTitle(copy.clubRulesInfoTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button { dismiss() } label: {
                        Image(systemName: "xmark")
                            .bookclubIcon(BookclubIcon.sm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                            .contentShape(Rectangle())
                    }
                    .accessibilityLabel(copy.closeAction)
                }
            }
        }
        .bookclubSheet([.medium, .large])
    }
}

private struct ClubRulesInfoBlock: View {
    let icon: String
    let title: String
    let description: String
    let details: [ClubRuleInfoDetail]

    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    var bodyView: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            HStack(spacing: BookclubSpace.stackSm) {
                Image(systemName: icon)
                    .bookclubIcon(BookclubIcon.md)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    .background(BookclubColor.surfaceContainerHigh)
                    .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))

                Text(title)
                    .bookclubText(.headlineSm)
                    .foregroundStyle(BookclubColor.onSurface)
            }

            Text(description)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)

            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                ForEach(details) { detail in
                    let strongStyle = BookclubTextStyle.bodyMdStrong
                    let detailText = Text(detail.label)
                        .font(Font(strongStyle.resolved(for: dynamicTypeSize)))
                        .foregroundColor(BookclubColor.onSurface)
                        + Text(": ")
                        .foregroundColor(BookclubColor.onSurface)
                        + Text(detail.explanation)
                        .foregroundColor(BookclubColor.onSurfaceVariant)

                    detailText
                        .bookclubText(.bodyMd)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            bodyView
        }
    }
}

// MARK: - Detail

struct ClubDetailView: View {
    let clubID: String
    let store: LibraryStore
    let service: ClubService
    let bookSearchService: BookSearchService
    let onOpenClubBook: (String) -> Void
    let onOpenMembers: () -> Void
    let onDeparted: () -> Void

    @Environment(AppSettings.self) private var settings
    /// Held by the shell, so a toast outlives the sheet that earned it — and it is fired
    /// from here, on the screen that stays, rather than from inside a sheet where the
    /// toast layer sits underneath the presentation and never appears.
    @Environment(BookclubToastCenter.self) private var toasts
    @Environment(AuthService.self) private var authService
    @Environment(\.dismiss) private var dismiss
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var projection: ClubDetailProjection
    @State private var lifecycle: ClubLifecycleCoordinator
    @State private var isShowingBookPicker = false
    @State private var isShowingInvite = false
    @State private var isShowingSettings = false
    @State private var isShowingDelete = false
    @State private var isShowingClose = false
    @State private var closeSheetPresentationPolicy = ClubCloseSheetPresentationPolicy()
    @State private var hasAppeared = false
    @State private var readingSetupBook: APIClubBook?
    @State private var resumingReadingID: String?
    @State private var selectedMembership: APIClubMembership?
    @State private var isShowingOwnershipTransfer = false
    @State private var ownershipTransferCoordinator: ClubOwnershipTransferCoordinator?
    @State private var leaveCoordinator: ClubLeaveCoordinator?
    @State private var isShowingLeave = false
    @State private var didExplicitlyCancelLeave = false
    @State private var sharedReadingRounds: [APISharedReadingRound] = []
    @State private var sharedReadingPolls: [APISharedReadingPoll] = []
    @State private var participantSelectionRound: APISharedReadingRound?
    @State private var pendingSelectionMutationIDs: [String: String] = [:]
    @State private var hasLoadedSharedReading = false
    @State private var isLoadingSharedReading = false
    @State private var isSubmittingSharedReading = false
    @State private var sharedReadingErrorMessage: String?
    @State private var sharedReadingLoadGeneration: UInt64 = 0
    @State private var sharedReadingSetupEntryMode: SharedReadingSetupEntryMode?
    @State private var isShowingSharedReadingPollSetup = false
    @State private var isShowingAllClubBooks = false
    @State private var isShowingSafetyReport = false
    @State private var safetyReportTarget: SafetyReportTarget?
    /// A member report is queued while the member actions sheet dismisses. SwiftUI
    /// cannot present a second sheet from the first sheet's action callback reliably.
    @State private var pendingSafetyReportTarget: SafetyReportTarget?
    @State private var lastClubDataRefreshRevision: UInt64 = 0
    @State private var pastReadReviews: [APIPastReadReview] = []
    @State private var isLoadingPastReadReviews = false
    @State private var pastReadReviewErrorMessage: String?
    @State private var pastReadReviewLoadGeneration: UInt64 = 0
    @State private var isShowingPastReadReview = false
    @State private var resolvingPastReadReviewID: String?
    @State private var pastReadReviewMutationIDs: [String: String] = [:]

    init(
        clubID: String,
        store: LibraryStore,
        service: ClubService,
        bookSearchService: BookSearchService,
        onOpenClubBook: @escaping (String) -> Void,
        onOpenMembers: @escaping () -> Void = {},
        onDeparted: @escaping () -> Void = {}
    ) {
        self.clubID = clubID
        self.onOpenMembers = onOpenMembers
        self.store = store
        self.service = service
        self.bookSearchService = bookSearchService
        self.onOpenClubBook = onOpenClubBook
        self.onDeparted = onDeparted

        let initialProjection = ClubDetailProjection(snapshot: service.snapshot(for: clubID))
        _projection = State(initialValue: initialProjection)
        _lifecycle = State(
            initialValue: ClubLifecycleCoordinator(
                club: initialProjection.club,
                close: { mutationID in
                    try await service.closeClub(id: clubID, mutationID: mutationID)
                },
                reopen: { mutationID in
                    try await service.reopenClub(id: clubID, mutationID: mutationID)
                },
                fetch: {
                    try await service.club(id: clubID)
                },
                refreshProjection: {
                    try await service.fetchSnapshot(for: clubID)
                },
                reloadLibrary: {
                    guard await store.reload() else {
                        throw ClubLifecycleCoordinatorError.libraryRefreshFailed
                    }
                },
                installReturnedClub: { returned in
                    initialProjection.applyReturnedClub(returned)
                    store.applyUpdatedClub(returned)
                },
                installRefreshedSnapshot: { snapshot in
                    let reconciled = service.store(snapshot)
                    initialProjection.apply(reconciled)
                },
                forgetAndDismiss: {
                    service.forgetSnapshot(for: clubID)
                    store.removeClub(id: clubID)
                },
                announce: { event in
                    initialProjection.recordLifecycleEvent(event)
                },
                returnedClubInstalled: { operation in
                    initialProjection.recordLifecycleEvent(.returnedClubInstalled(operation))
                }
            )
        )
    }

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    private var club: APIClub? {
        projection.club
    }

    private var memberships: [APIClubMembership] {
        projection.memberships
    }

    private var membershipPolicy: ClubMembershipPolicy? {
        projection.membershipPolicy
    }

    private var books: [APIClubBook] {
        projection.books
    }

    private var readings: [APIClubReading] {
        projection.readings
    }

    private var isSharedReadingMode: Bool {
        club?.readingMode == ClubReadingMode.sharedReading.rawValue
    }

    private func canReportMembership(_ membership: APIClubMembership) -> Bool {
        guard let viewerMembershipID = club?.viewerMembership?.id,
              membership.id != viewerMembershipID else {
            return false
        }
        if let viewerUserID = authService.currentUser?.id,
           membership.user?.id == viewerUserID {
            return false
        }
        return true
    }

    private func queueSafetyReport(_ target: SafetyReportTarget) {
        pendingSafetyReportTarget = target
        selectedMembership = nil
    }

    private var canManageSharedReading: Bool {
        surfaceCapabilities.allowsMutation(surfaceCapabilities.canManageSharedReading)
    }

    private var canVoteInSharedReadingPoll: Bool {
        surfaceCapabilities.allowsMutation(surfaceCapabilities.canStartClubReading)
    }

    private var currentSharedReadingRound: APISharedReadingRound? {
        sharedReadingRounds.first { $0.state == .active }
            ?? sharedReadingRounds.first { $0.state == .scheduled }
            ?? sharedReadingRounds.first {
                if case .unknown = $0.state { return true }
                return false
            }
    }

    private var openSharedReadingPoll: APISharedReadingPoll? {
        sharedReadingPolls.first { $0.state == .open }
    }

    private var hasInlineClubBookCollection: Bool {
        isSharedReadingMode
            ? currentSharedReadingRound != nil
            : books.filter { $0.typedState != .pastRead }.count > 1
    }

    private var eligibleSharedReadingBooks: [APIClubBook] {
        let retainedBookIDs = Set(sharedReadingRounds.map(\.clubBookId))
        return books.filter {
            $0.state == "available" && !retainedBookIDs.contains($0.id)
        }
    }

    private var sharedReadingTaskID: String {
        "\(clubID):\(club?.readingMode ?? "loading")"
    }

    private var pendingPastReadReviews: [APIPastReadReview] {
        pastReadReviews.filter(\.pendingReview)
    }

    private var errorMessage: String? {
        guard club == nil else { return nil }
        switch lifecycle.phase {
        case .retryableFailure, .deterministicFailure, .accessChanged, .notFound:
            return copy.clubLoadFailed
        default:
            return nil
        }
    }

    @ViewBuilder
    private var clubSettingsSheet: some View {
        if let club {
            ClubSettingsView(
            club: club,
            service: service,
            onSaved: { updated in
                projection.applyReturnedClub(updated)
                store.applyUpdatedClub(updated)
                lifecycle.adopt(updated)
                toasts.show(copy.clubSettingsSaved)
            },
            onInvitationsClubUpdated: { updated in
                projection.applyReturnedClub(updated)
                store.updateClubProjection(updated)
                lifecycle.adopt(updated)
            },
            onDeleted: {
                handleDeletedClub()
            }
            )
        }
    }

    private var surfaceCapabilities: ClubDetailSurfaceCapabilities {
        ClubDetailSurfaceCapabilities.resolve(
            club: club,
            memberships: memberships,
            clubBookPolicy: projection.clubBookPolicy,
            isRefreshing: lifecycle.phase == .refreshing
                || ownershipTransferCoordinator?.isRefreshing == true
        )
    }

    private var ownershipTransferSnapshot: ClubSnapshot? {
        guard let club else { return nil }
        return ClubSnapshot(
            club: club,
            memberships: memberships,
            membershipPolicy: membershipPolicy,
            clubBookPolicy: projection.clubBookPolicy,
            books: books,
            readings: readings
        )
    }

    private func handleDeletedClub() {
        service.forgetSnapshot(for: clubID)
        store.removeClub(id: clubID)
        onDeparted()
        dismiss()
    }

    /// Builds the ownership flow from the current projection. The coordinator owns
    /// preview/commit intent, while this shell remains responsible for installing one
    /// coherent snapshot into every local projection and for announcing success.
    private func beginOwnershipTransfer() {
        guard surfaceCapabilities.canTransferOwnership,
              let snapshot = ownershipTransferSnapshot,
              !isShowingOwnershipTransfer,
              lifecycle.phase != .refreshing,
              ownershipTransferCoordinator?.isRefreshing != true else {
            return
        }

        let detailProjection = projection
        let detailService = service
        let detailStore = store
        let detailLifecycle = lifecycle
        let detailClubID = clubID
        let detailToasts = toasts
        let detailCopy = copy

        ownershipTransferCoordinator = ClubOwnershipTransferCoordinator(
            snapshot: snapshot,
            preview: { clubID, candidateMembershipID in
                try await detailService.previewOwnershipTransfer(
                    clubID: clubID,
                    candidateMembershipID: candidateMembershipID
                )
            },
            commit: { clubID, candidateMembershipID, mutationID in
                try await detailService.transferOwnership(
                    clubID: clubID,
                    candidateMembershipID: candidateMembershipID,
                    mutationID: mutationID
                )
            },
            fullRefresh: {
                let clubBookLoadEpoch = detailService.clubBookLoadEpoch(for: detailClubID)
                let clubBookLoadGeneration = detailService.beginClubBookCollectionLoad(for: detailClubID)
                async let clubRequest = detailService.club(id: detailClubID)
                async let membershipsRequest = detailService.memberships(clubID: detailClubID)
                async let booksRequest = detailService.clubBooksResult(
                    clubID: detailClubID,
                    loadGeneration: clubBookLoadGeneration
                )
                async let readingsRequest = detailService.readings(clubID: detailClubID)

                let membershipResult = try await membershipsRequest
                let booksResult = try await booksRequest
                return ClubSnapshot(
                    club: try await clubRequest,
                    memberships: membershipResult.memberships,
                    membershipPolicy: membershipResult.policy,
                    clubBookPolicy: booksResult.policy,
                    clubBookLoadEpoch: clubBookLoadEpoch,
                    clubBookLoadGeneration: clubBookLoadGeneration,
                    books: booksResult.clubBooks,
                    readings: try await readingsRequest
                )
            },
            atomicInstall: { newSnapshot in
                let reconciled = detailService.store(newSnapshot)
                detailProjection.apply(reconciled)
                detailStore.applyUpdatedClub(reconciled.club)
                detailLifecycle.adopt(reconciled.club)
            },
            acceptedCommit: {},
            dismissFlow: {},
            announce: {
                detailToasts.show(detailCopy.clubTransferSuccess)
            }
        )
        isShowingOwnershipTransfer = true
    }

    private var canStartLeave: Bool {
        guard let club else { return false }
        let viewerMembership = memberships.first { $0.id == club.viewerMembership?.id }
            ?? club.viewerMembership
        return surfaceCapabilities.canLeaveClub && viewerMembership?.role != "owner"
    }

    /// Creates one departure coordinator for the current Club projection. The coordinator
    /// owns the request ID and semantic retries; this view only wires cache/store,
    /// navigation, and the shell toast center.
    private func beginLeaveConfirmation() {
        guard canStartLeave,
              let currentClub = club,
              leaveCoordinator == nil,
              lifecycle.phase != .refreshing else {
            return
        }

        let detailProjection = projection
        let detailService = service
        let detailStore = store
        let detailLifecycle = lifecycle
        let detailClubID = clubID
        let detailToasts = toasts
        let detailCopy = copy
        let departureRouteCleanup = onDeparted
        let detailDismiss = dismiss

        let coordinator = ClubLeaveCoordinator(
            club: currentClub,
            memberships: memberships,
            leave: { id, mutationID in
                try await detailService.leaveClub(id: id, mutationID: mutationID)
            },
            clubList: {
                try await detailService.listClubs()
            },
            fullRefresh: {
                let clubBookLoadEpoch = detailService.clubBookLoadEpoch(for: detailClubID)
                let clubBookLoadGeneration = detailService.beginClubBookCollectionLoad(for: detailClubID)
                async let clubRequest = detailService.club(id: detailClubID)
                async let membershipsRequest = detailService.memberships(clubID: detailClubID)
                async let booksRequest = detailService.clubBooksResult(
                    clubID: detailClubID,
                    loadGeneration: clubBookLoadGeneration
                )
                async let readingsRequest = detailService.readings(clubID: detailClubID)

                let membershipResult = try await membershipsRequest
                let booksResult = try await booksRequest
                return ClubSnapshot(
                    club: try await clubRequest,
                    memberships: membershipResult.memberships,
                    membershipPolicy: membershipResult.policy,
                    clubBookPolicy: booksResult.policy,
                    clubBookLoadEpoch: clubBookLoadEpoch,
                    clubBookLoadGeneration: clubBookLoadGeneration,
                    books: booksResult.clubBooks,
                    readings: try await readingsRequest
                )
            },
            installSnapshot: { snapshot in
                let reconciled = detailService.store(snapshot)
                detailProjection.apply(reconciled)
                detailStore.updateClubProjection(reconciled.club)
                detailLifecycle.adopt(reconciled.club)
            },
            forgetSnapshot: {
                detailService.forgetSnapshot(for: detailClubID)
            },
            removeClub: {
                detailStore.removeClub(id: detailClubID)
            },
            clearClubPresentation: {
                // Invalidate the route before dismissing it. This also drops any stale
                // ClubBook/invitation route that SwiftUI queued behind the detail.
                departureRouteCleanup()
            },
            dismissDetail: {
                detailDismiss()
            },
            reloadClubs: {
                await detailStore.reloadClubs()
            },
            routeOwnershipTransfer: {},
            announce: { event in
                switch event {
                case .accepted:
                    detailToasts.show(detailCopy.clubLeaveSuccess)
                case .converged:
                    detailToasts.show(detailCopy.clubLeaveConverged)
                case .refreshFailed:
                    detailToasts.show(detailCopy.clubLeaveRefreshFailed)
                case .accessChanged, .ownershipTransferRequired, .failure:
                    break
                }
            }
        )

        guard coordinator.requestConfirmation() else { return }
        didExplicitlyCancelLeave = false
        leaveCoordinator = coordinator
        isShowingLeave = true
    }

    private var canViewReadingHistory: Bool {
        ClubAccess.canViewReadingHistory(role: club?.viewerMembership?.role)
    }

    /// Issuing an invitation does not reserve a membership seat. Both visible
    /// issue entry points use this one capability; acceptance remains
    /// server-authoritative for capacity and policy errors.
    private var canIssueInvitation: Bool {
        surfaceCapabilities.canInvite
    }

    private func decrementMembershipCapacity() {
        guard let policy = membershipPolicy,
              let totalMemberships = policy.totalMemberships else {
            return
        }
        projection.membershipPolicy = ClubMembershipPolicy(
            maxMembershipsPerClub: policy.maxMembershipsPerClub,
            totalMemberships: max(0, totalMemberships - 1)
        )
    }

    private func resetSharedReadingOverview() {
        sharedReadingLoadGeneration &+= 1
        sharedReadingRounds = []
        sharedReadingPolls = []
        participantSelectionRound = nil
        hasLoadedSharedReading = false
        isLoadingSharedReading = false
        isSubmittingSharedReading = false
        sharedReadingErrorMessage = nil
        sharedReadingSetupEntryMode = nil
        isShowingSharedReadingPollSetup = false
    }

    private func loadSharedReadingOverview() async {
        guard isSharedReadingMode else {
            resetSharedReadingOverview()
            return
        }

        sharedReadingLoadGeneration &+= 1
        let generation = sharedReadingLoadGeneration
        isLoadingSharedReading = true
        defer {
            if sharedReadingLoadGeneration == generation {
                isLoadingSharedReading = false
            }
        }

        do {
            async let roundsRequest = service.contractService.listSharedReadingRounds(
                clubID: clubID
            )
            async let pollsRequest = service.contractService.listSharedReadingPolls(
                clubID: clubID
            )
            let (rounds, polls) = try await (roundsRequest, pollsRequest)
            guard sharedReadingLoadGeneration == generation, isSharedReadingMode else {
                return
            }
            sharedReadingRounds = rounds
            sharedReadingPolls = polls
            hasLoadedSharedReading = true
            sharedReadingErrorMessage = nil
        } catch is CancellationError {
            return
        } catch {
            guard sharedReadingLoadGeneration == generation, isSharedReadingMode else {
                return
            }
            hasLoadedSharedReading = true
            sharedReadingErrorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.sharedReadingLoadFailed)
        }
    }

    private func presentPendingParticipantSelection(_ round: APISharedReadingRound) {
        guard isSharedReadingMode,
              surfaceCapabilities.allowsMutation(surfaceCapabilities.canStartClubReading),
              sharedReadingRoundNeedsParticipantSelection(
                  round,
                  viewerMembershipID: club?.viewerMembership?.id
              ) else {
            return
        }
        participantSelectionRound = round
    }

    private func selectPendingClubReading(
        _ reading: APIClubReading,
        in round: APISharedReadingRound,
        selection: ClubReadingSelection,
        recordID: String?
    ) async -> Bool {
        guard !isSubmittingSharedReading,
              surfaceCapabilities.allowsMutation(surfaceCapabilities.canStartClubReading),
              sharedReadingRoundNeedsParticipantSelection(
                  round,
                  viewerMembershipID: club?.viewerMembership?.id
              ),
              reading.sharedReadingRoundId == round.id,
              reading.clubBookId == round.clubBookId else {
            return false
        }

        // Fence every in-flight round request before the mutation starts. The
        // accepted response is the next local source of truth until reconciliation.
        sharedReadingLoadGeneration &+= 1
        isSubmittingSharedReading = true
        defer { isSubmittingSharedReading = false }

        let mutationKey = sharedReadingSelectionMutationKey(
            readingID: reading.id,
            selection: selection,
            recordID: recordID
        )
        let mutationID = pendingSelectionMutationIDs[mutationKey] ?? UUID().uuidString
        pendingSelectionMutationIDs[mutationKey] = mutationID

        do {
            let updated = try await service.command(
                "selectPendingClubReading:\(clubID):\(reading.id)"
            ) {
                try await service.contractService.selectPendingClubReading(
                    clubID: clubID,
                    readingID: reading.id,
                    selection: selection,
                    readingRecordID: recordID,
                    clientMutationID: mutationID
                )
            }
            guard updated.id == reading.id,
                  updated.clubMembershipId == reading.clubMembershipId,
                  updated.clubBookId == reading.clubBookId,
                  updated.sharedReadingRoundId == round.id else {
                throw ClubServiceError.unavailable
            }

            // A round load may have completed while the POST was in flight. Fence it
            // before publishing the accepted response so it cannot restore pending.
            sharedReadingLoadGeneration &+= 1
            sharedReadingRounds = sharedReadingRounds.map { $0.replacing(updated) }
            if let snapshot = service.adoptReturnedClubReading(
                updated,
                matching: reading,
                clubID: clubID
            ) {
                projection.apply(snapshot)
            }
            sharedReadingErrorMessage = nil
            _ = await store.reload()

            // The accepted mutation remains installed even when this eventual-
            // consistency refresh fails or briefly returns the old pending row.
            do {
                if let snapshot = try await service.refreshSnapshot(for: clubID, force: true) {
                    projection.apply(snapshot)
                }
            } catch {
                // The accepted response and round projection above remain valid.
            }
            _ = service.adoptReturnedClubReading(
                updated,
                matching: reading,
                clubID: clubID
            )
            if let snapshot = service.snapshot(for: clubID) {
                projection.apply(snapshot)
            }
            pendingSelectionMutationIDs.removeValue(forKey: mutationKey)
            return true
        } catch is CancellationError {
            return false
        } catch {
            sharedReadingErrorMessage = localizedAPIErrorMessage(
                for: error,
                copy: copy,
                fallback: copy.sharedReadingUpdateFailed
            )
            return false
        }
    }

    private func loadPastReadReviews() async {
        pastReadReviewLoadGeneration &+= 1
        let generation = pastReadReviewLoadGeneration
        isLoadingPastReadReviews = true
        defer {
            if pastReadReviewLoadGeneration == generation {
                isLoadingPastReadReviews = false
            }
        }

        do {
            let reviews = try await service.listPastReadReviews(clubID: clubID)
            guard pastReadReviewLoadGeneration == generation else { return }
            pastReadReviews = reviews
            pastReadReviewErrorMessage = nil
        } catch is CancellationError {
            return
        } catch {
            guard pastReadReviewLoadGeneration == generation else { return }
            if (error as? APIClientError)?.errorCode?.rawValue == "NOT_FOUND" {
                // A missing Club is an access/lifecycle outcome, not a review-load
                // failure. Remove the stale detail route instead of showing the
                // generic "item unavailable" copy with a retry that can never work.
                handleDeletedClub()
                return
            }
            pastReadReviewErrorMessage = localizedAPIErrorMessage(
                for: error,
                copy: copy,
                fallback: copy.clubPastReadReviewError
            )
        }
    }

    private func resolvePastReadReview(
        _ review: APIPastReadReview,
        outcome: String
    ) async {
        guard resolvingPastReadReviewID == nil else { return }
        let key = "\(clubID):\(review.clubBookId):\(review.membershipId):\(outcome)"
        let mutationID = pastReadReviewMutationIDs[key] ?? UUID().uuidString
        pastReadReviewMutationIDs[key] = mutationID
        resolvingPastReadReviewID = review.id
        defer { resolvingPastReadReviewID = nil }

        do {
            let updated = try await service.resolvePastReadReview(
                clubID: clubID,
                clubBookID: review.clubBookId,
                outcome: outcome,
                mutationID: mutationID
            )
            pastReadReviewMutationIDs[key] = nil
            if let index = pastReadReviews.firstIndex(where: { $0.id == updated.id }) {
                pastReadReviews[index] = updated
            } else {
                pastReadReviews.append(updated)
            }
            _ = await store.reload()
            await loadPastReadReviews()
            toasts.show(copy.clubPastReadReviewResolved)
        } catch is CancellationError {
            return
        } catch {
            if !isRetryableShelfMutationError(error) {
                pastReadReviewMutationIDs[key] = nil
            }
            pastReadReviewErrorMessage = localizedAPIErrorMessage(
                for: error,
                copy: copy,
                fallback: copy.clubPastReadReviewDecisionFailed
            )
        }
    }

    private func showSharedReadingSetup(_ mode: SharedReadingSetupEntryMode) {
        guard canManageSharedReading, !isSubmittingSharedReading else { return }
        sharedReadingSetupEntryMode = mode
    }

    private func createSharedReadingRound(
        bookID: String,
        startsAt: Date?,
        duration: Int
    ) async -> Bool {
        guard canManageSharedReading,
              !isSubmittingSharedReading,
              eligibleSharedReadingBooks.contains(where: { $0.id == bookID }) else {
            return false
        }

        isSubmittingSharedReading = true
        defer { isSubmittingSharedReading = false }
        let mutationID = UUID().uuidString

        do {
            let round = try await service.command("createSharedReadingRound:\(clubID)") {
                try await service.contractService.createSharedReadingRound(
                    clubID: clubID,
                    clubBookID: bookID,
                    startsAt: startsAt.map { ISO8601DateFormatter().string(from: $0) },
                    durationDays: duration,
                    clientMutationID: mutationID
                )
            }
            guard round.clubId == clubID, round.clubBookId == bookID else {
                throw ClubServiceError.unavailable
            }

            sharedReadingRounds.removeAll { $0.id == round.id }
            sharedReadingRounds.insert(round, at: 0)
            sharedReadingPolls.removeAll { $0.state == .open }
            sharedReadingErrorMessage = nil
            _ = await store.reload()
            toasts.show(copy.sharedReadingBookSelected)
            return true
        } catch is CancellationError {
            return false
        } catch {
            sharedReadingErrorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.sharedReadingSelectFailed)
            return false
        }
    }

    private func createSharedReadingPoll(bookIDs: [String]) async -> Bool {
        let eligibleIDs = Set(eligibleSharedReadingBooks.map(\.id))
        guard canManageSharedReading,
              !isSubmittingSharedReading,
              (2...4).contains(bookIDs.count),
              Set(bookIDs).count == bookIDs.count,
              bookIDs.allSatisfy(eligibleIDs.contains) else {
            return false
        }

        isSubmittingSharedReading = true
        defer { isSubmittingSharedReading = false }
        let mutationID = UUID().uuidString

        do {
            let poll = try await service.command("createSharedReadingPoll:\(clubID)") {
                try await service.contractService.createSharedReadingPoll(
                    clubID: clubID,
                    clubBookIDs: bookIDs,
                    clientMutationID: mutationID
                )
            }
            guard poll.clubId == clubID, poll.state == .open else {
                throw ClubServiceError.unavailable
            }

            sharedReadingPolls.removeAll { $0.id == poll.id || $0.state == .open }
            sharedReadingPolls.insert(poll, at: 0)
            sharedReadingErrorMessage = nil
            toasts.show(copy.sharedReadingPollStarted)
            return true
        } catch is CancellationError {
            return false
        } catch {
            sharedReadingErrorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.sharedReadingPollCreateFailed)
            return false
        }
    }

    private func castSharedReadingPollVote(
        poll: APISharedReadingPoll,
        bookID: String
    ) async {
        guard canVoteInSharedReadingPoll,
              poll.state == .open,
              poll.options.contains(where: { $0.clubBookId == bookID }),
              !isSubmittingSharedReading else {
            return
        }

        isSubmittingSharedReading = true
        defer { isSubmittingSharedReading = false }
        let mutationID = UUID().uuidString

        do {
            let updated = try await service.command(
                "castSharedReadingPollVote:\(clubID):\(poll.id)"
            ) {
                try await service.contractService.castSharedReadingPollVote(
                    clubID: clubID,
                    pollID: poll.id,
                    clubBookID: bookID,
                    clientMutationID: mutationID
                )
            }
            guard updated.id == poll.id, updated.clubId == clubID else {
                throw ClubServiceError.unavailable
            }
            replaceSharedReadingPoll(updated)
            sharedReadingErrorMessage = nil
            toasts.show(copy.sharedReadingVoteSaved)
        } catch is CancellationError {
            return
        } catch {
            sharedReadingErrorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.sharedReadingPollVoteFailed)
        }
    }

    private func cancelSharedReadingPoll(_ poll: APISharedReadingPoll) async {
        guard canManageSharedReading,
              poll.state == .open,
              !isSubmittingSharedReading else {
            return
        }

        isSubmittingSharedReading = true
        defer { isSubmittingSharedReading = false }
        let mutationID = UUID().uuidString

        do {
            try await service.command("cancelSharedReadingPoll:\(clubID):\(poll.id)") {
                try await service.contractService.cancelSharedReadingPoll(
                    clubID: clubID,
                    pollID: poll.id,
                    clientMutationID: mutationID
                )
            }
            sharedReadingPolls.removeAll { $0.id == poll.id }
            sharedReadingErrorMessage = nil
            toasts.show(copy.sharedReadingPollCanceled)
        } catch is CancellationError {
            return
        } catch {
            sharedReadingErrorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.sharedReadingPollCancelFailed)
        }
    }

    private func replaceSharedReadingPoll(_ updated: APISharedReadingPoll) {
        if let index = sharedReadingPolls.firstIndex(where: { $0.id == updated.id }) {
            sharedReadingPolls[index] = updated
        } else {
            sharedReadingPolls.insert(updated, at: 0)
        }
    }

    private func refreshClubDetail() async {
        async let reviewRefresh: Void = loadPastReadReviews()
        if isSharedReadingMode {
            async let detailRefresh: Void = lifecycle.refresh()
            async let sharedReadingRefresh: Void = loadSharedReadingOverview()
            _ = await (detailRefresh, sharedReadingRefresh, reviewRefresh)
        } else {
            async let detailRefresh: Void = lifecycle.refresh()
            _ = await (detailRefresh, reviewRefresh)
        }
    }

    var body: some View {
        BookclubPage(
            flow: .page,
            backdrop: .clubDetail,
            topPadding: BookclubSpace.zero,
            bottomPadding: BookclubSpace.s1,
        ) {
            Group {
                if club == nil && errorMessage == nil {
                    ClubDetailLoadingState(label: copy.clubLoading)
                        .transition(.opacity)
                } else if let club {
                    detailContent(club)
                        .transition(.opacity)
                } else if let errorMessage {
                    BookclubEmptyState(
                        title: copy.clubLoadFailedTitle,
                        message: errorMessage,
                        glyph: "person.2",
                        accent: .lagoon
                    ) {
                        Button(copy.clubRetry) { Task { await lifecycle.refresh() } }
                            .buttonStyle(
                                BookclubButtonStyle(
                                    variant: .solid,
                                    size: .md,
                                    isLoading: lifecycle.phase == .refreshing
                                )
                            )
                    }
                    .transition(.opacity)
                }
            }
            .animation(reduceMotion ? nil : BookclubMotion.standard, value: club?.id)
            .animation(reduceMotion ? nil : BookclubMotion.standard, value: errorMessage)
        }
        // The club's name is the screen title and it is set in the content, at
        // `headline-lg`, where `foundations.md` puts a screen title. Repeating it in the
        // navigation bar was the same words twice, 60pt apart. The back button still
        // carries the way out.
        .navigationTitle("")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar { clubToolbar }
        // The Clubs list has already paid for this complete snapshot. A direct deep link
        // has no cache, so it still performs the authoritative detail refresh.
        .task(id: clubID) {
            guard service.snapshot(for: clubID) == nil else { return }
            await lifecycle.refresh()
        }
        .task(id: sharedReadingTaskID) {
            if isSharedReadingMode {
                await loadSharedReadingOverview()
            } else {
                resetSharedReadingOverview()
            }
        }
        .task(id: clubID + ":past-read-reviews") {
            await loadPastReadReviews()
        }
        .refreshable { await refreshClubDetail() }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            HStack(alignment: .bottom, spacing: BookclubSpace.stackSm) {
                Spacer(minLength: 0)

                VStack(alignment: .trailing, spacing: BookclubSpace.stackSm) {
                    if canIssueInvitation {
                        BookclubFloatingAction(
                            systemImage: "person.badge.plus",
                            label: copy.clubInviteAction,
                            size: .compact,
                            tone: .tonal
                        ) {
                            isShowingInvite = true
                        }
                        .disabled(!surfaceCapabilities.allowsMutation(surfaceCapabilities.canInvite))
                        .accessibilityIdentifier("club.invite.open")
                        .accessibilityValue(
                            surfaceCapabilities.isRefreshing
                                ? copy.clubLifecycleRefreshing
                                : ""
                        )
                    }

                    if surfaceCapabilities.canAddClubBook || surfaceCapabilities.canAddPastRead {
                        BookclubFloatingAction(
                            systemImage: "plus",
                            label: copy.clubAddBookAction
                        ) {
                            isShowingBookPicker = true
                        }
                        .disabled(!surfaceCapabilities.allowsMutation(surfaceCapabilities.canAddClubBook || surfaceCapabilities.canAddPastRead))
                        .accessibilityValue(
                            surfaceCapabilities.isRefreshing
                                ? copy.clubLifecycleRefreshing
                                : ""
                        )
                    }
                }
                .zIndex(1)
            }
            .padding(.trailing, BookclubSpace.containerMargin)
            .padding(.top, BookclubSpace.gutter)
            .padding(.bottom, BookclubSpace.stackSm)
        }
        .onAppear {
            guard hasAppeared else {
                hasAppeared = true
                return
            }
            if let cached = service.snapshot(for: clubID) {
                projection.memberships = cached.memberships
                projection.membershipPolicy = cached.membershipPolicy
            }
            Task {
                await refreshClubDetail()
                await loadPastReadReviews()
            }
        }
        .onChange(of: isShowingPastReadReview) { wasPresented, isPresented in
            guard wasPresented, !isPresented else { return }
            Task { await loadPastReadReviews() }
        }
        .onChange(of: projection.lifecycleEventRevision) { _, _ in
            guard let event = projection.lastLifecycleEvent else { return }
            switch event {
            case .returnedClubInstalled(.close):
                closeSheetPresentationPolicy.markAcceptedMutationDismissal()
                isShowingClose = false
            case .returnedClubInstalled(.reopen):
                break
            case .mutationSucceeded(.close):
                isShowingClose = false
                toasts.show(copy.clubCloseSuccess)
            case .mutationSucceeded(.reopen):
                toasts.show(copy.clubReopenSuccess)
            case .accessChanged:
                toasts.show(copy.clubLifecycleAccessChanged)
            case .notFound:
                dismiss()
            case .refreshFailed:
                break
            }
        }
        .onChange(of: lifecycle.phase) { _, phase in
            if phase == .notFound {
                dismiss()
            } else if phase == .accessChanged {
                isShowingClose = false
            }
        }
        .onChange(of: store.clubDataRevision) { _, _ in
            let revision = store.clubDataRefreshRevision(for: clubID)
            guard revision != lastClubDataRefreshRevision else { return }
            lastClubDataRefreshRevision = revision
            let refreshFailed = store.clubDataRefreshFailed(for: clubID)

            // LibraryStore has already applied the personal response and stored any
            // successful post-mutation snapshot. Reconcile this local projection from
            // that cache without starting a second detail fan-out. A detail GET failure
            // leaves the previous valid snapshot in place, which is still safe to draw.
            if let snapshot = service.snapshot(for: clubID) {
                projection.apply(snapshot)
            }
            projection.loadError = refreshFailed ? copy.clubLifecycleRefreshFailed : nil

            // Shared Reading rounds have their own projection and are not part of
            // ClubSnapshot, so the same targeted signal must refresh them as well.
            if isSharedReadingMode {
                Task { await loadSharedReadingOverview() }
            }
        }
        .onChange(of: sharedReadingRounds) { _, updatedRounds in
            guard !isSubmittingSharedReading,
                  let selectedRound = participantSelectionRound,
                  let currentRound = updatedRounds.first(where: { $0.id == selectedRound.id }) else {
                return
            }
            if !sharedReadingRoundNeedsParticipantSelection(
                currentRound,
                viewerMembershipID: club?.viewerMembership?.id
            ) {
                participantSelectionRound = nil
            }
        }
        .onChange(of: isShowingClose) { _, isPresented in
            guard !isPresented else { return }

            if closeSheetPresentationPolicy.consumeDismissal() == .acceptedMutation {
                return
            }

            guard lifecycle.operation == .close,
                  lifecycle.phase == .confirmingClose
                    || lifecycle.phase == .retryableFailure
                    || lifecycle.phase == .deterministicFailure else {
                return
            }
            lifecycle.cancel()
        }
        .onChange(of: leaveCoordinator?.phase) { _, phase in
            switch phase {
            case .succeeded:
                isShowingLeave = false
                leaveCoordinator = nil
            case .ownershipTransferRequired:
                // The leave coordinator refreshed and installed the authoritative
                // projection first. Only now may the existing Plan04 transfer flow
                // be entered; no preview or commit is started here.
                isShowingLeave = false
                leaveCoordinator = nil
                beginOwnershipTransfer()
            default:
                break
            }
        }
        .onChange(of: isShowingLeave) { _, isPresented in
            guard !isPresented else { return }
            if didExplicitlyCancelLeave {
                didExplicitlyCancelLeave = false
                return
            }
            guard let coordinator = leaveCoordinator else { return }
            guard coordinator.canDismiss else {
                isShowingLeave = true
                return
            }
            coordinator.cancel()
            leaveCoordinator = nil
        }
        .sheet(isPresented: $isShowingLeave, onDismiss: {
            if didExplicitlyCancelLeave {
                didExplicitlyCancelLeave = false
                return
            }
            guard let coordinator = leaveCoordinator else { return }
            guard coordinator.canDismiss else {
                isShowingLeave = true
                return
            }
            coordinator.cancel()
            leaveCoordinator = nil
        }) {
            if let coordinator = leaveCoordinator, let currentClub = club {
                ClubLeaveSheet(
                    clubName: currentClub.name,
                    copy: copy,
                    phase: coordinator.phase,
                    failure: coordinator.failure,
                    requiresExplicitResolution: coordinator.requiresExplicitResolution,
                    onConfirm: {
                        await coordinator.confirm()
                    },
                    onRetry: {
                        await coordinator.retry()
                    },
                    onCancel: {
                        didExplicitlyCancelLeave = true
                        coordinator.cancel()
                        isShowingLeave = false
                        leaveCoordinator = nil
                    }
                )
            }
        }
    }

    /// The header used to carry three 44pt circles in its top-trailing corner, filled
    /// with `surface` on a `surface-container-lowest` card — depth pointing the wrong
    /// way — competing with the club's name for the same corner. Screen-level actions
    /// belong in the navigation bar.
    @ToolbarContentBuilder
    private var clubToolbar: some ToolbarContent {
        ToolbarItem(placement: .topBarTrailing) {
            if club != nil && (!hasInlineClubBookCollection
                || surfaceCapabilities.hasActionMenuEntry
                || surfaceCapabilities.canAddClubBook
                || surfaceCapabilities.canAddPastRead
                || surfaceCapabilities.canViewSharedReadingDetails) {
                Menu {
                    if !hasInlineClubBookCollection {
                        Button(copy.sharedReadingViewAllBooks, systemImage: "books.vertical") {
                            isShowingAllClubBooks = true
                        }
                    }

                    if isSharedReadingMode && surfaceCapabilities.canViewSharedReadingDetails {
                        NavigationLink(value: AppRoute.sharedReading(clubID)) {
                            Label(copy.sharedReadingDetails, systemImage: "book.pages")
                        }
                    }

                    if lifecycle.phase == .refreshing {
                        Label(copy.clubLifecycleRefreshing, systemImage: "arrow.triangle.2.circlepath")
                    }

                    if surfaceCapabilities.canInvite {
                        Button(copy.clubInviteAction, systemImage: "person.badge.plus") {
                            isShowingInvite = true
                        }
                        .disabled(!surfaceCapabilities.allowsMutation(surfaceCapabilities.canInvite))
                    }

                    if club != nil {
                        Button(copy.safetyReportClubAction, systemImage: "flag") {
                            safetyReportTarget = .clubDetails(clubID: clubID)
                            isShowingSafetyReport = true
                        }
                    }

                    if surfaceCapabilities.canManageInvitations {
                        NavigationLink(
                            value: AppRoute.clubInvitations(clubID)
                        ) {
                            Label(copy.clubInvitationsAction, systemImage: "envelope.badge")
                        }
                    }

                    if surfaceCapabilities.canAddClubBook || surfaceCapabilities.canAddPastRead {
                        Button(copy.clubAddBookAction, systemImage: "plus") {
                            isShowingBookPicker = true
                        }
                        .disabled(!surfaceCapabilities.allowsMutation(surfaceCapabilities.canAddClubBook || surfaceCapabilities.canAddPastRead))
                    }

                    if surfaceCapabilities.canTransferOwnership {
                        Button(copy.clubTransferOwnershipAction, systemImage: "person.2") {
                            beginOwnershipTransfer()
                        }
                        .disabled(
                            !surfaceCapabilities.allowsMutation(surfaceCapabilities.canTransferOwnership)
                                || ownershipTransferCoordinator?.isRefreshing == true
                        )
                    }

                    if canStartLeave {
                        Button(
                            copy.clubLeaveAction,
                            systemImage: "rectangle.portrait.and.arrow.right",
                            role: .destructive
                        ) {
                            beginLeaveConfirmation()
                        }
                        .disabled(!surfaceCapabilities.allowsMutation(surfaceCapabilities.canLeaveClub))
                    }

                    if surfaceCapabilities.canManageClubSettings {
                        Button(copy.clubSettingsAction, systemImage: "gearshape") {
                            isShowingSettings = true
                        }
                        .disabled(
                            !surfaceCapabilities.allowsMutation(surfaceCapabilities.canManageClubSettings)
                        )
                    }

                    if surfaceCapabilities.canReopenClub {
                        Button(copy.clubReopenAction, systemImage: "lock.open") {
                            Task { await lifecycle.reopen() }
                        }
                        .disabled(
                            lifecycle.isWorking
                                || !surfaceCapabilities.allowsMutation(surfaceCapabilities.canReopenClub)
                        )
                    }

                    if surfaceCapabilities.canCloseClub {
                        Button(copy.clubCloseAction, systemImage: "lock", role: .destructive) {
                            lifecycle.requestCloseConfirmation()
                            isShowingClose = lifecycle.phase == .confirmingClose
                        }
                        .disabled(
                            lifecycle.isWorking
                                || !surfaceCapabilities.allowsMutation(surfaceCapabilities.canCloseClub)
                        )
                    }

                    if surfaceCapabilities.canDeleteClub {
                        Button(copy.clubDeleteAction, systemImage: "trash", role: .destructive) {
                            isShowingDelete = true
                        }
                        .disabled(!surfaceCapabilities.allowsMutation(surfaceCapabilities.canDeleteClub))
                    }

                } label: {
                    Image(systemName: "ellipsis")
                        .bookclubIcon(BookclubIcon.md)
                        .foregroundStyle(BookclubColor.primary)
                        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                }
                .menuOrder(.fixed)
                .disabled(
                    leaveCoordinator?.isBlockingClubMutations == true
                        || ownershipTransferCoordinator?.isRefreshing == true
                )
                .accessibilityLabel(copy.clubMoreActions)
                .accessibilityValue(
                    lifecycle.phase == .refreshing
                        ? copy.clubLifecycleRefreshing
                        : ""
                )
            }
        }
    }

    /// Every page the club has read together, across all its books and members.
    ///
    /// The leaderboard counts open readings only, because a standing is about who is
    /// ahead right now. A stats card is the opposite: it is the club's record, so a
    /// finished book keeps its pages. Only `withdrawn` is dropped — withdrawing "ends
    /// only the Club context", so those pages leave the club's ledger and stay in the
    /// member's own.
    private var clubPages: Int {
        readings.reduce(into: 0) { total, reading in
            guard reading.outcome != "withdrawn" else { return }
            total += reading.trackedPages ?? 0
        }
    }

    /// How long the club has existed, in calendar days.
    ///
    /// Calendar days rather than 24-hour blocks: a club started last night is on its
    /// second day this morning, which is how a reader counts. A club is on day one the
    /// moment it exists, so this floors at 1 — "0 days" next to three members and a
    /// book reads as a broken number, not a new club.
    private func clubDays(since createdAt: String?) -> Int {
        guard let created = APITimestamp.parse(createdAt) else { return 1 }
        let calendar = Calendar.current
        let elapsed = calendar.dateComponents(
            [.day],
            from: calendar.startOfDay(for: created),
            to: calendar.startOfDay(for: Date())
        ).day ?? 0
        return max(1, elapsed + 1)
    }

    /// Suspended contexts are resumable only in Free Choice. Shared Reading controls
    /// activation at the round boundary, so exposing this command there would always
    /// produce the contract's mode-conflict response.
    private func resumeClubReading(_ reading: APIClubReading) async {
        guard club?.readingMode != ClubReadingMode.sharedReading.rawValue,
              surfaceCapabilities.allowsMutation(surfaceCapabilities.canStartClubReading),
              reading.lifecycle == "suspended",
              reading.outcome == nil,
              resumingReadingID == nil else {
            return
        }

        resumingReadingID = reading.id
        defer { resumingReadingID = nil }
        let mutationID = UUID().uuidString

        do {
            let updated = try await service.command(
                "activateClubReading:\(clubID):\(reading.id)"
            ) {
                try await service.contractService.activateClubReading(
                    clubID: clubID,
                    readingID: reading.id,
                    clientMutationID: mutationID
                )
            }
            guard updated.id == reading.id,
                  updated.clubMembershipId == reading.clubMembershipId,
                  updated.clubBookId == reading.clubBookId else {
                throw ClubServiceError.unavailable
            }

            projection.readings.removeAll { $0.id == updated.id }
            projection.readings.insert(updated, at: 0)
            _ = await store.reload()
            toasts.show(copy.clubReadingResumed)
        } catch is CancellationError {
            return
        } catch {
            toasts.show(localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.clubReadingResumeFailed), isError: true)
        }
    }

    @ViewBuilder
    private func detailContent(_ club: APIClub) -> some View {
        let activeMembers = memberships.lazy.filter { $0.state == "active" }.count

        VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                ClubIdentityHeader(club: club, copy: copy, memberCount: activeMembers)

                if club.isReadOnly {
                    BookclubNotice(
                        text: club.state == .closed
                            ? copy.clubClosedNotice
                            : copy.clubUnknownStateNotice,
                        tone: .info
                    )
                    .accessibilityLabel(
                        club.state == .closed
                            ? copy.clubClosedNotice
                            : copy.clubUnknownStateNotice
                    )
                }

                lifecycleStatus

                if !pendingPastReadReviews.isEmpty {
                    BookclubCard(padding: BookclubSpace.cardPadding, fill: BookclubColor.tertiaryTint10) {
                        HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                            Label(copy.clubPastReadReviewNotice, systemImage: "checklist")
                                .bookclubText(.bodyMd)
                                .foregroundStyle(BookclubColor.onSurface)
                                .frame(maxWidth: .infinity, alignment: .leading)

                            Button(copy.clubPastReadReviewAction) {
                                isShowingPastReadReview = true
                            }
                            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .sm))
                        }
                    }
                    .accessibilityElement(children: .contain)
                }

                if let pastReadReviewErrorMessage {
                    BookclubNotice(text: pastReadReviewErrorMessage, isError: true)
                    Button(copy.clubPastReadReviewRetry) {
                        Task { await loadPastReadReviews() }
                    }
                    .buttonStyle(
                        BookclubButtonStyle(
                            variant: .text,
                            size: .sm,
                            fullWidth: false,
                            isLoading: isLoadingPastReadReviews
                        )
                    )
                    .disabled(isLoadingPastReadReviews)
                }

                ClubStatsStrip(
                    memberCount: activeMembers,
                    bookCount: books.count,
                    pageCount: clubPages,
                    dayCount: clubDays(since: club.createdAt),
                    copy: copy,
                    onOpenMembers: onOpenMembers,
                    onOpenBooks: { isShowingAllClubBooks = true }
                )
            }

            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSectionHeader(title: copy.clubBooksTitle)

                if club.readingMode == ClubReadingMode.sharedReading.rawValue {
                    SharedReadingClubBooks(
                        club: club,
                        books: books,
                        readings: readings,
                        rounds: sharedReadingRounds,
                        currentRound: currentSharedReadingRound,
                        openPoll: openSharedReadingPoll,
                        store: store,
                        copy: copy,
                        canManage: canManageSharedReading,
                        canVote: canVoteInSharedReadingPoll,
                        hasLoaded: hasLoadedSharedReading,
                        isLoading: isLoadingSharedReading,
                        isSubmitting: isSubmittingSharedReading,
                        errorMessage: sharedReadingErrorMessage,
                        canAddBook: surfaceCapabilities.allowsMutation(
                            surfaceCapabilities.canAddClubBook || surfaceCapabilities.canAddPastRead
                        ),
                        onAddBook: { isShowingBookPicker = true },
                        onOpenBook: onOpenClubBook,
                        onOpenPendingParticipantSelection: { round in
                            presentPendingParticipantSelection(round)
                        },
                        onChooseManual: { showSharedReadingSetup(.manual) },
                        onChooseRandom: { showSharedReadingSetup(.random) },
                        onStartPoll: { isShowingSharedReadingPollSetup = true },
                        onVote: { poll, bookID in
                            Task { await castSharedReadingPollVote(poll: poll, bookID: bookID) }
                        },
                        onCancelPoll: { poll in
                            Task { await cancelSharedReadingPoll(poll) }
                        },
                        onRetry: { Task { await loadSharedReadingOverview() } },
                        isShowingBookDrawer: $isShowingAllClubBooks
                    )
                } else {
                    ClubBooks(
                        club: club,
                        books: books,
                        readings: readings,
                        store: store,
                        copy: copy,
                        canStartReading: club.readingMode != ClubReadingMode.sharedReading.rawValue
                            && resumingReadingID == nil
                            && surfaceCapabilities.allowsMutation(
                                surfaceCapabilities.canStartClubReading
                            ),
                        canAddBook: surfaceCapabilities.canAddClubBook || surfaceCapabilities.canAddPastRead,
                        onOpenBook: onOpenClubBook,
                        onAddBook: { isShowingBookPicker = true },
                        onStartReading: { readingSetupBook = $0 },
                        onResumeReading: { reading in
                            Task { await resumeClubReading(reading) }
                        },
                        isShowingBookDrawer: $isShowingAllClubBooks
                    )
                }
            }

            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSectionHeader(title: copy.clubCompetitionTitle)

                ClubCompetition(
                    books: books,
                    readings: readings,
                    memberships: memberships,
                    copy: copy
                )
            }

            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSectionHeader(title: copy.clubMembersTitle)

                if memberships.isEmpty {
                    ClubDetailEmptyRow(glyph: "person.2", text: copy.clubNoMembers)
                } else {
                    BookclubCard(padding: 0) {
                        ForEach(Array(memberships.enumerated()), id: \.element.id) { index, membership in
                            ClubMemberRow(
                                membership: membership,
                                copy: copy,
                                isManageable: surfaceCapabilities.allowsMutation(
                                    surfaceCapabilities.canManageMembers
                                ),
                                canReport: canReportMembership(membership),
                                onSelect: { selectedMembership = membership }
                            )
                            if index < memberships.count - 1 { BookclubRowDivider() }
                        }
                    }
                }
            }

            if canViewReadingHistory {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    BookclubSectionHeader(title: copy.clubReadingsTitle, count: readings.count)

                    if readings.isEmpty {
                        ClubDetailEmptyRow(glyph: "book.pages", text: copy.clubNoReadings)
                    } else {
                        // One pass over the roster and the shelf, rather than a linear
                        // scan of each per row.
                        let booksByID = Dictionary(
                            books.map { ($0.id, $0) },
                            uniquingKeysWith: { first, _ in first }
                        )
                        let membersByID = Dictionary(
                            memberships.map { ($0.id, $0) },
                            uniquingKeysWith: { first, _ in first }
                        )

                        // One card with dividers, the same idiom as Members above. This
                        // was a `spacing: s1` stack of individually-backgrounded rows —
                        // near-touching mini-cards that read as neither a list nor cards.
                        BookclubCard(padding: 0) {
                            ForEach(Array(readings.enumerated()), id: \.element.id) { index, reading in
                                ClubReadingRow(
                                    reading: reading,
                                    book: booksByID[reading.clubBookId],
                                    memberName: membersByID[reading.clubMembershipId]?.user.map { user in
                                        user.isRestricted
                                            ? copy.clubMemberRestrictedFallback
                                            : user.name
                                    } ?? nil,
                                    copy: copy
                                )
                                if index < readings.count - 1 { BookclubRowDivider() }
                            }
                        }
                    }
                }
            }
        }
        .sheet(isPresented: $isShowingBookPicker) {
            ClubBookPickerView(
                clubID: clubID,
                service: service,
                searchService: bookSearchService,
                existingBookIDs: Set(books.map { $0.book.id }),
                clubBookPolicy: projection.clubBookPolicy,
                canAddClubBook: surfaceCapabilities.allowsMutation(surfaceCapabilities.canAddClubBook),
                canAddPastRead: surfaceCapabilities.allowsMutation(surfaceCapabilities.canAddPastRead),
                onCapacityReached: {
                    await lifecycle.refresh()
                }
            ) { book in
                if let snapshot = service.adoptCreatedClubBook(book, clubID: clubID) {
                    projection.apply(snapshot)
                } else if !projection.books.contains(where: { $0.id == book.id }) {
                    projection.books.insert(book, at: 0)
                }
                toasts.show(book.typedState == .pastRead ? copy.clubBookFinishedToast : copy.clubBookAddedToast)
            }
        }
        .sheet(isPresented: $isShowingPastReadReview) {
            PastReadReviewSheet(
                reviews: pendingPastReadReviews,
                copy: copy,
                isLoading: isLoadingPastReadReviews,
                errorMessage: pastReadReviewErrorMessage,
                resolvingReviewID: resolvingPastReadReviewID,
                onRetry: { Task { await loadPastReadReviews() } },
                onResolve: { review, outcome in
                    await resolvePastReadReview(review, outcome: outcome)
                }
            )
        }
        .sheet(item: $sharedReadingSetupEntryMode) { entryMode in
            SharedReadingSetupSheet(
                books: eligibleSharedReadingBooks,
                defaultDuration: club.sharedReadingDurationDays ?? 30,
                entryMode: entryMode,
                isSubmitting: isSubmittingSharedReading
            ) { bookID, startsAt, duration in
                await createSharedReadingRound(
                    bookID: bookID,
                    startsAt: startsAt,
                    duration: duration
                )
            }
        }
        .sheet(item: $participantSelectionRound) { round in
            let viewerMembershipID = club.viewerMembership?.id
            let pendingReading = round.readings.first {
                $0.clubMembershipId == viewerMembershipID &&
                    $0.lifecycle == "pending" &&
                    $0.outcome == nil
            }
            let needsParticipantSelection = sharedReadingRoundNeedsParticipantSelection(
                round,
                viewerMembershipID: viewerMembershipID
            )
            if let reading = pendingReading, needsParticipantSelection {
                let book = books.first { $0.id == round.clubBookId }
                let deadlinePassed = sharedReadingDeadlinePassed(round)
                SharedReadingParticipantSelectionSheet(
                    book: book,
                    records: sharedReadingEligibleImportRecords(
                        round: round,
                        clubBook: book,
                        club: club,
                        store: store,
                        deadlinePassed: deadlinePassed
                    ),
                    preferredRecordID: sharedReadingPreferredImportRecordID(
                        clubBook: book,
                        store: store
                    ),
                    deadlinePassed: deadlinePassed,
                    isSubmitting: isSubmittingSharedReading,
                    errorMessage: sharedReadingErrorMessage,
                    onSelect: { selection, recordID in
                        await selectPendingClubReading(
                            reading,
                            in: round,
                            selection: selection,
                            recordID: recordID
                        )
                    },
                    onSelectionSucceeded: {
                        participantSelectionRound = nil
                    }
                )
            } else {
                EmptyView()
            }
        }
        .sheet(isPresented: $isShowingSharedReadingPollSetup) {
            SharedReadingPollSetupSheet(
                books: eligibleSharedReadingBooks,
                isSubmitting: isSubmittingSharedReading
            ) { bookIDs in
                await createSharedReadingPoll(bookIDs: bookIDs)
            }
        }
        .sheet(isPresented: $isShowingInvite) {
            ClubInviteSheet(
                clubID: clubID,
                clubName: club.name,
                service: service,
                canIssueInvitation: surfaceCapabilities.allowsMutation(surfaceCapabilities.canInvite)
            )
        }
        .sheet(isPresented: $isShowingSettings) {
            clubSettingsSheet
        }
        .sheet(isPresented: $isShowingSafetyReport, onDismiss: {
            safetyReportTarget = nil
        }) {
            if let target = safetyReportTarget {
                SafetyReportSheet(target: target, service: service.contractService)
            }
        }
        .sheet(item: $readingSetupBook) { book in
            ClubReadingSetupSheet(
                clubID: clubID,
                book: book,
                service: service,
                bookSearchService: bookSearchService,
                store: store,
                copy: copy,
                canStartReading: surfaceCapabilities.allowsMutation(
                    surfaceCapabilities.canStartClubReading
                ),
                allowsReadingImport: club.allowsReadingImport == true
            ) { reading in
                projection.readings.removeAll { $0.id == reading.id }
                projection.readings.insert(reading, at: 0)
                toasts.show(copy.clubReadingStartedToast)
                // Starting this reading changed records the club endpoint never mentions:
                // it opened one for this book and **paused** the ones behind every other
                // open club reading of the reader's. Without a reload the shelf still
                // reports them as being read, and so does every other row in this list.
                Task { await store.reload() }
            }
        }
        .sheet(item: $selectedMembership, onDismiss: {
            guard let target = pendingSafetyReportTarget else { return }
            pendingSafetyReportTarget = nil
            // Give SwiftUI one run-loop turn to finish removing the member sheet
            // before asking it to present the report sheet.
            DispatchQueue.main.async {
                safetyReportTarget = target
                isShowingSafetyReport = true
            }
        }) { membership in
            ClubMemberActionsSheet(
                clubID: clubID,
                membership: membership,
                service: service,
                copy: copy,
                isClubWritable: surfaceCapabilities.allowsMutation(
                    surfaceCapabilities.canManageMembers
                ),
                canReport: canReportMembership(membership),
                onReport: {
                    queueSafetyReport(.memberProfile(
                        clubID: clubID,
                        membershipID: membership.id
                    ))
                }
            ) { updatedMembership in
                if let updatedMembership {
                    if let index = self.memberships.firstIndex(where: { $0.id == updatedMembership.id }) {
                        projection.memberships[index] = updatedMembership
                    }
                } else {
                    projection.memberships.removeAll { $0.id == membership.id }
                    decrementMembershipCapacity()
                }
                if let published = service.applyMemberChange(
                    clubID: clubID,
                    membershipID: membership.id,
                    updated: updatedMembership
                ) {
                    store.updateClubMemberCount(id: clubID, count: published.activeMemberCount)
                }
                if let message = ClubMemberChange.toast(from: membership, to: updatedMembership, copy: copy) {
                    toasts.show(message)
                }
            }
        }
        .sheet(isPresented: $isShowingClose) {
            ClubCloseSheet(
                clubName: club.name,
                copy: copy,
                phase: lifecycle.phase,
                failure: lifecycle.failure,
                onConfirm: {
                    await lifecycle.confirmClose()
                },
                onRetry: {
                    await lifecycle.retry()
                },
                onCancel: {
                    lifecycle.cancel()
                    isShowingClose = false
                }
            )
        }
        .sheet(isPresented: $isShowingDelete) {
            ClubDeleteSheet(
                clubID: club.id,
                clubName: club.name,
                service: service,
                copy: copy,
                canDelete: surfaceCapabilities.allowsMutation(surfaceCapabilities.canDeleteClub),
                onDeleted: handleDeletedClub
            )
        }
        .sheet(
            isPresented: $isShowingOwnershipTransfer,
            onDismiss: { ownershipTransferCoordinator = nil }
        ) {
            if let ownershipTransferCoordinator {
                ClubOwnershipTransferView(
                    coordinator: ownershipTransferCoordinator,
                    copy: copy
                )
            } else {
                EmptyView()
            }
        }
    }

    @ViewBuilder
    private var lifecycleStatus: some View {
        if let loadError = projection.loadError, club != nil {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubNotice(text: loadError, tone: .error)
                    .accessibilityLabel(loadError)
                Button(copy.clubLifecycleRefresh) {
                    Task { await refreshClubDetail() }
                }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
            }
        }

        switch lifecycle.phase {
        case .reopening:
            BookclubNotice(
                text: copy.clubLifecycleReopening,
                tone: .info,
                leading: .progress
            )
                .accessibilityLabel(copy.clubLifecycleReopening)
        case .refreshing:
            BookclubNotice(
                text: copy.clubLifecycleRefreshing,
                tone: .info,
                leading: .progress
            )
                .accessibilityLabel(copy.clubLifecycleRefreshing)
        case .retryableFailure where lifecycle.failure == .connectivity:
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubNotice(text: copy.clubLifecycleConnectivityFailed, tone: .error)
                    .accessibilityLabel(copy.clubLifecycleConnectivityFailed)
                Button(copy.clubLifecycleRetry) {
                    Task { await lifecycle.retry() }
                }
                .buttonStyle(
                    BookclubButtonStyle(
                        variant: .text,
                        size: .sm,
                        fullWidth: false,
                        isLoading: lifecycle.isWorking
                    )
                )
            }
        case .retryableFailure where lifecycle.failure == .refresh:
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubNotice(text: copy.clubLifecycleRefreshFailed, tone: .error)
                    .accessibilityLabel(copy.clubLifecycleRefreshFailed)
                Button(copy.clubLifecycleRefresh) {
                    Task { await lifecycle.retry() }
                }
                .buttonStyle(
                    BookclubButtonStyle(
                        variant: .text,
                        size: .sm,
                        fullWidth: false,
                        isLoading: lifecycle.isWorking
                    )
                )
            }
        case .accessChanged:
            BookclubNotice(text: copy.clubLifecycleAccessChanged, tone: .error)
                .accessibilityLabel(copy.clubLifecycleAccessChanged)
        case .deterministicFailure:
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubNotice(text: copy.clubLifecycleFailed, tone: .error)
                    .accessibilityLabel(copy.clubLifecycleFailed)
                Button(copy.clubLifecycleRetry) {
                    Task { await lifecycle.retry() }
                }
                .buttonStyle(
                    BookclubButtonStyle(
                        variant: .text,
                        size: .sm,
                        fullWidth: false,
                        isLoading: lifecycle.isWorking
                    )
                )
            }
        default:
            EmptyView()
        }
    }
}

/// A club's identity, typeset. Original Club artwork is hydrated through the
/// authenticated Club image endpoint before this header renders it.
///
/// It is also **not a card**. The old version was a card that cancelled the page margin
/// with negative padding while keeping `radius-card` and `level-1`, so its corners were
/// rounded off the edge of the screen and its shadow fell sideways into nothing. A
/// screen's title block is page content, left-aligned, with no chrome at all.
private struct ClubIdentityHeader: View {
    let club: APIClub
    let copy: BookclubCopy
    let memberCount: Int

    private var displayName: String {
        club.isRestricted ? copy.clubRestrictedFallback : club.name
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            ClubMark(name: displayName, image: markImage, url: markImageURL, size: .lg)

            Text(displayName)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)

            // State and member count are one fact about the club, so they are one line
            // of secondary text. Closed is also a textual badge so assistive technology
            // receives the state without relying on colour, lock artwork, or saturation.
            HStack(spacing: BookclubSpace.s1) {
                Image(systemName: club.state == .open ? "lock.open" : "lock")
                    .bookclubIcon(BookclubIcon.xs)

                if club.state == .closed {
                    BookclubStatusBadge(label: copy.clubClosed, tone: .neutral)
                        .accessibilityLabel(copy.clubClosed)
                } else {
                    Text(club.state == .open ? copy.clubOpen : copy.clubStateUnavailable)
                        .bookclubText(.labelSm)
                }

                Text(verbatim: "·")

                Text(copy.clubMemberCount(memberCount))
                    .bookclubText(.labelSm)
            }
            .foregroundStyle(BookclubColor.onSurfaceVariant)

            if club.isRestricted {
                BookclubNotice(text: copy.clubRestrictedNotice, tone: .info)
            } else if let description = club.description, !description.isEmpty {
                Text(description)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
                    .padding(.top, BookclubSpace.s1)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private var markImage: UIImage? {
        guard !club.isRestricted else { return nil }
        return ClubImageCache.shared.image(for: club.id, version: club.updatedAt)
            ?? club.image?.bookclubImage
    }

    private var markImageURL: URL? { club.isRestricted ? nil : club.image?.bookclubImageURL }
}

/// The club's mark: its picked image if there is one, otherwise its initials on an
/// accent pair hashed from the name — so the same club is the same colour on every
/// screen and after every relaunch, and no two clubs in a list look alike.
///
/// Deliberately small. At 40–72pt the 64px image the API can carry is at or above
/// native resolution, which is the only size at which it is not a defect.
struct ClubMark: View {
    enum Size {
        /// A club's own screen.
        case lg
        /// A row or a card about one club.
        case md

        var side: CGFloat {
            switch self {
            case .lg: return 72
            case .md: return BookclubSpace.s6
            }
        }

        var initialsStyle: BookclubTextStyle {
            switch self {
            case .lg: return .headlineMd
            case .md: return .headlineSm
            }
        }
    }

    let name: String
    var image: UIImage?
    var url: URL?
    var size: Size = .md

    private var accent: BookclubAccent { BookclubAccent.forKey(name) }

    /// Up to two initials, from the first and last meaningful word. Portuguese club
    /// names are full of "do"/"da"/"de", which are not initials.
    private var initials: String {
        let skipped: Set<String> = ["do", "da", "de", "dos", "das", "e", "of", "the", "and"]
        let words = name
            .split(whereSeparator: { !$0.isLetter && !$0.isNumber })
            .filter { !skipped.contains($0.lowercased()) }

        guard let first = words.first else { return "?" }
        guard let last = words.last, words.count > 1 else {
            return String(first.prefix(2)).uppercased()
        }
        return (String(first.prefix(1)) + String(last.prefix(1))).uppercased()
    }

    var body: some View {
        art
            .frame(width: size.side, height: size.side)
            .background(accent.fill)
            .clipShape(Circle())
            .accessibilityHidden(true)
    }

    @ViewBuilder
    private var art: some View {
        if let image {
            Image(uiImage: image)
                .resizable()
                .scaledToFill()
        } else if let url {
            BookclubCachedRemoteImage(url: url) { image in
                Image(uiImage: image)
                    .resizable()
                    .scaledToFill()
            } placeholder: {
                typeset
            } failure: {
                typeset
            }
        } else {
            typeset
        }
    }

    private var typeset: some View {
        Text(initials)
            .bookclubText(size.initialsStyle)
            .foregroundStyle(accent.ink)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}

/// Four numbers about the club, in the same shape Home uses for the reader's own
/// strip. The club's data had no home before this: it was written as `ClubPulseCard`
/// and never rendered, so member and book counts were scattered through the header and
/// the section rows instead.
/// Members, books, pages, days.
///
/// "Reading now" used to hold the fourth slot and it was the wrong number for a stats
/// card: it counts people mid-book, so it falls as the club finishes things. A club that
/// read four books together and is between books reported nought — the strip said the
/// club was empty at its best moment. Pages and days only ever go up, which is what a
/// stats card is for; who is reading right now is already on every book row and in the
/// leaderboard.
private struct ClubStatsStrip: View {
    let memberCount: Int
    let bookCount: Int
    let pageCount: Int
    let dayCount: Int
    let copy: BookclubCopy
    let onOpenMembers: () -> Void
    let onOpenBooks: () -> Void

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            BookclubStatStrip {
                BookclubStatTile(
                    value: memberCount,
                    label: copy.clubStatsMembers,
                    hint: copy.clubStatsOpensMembers,
                    accessibilityID: "club.stat.members",
                    action: onOpenMembers
                )
                BookclubStatTile(
                    value: bookCount,
                    label: copy.clubStatsBooks,
                    hint: copy.clubStatsOpensBooks,
                    accessibilityID: "club.stat.books",
                    action: onOpenBooks
                )
                // Pages are the club's own progress, so mint — the same ink that draws
                // reading progress everywhere else. Days are context, not achievement.
                BookclubStatTile(
                    value: pageCount,
                    label: copy.clubStatsPages,
                    ink: BookclubColor.tertiary,
                    accessibilityID: "club.stat.pages"
                )
                BookclubStatTile(
                    value: dayCount,
                    label: copy.clubStatsDays,
                    accessibilityID: "club.stat.days"
                )
            }
        }
    }
}

/// The viewer-facing state of one ClubBook. ClubReading outcomes and personal
/// ReadingRecord statuses are deliberately separate domains: a withdrawn Club
/// reading must never be presented as a completed personal pass, and a resolved
/// Club reading cannot offer a second Club use for the same Membership/ClubBook.
struct ClubBookParticipationPresentation: Equatable {
    enum Status: Equatable {
        case archived
        case pastRead
        case unavailable
        case pending
        case notStarted
        case reading
        case paused
        case read
        case abandoned
        case withdrawn
        case unknownOutcome
    }

    enum Action: Equatable {
        case start
        case resume
    }

    let status: Status
    let action: Action?

    static func resolve(
        bookState: ClubBookState,
        activeReading: APIClubReading?,
        latestReading: APIClubReading?,
        personalStatus: ReadingStatus?
    ) -> ClubBookParticipationPresentation {
        switch bookState {
        case .archived:
            return ClubBookParticipationPresentation(status: .archived, action: nil)
        case .pastRead:
            return ClubBookParticipationPresentation(status: .pastRead, action: nil)
        case .unknown:
            return ClubBookParticipationPresentation(status: .unavailable, action: nil)
        case .available:
            break
        }

        if activeReading != nil {
            return ClubBookParticipationPresentation(
                status: personalStatus == .paused ? .paused : .reading,
                action: nil
            )
        }

        guard let latestReading else {
            return ClubBookParticipationPresentation(status: .notStarted, action: .start)
        }

        let status: Status
        switch latestReading.typedOutcome {
        case .read:
            status = .read
        case .abandoned:
            status = .abandoned
        case .withdrawn:
            status = .withdrawn
        case .notRead:
            status = .abandoned
        case .unknown:
            status = .unknownOutcome
        case nil:
            if latestReading.lifecycle == "suspended" {
                return ClubBookParticipationPresentation(status: .paused, action: .resume)
            }
            if latestReading.lifecycle == "pending" {
                return ClubBookParticipationPresentation(status: .pending, action: nil)
            }
            // An existing open ClubReading is still one Club use even if a stale
            // caller failed to pass it as `activeReading`. Keep the row readable
            // and, most importantly, fail closed for a duplicate start.
            status = personalStatus == .paused ? .paused : .reading
        }
        return ClubBookParticipationPresentation(status: status, action: nil)
    }
}

/// One current Club reading per Membership. Older open ClubReading rows remain
/// valid history when their underlying personal records are paused, but they do
/// not represent the book that member is actively advancing now.
func latestOpenClubReadingsByMembership(
    _ readings: [APIClubReading]
) -> [String: APIClubReading] {
    var latest: [String: APIClubReading] = [:]
    for reading in readings where reading.typedOutcome == nil && reading.isLifecycleActive {
        let held = latest[reading.clubMembershipId]
        let candidateKey = (reading.startedAt ?? "", reading.id)
        let heldKey = (held?.startedAt ?? "", held?.id ?? "")
        if held == nil || candidateKey > heldKey {
            latest[reading.clubMembershipId] = reading
        }
    }
    return latest
}

enum ClubBookCollectionPresentation: Equatable, Sendable {
    case empty
    case single
    case deck

    static func resolve(bookCount: Int) -> Self {
        switch bookCount {
        case ..<1: return .empty
        case 1: return .single
        default: return .deck
        }
    }
}

enum SharedReadingClubBooksPresentation: Equatable, Sendable {
    case loading
    case selected(roundID: String, clubBookID: String)
    case voting(pollID: String)
    case managerSelection
    case memberWaiting
    case unavailable

    static func currentRound(in rounds: [APISharedReadingRound]) -> APISharedReadingRound? {
        rounds.first { $0.state == .active }
            ?? rounds.first { $0.state == .scheduled }
            ?? rounds.first {
                if case .unknown = $0.state { return true }
                return false
            }
    }

    static func openPoll(in polls: [APISharedReadingPoll]) -> APISharedReadingPoll? {
        polls.first { $0.state == .open }
    }

    static func resolve(
        rounds: [APISharedReadingRound],
        polls: [APISharedReadingPoll],
        canManage: Bool,
        hasLoaded: Bool,
        isLoading: Bool,
        hasError: Bool
    ) -> Self {
        if let round = currentRound(in: rounds) {
            return .selected(roundID: round.id, clubBookID: round.clubBookId)
        }
        if let poll = openPoll(in: polls) {
            return .voting(pollID: poll.id)
        }
        if !hasLoaded, isLoading {
            return .loading
        }
        if !hasLoaded || hasError {
            return .unavailable
        }
        return canManage ? .managerSelection : .memberWaiting
    }
}

private struct SharedReadingClubBooks: View {
    let club: APIClub
    let books: [APIClubBook]
    let readings: [APIClubReading]
    let rounds: [APISharedReadingRound]
    let currentRound: APISharedReadingRound?
    let openPoll: APISharedReadingPoll?
    let store: LibraryStore
    let copy: BookclubCopy
    let canManage: Bool
    let canVote: Bool
    let hasLoaded: Bool
    let isLoading: Bool
    let isSubmitting: Bool
    let errorMessage: String?
    let canAddBook: Bool
    let onAddBook: () -> Void
    let onOpenBook: (String) -> Void
    let onOpenPendingParticipantSelection: (APISharedReadingRound) -> Void
    let onChooseManual: () -> Void
    let onChooseRandom: () -> Void
    let onStartPoll: () -> Void
    let onVote: (APISharedReadingPoll, String) -> Void
    let onCancelPoll: (APISharedReadingPoll) -> Void
    let onRetry: () -> Void

    @Binding var isShowingBookDrawer: Bool
    @State private var pendingOpenBookID: String?

    private var orderedBooks: [APIClubBook] {
        books.sorted { left, right in
            bookRank(left) < bookRank(right)
        }
    }

    private var eligibleBooks: [APIClubBook] {
        let retainedBookIDs = Set(rounds.map(\.clubBookId))
        return books.filter {
            $0.state == "available" && !retainedBookIDs.contains($0.id)
        }
    }

    private var viewerStatuses: [String: ReadingStatus] {
        var byBookID: [String: ReadingStatus] = [:]
        var byExternalID: [String: ReadingStatus] = [:]
        for entry in store.books {
            guard let status = entry.status else { continue }
            byBookID[entry.book.id] = status
            if let external = entry.book.externalId, !external.isEmpty {
                byExternalID[external] = status
            }
        }

        var result: [String: ReadingStatus] = [:]
        for book in books {
            if let status = byBookID[book.book.id] {
                result[book.id] = status
            } else if let external = book.book.externalId,
                      let status = byExternalID[external] {
                result[book.id] = status
            }
        }
        return result
    }

    private var activeReaderCounts: [String: Int] {
        var counts: [String: Int] = [:]
        for reading in latestOpenClubReadingsByMembership(readings).values {
            counts[reading.clubBookId, default: 0] += 1
        }
        return counts
    }

    private var viewerHasPendingSelection: Bool {
        guard canVote, let currentRound else { return false }
        return sharedReadingRoundNeedsParticipantSelection(
            currentRound,
            viewerMembershipID: club.viewerMembership?.id
        )
    }

    private var leadingBookID: String? {
        activeReaderCounts.max {
            $0.value == $1.value ? $0.key > $1.key : $0.value < $1.value
        }?.key
    }

    private var presentation: SharedReadingClubBooksPresentation {
        SharedReadingClubBooksPresentation.resolve(
            rounds: rounds,
            polls: openPoll.map { [$0] } ?? [],
            canManage: canManage,
            hasLoaded: hasLoaded,
            isLoading: isLoading,
            hasError: errorMessage != nil
        )
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            if let errorMessage, presentation != .unavailable {
                BookclubNotice(text: errorMessage, tone: .error)
            }

            switch presentation {
            case .loading:
                SharedReadingBooksLoadingCard(label: copy.sharedReadingLoading)

            case let .selected(roundID, clubBookID):
                if let round = currentRound, round.id == roundID {
                    SharedReadingSelectedBookCard(
                        round: round,
                        book: books.first { $0.id == clubBookID },
                        totalBookCount: orderedBooks.count,
                        copy: copy,
                        showsPendingParticipantAction: viewerHasPendingSelection,
                        onOpenBook: onOpenBook,
                        onOpenPendingParticipantSelection: {
                            onOpenPendingParticipantSelection(round)
                        },
                        onViewBooks: { isShowingBookDrawer = true }
                    )
                    if canManage,
                       (round.state == .active || round.state == .scheduled) {
                        NavigationLink(value: AppRoute.sharedReading(club.id)) {
                            Label(copy.sharedReadingManage, systemImage: "slider.horizontal.3")
                                .frame(maxWidth: .infinity)
                        }
                        .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
                        .accessibilityHint(copy.sharedReadingManageHint)
                    }
                    if let openPoll {
                        SharedReadingPollCard(
                            poll: openPoll,
                            books: books,
                            copy: copy,
                            canManage: canManage,
                            canVote: canVote,
                            isSubmitting: isSubmitting,
                            onChooseManual: onChooseManual,
                            onVote: onVote,
                            onCancel: onCancelPoll
                        )
                    }
                } else {
                    unavailableState
                }

            case let .voting(pollID):
                if let openPoll, openPoll.id == pollID {
                    SharedReadingPollCard(
                        poll: openPoll,
                        books: books,
                        copy: copy,
                        canManage: canManage,
                        canVote: canVote,
                        isSubmitting: isSubmitting,
                        onChooseManual: onChooseManual,
                        onVote: onVote,
                        onCancel: onCancelPoll
                    )
                } else {
                    unavailableState
                }

            case .managerSelection:
                if eligibleBooks.isEmpty {
                    SharedReadingSelectBookCard(
                        copy: copy,
                        canAddBook: canAddBook,
                        isSubmitting: isSubmitting,
                        onAddBook: onAddBook
                    )
                } else {
                    SharedReadingManagerSelectionCard(
                        eligibleBookCount: eligibleBooks.count,
                        copy: copy,
                        isSubmitting: isSubmitting,
                        onChooseManual: onChooseManual,
                        onChooseRandom: onChooseRandom,
                        onStartPoll: onStartPoll
                    )
                }

            case .memberWaiting:
                SharedReadingWaitingCard(copy: copy)

            case .unavailable:
                unavailableState
            }
        }
        .onChange(of: club.id) { _, _ in
            isShowingBookDrawer = false
            pendingOpenBookID = nil
        }
        .sheet(isPresented: $isShowingBookDrawer, onDismiss: completePendingDrawerAction) {
            ClubBooksDrawer(title: copy.clubBooksTitle, closeLabel: copy.closeAction) {
                ClubBookCollectionDrawerContent(
                    club: club,
                    books: books,
                    readings: readings,
                    store: store,
                    copy: copy,
                    canStartReading: false,
                    onOpenBook: { bookID in
                        pendingOpenBookID = bookID
                        isShowingBookDrawer = false
                    },
                    onStartReading: { _ in },
                    onResumeReading: { _ in }
                )
            }
        }
    }

    @ViewBuilder
    private var unavailableState: some View {
        BookclubNotice(
            text: errorMessage ?? copy.sharedReadingStateUnavailable,
            tone: .error
        )
        Button(copy.clubRetry, action: onRetry)
            .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md))
    }

    private func completePendingDrawerAction() {
        guard let bookID = pendingOpenBookID else { return }
        pendingOpenBookID = nil
        onOpenBook(bookID)
    }

    private func bookRank(_ book: APIClubBook) -> Int {
        switch book.typedState {
        case .available: return 0
        case .archived: return 2
        case .pastRead: return 3
        case .unknown: return 1
        }
    }
}

struct SharedReadingSelectedBookCard: View {
    let round: APISharedReadingRound
    let book: APIClubBook?
    let totalBookCount: Int
    let copy: BookclubCopy
    var showsPendingParticipantAction = false
    let onOpenBook: (String) -> Void
    let onOpenPendingParticipantSelection: () -> Void
    let onViewBooks: () -> Void

    @Environment(AppSettings.self) private var settings
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    private var title: String {
        book?.book.title ?? copy.sharedReadingBookFallback
    }

    private var stateLabel: String {
        switch round.state {
        case .active: return copy.sharedReadingActiveBook
        case .scheduled: return copy.sharedReadingScheduledBook
        case .finalized, .unknown: return copy.sharedReadingStateUnavailable
        }
    }

    private var timingLabel: String {
        switch round.state {
        case .active:
            return copy.sharedReadingDeadline(formattedDate(round.deadlineAt))
        case .scheduled:
            return copy.sharedReadingScheduledFor(formattedDate(round.startsAt))
        case .finalized, .unknown:
            return copy.sharedReadingStateUnavailable
        }
    }

    var body: some View {
        BookclubCard(padding: 0) {
            Button(action: {
                if showsPendingParticipantAction {
                    onOpenPendingParticipantSelection()
                } else {
                    onOpenBook(round.clubBookId)
                }
            }) {
                heroContent
            }
            .buttonStyle(BookclubPressStyle())
            .accessibilityLabel(
                showsPendingParticipantAction
                    ? copy.sharedReadingPendingBodyLabel(title)
                    : copy.sharedReadingClubBookBodyLabel(title)
            )
            .accessibilityValue(timingLabel)
            .accessibilityHint(
                showsPendingParticipantAction
                    ? copy.sharedReadingPendingBodyHint()
                    : copy.sharedReadingClubBookBodyHint
            )

            BookclubRowDivider()

            Button(action: onViewBooks) {
                ViewThatFits(in: .horizontal) {
                    HStack(alignment: .firstTextBaseline, spacing: BookclubSpace.stackSm) {
                        collectionCount
                        Spacer(minLength: 0)
                        collectionAction.fixedSize()
                    }
                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        collectionCount
                        collectionAction
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                .padding(.horizontal, BookclubSpace.cardPaddingLg)
                .padding(.vertical, BookclubSpace.s1)
                .frame(minHeight: BookclubSpace.tapTarget)
                .contentShape(Rectangle())
            }
            .buttonStyle(BookclubPressStyle())
            .accessibilityLabel(copy.sharedReadingViewAllBooks)
            .accessibilityValue(copy.clubBookCount(totalBookCount))
            .accessibilityHint(copy.sharedReadingViewAllBooksHint)
        }
    }

    @ViewBuilder
    private var heroContent: some View {
        Group {
            if dynamicTypeSize.isAccessibilitySize {
                accessibleHero
            } else {
                standardHero
            }
        }
        .contentShape(Rectangle())
    }

    private var collectionCount: some View {
        Text(copy.clubBookCount(totalBookCount))
            .bookclubText(.labelSm)
            .foregroundStyle(BookclubColor.onSurfaceVariant)
    }

    private var collectionAction: some View {
        Text(copy.sharedReadingViewAllBooks)
            .bookclubText(.labelBold)
            .foregroundStyle(BookclubColor.primary)
            .fixedSize(horizontal: false, vertical: true)
    }

    private var standardHero: some View {
        bookDetails
            .padding(.leading, BookclubSpace.cardPaddingLg)
            .padding(.vertical, BookclubSpace.cardPadding)
            .padding(.trailing, BookclubSelectedBook.textTrailingInset)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background { blendedCover }
    }

    private var accessibleHero: some View {
        VStack(alignment: .leading, spacing: 0) {
            bookDetails
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.horizontal, BookclubSpace.cardPaddingLg)
                .padding(.vertical, BookclubSpace.cardPadding)
            blendedCover
                .frame(height: BookclubSelectedBook.accessibleCoverHeight)
        }
    }

    private var blendedCover: some View {
        GeometryReader { proxy in
            Group {
                if let book {
                    BookclubCover(
                        title: book.book.title,
                        url: book.book.coverURL,
                        size: .lg,
                        fillsWidth: true,
                        showsChrome: false
                    )
                } else {
                    BookclubColor.surfaceContainerHigh
                }
            }
            .frame(width: proxy.size.width * BookclubSelectedBook.coverWidthFraction)
            .fixedSize(horizontal: false, vertical: true)
            .frame(height: proxy.size.height, alignment: .top)
            .clipped()
            .mask(BookclubSelectedBook.leadingFade)
            .mask(BookclubSelectedBook.bottomFade)
            .frame(maxWidth: .infinity, alignment: .trailing)
        }
        .allowsHitTesting(false)
        .accessibilityHidden(true)
    }

    private var bookDetails: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            if round.state != .active {
                Text(stateLabel)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            }

            Text(title)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)
                .lineLimit(dynamicTypeSize.isAccessibilitySize ? nil : 3)
                .fixedSize(horizontal: false, vertical: true)

            if let author = book?.book.authorLine, !author.isEmpty {
                Text(author)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .lineLimit(2)
            }

            Text(timingLabel)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)

            if showsPendingParticipantAction {
                Text(copy.sharedReadingPendingHint)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.primary)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
    }

    private func formattedDate(_ value: String) -> String {
        guard let date = APITimestamp.parse(value) else { return value }
        let formatter = DateFormatter()
        formatter.locale = settings.language.locale
        formatter.dateStyle = .medium
        formatter.timeStyle = .short
        return formatter.string(from: date)
    }
}

struct SharedReadingSelectBookCard: View {
    let copy: BookclubCopy
    let canAddBook: Bool
    let isSubmitting: Bool
    let onAddBook: () -> Void

    var body: some View {
        BookclubSelectionSurface {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(copy.sharedReadingSelectBook)
                        .bookclubText(.headlineMd)
                        .foregroundStyle(BookclubColor.onSurface)
                    Text(copy.sharedReadingNoEligibleBooks)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                }

                if canAddBook {
                    Button(copy.clubAddBookAction, systemImage: "plus", action: onAddBook)
                        .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                        .disabled(isSubmitting)
                }
            }
            .padding(BookclubSpace.cardPaddingLg)
        }
    }
}

struct SharedReadingManagerSelectionCard: View {
    let eligibleBookCount: Int
    let copy: BookclubCopy
    let isSubmitting: Bool
    let onChooseManual: () -> Void
    let onChooseRandom: () -> Void
    let onStartPoll: () -> Void

    var body: some View {
        BookclubSelectionSurface {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(copy.sharedReadingManagerPrompt)
                        .bookclubText(.headlineMd)
                        .foregroundStyle(BookclubColor.onSurface)
                    Text(copy.sharedReadingManagerBody)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                }

                if eligibleBookCount == 0 {
                    Text(copy.sharedReadingNoEligibleBooks)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }

                SharedReadingManagerActionButtons(
                    copy: copy,
                    canChoose: eligibleBookCount > 0,
                    canStartPoll: eligibleBookCount >= 2,
                    isSubmitting: isSubmitting,
                    onChooseManual: onChooseManual,
                    onChooseRandom: onChooseRandom,
                    onStartPoll: onStartPoll
                )
            }
            .padding(BookclubSpace.cardPaddingLg)
        }
    }
}

private struct SharedReadingManagerActionButtons: View {
    let copy: BookclubCopy
    let canChoose: Bool
    let canStartPoll: Bool
    let isSubmitting: Bool
    let onChooseManual: () -> Void
    let onChooseRandom: () -> Void
    let onStartPoll: () -> Void

    var body: some View {
        VStack(spacing: BookclubSpace.s1) {
            action(copy.sharedReadingChooseManual, detail: copy.sharedReadingManualHint,
                   icon: "book.closed", accent: .cobalt, enabled: canChoose, onTap: onChooseManual)
            action(copy.sharedReadingChooseRandom, detail: copy.sharedReadingRandomHint,
                   icon: "shuffle", accent: .amber, enabled: canChoose, onTap: onChooseRandom)
            action(copy.sharedReadingStartPoll, detail: copy.sharedReadingPollHint,
                   icon: "person.2", accent: .moss, enabled: canStartPoll, onTap: onStartPoll)
        }
    }

    private func action(
        _ title: String,
        detail: String,
        icon: String,
        accent: BookclubAccent,
        enabled: Bool,
        onTap: @escaping () -> Void
    ) -> some View {
        Button(action: onTap) {
            HStack(spacing: BookclubSpace.stackSm) {
                Image(systemName: icon)
                    .font(.system(size: BookclubIcon.xl, weight: BookclubSelection.iconWeight))
                    .foregroundStyle(accent.ink)
                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    .background(accent.fill, in: Circle())
                VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                    Text(title).bookclubText(.labelBold).foregroundStyle(BookclubColor.onSurface)
                    Text(detail).bookclubText(.labelSm).foregroundStyle(BookclubColor.onSurfaceVariant)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .fixedSize(horizontal: false, vertical: true)
                Image(systemName: "arrow.up.right")
                    .font(.system(size: BookclubIcon.sm, weight: BookclubSelection.iconWeight))
                    .foregroundStyle(accent.ink)
                    .frame(width: BookclubSpace.s4, height: BookclubSpace.s4)
                    .background(accent.fill, in: Circle())
            }
            .multilineTextAlignment(.leading)
            .padding(.horizontal, BookclubSpace.stackSm)
            .padding(.vertical, BookclubSpace.stackSm)
            .frame(maxWidth: .infinity, minHeight: BookclubSelection.rowHeight)
            .background(BookclubColor.surfaceContainerLow)
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
            .contentShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
        }
        .buttonStyle(BookclubPressStyle())
        .disabled(!enabled || isSubmitting)
    }
}

struct SharedReadingPollCard: View {
    let poll: APISharedReadingPoll
    let books: [APIClubBook]
    let copy: BookclubCopy
    let canManage: Bool
    let canVote: Bool
    let isSubmitting: Bool
    let onChooseManual: () -> Void
    let onVote: (APISharedReadingPoll, String) -> Void
    let onCancel: (APISharedReadingPoll) -> Void

    private var booksByID: [String: APIClubBook] {
        Dictionary(books.map { ($0.id, $0) }, uniquingKeysWith: { first, _ in first })
    }

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    HStack(alignment: .firstTextBaseline, spacing: BookclubSpace.stackSm) {
                        Text(copy.sharedReadingPollTitle)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)
                        Spacer(minLength: 0)
                        Text(copy.sharedReadingPollVoteCount(poll.totalVotes))
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .monospacedDigit()
                        if canManage {
                            Menu {
                                Button(copy.sharedReadingChooseManual, systemImage: "book.closed", action: onChooseManual)
                                Button(copy.sharedReadingCancelPoll, systemImage: "xmark", role: .destructive) { onCancel(poll) }
                            } label: {
                                Image(systemName: "ellipsis")
                                    .bookclubIcon(BookclubIcon.md)
                                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                            }
                            .accessibilityLabel(copy.clubMoreActions)
                            .disabled(isSubmitting)
                        }
                    }

                    Text(copy.sharedReadingPollBody)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                }

                VStack(spacing: BookclubSpace.stackSm) {
                    ForEach(poll.options, id: \.clubBookId) { option in
                        pollOption(option)
                    }
                }


            }
        }
    }

    private func pollOption(_ option: APISharedReadingPollOption) -> some View {
        let book = booksByID[option.clubBookId]
        let isSelected = poll.viewerVoteClubBookId == option.clubBookId

        return Button {
            onVote(poll, option.clubBookId)
        } label: {
            HStack(spacing: BookclubSpace.stackSm) {
                if let book {
                    BookclubCover(
                        title: book.book.title,
                        url: book.book.coverURL,
                        size: .sm
                    )
                } else {
                    BookclubCoverPlaceholder(size: .sm)
                }

                VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                    Text(book?.book.title ?? copy.sharedReadingBookFallback)
                        .bookclubText(.labelBold)
                        .foregroundStyle(
                            isSelected
                                ? BookclubColor.onPrimaryFixedVariant
                                : BookclubColor.onSurface
                        )
                        .multilineTextAlignment(.leading)
                        .fixedSize(horizontal: false, vertical: true)

                    Text(copy.sharedReadingPollVoteCount(option.voteCount))
                        .bookclubText(.labelSm)
                        .foregroundStyle(
                            isSelected
                                ? BookclubColor.onPrimaryFixedVariant
                                : BookclubColor.onSurfaceVariant
                        )
                        .monospacedDigit()
                }
                .frame(maxWidth: .infinity, alignment: .leading)

                if isSelected {
                    VStack(spacing: BookclubSpace.micro) {
                        Image(systemName: "checkmark.circle.fill")
                            .bookclubIcon(BookclubIcon.md)
                            .accessibilityHidden(true)
                        Text(copy.sharedReadingPollYourVote)
                            .bookclubText(.labelSm)
                            .lineLimit(1)
                    }
                    .foregroundStyle(BookclubColor.onPrimaryFixedVariant)
                } else {
                    Image(systemName: "circle")
                        .bookclubIcon(BookclubIcon.xl)
                        .foregroundStyle(BookclubColor.outlineVariant)
                        .accessibilityHidden(true)
                }
            }
            .padding(BookclubSpace.stackSm)
            .frame(maxWidth: .infinity, minHeight: BookclubSpace.controlHeight)
            .background(
                isSelected
                    ? BookclubColor.primaryFixed
                    : BookclubColor.surfaceContainerLow
            )
            .clipShape(
                RoundedRectangle(cornerRadius: BookclubRadius.input, style: .continuous)
            )
            .contentShape(
                RoundedRectangle(cornerRadius: BookclubRadius.input, style: .continuous)
            )
        }
        .buttonStyle(BookclubPressStyle())
        .disabled(!canVote || isSubmitting || isSelected)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }
}

struct SharedReadingWaitingCard: View {
    let copy: BookclubCopy
    var allowsMotion = true

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var isTurning = false

    private var motionIsDisabled: Bool {
        reduceMotion || !allowsMotion
    }

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            HStack(spacing: BookclubSpace.gutter) {
                Image(systemName: "hourglass")
                    .bookclubIcon(BookclubIcon.xl)
                    .foregroundStyle(BookclubColor.primary)
                    .frame(
                        width: BookclubSpace.controlHeight,
                        height: BookclubSpace.controlHeight
                    )
                    .background(BookclubColor.primaryTint10)
                    .clipShape(Circle())
                    .rotationEffect(.degrees(isTurning && !motionIsDisabled ? 180 : 0))
                    .animation(motionIsDisabled ? nil : BookclubMotion.waiting, value: isTurning)
                    .accessibilityHidden(true)

                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(copy.sharedReadingWaitingTitle)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)
                    Text(copy.sharedReadingWaitingBody)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .onAppear { isTurning = !motionIsDisabled }
        .onChange(of: reduceMotion) { _, reduced in
            isTurning = !reduced && allowsMotion
        }
        .accessibilityElement(children: .combine)
    }
}

struct SharedReadingBooksLoadingCard: View {
    let label: String
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    var body: some View {
        BookclubCard(padding: 0) {
            if dynamicTypeSize.isAccessibilitySize {
                details
                    .padding(.horizontal, BookclubSpace.cardPaddingLg)
                    .padding(.vertical, BookclubSpace.cardPadding)
                artwork.frame(height: BookclubSelectedBook.accessibleCoverHeight)
            } else {
                details
                    .padding(.leading, BookclubSpace.cardPaddingLg)
                    .padding(.trailing, BookclubSelectedBook.textTrailingInset)
                    .padding(.vertical, BookclubSpace.cardPadding)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background { artwork }
            }
            BookclubRowDivider()
            ViewThatFits(in: .horizontal) {
                HStack(spacing: BookclubSpace.stackSm) {
                    BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6)
                    Spacer(minLength: BookclubSpace.stackSm)
                    BookclubSkeletonLine(.labelBold, width: BookclubSpace.s6 * 3)
                }
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6)
                    BookclubSkeletonLine(.labelBold, width: BookclubSpace.s6 * 3)
                }
            }
            .padding(.horizontal, BookclubSpace.cardPaddingLg)
            .padding(.vertical, BookclubSpace.s1)
            .frame(minHeight: BookclubSpace.tapTarget)
        }
        .bookclubSkeleton(label: label)
    }

    private var details: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            VStack(spacing: 0) {
                BookclubSkeletonLine(.headlineLg)
                BookclubSkeletonLine(.headlineLg)
            }
            BookclubSkeletonLine(.bodyMd, width: BookclubSpace.s6 * 2)
            BookclubSkeletonLine(.labelSm)
        }
    }

    private var artwork: some View {
        GeometryReader { proxy in
            BookclubColor.surfaceContainerHigh
                .frame(width: proxy.size.width * BookclubSelectedBook.coverWidthFraction)
                .mask(BookclubSelectedBook.leadingFade)
                .mask(BookclubSelectedBook.bottomFade)
                .frame(maxWidth: .infinity, alignment: .trailing)
        }
    }
}

struct SharedReadingPollSetupSheet: View {
    let books: [APIClubBook]
    let isSubmitting: Bool
    let onConfirm: ([String]) async -> Bool

    @State private var didFail = false
    @State private var isSaving = false
    @Environment(AppSettings.self) private var settings
    @Environment(\.dismiss) private var dismiss

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }
    private var candidates: [APIClubBook] { SharedReadingPollSelection.candidates(from: books) }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        Text(copy.sharedReadingPollSetupTitle)
                            .bookclubText(.headlineLg)
                            .foregroundStyle(BookclubColor.onSurface)
                            .accessibilityAddTraits(.isHeader)
                        Text(copy.sharedReadingPollSetupBody)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                    }
                    if didFail {
                        BookclubNotice(text: copy.sharedReadingPollCreateFailed, tone: .error)
                    }
                    if candidates.count < 2 {
                        BookclubNotice(text: copy.sharedReadingPollNeedsBooks, tone: .info)
                    }
                    VStack(spacing: BookclubSpace.stackSm) {
                        ForEach(candidates) { book in
                            SharedReadingBookOption(book: book)
                        }
                    }
                }
                .padding(BookclubSpace.containerMargin)
            }
            .background(BookclubColor.surface)
            .safeAreaInset(edge: .bottom) {
                Button(copy.sharedReadingPollOpenAction) { confirm() }
                    .buttonStyle(BookclubButtonStyle(isLoading: isSaving || isSubmitting))
                    .disabled(candidates.count < 2 || isSaving || isSubmitting)
                    .padding(BookclubSpace.containerMargin)
                    .background(BookclubColor.surface)
            }
            .navigationTitle("")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(copy.closeAction, systemImage: "xmark") { dismiss() }
                        .labelStyle(.iconOnly)
                        .disabled(isSaving || isSubmitting)
                }
            }
        }
        .bookclubSheet([.large])
        .interactiveDismissDisabled(isSaving || isSubmitting)
    }

    private func confirm() {
        let selection = candidates.map(\.id)
        guard (2...4).contains(selection.count), !isSubmitting, !isSaving else { return }
        isSaving = true
        didFail = false
        Task {
            let succeeded = await onConfirm(selection)
            isSaving = false
            if succeeded { dismiss() } else { didFail = true }
        }
    }
}

struct ClubBooks: View {
    let club: APIClub
    let books: [APIClubBook]
    let readings: [APIClubReading]
    let store: LibraryStore
    let copy: BookclubCopy
    let canStartReading: Bool
    let canAddBook: Bool
    let onOpenBook: (String) -> Void
    let onAddBook: () -> Void
    let onStartReading: (APIClubBook) -> Void
    let onResumeReading: (APIClubReading) -> Void

    @Binding var isShowingBookDrawer: Bool
    @State private var pendingOpenBookID: String?
    @State private var pendingStartBook: APIClubBook?
    @State private var pendingResumeReading: APIClubReading?

    /// The reader's own status for each club book, keyed by club book id.
    ///
    /// The club readings endpoint cannot answer this and is not meant to: it reports
    /// `outcome`, which stays null for as long as a reading is open, and the server
    /// presents club progress "without private ReadingRecord data". But starting a club
    /// reading pauses the *reading records* behind the reader's other open club readings
    /// — their `outcome` is untouched — so every other club book arrived here
    /// indistinguishable from the one actually being read, and a club with four books
    /// claimed the reader was reading all four.
    ///
    /// The fact lives in the reader's own records, which the library already holds. Two
    /// dictionaries and one pass: matching by catalogue id, or by external id for a book
    /// the shelf picked up from search rather than from the club. Resolved here rather
    /// than per row, because the per-row version scanned the whole library once per book.
    private var viewerStatuses: [String: ReadingStatus] {
        var byBookID: [String: ReadingStatus] = [:]
        var byExternalID: [String: ReadingStatus] = [:]
        for entry in store.books {
            guard let status = entry.status else { continue }
            byBookID[entry.book.id] = status
            if let external = entry.book.externalId, !external.isEmpty {
                byExternalID[external] = status
            }
        }

        var result: [String: ReadingStatus] = [:]
        for book in books {
            if let status = byBookID[book.book.id] {
                result[book.id] = status
            } else if let external = book.book.externalId, let status = byExternalID[external] {
                result[book.id] = status
            }
        }
        return result
    }

    private var orderedBooks: [APIClubBook] {
        books.sorted { left, right in
            bookRank(left) < bookRank(right)
        }
    }

    var body: some View {
        // Counted once per render. `activeReaderCounts` used to be a computed
        // property read once per row *and* once by `leadingBookID`, and each read
        // built a fresh grouping dictionary over every reading in the club — so a
        // ten-book club built twenty dictionaries per pass.
        let counts = activeReaderCounts
        let leader = leadingBookID(in: counts)
        let statuses = viewerStatuses
        let ordered = orderedBooks
        let current = ordered.filter { $0.typedState != .pastRead }
        let past = ordered.filter { $0.typedState == .pastRead }

        Group {
            if current.isEmpty {
                if past.isEmpty {
                    if canAddBook {
                        BookclubEmptyState(
                            title: copy.clubNoBooksTitle,
                            message: copy.clubNoBooks,
                            glyph: "books.vertical",
                            accent: .cobalt
                        ) {
                            Button(copy.clubAddBookAction, action: onAddBook)
                                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md, fullWidth: false))
                        }
                    } else {
                        // intentionally no CTA: read-only Club members cannot add a book.
                        BookclubEmptyState(
                            title: copy.clubNoBooksTitle,
                            message: copy.clubNoBooks,
                            glyph: "books.vertical",
                            accent: .cobalt
                        ) { EmptyView() }
                    }
                }
            } else {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    BookclubSectionHeader(title: copy.clubAddBookMode)

                    switch ClubBookCollectionPresentation.resolve(bookCount: current.count) {
                    case .empty:
                        EmptyView()

                    case .single:
                        if let book = current.first {
                            bookRow(
                                book,
                                counts: counts,
                                leader: leader,
                                statuses: statuses,
                                onOpen: nil,
                                onStart: onStartReading,
                                onResume: onResumeReading
                            )
                        }

                    case .deck:
                        Button {
                            isShowingBookDrawer = true
                        } label: {
                            ClubBookDeckCard(
                                books: current,
                                totalBookCount: current.count,
                                copy: copy
                            )
                        }
                        .buttonStyle(BookclubPressStyle())
                        .accessibilityElement(children: .ignore)
                        .accessibilityLabel(copy.clubAddBookMode)
                        .accessibilityValue(copy.clubBookCount(current.count))
                        .accessibilityHint(copy.clubBookDrawerOpenHint)
                    }
                }
            }

            if !past.isEmpty {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    BookclubSectionHeader(title: copy.clubPastReadsTitle, count: past.count)
                    ForEach(past) { book in
                        bookRow(
                            book,
                            counts: counts,
                            leader: leader,
                            statuses: statuses,
                            onOpen: { onOpenBook(book.id) },
                            onStart: onStartReading,
                            onResume: onResumeReading
                        )
                    }
                }
            }
        }
        .onChange(of: club.id) { _, _ in
            isShowingBookDrawer = false
            pendingOpenBookID = nil
            pendingStartBook = nil
            pendingResumeReading = nil
        }
        .sheet(isPresented: $isShowingBookDrawer, onDismiss: completePendingDrawerAction) {
            ClubBooksDrawer(title: copy.clubBooksTitle, closeLabel: copy.closeAction) {
                ClubBookCollectionDrawerContent(
                    club: club,
                    books: books,
                    readings: readings,
                    store: store,
                    copy: copy,
                    canStartReading: canStartReading,
                    onOpenBook: { bookID in
                        pendingOpenBookID = bookID
                        isShowingBookDrawer = false
                    },
                    onStartReading: { book in
                        pendingStartBook = book
                        isShowingBookDrawer = false
                    },
                    onResumeReading: { reading in
                        pendingResumeReading = reading
                        isShowingBookDrawer = false
                    }
                )
            }
        }
    }

    private func completePendingDrawerAction() {
        if let reading = pendingResumeReading {
            pendingResumeReading = nil
            onResumeReading(reading)
            return
        }

        if let book = pendingStartBook {
            pendingStartBook = nil
            onStartReading(book)
            return
        }

        guard let bookID = pendingOpenBookID else { return }
        pendingOpenBookID = nil
        onOpenBook(bookID)
    }

    private func bookRow(
        _ book: APIClubBook,
        counts: [String: Int],
        leader: String?,
        statuses: [String: ReadingStatus],
        onOpen: (() -> Void)?,
        onStart: @escaping (APIClubBook) -> Void,
        onResume: @escaping (APIClubReading) -> Void
    ) -> some View {
        ClubBookRow(
            club: club,
            book: book,
            readings: readings,
            viewerStatus: statuses[book.id],
            copy: copy,
            canStartReading: canStartReading,
            activeReaderCount: counts[book.id] ?? 0,
            isMostRead: leader == book.id,
            onOpen: onOpen,
            onStartReading: onStart,
            onResumeReading: onResume
        )
    }

    private func bookRank(_ book: APIClubBook) -> Int {
        switch book.typedState {
        case .available: return 0
        case .archived: return 2
        case .pastRead: return 3
        case .unknown: return 1
        }
    }

    /// A member counts once, on the book they are actually on.
    ///
    /// This used to add up every open reading, so a member who had ever started three
    /// books was three readers and every book in the club claimed readers — while the
    /// stats strip directly above counted *people* and reported a smaller number. Two
    /// answers to the same question, 200pt apart. A club member reads one book at a
    /// time, so each member is attributed to their most recently started open reading
    /// and to nothing else; the per-book counts now sum to the strip.
    private var activeReaderCounts: [String: Int] {
        var counts: [String: Int] = [:]
        for reading in latestOpenClubReadingsByMembership(readings).values {
            counts[reading.clubBookId, default: 0] += 1
        }
        return counts
    }

    /// Ties break on the book id so the fire mark does not hop between two books
    /// between launches.
    private func leadingBookID(in counts: [String: Int]) -> String? {
        counts.max {
            $0.value == $1.value ? $0.key > $1.key : $0.value < $1.value
        }?.key
    }
}

private struct ClubBooksDrawer<Content: View>: View {
    let title: String
    let closeLabel: String
    @ViewBuilder let content: () -> Content

    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            BookclubPage(
                flow: .form,
                backdrop: .none,
                topPadding: BookclubSpace.s2,
                bottomPadding: BookclubSpace.s3
            ) {
                content()
            }
            .navigationTitle(title)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button { dismiss() } label: {
                        Image(systemName: "xmark")
                            .bookclubIcon(BookclubIcon.sm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                            .contentShape(Rectangle())
                    }
                    .accessibilityLabel(closeLabel)
                }
            }
        }
        .bookclubSheet([.medium, .large])
    }
}

struct ClubBookDeckCard: View {
    let books: [APIClubBook]
    let totalBookCount: Int
    let copy: BookclubCopy

    var body: some View {
        BookclubCard(padding: 0) {
            ZStack(alignment: .bottom) {
                ClubBookDeckArtwork(books: books)

                Rectangle()
                    .fill(.ultraThinMaterial)
                    .mask {
                        LinearGradient(
                            stops: [
                                .init(color: .clear, location: 0),
                                .init(
                                    color: .black.opacity(BookclubBookDeck.blendMaskMidAlpha),
                                    location: BookclubBookDeck.blendMaskMidStop
                                ),
                                .init(color: .black, location: 1)
                            ],
                            startPoint: .top,
                            endPoint: .bottom
                        )
                    }
                    .frame(height: BookclubBookDeck.blendHeight)

                LinearGradient(
                    stops: [
                        .init(color: BookclubColor.surfaceContainerLowest.opacity(0), location: 0),
                        .init(
                            color: BookclubColor.surfaceContainerLowest.opacity(BookclubBookDeck.blendSurfaceSoftAlpha),
                            location: BookclubBookDeck.blendSurfaceSoftStop
                        ),
                        .init(color: BookclubColor.surfaceContainerLowest, location: BookclubBookDeck.blendSurfaceSolidStop),
                        .init(color: BookclubColor.surfaceContainerLowest, location: 1)
                    ],
                    startPoint: .top,
                    endPoint: .bottom
                )
                .frame(height: BookclubBookDeck.blendHeight)

                labels
            }
            .frame(maxWidth: .infinity)
            .frame(height: BookclubBookDeck.cardHeight)
        }
    }

    private var labels: some View {
        HStack(alignment: .firstTextBaseline, spacing: BookclubSpace.stackSm) {
            Text(copy.clubBookCount(totalBookCount))
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurface)

            Spacer(minLength: 0)

            Text(copy.clubBookDrawerOpenAction)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.primary)
        }
        .padding(.horizontal, BookclubSpace.cardPadding)
        .padding(.bottom, BookclubSpace.stackMd)
    }
}

private struct ClubBookDeckArtwork: View {
    let books: [APIClubBook]

    var body: some View {
        ZStack(alignment: .bottom) {
            ForEach(Array(books.enumerated()), id: \.element.id) { index, book in
                BookclubCover(title: book.book.title, url: book.book.coverURL, size: .lg)
                    .scaleEffect(
                        BookclubBookDeck.scale(index: index, count: books.count),
                        anchor: .bottom
                    )
                    .rotationEffect(
                        BookclubBookDeck.rotation(index: index, count: books.count),
                        anchor: .bottom
                    )
                    .offset(
                        x: BookclubBookDeck.horizontalOffset(index: index, count: books.count)
                    )
                    .zIndex(BookclubBookDeck.zIndex(index: index, count: books.count))
            }
        }
        .frame(maxWidth: .infinity)
        .frame(height: BookclubBookDeck.cardHeight, alignment: .bottom)
        .clipped()
        .accessibilityHidden(true)
    }
}

private enum ClubBookCollectionTab: Hashable {
    case toRead
    case pastRead
}

private let clubBookGridColumns = Array(
    repeating: GridItem(.flexible(), spacing: BookclubLibraryCardMetric.gridGap, alignment: .top),
    count: BookclubLibraryCardMetric.gridColumnCount
)

/// The all-books drawer has the same two collection modes as the add-book flow.
/// The category and the book's state are intentionally different pieces of UI:
/// the former filters the collection, while a past-read card says "Finished".
private struct ClubBookCollectionTabs: View {
    let selected: ClubBookCollectionTab
    let copy: BookclubCopy
    let onSelect: (ClubBookCollectionTab) -> Void

    var body: some View {
        HStack(spacing: BookclubRadius.hairline) {
            tab(
                .toRead,
                label: copy.clubAddBookMode,
                selectedFill: BookclubColor.primaryFixed,
                selectedInk: BookclubColor.onPrimaryFixedVariant
            )
            tab(
                .pastRead,
                label: copy.clubPastReadsTitle,
                selectedFill: BookclubColor.tertiary,
                selectedInk: BookclubColor.onTertiary
            )
        }
        .padding(BookclubRadius.hairline)
        .background(BookclubColor.surfaceContainerLow)
        .clipShape(Capsule())
        .accessibilityElement(children: .contain)
    }

    private func tab(
        _ tab: ClubBookCollectionTab,
        label: String,
        selectedFill: Color,
        selectedInk: Color
    ) -> some View {
        Button {
            onSelect(tab)
        } label: {
            Text(label)
                .bookclubText(.labelBold)
                .foregroundStyle(selected == tab ? selectedInk : BookclubColor.onSurfaceVariant)
                .lineLimit(2)
                .multilineTextAlignment(.center)
                .fixedSize(horizontal: false, vertical: true)
                .frame(maxWidth: .infinity)
                .frame(minHeight: BookclubSpace.tapTarget)
                .background(selected == tab ? selectedFill : Color.clear)
                .clipShape(Capsule())
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
        .accessibilityAddTraits(selected == tab ? [.isSelected] : [])
    }
}

private struct ClubBookCollectionDrawerContent: View {
    let club: APIClub
    let books: [APIClubBook]
    let readings: [APIClubReading]
    let store: LibraryStore
    let copy: BookclubCopy
    let canStartReading: Bool
    let onOpenBook: (String) -> Void
    let onStartReading: (APIClubBook) -> Void
    let onResumeReading: (APIClubReading) -> Void

    @State private var selectedTab: ClubBookCollectionTab = .toRead
    @State private var viewMode: BookclubViewMode = .list

    private var orderedBooks: [APIClubBook] {
        books.sorted { left, right in
            bookRank(left) < bookRank(right)
        }
    }

    private var viewerStatuses: [String: ReadingStatus] {
        var byBookID: [String: ReadingStatus] = [:]
        var byExternalID: [String: ReadingStatus] = [:]
        for entry in store.books {
            guard let status = entry.status else { continue }
            byBookID[entry.book.id] = status
            if let external = entry.book.externalId, !external.isEmpty {
                byExternalID[external] = status
            }
        }

        var result: [String: ReadingStatus] = [:]
        for book in books {
            if let status = byBookID[book.book.id] {
                result[book.id] = status
            } else if let external = book.book.externalId,
                      let status = byExternalID[external] {
                result[book.id] = status
            }
        }
        return result
    }

    private var activeReaderCounts: [String: Int] {
        var counts: [String: Int] = [:]
        for reading in latestOpenClubReadingsByMembership(readings).values {
            counts[reading.clubBookId, default: 0] += 1
        }
        return counts
    }

    private var leadingBookID: String? {
        activeReaderCounts.max {
            $0.value == $1.value ? $0.key > $1.key : $0.value < $1.value
        }?.key
    }

    var body: some View {
        let ordered = orderedBooks
        let current = ordered.filter { $0.typedState != .pastRead }
        let past = ordered.filter { $0.typedState == .pastRead }
        let hasBothCategories = !current.isEmpty && !past.isEmpty
        let visibleTab = hasBothCategories
            ? selectedTab
            : (current.isEmpty ? .pastRead : .toRead)
        let visibleBooks = visibleTab == .pastRead ? past : current
        let counts = activeReaderCounts
        let leader = leadingBookID
        let statuses = viewerStatuses

        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            if books.isEmpty {
                // intentionally no CTA: this drawer only exposes the existing collection; Club detail owns Add book.
                BookclubEmptyState(
                    title: copy.clubNoBooksTitle,
                    message: copy.clubNoBooks,
                    glyph: "books.vertical",
                    accent: .cobalt
                ) { EmptyView() }
            } else {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    if hasBothCategories {
                        ClubBookCollectionTabs(selected: selectedTab, copy: copy) {
                            selectedTab = $0
                        }
                    }

                    HStack {
                        Spacer(minLength: 0)
                        BookclubViewModeToggle(
                            mode: $viewMode,
                            gridLabel: copy.libraryGridView,
                            listLabel: copy.libraryListView
                        )
                    }
                }

                if viewMode == .grid {
                    LazyVGrid(
                        columns: clubBookGridColumns,
                        alignment: .leading,
                        spacing: BookclubLibraryCardMetric.gridGap
                    ) {
                        ForEach(visibleBooks) { book in
                            bookRow(
                                book,
                                counts: counts,
                                leader: leader,
                                statuses: statuses
                            )
                        }
                    }
                } else {
                    VStack(spacing: BookclubSpace.gutter) {
                        ForEach(visibleBooks) { book in
                            bookRow(
                                book,
                                counts: counts,
                                leader: leader,
                                statuses: statuses
                            )
                        }
                    }
                }
            }
        }
    }

    private func bookRow(
        _ book: APIClubBook,
        counts: [String: Int],
        leader: String?,
        statuses: [String: ReadingStatus]
    ) -> some View {
        ClubBookRow(
            club: club,
            book: book,
            readings: readings,
            viewerStatus: statuses[book.id],
            copy: copy,
            canStartReading: canStartReading,
            activeReaderCount: counts[book.id] ?? 0,
            isMostRead: leader == book.id,
            layout: viewMode,
            onOpen: { onOpenBook(book.id) },
            onStartReading: onStartReading,
            onResumeReading: onResumeReading
        )
    }

    private func bookRank(_ book: APIClubBook) -> Int {
        switch book.typedState {
        case .available: return 0
        case .archived: return 2
        case .pastRead: return 3
        case .unknown: return 1
        }
    }
}

private struct ClubBookRow: View {
    let club: APIClub
    let book: APIClubBook
    let readings: [APIClubReading]
    /// Where the reader's own reading record for this book stands, when they have one.
    let viewerStatus: ReadingStatus?
    let copy: BookclubCopy
    let canStartReading: Bool
    let activeReaderCount: Int
    let isMostRead: Bool
    var layout: BookclubViewMode = .list
    let onOpen: (() -> Void)?
    let onStartReading: (APIClubBook) -> Void
    let onResumeReading: (APIClubReading) -> Void

    /// What this reader has done with this book. Resolved once and passed down.
    ///
    /// It used to be two computed properties over a third — `activeReading` and
    /// `latestReading` both read `ownReadings`, which filtered *and sorted* every
    /// reading in the club. `body`, `statusLabel`, `cardContent` and `actionView`
    /// between them read those seven times per render, so one row re-sorted the club's
    /// readings seven times and a ten-book club seventy.
    private struct ViewerReadings {
        var active: APIClubReading?
        var latest: APIClubReading?
    }

    /// One pass, no sort, no allocation: "latest" only needs the maximum `startedAt`,
    /// and a reader has at most one open reading of a given book.
    private var viewerReadings: ViewerReadings {
        guard let membershipID = club.viewerMembership?.id else { return ViewerReadings() }

        var result = ViewerReadings()
        for reading in readings
        where reading.clubMembershipId == membershipID && reading.clubBookId == book.id {
            if reading.outcome == nil && reading.isLifecycleActive { result.active = reading }
            if result.latest == nil || (reading.startedAt ?? "") > (result.latest?.startedAt ?? "") {
                result.latest = reading
            }
        }
        return result
    }

    /// Five states, and the tone is what tells them apart. They were all drawn as bare
    /// `label-bold` in `primary`, so "Reading now" and "Not started" were the same
    /// colour at the same weight and the row said nothing at a glance. Mint is reading
    /// progress, the cobalt container is a finished book, and neither paused, started
    /// nor archived earns emphasis.
    ///
    /// An open club reading is not the same as a book the reader is turning pages in.
    /// Starting one club book pauses the reading records behind all the others while
    /// their club readings stay open, so "is it open" comes from the club and "is it
    /// moving" comes from the reader's own record. Paused takes the neutral tone, not
    /// mint: mint is progress, and a paused book is the absence of it.
    private func statusBadge(_ status: ClubBookParticipationPresentation.Status) -> BookclubStatusBadge {
        switch status {
        case .archived:
            return BookclubStatusBadge(label: copy.clubArchivedBook, tone: .neutral)
        case .pastRead:
            return BookclubStatusBadge(label: copy.clubReadingFinished, tone: .progress)
        case .unavailable:
            return BookclubStatusBadge(label: copy.clubBookStateUnavailable, tone: .neutral)
        case .pending:
            return BookclubStatusBadge(label: copy.sharedReadingPending, tone: .neutral)
        case .notStarted:
            return BookclubStatusBadge(label: copy.clubBookNotStarted, tone: .neutral)
        case .reading:
            return BookclubStatusBadge(label: copy.clubReadingNow, tone: .progress)
        case .paused:
            return BookclubStatusBadge(label: copy.clubReadingPaused, tone: .neutral)
        case .read:
            return BookclubStatusBadge(label: copy.clubReadingRead, tone: .primary)
        case .abandoned:
            return BookclubStatusBadge(label: copy.clubReadingAbandoned, tone: .neutral)
        case .withdrawn:
            return BookclubStatusBadge(label: copy.clubReadingWithdrawn, tone: .neutral)
        case .unknownOutcome:
            return BookclubStatusBadge(label: copy.clubReadingUnavailable, tone: .neutral)
        }
    }

    var body: some View {
        let viewer = viewerReadings
        let participation = ClubBookParticipationPresentation.resolve(
            bookState: book.typedState,
            activeReading: viewer.active,
            latestReading: viewer.latest,
            personalStatus: viewerStatus
        )
        let resumableReading = viewer.latest.flatMap { reading in
            reading.lifecycle == "suspended" && reading.outcome == nil ? reading : nil
        }

        // Every row opens, and every row opens the same screen: the club's side of this
        // book. It used to push the reader's *own* book screen, and only when they owned
        // the book — so a title nobody had added yet was a dead card, and a club book you
        // had finished sent you somewhere with nothing about the club on it.
        //
        // The vault carries a link back to the reader's own book screen, so nothing that
        // used to be reachable from here stopped being reachable; it is one tap further
        // on, behind the screen that is actually about the club.
        Group {
            if let onOpen {
                Button(action: onOpen) {
                    cardContent(participation, resumableReading: resumableReading)
                }
            } else {
                NavigationLink(value: AppRoute.clubBook(club: club.id, book: book.id)) {
                    cardContent(participation, resumableReading: resumableReading)
                }
            }
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityHint(copy.clubVaultOpenHint)
    }

    @ViewBuilder
    private func inlineSignals(_ participation: ClubBookParticipationPresentation) -> some View {
        statusBadge(participation.status)

        if activeReaderCount > 0 {
            ClubBookSignal(
                text: copy.clubReadingNowCount(activeReaderCount),
                systemImage: "person.2",
                tint: BookclubColor.onSurfaceVariant
            )
        }
    }

    @ViewBuilder
    private func cardContent(
        _ participation: ClubBookParticipationPresentation,
        resumableReading: APIClubReading?
    ) -> some View {
        if layout == .grid {
            gridCardContent(participation, resumableReading: resumableReading)
        } else {
            listCardContent(participation, resumableReading: resumableReading)
        }
    }

    private func gridCardContent(
        _ participation: ClubBookParticipationPresentation,
        resumableReading: APIClubReading?
    ) -> some View {
        BookclubCard(
            padding: BookclubLibraryCardMetric.cardInset
        ) {
            VStack(alignment: .leading, spacing: BookclubLibraryCardMetric.contentGap) {
                BookclubCover(
                    title: book.book.title,
                    url: book.book.coverURL,
                    size: .md,
                    fillsWidth: true
                )
                .padding(.horizontal, BookclubLibraryCardMetric.coverInlineInset)

                VStack(alignment: .leading, spacing: BookclubLibraryCardMetric.metadataGap) {
                    Text(book.book.title)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.onSurface)
                        .lineLimit(BookclubLibraryCardMetric.titleLineCount)
                        .fixedSize(horizontal: false, vertical: true)

                    Text(book.book.authorLine)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .lineLimit(BookclubLibraryCardMetric.authorLineCount)
                }

                ViewThatFits(in: .horizontal) {
                    HStack(spacing: BookclubSpace.stackSm) { inlineSignals(participation) }

                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        inlineSignals(participation)
                    }
                }

                if canStartReading, participation.action == .start {
                    Button {
                        onStartReading(book)
                    } label: {
                        Text(copy.clubStartReading)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .sm, fullWidth: false))
                }

                if canStartReading,
                   participation.action == .resume,
                   let resumableReading {
                    Button {
                        onResumeReading(resumableReading)
                    } label: {
                        Text(copy.clubResumeReading)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .sm, fullWidth: false))
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .overlay(alignment: .topTrailing) {
            if isMostRead {
                BookclubFlameMark(accessibilityLabel: copy.clubMostReaders)
                    .padding(BookclubLibraryCardMetric.cardInset)
            }
        }
    }

    private func listCardContent(
        _ participation: ClubBookParticipationPresentation,
        resumableReading: APIClubReading?
    ) -> some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                    BookclubCover(title: book.book.title, url: book.book.coverURL, size: .md)

                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        Text(book.book.title)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .fixedSize(horizontal: false, vertical: true)

                        Text(book.book.authorLine)
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .lineLimit(2)

                        Spacer(minLength: 0)

                        // The activity row belongs to the cover's baseline, not to the
                        // title's last line. The spacer keeps a one-line title from
                        // leaving the badge stranded in the middle of the card.
                        ViewThatFits(in: .horizontal) {
                            HStack(spacing: BookclubSpace.stackSm) { inlineSignals(participation) }

                            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                                inlineSignals(participation)
                            }
                        }
                        .padding(.top, BookclubSpace.s1)
                    }
                    .frame(minHeight: BookclubCover.Size.md.height, alignment: .top)
                    .frame(maxWidth: .infinity, alignment: .leading)

                    // The fire is the single status signal for this book, so keep it in the
                    // card's corner.
                    if isMostRead {
                        BookclubFlameMark(accessibilityLabel: copy.clubMostReaders)
                    }
                }

                if canStartReading, participation.action == .start {
                    // Ghost, not filled. A solid cobalt block on every unread book turned
                    // the list into a column of buttons with the books behind them, and the
                    // `book.closed` glyph next to the words "Start reading" was decoration
                    // repeating the label — `foundations.md`: an icon earns its place by
                    // saying something the words do not.
                    Button {
                        onStartReading(book)
                    } label: {
                        Text(copy.clubStartReading)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .sm, fullWidth: false))
                }

                if canStartReading,
                   participation.action == .resume,
                   let resumableReading {
                    Button {
                        onResumeReading(resumableReading)
                    } label: {
                        Text(copy.clubResumeReading)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .sm, fullWidth: false))
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}

private struct ClubBookSignal: View {
    let text: String
    let systemImage: String
    let tint: Color

    var body: some View {
        Label(text, systemImage: systemImage)
            .bookclubText(.labelSm)
            .foregroundStyle(tint)
            .lineLimit(1)
            .fixedSize(horizontal: true, vertical: false)
    }
}

/// The reading leaderboard, scoped by book.
///
/// It used to show exactly one board — the club's most-read book — titled with that
/// book's own name, so the standings for every other book in the club were unreachable
/// and the section header above it promised a leaderboard for the club. The scope is
/// now the reader's: everyone's pages added up, or one book at a time.
///
/// A swipeable carousel was the ask. `components.md` has no paged container and `Select`
/// is on the removed list, so neither a carousel nor a dropdown is available without
/// adding a component — a chip row is how this system already filters a list in place.
struct ClubLeaderboardProjection {
    struct Row: Identifiable {
        /// The membership, because a row is a person — in the "all books" scope one
        /// person's several readings collapse into one row.
        let id: String
        let pages: Int
        let membership: APIClubMembership?
    }

    var scopes: [APIClubBook] = []
    var rows: [Row] = []
    var hasActiveReaders = false

    func displayedRank(at index: Int) -> Int {
        hasActiveReaders ? index + 1 : 0
    }

    static func resolve(
        books: [APIClubBook],
        readings: [APIClubReading],
        memberships: [APIClubMembership],
        scope: String?
    ) -> ClubLeaderboardProjection {
        let open = Array(latestOpenClubReadingsByMembership(readings).values)

        // Pages per person over the readings this scope covers. "All books" adds a
        // member's books together, which is the only honest way to rank people across
        // boards of different lengths.
        var pagesByMember: [String: Int] = [:]
        for reading in open where scope == nil || reading.clubBookId == scope {
            pagesByMember[reading.clubMembershipId, default: 0] += reading.trackedPages ?? 0
        }

        let membersByID = Dictionary(
            memberships.map { ($0.id, $0) },
            uniquingKeysWith: { first, _ in first }
        )
        let rows: [Row]
        let hasActiveReaders = !pagesByMember.isEmpty
        if hasActiveReaders {
            rows = pagesByMember
                .map { Row(id: $0.key, pages: $0.value, membership: membersByID[$0.key]) }
                // The membership breaks a tie, so two members on nought pages hold
                // their places instead of trading them between renders.
                .sorted { $0.pages == $1.pages ? $0.id < $1.id : $0.pages > $1.pages }
        } else if books.isEmpty {
            rows = []
        } else {
            // A board with no active reader still represents the Club. Keep every active member
            // visible at zero while omitting blocked or otherwise inactive memberships.
            rows = memberships
                .filter { $0.state == "active" }
                .sorted { $0.id < $1.id }
                .map { Row(id: $0.id, pages: 0, membership: $0) }
        }

        return ClubLeaderboardProjection(
            // Filters describe the Club collection, independent of current activity.
            // A book with no active reader remains reachable and renders a neutral zero board.
            scopes: books,
            rows: rows,
            hasActiveReaders: hasActiveReaders
        )
    }
}

private struct ClubCompetition: View {
    let books: [APIClubBook]
    let readings: [APIClubReading]
    let memberships: [APIClubMembership]
    let copy: BookclubCopy

    /// `nil` is every book at once.
    @State private var scope: String?

    /// Derived once per render. SwiftUI does not memoise a computed property, and the
    /// version this replaced had `body` read one four times over.
    private var standings: ClubLeaderboardProjection {
        ClubLeaderboardProjection.resolve(
            books: books,
            readings: readings,
            memberships: memberships,
            scope: scope
        )
    }

    var body: some View {
        let standings = standings

        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            if standings.scopes.count > 1 {
                scopePicker(standings.scopes)
            }

            if standings.scopes.isEmpty {
                ClubDetailEmptyRow(glyph: "trophy", text: copy.clubCompetitionEmpty)
            }

            if !standings.rows.isEmpty {
                BookclubCard(padding: 0) {
                    VStack(alignment: .leading, spacing: 0) {
                        // One book and therefore no chips: the card names the board
                        // itself. With chips above it, the selected one already does —
                        // printing it twice is the same words 40pt apart.
                        if standings.scopes.count == 1, let only = standings.scopes.first {
                            Text(only.book.title)
                                .bookclubText(.headlineSm)
                                .foregroundStyle(BookclubColor.onSurface)
                                .fixedSize(horizontal: false, vertical: true)
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .padding(BookclubSpace.cardPaddingLg)
                        }

                        ForEach(Array(standings.rows.enumerated()), id: \.element.id) { index, row in
                            ClubCompetitionRow(
                                rank: standings.displayedRank(at: index),
                                pages: row.pages,
                                membership: row.membership,
                                highlightsLeader: standings.hasActiveReaders,
                                copy: copy
                            )
                            if index < standings.rows.count - 1 {
                                BookclubRowDivider()
                            }
                        }
                    }
                }
            }
        }
        // A book can be archived, removed, or finished by its last reader while this is
        // on screen. The scope falls back to every book rather than to an empty card
        // whose chip is gone.
        .onChange(of: standings.scopes.map(\.id)) { _, ids in
            if let scope, !ids.contains(scope) { self.scope = nil }
        }
    }

    private func scopePicker(_ scopes: [APIClubBook]) -> some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: BookclubSpace.s1) {
                BookclubChip(label: copy.clubLeaderboardAll, isSelected: scope == nil) {
                    scope = nil
                }

                ForEach(scopes) { book in
                    BookclubChip(label: book.book.title, isSelected: scope == book.id) {
                        scope = book.id
                    }
                }
            }
            .padding(.horizontal, BookclubSpace.containerMargin)
        }
        // The row scrolls the full width of the screen and re-applies the page's own
        // margin inside, so the first chip lines up with the cards under it and the
        // last one runs off the edge instead of stopping short of it.
        .padding(.horizontal, -BookclubSpace.containerMargin)
        .accessibilityLabel(copy.clubLeaderboardScope)
    }
}

private struct ClubCompetitionRow: View {
    let rank: Int
    let pages: Int
    let membership: APIClubMembership?
    let highlightsLeader: Bool
    let copy: BookclubCopy

    private var memberName: String {
        guard let user = membership?.user else { return copy.clubMemberFallback }
        return user.isRestricted ? copy.clubMemberRestrictedFallback : (user.name ?? copy.clubMemberFallback)
    }

    private var memberImage: String? {
        guard let user = membership?.user, !user.isRestricted else { return nil }
        return user.image
    }

    var body: some View {
        HStack(spacing: BookclubSpace.gutter) {
            ClubAvatarSlot(
                rank: rank,
                image: nil,
                remoteImage: memberImage?.bookclubImage,
                remoteURL: memberImage?.bookclubImageURL,
                name: memberName,
                rankLabel: copy.clubLeaderboardRank(rank),
                highlightsLeader: highlightsLeader
            )

            Text(memberName)
                .bookclubText(.bodyMd)
                .foregroundStyle(highlightsLeader && rank == 1 ? BookclubGrade.goldDeep : BookclubColor.onSurface)
                .frame(maxWidth: .infinity, alignment: .leading)

            Text(copy.clubPages(pages))
                .bookclubText(.labelBold)
                .foregroundStyle(highlightsLeader && rank == 1 ? BookclubGrade.goldDeep : BookclubColor.onSurface)
                .monospacedDigit()
        }
        .padding(.horizontal, BookclubSpace.cardPaddingLg)
        .padding(.vertical, BookclubSpace.stackSm)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(alignment: .trailing) {
            if highlightsLeader && rank == 1 {
                // The illustration belongs to the leaderboard's first-place row, not to
                // the most-active book card. It is attached after the row padding so the
                // art can run to the card edge without sitting inside the content inset.
                // GeometryReader gives the image exactly this row's height, so it cannot
                // bleed through the divider into the next standing.
                GeometryReader { proxy in
                    BookclubClubBookArtwork()
                        .frame(width: BookclubSpace.clubArtworkWidth, height: proxy.size.height)
                        .frame(maxWidth: .infinity, alignment: .trailing)
                }
            }
        }
        .clipped()
    }
}

/// The rank belongs to the avatar's visual field, never a separate column that
/// shifts the leaderboard circle away from the Members roster. Every rank stays visible
/// close to the avatar, then recedes behind it as an atmospheric mark.
private struct ClubAvatarSlot: View {
    let rank: Int?
    let image: UIImage?
    let remoteImage: UIImage?
    let remoteURL: URL?
    let name: String
    let rankLabel: String?
    let highlightsLeader: Bool

    var body: some View {
        ZStack(alignment: .leading) {
            if let rank {
                // The numeral is an atmospheric corner mark. Draw it first so the avatar
                // masks it, like the leaderboard artwork masks into the card behind it.
                Text(rank.formatted())
                    .bookclubText(.headlineMd)
                    .foregroundStyle(
                        highlightsLeader && rank == 1
                            ? BookclubColor.leaderboardFirstRank
                            : BookclubColor.leaderboardRank
                    )
                    .lineLimit(1)
                    .fixedSize(horizontal: true, vertical: false)
                    .frame(width: BookclubSpace.stackMd, alignment: .leading)
                    .scaleEffect(BookclubTypeScale.leaderboardRank, anchor: .leading)
                    .offset(x: -BookclubSpace.stackSm)
                    .accessibilityLabel(rankLabel ?? "")
            }

            BookclubAvatar(
                image: image,
                remoteImage: remoteImage,
                remoteURL: remoteURL,
                name: name,
                size: BookclubSpace.tapTarget
            )
        }
        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
    }
}

private struct ClubReadingSetupSheet: View {
    let clubID: String
    let book: APIClubBook
    let service: ClubService
    let bookSearchService: BookSearchService
    let store: LibraryStore
    let copy: BookclubCopy
    let canStartReading: Bool
    let allowsReadingImport: Bool
    let onStarted: (APIClubReading) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var isSaving = false
    @State private var errorMessage: String?

    private var currentBook: LibraryBook? {
        store.books.first {
            $0.book.id == book.book.id ||
                ($0.book.externalId != nil && $0.book.externalId == book.book.externalId)
        }
    }

    /// Existing passes are eligible only when the Club permits imports. Keep the
    /// current pass and terminal history together, deduplicate by record identity,
    /// and sort by server activity so a reader can choose the exact pass to join.
    private var importRecords: [APIReadingRecord] {
        guard allowsReadingImport, let currentBook else { return [] }
        var seen = Set<String>()
        return ([currentBook.record].compactMap { $0 } + currentBook.history)
            .filter { [.reading, .paused, .completed].contains($0.status) }
            .filter { seen.insert($0.id).inserted }
            .sorted {
                (APITimestamp.parse($0.updatedAt) ?? .distantPast)
                    > (APITimestamp.parse($1.updatedAt) ?? .distantPast)
            }
    }

    private func importStatusLabel(_ status: ReadingStatus) -> String {
        switch status {
        case .reading: copy.bookStatusReading
        case .paused: copy.bookStatusPaused
        case .completed: copy.clubReadingFinished
        case .abandoned, .unknown: copy.clubReadingUnavailable
        }
    }

    private func formattedImportDate(_ value: String) -> String {
        guard let date = APITimestamp.parse(value) else { return value }
        let formatter = DateFormatter()
        formatter.locale = copy.language.locale
        formatter.dateStyle = .medium
        formatter.timeStyle = .short
        return formatter.string(from: date)
    }

    var body: some View {
        NavigationStack {
            BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
                if !canStartReading {
                    BookclubNotice(text: copy.clubClosedNotice, tone: .info)
                }

                HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                    BookclubCover(title: book.book.title, url: book.book.coverURL, size: .lg)

                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        Text(book.book.title)
                            .bookclubText(.headlineMd)
                            .foregroundStyle(BookclubColor.onSurface)

                        Text(book.book.authorLine)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .lineLimit(2)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }

                Text(importRecords.isEmpty
                    ? copy.clubReadingSetupFreshSubtitle
                    : copy.clubReadingSetupImportSubtitle)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                if let errorMessage {
                    BookclubNotice(text: errorMessage, isError: true)
                }

                if canStartReading {
                    Button {
                        Task { await start(selection: .startNew, readingRecordID: nil) }
                    } label: {
                        Text(copy.clubStartFresh)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
                    .disabled(isSaving)

                    if !importRecords.isEmpty {
                        Text(copy.sharedReadingImportTitle)
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)

                        ForEach(importRecords) { record in
                            Button {
                                Task {
                                    await start(
                                        selection: .importExisting,
                                        readingRecordID: record.id
                                    )
                                }
                            } label: {
                                Label(
                                    copy.sharedReadingImportRecord(
                                        importStatusLabel(record.status),
                                        formattedImportDate(record.updatedAt)
                                    ),
                                    systemImage: "arrow.trianglehead.merge"
                                )
                            }
                            .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
                            .disabled(isSaving)
                        }
                    }
                }
            }
            .navigationTitle(copy.clubReadingSetupTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(copy.cancelAction) { dismiss() }
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.primary)
                }
            }
        }
        .bookclubSheet([.medium, .large])
    }

    private func start(selection: ClubReadingSelection, readingRecordID: String?) async {
        guard canStartReading, !isSaving else { return }
        isSaving = true
        errorMessage = nil
        defer { isSaving = false }

        do {
            // Best-effort, deliberately. The reading POST is the request that matters;
            // this one only makes sure the book is in the reader's library first. It
            // fails when the library is stale and the reader already owns the book — and
            // reporting *that* meant the sheet blamed a book the reader already had,
            // while the reading was never even attempted. If the club reading genuinely
            // needs the user-book, the POST below fails on its own and says why.
            if currentBook == nil,
               selection == .startNew,
               let externalID = book.book.externalId,
               !externalID.isEmpty {
                do {
                    let userBook = try await bookSearchService.addToLibrary(
                        externalId: externalID,
                        mutationID: UUID().uuidString
                    )
                    store.insert(userBook)
                } catch is CancellationError {
                    return
                } catch {}
            }

            let reading = try await service.createClubReading(
                clubID: clubID,
                clubBookID: book.id,
                selection: selection,
                readingRecordID: readingRecordID
            )
            onStarted(reading)
            dismiss()
        } catch is CancellationError {
            return
        } catch {
            errorMessage = localizedAPIErrorMessage(
                for: error,
                copy: copy,
                fallback: copy.clubReadingSetupFailed
            )
        }
    }
}

private struct ClubSettingsView: View {
    let club: APIClub
    let service: ClubService
    let onSaved: (APIClub) -> Void
    let onInvitationsClubUpdated: @MainActor (APIClub) -> Void
    let onDeleted: () -> Void

    @Environment(\.dismiss) private var dismiss
    @Environment(AppSettings.self) private var settings
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var pickedPhoto: PhotosPickerItem?
    @State private var clubImage: UIImage?
    @State private var clubImageReference: String?
    @State private var clubImageChanged = false
    @State private var clubImageErrorMessage: String?
    @State private var name: String
    @State private var nameWasEdited = false
    @State private var description: String
    @State private var descriptionWasEdited = false
    @State private var allowsReadingImport: Bool
    @State private var readingMode: ClubReadingMode
    @State private var sharedReadingDurationDays: Int
    @State private var lateJoinPolicy: ClubLateJoinPolicy
    @State private var isSaving = false
    @State private var errorMessage: String?
    @State private var isShowingDelete = false
    @State private var isShowingRulesInfo = false
    @FocusState private var focusedField: Field?

    private enum Field {
        case description
    }

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }

    private var surfaceCapabilities: ClubDetailSurfaceCapabilities {
        ClubDetailSurfaceCapabilities.resolve(club: club)
    }

    private var canEditSettings: Bool {
        surfaceCapabilities.canEditSettings
    }

    private var nameBinding: Binding<String> {
        Binding(
            get: { name },
            set: {
                nameWasEdited = true
                name = $0
            }
        )
    }

    private var descriptionBinding: Binding<String> {
        Binding(
            get: { description },
            set: {
                descriptionWasEdited = true
                description = $0
            }
        )
    }

    init(
        club: APIClub,
        service: ClubService,
        onSaved: @escaping (APIClub) -> Void,
        onInvitationsClubUpdated: @escaping @MainActor (APIClub) -> Void,
        onDeleted: @escaping () -> Void
    ) {
        self.club = club
        self.service = service
        self.onSaved = onSaved
        self.onInvitationsClubUpdated = onInvitationsClubUpdated
        self.onDeleted = onDeleted
        _clubImage = State(
            initialValue: club.isRestricted
                ? nil
                : (ClubImageCache.shared.image(for: club.id, version: club.updatedAt)
                    ?? club.image?.bookclubImage)
        )
        _clubImageReference = State(initialValue: club.isRestricted ? nil : club.image)
        _name = State(initialValue: club.isRestricted ? "" : club.name)
        _description = State(initialValue: club.isRestricted ? "" : (club.description ?? ""))
        _allowsReadingImport = State(initialValue: club.allowsReadingImport ?? true)
        _readingMode = State(initialValue: ClubReadingMode(rawValue: club.readingMode ?? "free_choice") ?? .freeChoice)
        _sharedReadingDurationDays = State(initialValue: club.sharedReadingDurationDays ?? 30)
        _lateJoinPolicy = State(initialValue: ClubLateJoinPolicy(rawValue: club.lateJoinPolicy ?? "wait_for_next") ?? .waitForNext)
    }

    var body: some View {
        NavigationStack {
            BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                    if club.isRestricted {
                        BookclubNotice(text: copy.clubRestrictedNotice, tone: .info)
                    }
                    if club.isReadOnly {
                        BookclubNotice(
                            text: club.state == .closed
                                ? copy.clubClosedNotice
                                : copy.clubUnknownStateNotice,
                            tone: .info
                        )
                    }

                    ClubImagePicker(
                        copy: copy,
                        selectedItem: $pickedPhoto,
                        localImage: clubImage,
                        remoteImage: club.isRestricted || clubImageChanged ? nil : club.image,
                        errorMessage: clubImageErrorMessage,
                        onRemove: {
                            clubImage = nil
                            clubImageReference = nil
                            clubImageChanged = true
                            clubImageErrorMessage = nil
                        }
                    )

                    BookclubField(
                        label: copy.clubSettingsNameLabel,
                        placeholder: club.isRestricted && !nameWasEdited
                            ? copy.clubRestrictedFallback
                            : copy.clubNamePlaceholder,
                        text: nameBinding,
                        isFocused: false,
                        errorMessage: name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
                            && errorMessage != nil ? copy.enterName : nil,
                        inputAutocapitalization: .sentences
                    )
                    .accessibilityIdentifier("club.settings.name")

                    BookclubField(
                        label: copy.clubSettingsDescriptionLabel,
                        placeholder: club.isRestricted && !descriptionWasEdited
                            ? copy.clubRestrictedNotice
                            : copy.clubSettingsDescriptionPlaceholder,
                        text: descriptionBinding,
                        isFocused: focusedField == .description,
                        submitLabel: .return,
                        inputAutocapitalization: .sentences,
                        axis: .vertical,
                        lineLimit: 4...6,
                        minHeight: BookclubSpace.controlHeight * 2,
                        fieldAlignment: .topLeading
                    )
                    .focused($focusedField, equals: .description)

                    policySection

                    if surfaceCapabilities.canManageInvitations {
                        invitationsLink
                    }

                    if let errorMessage {
                        BookclubNotice(text: errorMessage, isError: true)
                    }

                    Button {
                        Task { await save() }
                    } label: {
                        Text(copy.clubSettingsSave)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg, isLoading: isSaving))
                    .disabled(isSaving || !canEditSettings)

                    if surfaceCapabilities.canDeleteClub {
                        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                            Button(copy.clubDeleteAction) {
                                isShowingDelete = true
                            }
                            .buttonStyle(
                                BookclubButtonStyle(
                                    variant: .danger,
                                    size: .md
                                )
                            )
                            .disabled(!deletionIsAvailable || isSaving)

                        }
                    }
                }
            }
            .navigationTitle(copy.clubSettingsTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(copy.cancelAction) { dismiss() }
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.primary)
                }
            }
        }
        .onChange(of: pickedPhoto) { _, item in
            guard item != nil else { return }
            Task { await loadClubImage(item) }
        }
        .onChange(of: club.isRestricted) { _, isRestricted in
            guard isRestricted else { return }
            // A refresh can replace the projection while this sheet is presented.
            // Retire every field that belonged to the formerly visible profile so a
            // stale name, description, or locally cached artwork cannot be submitted
            // or remain on screen after access is masked.
            clubImage = nil
            clubImageReference = nil
            clubImageChanged = false
            name = ""
            nameWasEdited = false
            description = ""
            descriptionWasEdited = false
        }
        .sheet(isPresented: $isShowingDelete) {
            ClubDeleteSheet(
                clubID: club.id,
                clubName: club.name,
                service: service,
                copy: copy,
                canDelete: deletionIsAvailable,
                onDeleted: onDeleted
            )
        }
        .sheet(isPresented: $isShowingRulesInfo) {
            ClubRulesInfoSheet(copy: copy)
        }
        .bookclubSheet([.medium, .large])
    }

    private var deletionIsAvailable: Bool {
        surfaceCapabilities.canDeleteClub
    }

    private var invitationsLink: some View {
        NavigationLink {
            ClubInvitationsView(
                clubID: club.id,
                service: service,
                onClubUpdated: onInvitationsClubUpdated
            )
        } label: {
            HStack(spacing: BookclubSpace.stackSm) {
                Image(systemName: "envelope.badge")
                    .bookclubIcon(BookclubIcon.md)
                    .foregroundStyle(BookclubColor.primary)
                Text(copy.clubInvitationsAction)
                    .bookclubText(.headlineSm)
                    .foregroundStyle(BookclubColor.onSurface)
                Spacer(minLength: 0)
                Image(systemName: "chevron.right")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            }
            .frame(minHeight: BookclubSpace.tapTarget)
            .contentShape(Rectangle())
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityIdentifier("club.settings.invitations")
    }

    private var policySection: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.sectionContent) {
            HStack(spacing: BookclubSpace.stackSm) {
                Text(copy.clubRulesTitle)
                    .bookclubText(.headlineSm)
                    .foregroundStyle(BookclubColor.onSurface)

                Spacer(minLength: 0)

                Button {
                    isShowingRulesInfo = true
                } label: {
                    Image(systemName: "info.circle")
                        .bookclubIcon(BookclubIcon.md)
                        .foregroundStyle(BookclubColor.primary)
                        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                }
                .buttonStyle(BookclubPressStyle())
                .accessibilityLabel(copy.clubRulesInfoTitle)
            }

            VStack(alignment: .leading, spacing: BookclubSpace.relatedSiblings) {
                policyPicker(title: copy.sharedReadingModeLabel, options: ClubReadingMode.allCases.map { PolicyOption(id: $0.rawValue, label: $0 == .sharedReading ? copy.sharedReadingModeShared : copy.sharedReadingModeFree) }, selectedID: readingMode.rawValue, onSelect: { id in if let value = ClubReadingMode(rawValue: id) { readingMode = value } })
                if readingMode == .sharedReading {
                    VStack(alignment: .leading, spacing: BookclubSpace.relatedSiblings) {
                        ClubDurationField(days: $sharedReadingDurationDays, copy: copy)
                        policyPicker(title: copy.sharedReadingLateJoinLabel, options: ClubLateJoinPolicy.allCases.map { PolicyOption(id: $0.rawValue, label: $0 == .joinCurrent ? copy.sharedReadingLateJoinCurrent : copy.sharedReadingLateJoinNext) }, selectedID: lateJoinPolicy.rawValue, onSelect: { id in if let value = ClubLateJoinPolicy(rawValue: id) { lateJoinPolicy = value } })
                    }
                    .transition(.opacity.combined(with: .move(edge: .top)))
                }

                policyPicker(
                    title: copy.clubRuleImportLabel,
                    options: [
                        PolicyOption(id: "yes", label: copy.clubRuleImportAllowed),
                        PolicyOption(id: "no", label: copy.clubRuleImportNotAllowed)
                    ],
                    selectedID: allowsReadingImport ? "yes" : "no",
                    onSelect: { allowsReadingImport = $0 == "yes" }
                )
            }
            .animation(reduceMotion ? nil : BookclubMotion.standard, value: readingMode)
        }
    }

    private func policyPicker(
        title: String,
        options: [PolicyOption],
        selectedID: String?,
        onSelect: @escaping (String) -> Void
    ) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            Text(title)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            ClubRuleChoiceGrid(
                options: options,
                selectedID: selectedID,
                copy: copy,
                onSelect: onSelect
            )
        }
    }

    private func save() async {
        guard canEditSettings else {
            errorMessage = club.state == .closed
                ? copy.clubClosedNotice
                : copy.clubUnknownStateNotice
            return
        }
        let trimmedName = name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard club.isRestricted && !nameWasEdited || !trimmedName.isEmpty else {
            errorMessage = copy.enterName
            return
        }

        let submittedName: String? = nameWasEdited || !club.isRestricted ? trimmedName : nil
        let submittedDescription: String?? = if descriptionWasEdited || !club.isRestricted {
            .some(description.trimmingCharacters(in: .whitespacesAndNewlines).nilIfEmpty)
        } else {
            nil
        }

        isSaving = true
        errorMessage = nil
        defer { isSaving = false }

        do {
            let imageUpdate: String?? = clubImageChanged ? .some(clubImageReference) : nil
            let updated = try await service.updateClub(
                id: club.id,
                name: submittedName,
                description: submittedDescription,
                image: imageUpdate,
                allowsReadingImport: allowsReadingImport,
                readingMode: readingMode,
                sharedReadingDurationDays: readingMode == .sharedReading ? sharedReadingDurationDays : nil,
                lateJoinPolicy: readingMode == .sharedReading ? lateJoinPolicy : nil
            )
            if clubImageChanged, let clubImage {
                ClubImageCache.shared.insert(clubImage, for: club.id, version: updated.updatedAt)
            } else if clubImageChanged {
                ClubImageCache.shared.remove(for: club.id)
            }
            onSaved(updated)
            dismiss()
        } catch is CancellationError {
            return
        } catch {
            errorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.clubSettingsFailed)
        }
    }

    private func loadClubImage(_ item: PhotosPickerItem?) async {
        defer { pickedPhoto = nil }
        guard let item else { return }

        do {
            guard let data = try await item.loadTransferable(type: Data.self),
                  let image = UIImage(data: data) else {
                clubImageErrorMessage = copy.clubImageFailed
                return
            }
            clubImageReference = try settings.imageReference(data)
            clubImage = image
            clubImageChanged = true
            clubImageErrorMessage = nil
        } catch let error as ProfileImageError {
            switch error {
            case .tooLarge:
                clubImageErrorMessage = copy.clubImageTooLarge
            case .unreadable:
                clubImageErrorMessage = copy.clubImageFailed
            }
        } catch {
            clubImageErrorMessage = copy.clubImageFailed
        }
    }

    private typealias PolicyOption = ClubRuleChoiceOption
}

private struct ClubDeleteSheet: View {
    let clubID: String
    let clubName: String
    let service: ClubService
    let copy: BookclubCopy
    let canDelete: Bool
    let onDeleted: () -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var isDeleting = false
    @State private var errorMessage: String?

    var body: some View {
        BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                Text(copy.clubDeleteTitle)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(clubName)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(copy.clubDeleteBody)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)

                if let errorMessage {
                    BookclubNotice(text: errorMessage, isError: true)
                }

                Button {
                    Task { await deleteClub() }
                } label: {
                    Text(copy.clubDeleteAction)
                }
                .buttonStyle(BookclubButtonStyle(variant: .danger, size: .lg, isLoading: isDeleting))
                .disabled(isDeleting || !canDelete)

                Button(copy.cancelAction) { dismiss() }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .bookclubSheet([.medium])
    }

    private func deleteClub() async {
        guard canDelete else { return }
        isDeleting = true
        errorMessage = nil
        defer { isDeleting = false }

        do {
            try await service.deleteClub(id: clubID)
            dismiss()
            onDeleted()
        } catch is CancellationError {
            return
        } catch {
            errorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.clubDeleteFailed)
        }
    }
}

private struct PastReadReviewSheet: View {
    let reviews: [APIPastReadReview]
    let copy: BookclubCopy
    let isLoading: Bool
    let errorMessage: String?
    let resolvingReviewID: String?
    let onRetry: () -> Void
    let onResolve: (APIPastReadReview, String) async -> Void

    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Text(copy.clubPastReadReviewTitle)
                        .bookclubText(.headlineLg)
                        .foregroundStyle(BookclubColor.onSurface)
                    Text(copy.clubPastReadReviewSubtitle)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }

                if isLoading && reviews.isEmpty {
                    ProgressView(copy.clubPastReadReviewLoading)
                        .frame(maxWidth: .infinity, alignment: .leading)
                } else if let errorMessage, reviews.isEmpty {
                    BookclubNotice(text: errorMessage, isError: true)
                    Button(copy.clubPastReadReviewRetry, action: onRetry)
                        .buttonStyle(
                            BookclubButtonStyle(
                                variant: .solid,
                                size: .md,
                                isLoading: isLoading
                            )
                        )
                        .disabled(isLoading)
                } else if reviews.isEmpty {
                    // intentionally no CTA: an empty review queue has nothing to resolve; new imports appear after refresh.
                    BookclubEmptyState(
                        title: copy.clubPastReadReviewEmpty,
                        message: copy.clubPastReadReviewSubtitle,
                        glyph: "checkmark.circle",
                        accent: .lagoon
                    ) { EmptyView() }
                } else {
                    if let errorMessage {
                        BookclubNotice(text: errorMessage, isError: true)
                        Button(copy.clubPastReadReviewRetry, action: onRetry)
                            .buttonStyle(
                                BookclubButtonStyle(
                                    variant: .text,
                                    size: .sm,
                                    fullWidth: false,
                                    isLoading: isLoading
                                )
                            )
                            .disabled(isLoading)
                    }

                    VStack(spacing: BookclubSpace.stackSm) {
                        ForEach(reviews) { review in
                            pastReadReviewRow(review)
                        }
                    }
                }
            }
            .navigationTitle(copy.clubPastReadReviewTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(copy.cancelAction) { dismiss() }
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.primary)
                }
            }
        }
        .bookclubSheet([.medium, .large])
    }

    @ViewBuilder
    private func pastReadReviewRow(_ review: APIPastReadReview) -> some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                    BookclubCover(title: review.book.title, url: review.book.coverURL, size: .md)
                    VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                        Text(review.book.title)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)
                        Text(review.book.authorLine)
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }

                HStack(spacing: BookclubSpace.stackSm) {
                    Button(copy.clubPastReadReviewRead) {
                        Task { await onResolve(review, "read") }
                    }
                    .buttonStyle(BookclubButtonStyle(
                        variant: review.isRead ? .solid : .tonal,
                        size: .md,
                        isLoading: resolvingReviewID == review.id
                    ))

                    Button(copy.clubPastReadReviewNotRead) {
                        Task { await onResolve(review, "not_read") }
                    }
                    .buttonStyle(BookclubButtonStyle(
                        variant: review.isRead ? .tonal : .solid,
                        size: .md,
                        isLoading: resolvingReviewID == review.id
                    ))
                }
                .disabled(resolvingReviewID != nil)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}

private struct PastReadSetupSheet: View {
    let clubID: String
    let item: BookSearchItem
    let service: ClubService
    let copy: BookclubCopy
    let onSubmit: (String, [String], PartialDate?) async -> Bool

    @Environment(\.dismiss) private var dismiss
    @Binding private var submissionErrorMessage: String?
    @State private var members: [APIClubMembership] = []
    @State private var notReadMembershipIDs: Set<String> = []
    @State private var memberCompletion = "all_read"
    @State private var readOn: PartialDate? = PartialDate.today()
    @State private var isLoadingMembers = true
    @State private var isSubmitting = false
    @State private var memberLoadErrorMessage: String?

    init(
        clubID: String,
        item: BookSearchItem,
        service: ClubService,
        copy: BookclubCopy,
        submissionErrorMessage: Binding<String?>,
        onSubmit: @escaping (String, [String], PartialDate?) async -> Bool
    ) {
        self.clubID = clubID
        self.item = item
        self.service = service
        self.copy = copy
        self._submissionErrorMessage = submissionErrorMessage
        self.onSubmit = onSubmit
    }

    var body: some View {
        NavigationStack {
            BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Text(item.title)
                        .bookclubText(.headlineLg)
                        .foregroundStyle(BookclubColor.onSurface)
                    Text(item.authorLine)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }

                if isLoadingMembers {
                    ProgressView(copy.clubPastReadMembersLoading)
                } else if let memberLoadErrorMessage {
                    BookclubNotice(text: memberLoadErrorMessage, isError: true)
                    Button(copy.clubPastReadReviewRetry) { Task { await loadMembers() } }
                        .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                } else if members.isEmpty {
                    BookclubNotice(text: copy.clubPastReadNoMembers, isError: true)
                } else {
                    if let submissionErrorMessage {
                        BookclubNotice(text: submissionErrorMessage, isError: true)
                        Button(copy.clubPastReadReviewRetry) { Task { await submit() } }
                            .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
                    }
                    completionSection
                    dateSection

                    Button(copy.clubPastReadSave) {
                        Task { await submit() }
                    }
                    .buttonStyle(BookclubButtonStyle(
                        variant: .solid,
                        size: .lg,
                        isLoading: isSubmitting
                    ))
                    .disabled(isSubmitting || (memberCompletion == "some_not_read" && notReadMembershipIDs.isEmpty))
                }
            }
            .navigationTitle(copy.clubAddPastReadTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(copy.cancelAction) { dismiss() }
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.primary)
                }
            }
        }
        // The date picker is always visible, so the form needs the full height to keep Save reachable.
        .bookclubSheet([.large])
        .task { await loadMembers() }
    }

    private var completionSection: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            Text(copy.clubPastReadMemberCompletionLabel)
                .bookclubText(.headlineSm)
                .foregroundStyle(BookclubColor.onSurface)

            Picker(copy.clubPastReadMemberCompletionLabel, selection: $memberCompletion) {
                Text(copy.clubPastReadAllRead).tag("all_read")
                Text(copy.clubPastReadSomeNotRead).tag("some_not_read")
            }
            .pickerStyle(.segmented)

            if memberCompletion == "some_not_read" {
                Text(copy.clubPastReadMemberSelectionLabel)
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                ForEach(members) { member in
                    Toggle(memberName(member), isOn: binding(for: member.id, in: $notReadMembershipIDs))
                }
            }
        }
    }

    private var dateSection: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubPartialDatePicker(
                title: copy.clubPastReadDateLabel,
                unknownLabel: copy.clubPastReadDateUnknown,
                copy: copy,
                identifier: "club.past-read.date",
                unknownIdentifier: "club.past-read.date-unknown",
                value: $readOn
            )
        }
    }

    private func binding(for id: String, in set: Binding<Set<String>>) -> Binding<Bool> {
        Binding(
            get: { set.wrappedValue.contains(id) },
            set: { isSelected in
                if isSelected { set.wrappedValue.insert(id) }
                else { set.wrappedValue.remove(id) }
            }
        )
    }

    private func memberName(_ member: APIClubMembership) -> String {
        guard let user = member.user else { return copy.clubMemberFallback }
        return user.isRestricted ? copy.clubMemberRestrictedFallback : (user.name ?? copy.clubMemberFallback)
    }

    private func loadMembers() async {
        isLoadingMembers = true
        memberLoadErrorMessage = nil
        submissionErrorMessage = nil
        do {
            members = try await service.memberships(clubID: clubID).memberships.filter { $0.state == "active" }
            isLoadingMembers = false
        } catch is CancellationError {
            return
        } catch {
            isLoadingMembers = false
            memberLoadErrorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.clubPastReadMembersFailed)
        }
    }

    private func submit() async {
        guard !isSubmitting,
              memberCompletion == "all_read" || !notReadMembershipIDs.isEmpty else { return }
        isSubmitting = true
        submissionErrorMessage = nil
        defer { isSubmitting = false }
        let success = await onSubmit(
            memberCompletion,
            Array(notReadMembershipIDs).sorted(),
            readOn
        )
        if success { dismiss() }
    }
}

struct ClubBookPickerView: View {
    let clubID: String
    let service: ClubService
    let searchService: BookSearchService
    let existingBookIDs: Set<String>
    let clubBookPolicy: ClubBookPolicy?
    let canAddClubBook: Bool
    let canAddPastRead: Bool
    let onCapacityReached: () async -> Void
    let onAdded: (APIClubBook) -> Void
    let previewResults: [BookSearchItem]
    let previewTerm: String
    let previewPastRead: Bool?

    @Environment(AppSettings.self) private var settings
    @Environment(\.dismiss) private var dismiss
    @State private var term = ""
    @State private var results: [BookSearchItem] = []
    @State private var isSearching = false
    @State private var hasSearched = false
    @State private var addingID: String?
    @State private var errorMessage: String?
    @State private var searchTask: Task<Void, Never>?
    @State private var searchGate = ClubBookSearchRequestGate()
    @State private var addingPastRead = false
    @State private var addingMutationID: String?
    @State private var addingMutationKey: String?
    @State private var pastReadSetupItem: BookSearchItem?
    @State private var knownBookIDs: Set<String>
    @State private var knownExternalBookIDs: Set<String> = []
    @State private var detailItem: BookSearchItem?
    @State private var detailModel: SearchViewModel

    init(
        clubID: String,
        service: ClubService,
        searchService: BookSearchService,
        existingBookIDs: Set<String>,
        clubBookPolicy: ClubBookPolicy?,
        canAddClubBook: Bool,
        canAddPastRead: Bool,
        onCapacityReached: @escaping () async -> Void,
        onAdded: @escaping (APIClubBook) -> Void,
        previewResults: [BookSearchItem] = [],
        previewTerm: String = "",
        previewPastRead: Bool? = nil
    ) {
        self.clubID = clubID
        self.service = service
        self.searchService = searchService
        self.existingBookIDs = existingBookIDs
        self.clubBookPolicy = clubBookPolicy
        self.canAddClubBook = canAddClubBook
        self.canAddPastRead = canAddPastRead
        self.onCapacityReached = onCapacityReached
        self.onAdded = onAdded
        self.previewResults = previewResults
        self.previewTerm = previewTerm
        self.previewPastRead = previewPastRead
        _term = State(initialValue: previewTerm)
        _knownBookIDs = State(initialValue: existingBookIDs)
        _detailModel = State(initialValue: SearchViewModel(service: searchService))
    }

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        NavigationStack {
            BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
                Text(addingPastRead ? copy.clubAddPastReadTitle : copy.clubAddBookTitle)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)

                if let errorMessage,
                   clubBookPolicy?.isAtCapacity != true {
                    BookclubNotice(text: errorMessage, isError: true)
                }

                if canAddPastRead {
                    ClubBookCollectionTabs(
                        selected: addingPastRead ? .pastRead : .toRead,
                        copy: copy,
                        onSelect: { addingPastRead = $0 == .pastRead }
                    )
                    .disabled(addingID != nil)
                }

                // Capacity applies only to future books. The plus entry point opens here;
                // readers can switch to Lidos to import an already-finished book.
                if clubBookPolicy?.isAtCapacity == true, !addingPastRead {
                    ClubBookLimitExplanation(copy: copy)
                }

                if !addingPastRead && clubBookPolicy?.isAtCapacity == true {
                    BookclubNotice(
                        text: errorMessage ?? copy.clubBookFull,
                        isError: true
                    )
                } else if addingPastRead || canAddClubBook {
                    if clubBookPolicy?.isAtCapacity == true, let errorMessage {
                        BookclubNotice(text: errorMessage, isError: true)
                    }

                    BookclubSearchField(
                        placeholder: addingPastRead ? copy.clubAddPastReadTitle : copy.clubBookSearchPlaceholder,
                        text: $term,
                        clearLabel: copy.searchClear,
                        onSubmit: search
                    )

                    if isSearching && results.isEmpty {
                        ClubBookSearchLoading(label: copy.clubLoading)
                    } else if !results.isEmpty {
                        VStack(spacing: BookclubSpace.gutter) {
                            ForEach(results) { item in
                                ClubBookSearchRow(
                                    item: item,
                                    copy: copy,
                                    isAlreadyAdded: knownBookIDs.contains(item.bookID ?? "") ||
                                        (item.externalId.map(knownExternalBookIDs.contains) ?? false),
                                    isAdding: addingID == item.id,
                                    isAddInFlight: addingID != nil,
                                    addActionLabel: addingPastRead ? copy.clubAddToClubAction : copy.clubAddBookAction,
                                    onAdd: { Task { await add(item) } },
                                    onDetails: { detailItem = item }
                                )
                            }
                        }
                    } else if hasSearched {
                        Text(copy.clubBookSearchNoResults)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                    } else {
                        // intentionally no CTA: the search field above is the resolving action.
                        BookclubEmptyState(
                            title: copy.clubBooksTitle,
                            message: copy.clubBookSearchEmpty,
                            glyph: "book.closed",
                            accent: .amber
                        ) { EmptyView() }
                    }
                } else if errorMessage == nil {
                    BookclubNotice(text: copy.clubClosedNotice, tone: .info)
                }
            }
            .navigationTitle(addingPastRead ? copy.clubAddPastReadTitle : copy.clubAddBookTitle)
            .navigationBarTitleDisplayMode(.inline)
            .navigationDestination(isPresented: Binding(
                get: { detailItem != nil },
                set: { if !$0 { detailItem = nil } }
            )) {
                if let detailItem {
                    BookSearchDetailView(item: detailItem, model: detailModel, showsAddAction: false)
                }
            }
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(copy.cancelAction) { dismiss() }
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.primary)
                }
            }
        }
        .bookclubSheet([.medium, .large])
        .sheet(item: $pastReadSetupItem) { item in
            PastReadSetupSheet(
                clubID: clubID,
                item: item,
                service: service,
                copy: copy,
                submissionErrorMessage: $errorMessage,
                onSubmit: { memberCompletion, notReadMembershipIDs, readOn in
                    await submitPastRead(
                        item,
                        memberCompletion: memberCompletion,
                        notReadMembershipIDs: notReadMembershipIDs,
                        readOn: readOn
                    )
                }
            )
        }
        .onAppear {
            if let previewPastRead {
                addingPastRead = previewPastRead
            }
            if !previewResults.isEmpty {
                results = previewResults
                hasSearched = true
            }
        }
        .onDisappear { cancelSearch() }
    }

    private func search() {
        let query = term.trimmingCharacters(in: .whitespacesAndNewlines)
        guard query.count >= 2 else { return }

        switch searchGate.begin(query: query) {
        case .inFlight:
            return
        case .cached(let cachedResults):
            searchTask?.cancel()
            searchTask = nil
            results = cachedResults
            isSearching = false
            hasSearched = true
            errorMessage = nil
            return
        case .start(let generation):
            searchTask?.cancel()
            isSearching = true
            hasSearched = true
            errorMessage = nil

            let searchService = searchService
            searchTask = Task {
                do {
                    let items = try await searchService.search(query: query, page: 1).items
                    guard !Task.isCancelled,
                          searchGate.complete(
                              query: query,
                              generation: generation,
                              results: items
                          ) else { return }
                    results = items
                    isSearching = false
                    errorMessage = nil
                    searchTask = nil
                } catch is CancellationError {
                    return
                } catch {
                    guard searchGate.fail(query: query, generation: generation) else { return }
                    results = []
                    isSearching = false
                    errorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.clubBookSearchFailed)
                    searchTask = nil
                }
            }
        }
    }

    private func cancelSearch() {
        searchGate.cancel()
        searchTask?.cancel()
        searchTask = nil
        isSearching = false
    }

    private func add(_ item: BookSearchItem) async {
        guard addingID == nil else { return }
        // Capture mode at tap time so completion semantics stay stable while in flight.
        let requestedPastRead = addingPastRead
        let canAdd = requestedPastRead ? canAddPastRead : canAddClubBook
        guard canAdd, let externalId = item.externalId, item.isAddable else {
            errorMessage = copy.clubBookNotAddable
            return
        }

        if requestedPastRead {
            errorMessage = nil
            pastReadSetupItem = item
            return
        }

        addingID = item.id
        errorMessage = nil
        defer { addingID = nil }
        let mutationKey = "\(requestedPastRead ? "past" : "available"):\(externalId)"
        let mutationID = addingMutationKey == mutationKey
            ? (addingMutationID ?? UUID().uuidString)
            : UUID().uuidString
        addingMutationKey = mutationKey
        addingMutationID = mutationID

        do {
            let clubBook: APIClubBook
            if requestedPastRead {
                clubBook = try await service.createPastReadClubBook(
                    clubID: clubID,
                    externalID: externalId,
                    mutationID: mutationID
                )
            } else {
                clubBook = try await service.createClubBook(
                    clubID: clubID,
                    externalID: externalId
                )
            }
            knownBookIDs.insert(clubBook.book.id)
            if let externalID = clubBook.book.externalId, !externalID.isEmpty {
                knownExternalBookIDs.insert(externalID)
            }
            onAdded(clubBook)
            addingMutationKey = nil
            addingMutationID = nil
            if !requestedPastRead {
                dismiss()
            }
        } catch {
            if !isRetryableShelfMutationError(error) {
                addingMutationID = nil
                addingMutationKey = nil
            }
            errorMessage = clubBookAddErrorMessage(for: error, copy: copy)
            if isClubBookCapacityError(error) {
                await onCapacityReached()
            }
        }
    }

    private func submitPastRead(
        _ item: BookSearchItem,
        memberCompletion: String,
        notReadMembershipIDs: [String],
        readOn: PartialDate?
    ) async -> Bool {
        guard addingID == nil,
              canAddPastRead,
              let externalID = item.externalId,
              item.isAddable else {
            errorMessage = copy.clubBookNotAddable
            return false
        }

        let mutationKey = [
            "past", externalID, memberCompletion,
            notReadMembershipIDs.joined(separator: ","), readOn.map { "\($0.wireValue)/\($0.precision.rawValue)" } ?? ""
        ].joined(separator: ":")
        let mutationID = addingMutationKey == mutationKey
            ? (addingMutationID ?? UUID().uuidString)
            : UUID().uuidString
        addingMutationKey = mutationKey
        addingMutationID = mutationID
        addingID = item.id
        errorMessage = nil
        defer { addingID = nil }

        do {
            let clubBook = try await service.createPastReadClubBook(
                clubID: clubID,
                externalID: externalID,
                memberCompletion: memberCompletion,
                notReadMembershipIds: notReadMembershipIDs,
                readOn: readOn,
                mutationID: mutationID
            )
            knownBookIDs.insert(clubBook.book.id)
            if let externalID = clubBook.book.externalId, !externalID.isEmpty {
                knownExternalBookIDs.insert(externalID)
            }
            onAdded(clubBook)
            addingMutationKey = nil
            addingMutationID = nil
            return true
        } catch {
            if !isRetryableShelfMutationError(error) {
                addingMutationID = nil
                addingMutationKey = nil
            }
            errorMessage = clubBookAddErrorMessage(for: error, copy: copy)
            if isClubBookCapacityError(error) {
                await onCapacityReached()
            }
            return false
        }
    }
}

struct ClubBookSearchRequestGate {
    enum Decision {
        case start(generation: UInt64)
        case cached([BookSearchItem])
        case inFlight
    }

    private var generation: UInt64 = 0
    private var inFlightQuery: String?
    /// Community ratings change whenever any reader rates, so a cached answer is only
    /// reusable briefly; after that the term is searched again.
    private var cache: [String: (results: [BookSearchItem], storedAt: Date)] = [:]
    private let now: @Sendable () -> Date
    private let lifetime: TimeInterval

    init(
        now: @escaping @Sendable () -> Date = { Date() },
        lifetime: TimeInterval = SearchViewModel.cachedPageLifetime
    ) {
        self.now = now
        self.lifetime = lifetime
    }

    mutating func begin(query: String) -> Decision {
        if inFlightQuery == query { return .inFlight }

        generation &+= 1
        if let cached = cache[query] {
            if now().timeIntervalSince(cached.storedAt) < lifetime {
                inFlightQuery = nil
                return .cached(cached.results)
            }
            cache[query] = nil
        }

        inFlightQuery = query
        return .start(generation: generation)
    }

    mutating func complete(
        query: String,
        generation: UInt64,
        results: [BookSearchItem]
    ) -> Bool {
        guard self.generation == generation, inFlightQuery == query else { return false }
        cache[query] = (results, now())
        inFlightQuery = nil
        return true
    }

    mutating func fail(query: String, generation: UInt64) -> Bool {
        guard self.generation == generation, inFlightQuery == query else { return false }
        inFlightQuery = nil
        return true
    }

    mutating func cancel() {
        generation &+= 1
        inFlightQuery = nil
    }
}

func clubBookAddErrorMessage(for error: Error, copy: BookclubCopy) -> String {
    guard let clientError = error as? APIClientError else {
        return copy.clubBookAddFailed
    }
    return copy.apiErrorMessage(
        code: clientError.errorCode?.rawValue,
        fallback: copy.clubBookAddFailed
    )
}

func clubCreateErrorMessage(for error: Error, copy: BookclubCopy) -> String {
    guard let clientError = error as? APIClientError else {
        return copy.clubCreateFailed
    }
    return copy.apiErrorMessage(
        code: clientError.errorCode?.rawValue,
        fallback: copy.clubCreateFailed
    )
}

private func isClubBookCapacityError(_ error: Error) -> Bool {
    guard let clientError = error as? APIClientError else { return false }
    return clientError.errorCode?.rawValue == "CLUB_BOOK_LIMIT_REACHED"
}

struct ClubBookSearchRow: View {
    let item: BookSearchItem
    let copy: BookclubCopy
    let isAlreadyAdded: Bool
    let isAdding: Bool
    let isAddInFlight: Bool
    let addActionLabel: String?
    let onAdd: () -> Void
    let onDetails: () -> Void

    @ViewBuilder private var statusControl: some View {
        if isAlreadyAdded {
            HStack(spacing: BookclubSpace.s1) {
                Image(systemName: "checkmark.circle.fill")
                    .bookclubIcon(BookclubIcon.sm)
                Text(copy.clubBookAlreadyAdded)
                    .bookclubText(.labelBold)
            }
            .foregroundStyle(BookclubColor.primary)
        } else if isAdding {
            ProgressView()
                .tint(BookclubColor.primary)
        } else if item.isAddable {
            Button(action: onAdd) {
                Text(addActionLabel ?? copy.clubAddBookAction)
                    .lineLimit(1)
                    .minimumScaleFactor(0.7)
                    .allowsTightening(true)
            }
            .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .sm, fullWidth: false))
            .disabled(isAddInFlight)
        } else {
            Text(copy.clubBookNotAddable)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
        }
    }

    private var detailsButton: some View {
        Button(action: onDetails) {
            HStack(spacing: BookclubSpace.micro) {
                Text(copy.clubBookDetailsAction)
                    .bookclubText(.labelBold)
                Image(systemName: "chevron.right")
                    .bookclubIcon(BookclubIcon.sm)
            }
            .foregroundStyle(BookclubColor.onSurface)
            .frame(minWidth: BookclubSpace.tapTarget, minHeight: BookclubSpace.tapTarget)
            .contentShape(Rectangle())
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityIdentifier("club.book-picker.details.\(item.id)")
    }

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                BookclubCover(title: item.title, url: item.coverURL, size: .md)

                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(item.title)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)
                        .fixedSize(horizontal: false, vertical: true)

                    Text(item.authorLine)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .lineLimit(2)

                    if let community = item.communityRating {
                        BookclubCommunityRating(rating: community, language: copy.language, style: .inline)
                    }

                    // Quiet Details link on the left, status or Add on the right where the eye and thumb
                    // land; at large type sizes Add wraps under Details, still trailing.
                    ViewThatFits(in: .horizontal) {
                        HStack(spacing: BookclubSpace.gutter) {
                            detailsButton
                            Spacer(minLength: 0)
                            statusControl
                        }
                        VStack(alignment: .trailing, spacing: BookclubSpace.s1) {
                            detailsButton
                            statusControl
                        }
                        .frame(maxWidth: .infinity, alignment: .trailing)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}

struct ClubBookSearchLoading: View {
    let label: String
    var body: some View { BookclubSearchLoadingRows(label: label, showsDetails: false) }
}

private struct ClubInviteSheet: View {
    let clubID: String
    let clubName: String
    let service: ClubService
    let canIssueInvitation: Bool

    @Environment(AppSettings.self) private var settings
    @Environment(\.dismiss) private var dismiss
    @State private var invitation: APIIssuedClubInvitation?
    @State private var errorMessage: String?
    @State private var issueCoordinator = InvitationIssueCoordinator()
    @State private var selectedDetent: PresentationDetent = .medium

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        NavigationStack {
            BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
                if !canIssueInvitation {
                    BookclubNotice(text: copy.clubClosedNotice, tone: .info)
                }

                Text(copy.clubInviteTitle)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(copy.clubInviteSubtitle)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                if canIssueInvitation, let invitation {
                    inviteReady(invitation)
                } else if canIssueInvitation {
                    BookclubCard(padding: BookclubSpace.cardPaddingLg) {
                        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                            Text(copy.clubInviteReady)
                                .bookclubText(.headlineSm)
                                .foregroundStyle(BookclubColor.onSurface)

                            Button {
                                // Reserve before creating the Task. The second tap sees
                                // the reservation synchronously and cannot create a
                                // second POST or mutation ID.
                                guard issueCoordinator.reserve() != nil else { return }
                                Task { await createInvite() }
                            } label: {
                                Text(copy.clubInviteCreate)
                            }
                            .buttonStyle(
                                BookclubButtonStyle(
                                    variant: .solid,
                                    size: .md,
                                    isLoading: issueCoordinator.isCreating
                                )
                            )
                            .accessibilityLabel(
                                issueCoordinator.isCreating
                                    ? copy.clubInviteCreating
                                    : copy.clubInviteCreate
                            )
                            .disabled(issueCoordinator.isCreating)
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                    }
                }

                if let errorMessage {
                    BookclubNotice(text: errorMessage, isError: true)
                }
            }
            .navigationTitle(copy.clubInviteTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(copy.cancelAction) {
                        guard issueCoordinator.canDismiss else { return }
                        dismiss()
                    }
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.primary)
                        .disabled(!issueCoordinator.canDismiss)
                }
            }
        }
        .interactiveDismissDisabled(!issueCoordinator.canDismiss)
        .bookclubSheet([.medium, .large], selection: $selectedDetent)
    }

    @ViewBuilder
    private func inviteReady(_ invitation: APIIssuedClubInvitation) -> some View {
        let sharePayload = ClubInviteSharePayload(invitation: invitation)
        let hasShareURL = invitation.shareUrl != nil

        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                Text(copy.clubInviteReady)
                    .bookclubText(.headlineSm)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(hasShareURL ? copy.clubInviteLinkLabel : copy.clubInviteTokenLabel)
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)

                Text(invitation.shareUrl?.absoluteString ?? invitation.token)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurface)
                    .fixedSize(horizontal: false, vertical: true)
                    // Do not make the one-time secret part of VoiceOver output.
                    // The value is shown for manual transcription; ShareLink carries the
                    // fallback without placing it in the device pasteboard.
                    .accessibilityLabel(hasShareURL ? copy.clubInviteLinkLabel : copy.clubInviteTokenLabel)

                Text(hasShareURL ? copy.clubInviteLinkBody : copy.clubInviteTokenBody)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                switch sharePayload {
                case let .url(shareURL):
                    ShareLink(
                        item: shareURL,
                        subject: Text(copy.clubInviteShareSubject(clubName)),
                        message: Text(copy.clubInviteShareMessage(clubName))
                    ) {
                        Label(copy.clubInviteShare, systemImage: "square.and.arrow.up")
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md, fullWidth: false))
                    .accessibilityLabel(copy.clubInviteShare)
                case let .token(token):
                    // The backend did not publish an app-link URL. Share the raw
                    // one-time token as the fallback payload; never derive a URL
                    // from the API origin or put the token into a second state store.
                    ShareLink(
                        item: token,
                        subject: Text(copy.clubInviteShareSubject(clubName)),
                        message: Text(copy.clubInviteShareMessage(clubName))
                    ) {
                        Label(copy.clubInviteShare, systemImage: "square.and.arrow.up")
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md, fullWidth: false))
                    .accessibilityLabel(copy.clubInviteShare)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    private func createInvite() async {
        guard canIssueInvitation else { return }
        errorMessage = nil

        do {
            let issuedInvitation = try await issueCoordinator.execute { mutationID in
                try await service.createInvitation(
                    clubID: clubID,
                    clientMutationID: mutationID
                )
            }
            withAnimation(BookclubMotion.standard) {
                invitation = issuedInvitation
                selectedDetent = .large
            }
        } catch is CancellationError {
            // The awaited operation has settled. The coordinator releases the busy
            // state while retaining its mutation ID for an explicit replay.
            return
        } catch let error as APIClientError {
            errorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.clubInviteFailed)
        } catch {
            errorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.clubInviteFailed)
        }
    }
}

struct ClubDetailLoadingState: View {
    let label: String

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Circle().fill(BookclubColor.surfaceContainerHigh)
                        .frame(width: ClubMark.Size.lg.side, height: ClubMark.Size.lg.side)
                    BookclubSkeletonLine(.headlineLg, width: BookclubSpace.s6 * 4)
                    BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6 * 3)
                    BookclubSkeletonLine(.bodyMd)
                        .padding(.top, BookclubSpace.s1)
                }
                BookclubCard(padding: BookclubSpace.cardPadding) {
                    HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
                        ForEach(0..<4, id: \.self) { _ in
                            VStack(spacing: 0) {
                                BookclubSkeletonLine(.headlineMd, width: BookclubSpace.stackMd)
                                BookclubSkeletonLine(.labelSm)
                            }
                            .frame(maxWidth: .infinity)
                        }
                    }
                }
            }
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSkeletonLine(.headlineLg, width: BookclubSpace.s6 * 2)
                SharedReadingBooksLoadingCard(label: label)
            }
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSkeletonLine(.headlineLg, width: BookclubSpace.s6 * 4)
                BookclubMemberLoadingRows()
            }
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSkeletonLine(.headlineLg, width: BookclubSpace.s6 * 3)
                BookclubMemberLoadingRows()
            }
        }
        .bookclubSkeleton(label: label)
    }
}

struct BookclubMemberLoadingRows: View {
    var body: some View {
        BookclubCard(padding: 0) {
            ForEach(0..<3, id: \.self) { index in
                HStack(spacing: BookclubSpace.gutter) {
                    Circle().fill(BookclubColor.surfaceContainerHigh)
                        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        BookclubSkeletonLine(.bodyMd)
                        BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6 * 2)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    BookclubSkeletonLine(.labelBold, width: BookclubSpace.stackMd)
                }
                .padding(.horizontal, BookclubSpace.cardPaddingLg)
                .padding(.vertical, BookclubSpace.stackSm)
                if index < 2 { BookclubRowDivider() }
            }
        }
    }
}

private struct ClubDetailEmptyRow: View {
    let glyph: String
    let text: String

    var body: some View {
        HStack(spacing: BookclubSpace.stackSm) {
            Image(systemName: glyph)
                .bookclubIcon(BookclubIcon.md)
                .foregroundStyle(BookclubColor.primary)
                .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                .background(BookclubColor.primaryTint10)
                .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))

            Text(text)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(BookclubSpace.cardPadding)
        .background(BookclubColor.surfaceContainerLowest)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
        .bookclubShadow(.level1)
    }
}

struct ClubMemberRow: View {
    let membership: APIClubMembership
    let copy: BookclubCopy
    let isManageable: Bool
    let canReport: Bool
    let onSelect: () -> Void

    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    private var name: String {
        guard let user = membership.user else { return copy.clubMemberFallback }
        return user.isRestricted ? copy.clubMemberRestrictedFallback : (user.name ?? copy.clubMemberFallback)
    }
    private var memberImage: String? {
        guard let user = membership.user, !user.isRestricted else { return nil }
        return user.image
    }
    private var stateLabel: String? {
        membership.state == "active" ? nil : copy.clubMemberBlocked
    }
    private var hasActions: Bool {
        guard isManageable else { return false }
        let actions = Set(membership.typedAvailableActions)
        return !actions.isDisjoint(with: [.promote, .demote, .block, .unblock, .remove])
    }

    private var isSelectable: Bool { hasActions || canReport }

    private var usesAccessibleIdentityLayout: Bool {
        dynamicTypeSize.isBookclubAccessibilitySize
    }

    var body: some View {
        Group {
            if isSelectable {
                Button(action: onSelect) {
                    rowContent
                }
                .buttonStyle(.plain)
            } else {
                rowContent
            }
        }
    }

    private var rowContent: some View {
        HStack(alignment: .center, spacing: BookclubSpace.gutter) {
            ClubAvatarSlot(
                rank: nil,
                image: nil,
                remoteImage: memberImage?.bookclubImage,
                remoteURL: memberImage?.bookclubImageURL,
                name: name,
                rankLabel: nil,
                highlightsLeader: false
            )
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                Text(name)
                    .bookclubText(.bodyMd)
                    .fontWeight(.medium)
                    .foregroundStyle(BookclubColor.onSurface)
                    .fixedSize(horizontal: false, vertical: true)
                if let stateLabel {
                    Text(stateLabel)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
                if usesAccessibleIdentityLayout {
                    BookclubStatusBadge(label: copy.clubMemberRole(membership.role), tone: .primary)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)

            if !usesAccessibleIdentityLayout {
                BookclubStatusBadge(label: copy.clubMemberRole(membership.role), tone: .primary)
            }

            if isSelectable {
                Image(systemName: "chevron.right")
                    .bookclubIcon(BookclubIcon.xs)
                    .foregroundStyle(BookclubColor.outline)
            }
        }
        .padding(.horizontal, BookclubSpace.cardPaddingLg)
        .padding(.vertical, BookclubSpace.stackSm)
        .frame(minHeight: BookclubSpace.s6 + BookclubSpace.stackSm)
        .contentShape(Rectangle())
        .accessibilityHint(isSelectable ? copy.clubMemberActions : "")
    }
}

struct ClubMemberActionsSheet: View {
    let clubID: String
    let membership: APIClubMembership
    let service: ClubService
    let copy: BookclubCopy
    let isClubWritable: Bool
    let canReport: Bool
    let onReport: () -> Void
    let onChanged: (APIClubMembership?) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var isSaving = false
    @State private var confirmation: ClubMemberConfirmSheet.Action?
    @State private var errorMessage: String?

    private var memberName: String {
        guard let user = membership.user else { return copy.clubMemberFallback }
        return user.isRestricted ? copy.clubMemberRestrictedFallback : (user.name ?? copy.clubMemberFallback)
    }

    private var availableMemberActions: [MembershipAction] {
        guard isClubWritable else { return [] }
        return [.promote, .demote, .unblock, .block, .remove].filter { membership.can($0) }
    }

    var body: some View {
        BookclubPage(
            flow: .form,
            backdrop: .none,
            topPadding: BookclubSpace.s4,
            bottomPadding: BookclubSpace.s2,
            showsTopScrim: false
        ) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Text(copy.clubMemberActions)
                        .bookclubText(.headlineMd)
                        .foregroundStyle(BookclubColor.onSurface)

                    Text(memberName)
                        .bookclubText(.bodyLg)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                }
                .padding(.bottom, BookclubSpace.stackSm)

                if !isClubWritable {
                    BookclubNotice(text: copy.clubClosedNotice, tone: .info)
                }

                if let errorMessage {
                    BookclubNotice(text: errorMessage, isError: true)
                }

                if membership.user?.isRestricted == true {
                    BookclubNotice(text: copy.clubMemberRestrictedNotice, tone: .info)
                }

                if !availableMemberActions.isEmpty {
                    BookclubCard(padding: 0) {
                        VStack(spacing: 0) {
                            ForEach(Array(availableMemberActions.enumerated()), id: \.element) { index, action in
                                memberActionRow(action)

                                if index < availableMemberActions.count - 1 {
                                    BookclubRowDivider()
                                }
                            }
                        }
                    }
                }

                if canReport {
                    Button {
                        onReport()
                        dismiss()
                    } label: {
                        Label(copy.safetyReportProfileAction, systemImage: "flag")
                            .frame(maxWidth: .infinity)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md, fullWidth: false))
                }

                Button(copy.cancelAction) { dismiss() }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .scrollBounceBehavior(.basedOnSize)
        .bookclubSheet([.height(BookclubSpace.memberActionsSheetHeight)])
        .sheet(item: $confirmation) { action in
            ClubMemberConfirmSheet(
                action: action,
                memberName: memberName,
                service: service,
                clubID: clubID,
                membershipID: membership.id,
                copy: copy,
                isClubWritable: isClubWritable
            ) { changed in
                onChanged(changed)
                dismiss()
            }
        }
    }

    private func memberActionRow(_ action: MembershipAction) -> some View {
        ClubMemberActionRow(
            title: title(for: action),
            systemImage: systemImage(for: action),
            tint: tint(for: action),
            titleColor: action == .block || action == .remove
                ? (action == .remove ? BookclubColor.onErrorContainer : BookclubColor.error)
                : BookclubColor.onSurface,
            fill: action == .remove ? BookclubColor.errorContainer : .clear
        ) {
            switch action {
            case .promote:
                Task { await promote() }
            case .demote:
                Task { await demote() }
            case .unblock:
                Task { await unblock() }
            case .block:
                confirmation = .block
            case .remove:
                confirmation = .remove
            case .transferOwnership, .leaveClub, .unknown:
                break
            }
        }
        .disabled(isSaving)
    }

    private func title(for action: MembershipAction) -> String {
        switch action {
        case .promote: copy.clubPromoteMember
        case .demote: copy.clubDemoteMember
        case .unblock: copy.clubUnblockMember
        case .block: copy.clubBlockMember
        case .remove: copy.clubRemoveMember
        case .transferOwnership, .leaveClub, .unknown: copy.clubMemberActions
        }
    }

    private func systemImage(for action: MembershipAction) -> String {
        switch action {
        case .promote: "arrow.up.circle"
        case .demote: "arrow.down.circle"
        case .unblock: "lock.open"
        case .block: "nosign"
        case .remove: "person.crop.circle.badge.minus"
        case .transferOwnership, .leaveClub, .unknown: "ellipsis.circle"
        }
    }

    private func tint(for action: MembershipAction) -> Color {
        switch action {
        case .promote, .unblock: BookclubColor.primary
        case .demote: BookclubColor.onSurfaceVariant
        case .block: BookclubColor.error
        case .remove: BookclubColor.onErrorContainer
        case .transferOwnership, .leaveClub, .unknown: BookclubColor.onSurfaceVariant
        }
    }

    private func promote() async {
        guard isClubWritable else { return }
        await saveMembership { try await service.promoteMembership(clubID: clubID, membershipID: membership.id) }
    }

    private func demote() async {
        guard isClubWritable else { return }
        await saveMembership { try await service.demoteMembership(clubID: clubID, membershipID: membership.id) }
    }

    private func unblock() async {
        guard isClubWritable else { return }
        await saveMembership { try await service.unblockMembership(clubID: clubID, membershipID: membership.id) }
    }

    private func saveMembership(
        _ operation: @escaping () async throws -> APIClubMembership
    ) async {
        guard isClubWritable, !isSaving else { return }
        isSaving = true
        errorMessage = nil
        defer { isSaving = false }

        do {
            onChanged(try await operation())
            dismiss()
        } catch is CancellationError {
            return
        } catch {
            errorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.clubMemberActionFailed)
        }
    }
}

private struct ClubMemberActionRow: View {
    let title: String
    let systemImage: String
    let tint: Color
    let titleColor: Color
    let fill: Color
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: BookclubSpace.gutter) {
                Image(systemName: systemImage)
                    .bookclubIcon(BookclubIcon.md)
                    .foregroundStyle(tint)
                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)

                Text(title)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(titleColor)

                Spacer(minLength: 0)

                Image(systemName: "chevron.right")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(BookclubColor.outline)
            }
            .padding(.horizontal, BookclubSpace.cardPaddingLg)
            .frame(minHeight: BookclubSpace.controlHeight)
            .background(fill)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}

/// One confirmation for the two member actions that close a member's club readings:
/// blocking a seat and removing it. They differ in their words and in what comes back —
/// blocking returns the same membership with a new `state`, removing returns nothing
/// because the row is gone — so the two live in one sheet rather than two near-copies.
private struct ClubMemberConfirmSheet: View {
    enum Action: Identifiable, Hashable {
        case block
        case remove

        var id: Self { self }
    }

    let action: Action
    let memberName: String
    let service: ClubService
    let clubID: String
    let membershipID: String
    let copy: BookclubCopy
    let isClubWritable: Bool
    /// The membership as the server left it, or `nil` when the seat is gone.
    let onConfirmed: (APIClubMembership?) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var isWorking = false
    @State private var errorMessage: String?

    private var title: String {
        switch action {
        case .block: copy.clubBlockMemberTitle
        case .remove: copy.clubRemoveMemberTitle
        }
    }

    private var message: String {
        switch action {
        case .block: copy.clubBlockMemberBody
        case .remove: copy.clubRemoveMemberBody
        }
    }

    private var confirmLabel: String {
        switch action {
        case .block: copy.clubBlockMember
        case .remove: copy.clubRemoveMember
        }
    }

    var body: some View {
        BookclubPage(
            flow: .form,
            backdrop: .none,
            topPadding: BookclubSpace.stackSm,
            bottomPadding: BookclubSpace.s2
        ) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                Text(title)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(memberName)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(message)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                if let errorMessage {
                    BookclubNotice(text: errorMessage, isError: true)
                }

                Button {
                    Task { await confirm() }
                } label: {
                    Text(confirmLabel)
                }
                .buttonStyle(BookclubButtonStyle(variant: .danger, size: .md, isLoading: isWorking))
                .disabled(isWorking || !isClubWritable)

                Button(copy.cancelAction) { dismiss() }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .bookclubSheet([.medium])
    }

    private func confirm() async {
        guard isClubWritable, !isWorking else { return }
        isWorking = true
        errorMessage = nil
        defer { isWorking = false }

        do {
            switch action {
            case .block:
                let blocked = try await service.blockMembership(
                    clubID: clubID,
                    membershipID: membershipID
                )
                dismiss()
                onConfirmed(blocked)
            case .remove:
                try await service.removeMembership(clubID: clubID, membershipID: membershipID)
                dismiss()
                onConfirmed(nil)
            }
        } catch is CancellationError {
            return
        } catch {
            errorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.clubMemberActionFailed)
        }
    }
}

private struct ClubReadingRow: View {
    let reading: APIClubReading
    let book: APIClubBook?
    let memberName: String?
    let copy: BookclubCopy

    /// Reader and page count on one line rather than stacked. Four lines of which
    /// three were `label-sm` in the same colour is a form, not a row, and the status
    /// word repeated "Reading" down the whole list — it now lives in the trailing
    /// glyph, which is absent for an open reading. A cobalt icon on every single row
    /// is what `CLAUDE.md` means by an all-cobalt screen being a bank.
    private var detail: String {
        var parts: [String] = []
        if let memberName, !memberName.isEmpty { parts.append(memberName) }
        if let pages = reading.trackedPages { parts.append(copy.clubPages(pages)) }
        return parts.joined(separator: " · ")
    }

    var body: some View {
        HStack(spacing: BookclubSpace.stackSm) {
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                if let title = book?.book.title {
                    Text(title)
                        .bookclubText(.bodyMd)
                        .fontWeight(.medium)
                        .foregroundStyle(BookclubColor.onSurface)
                }

                if !detail.isEmpty {
                    Text(detail)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)

            if reading.outcome != nil {
                Image(systemName: "checkmark.circle.fill")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(BookclubColor.tertiary)
                    .accessibilityLabel(copy.clubReadingOutcome(reading.outcome))
            }
        }
        .padding(BookclubSpace.cardPadding)
    }
}

private extension String {
    var nilIfEmpty: String? { isEmpty ? nil : self }
}
