import Foundation

// MARK: - Forward-compatible contract values

/// Actions are transport values, not UI permissions. The API may add one without
/// making an otherwise valid Club undecodable.
enum ClubAction: Hashable, Sendable, Codable, CaseIterable {
    case edit
    case delete
    case close
    case reopen
    case unknown(String)

    static var allCases: [ClubAction] { [.edit, .delete, .close, .reopen] }

    init(rawValue: String) {
        switch rawValue {
        case "edit_club": self = .edit
        case "delete_club": self = .delete
        case "close_club": self = .close
        case "reopen_club": self = .reopen
        default: self = .unknown(rawValue)
        }
    }

    var rawValue: String {
        switch self {
        case .edit: "edit_club"
        case .delete: "delete_club"
        case .close: "close_club"
        case .reopen: "reopen_club"
        case let .unknown(raw): raw
        }
    }

    init(from decoder: Decoder) throws {
        self.init(rawValue: try decoder.singleValueContainer().decode(String.self))
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.singleValueContainer()
        try container.encode(rawValue)
    }
}

enum MembershipAction: Hashable, Sendable, Codable, CaseIterable {
    case block
    case unblock
    case remove
    case promote
    case demote
    case transferOwnership
    case leaveClub
    case unknown(String)

    static var allCases: [MembershipAction] {
        [.block, .unblock, .remove, .promote, .demote, .transferOwnership, .leaveClub]
    }

    init(rawValue: String) {
        switch rawValue {
        case "block": self = .block
        case "unblock": self = .unblock
        case "remove": self = .remove
        case "promote": self = .promote
        case "demote": self = .demote
        case "transfer_ownership": self = .transferOwnership
        case "leave_club": self = .leaveClub
        default: self = .unknown(rawValue)
        }
    }

    var rawValue: String {
        switch self {
        case .block: "block"
        case .unblock: "unblock"
        case .remove: "remove"
        case .promote: "promote"
        case .demote: "demote"
        case .transferOwnership: "transfer_ownership"
        case .leaveClub: "leave_club"
        case let .unknown(raw): raw
        }
    }

    init(from decoder: Decoder) throws {
        self.init(rawValue: try decoder.singleValueContainer().decode(String.self))
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.singleValueContainer()
        try container.encode(rawValue)
    }
}

enum InvitationStatus: Hashable, Sendable, Codable, CaseIterable {
    case open
    case accepted
    case revoked
    case capacityRejected
    case creatorBlocked
    case expired
    case unknown(String)

    static var allCases: [InvitationStatus] {
        [.open, .accepted, .revoked, .capacityRejected, .creatorBlocked, .expired]
    }

    init(rawValue: String) {
        switch rawValue {
        case "open": self = .open
        case "accepted": self = .accepted
        case "revoked": self = .revoked
        case "capacity_rejected": self = .capacityRejected
        case "creator_blocked": self = .creatorBlocked
        case "expired": self = .expired
        default: self = .unknown(rawValue)
        }
    }

    var rawValue: String {
        switch self {
        case .open: "open"
        case .accepted: "accepted"
        case .revoked: "revoked"
        case .capacityRejected: "capacity_rejected"
        case .creatorBlocked: "creator_blocked"
        case .expired: "expired"
        case let .unknown(raw): raw
        }
    }

    init(from decoder: Decoder) throws {
        self.init(rawValue: try decoder.singleValueContainer().decode(String.self))
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.singleValueContainer()
        try container.encode(rawValue)
    }
}

enum ClubReadingOutcome: Hashable, Sendable, Codable, CaseIterable {
    case read
    case abandoned
    case withdrawn
    case notRead
    case unknown(String)

    static var allCases: [ClubReadingOutcome] { [.read, .abandoned, .withdrawn, .notRead] }

    init(rawValue: String) {
        switch rawValue {
        case "read": self = .read
        case "abandoned": self = .abandoned
        case "withdrawn": self = .withdrawn
        case "not_read": self = .notRead
        default: self = .unknown(rawValue)
        }
    }

    var rawValue: String {
        switch self {
        case .read: "read"
        case .abandoned: "abandoned"
        case .withdrawn: "withdrawn"
        case .notRead: "not_read"
        case let .unknown(raw): raw
        }
    }

    init(from decoder: Decoder) throws {
        self.init(rawValue: try decoder.singleValueContainer().decode(String.self))
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.singleValueContainer()
        try container.encode(rawValue)
    }
}

enum InvitationCloseReason: Hashable, Sendable, Codable, CaseIterable {
    case accepted
    case revoked
    case capacityRejected
    case creatorBlocked
    case unknown(String)

    static var allCases: [InvitationCloseReason] {
        [.accepted, .revoked, .capacityRejected, .creatorBlocked]
    }

    init(rawValue: String) {
        switch rawValue {
        case "accepted": self = .accepted
        case "revoked": self = .revoked
        case "capacity_rejected": self = .capacityRejected
        case "creator_blocked": self = .creatorBlocked
        default: self = .unknown(rawValue)
        }
    }

    var rawValue: String {
        switch self {
        case .accepted: "accepted"
        case .revoked: "revoked"
        case .capacityRejected: "capacity_rejected"
        case .creatorBlocked: "creator_blocked"
        case let .unknown(raw): raw
        }
    }

    init(from decoder: Decoder) throws {
        self.init(rawValue: try decoder.singleValueContainer().decode(String.self))
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.singleValueContainer()
        try container.encode(rawValue)
    }
}

extension APIClub {
    var typedAvailableActions: [ClubAction] {
        availableActions
    }

    func can(_ action: ClubAction) -> Bool {
        typedAvailableActions.contains(action)
    }

    /// Lifecycle authority is the intersection of the server action projection and
    /// the server state. A stale `close_club` must not remain a close button after a
    /// different device closed the Club, and an unknown state must never become a
    /// writable state by accident.
    func canLifecycle(_ action: ClubAction) -> Bool {
        switch (state, action) {
        case (.open, .close), (.closed, .reopen):
            return can(action)
        default:
            return false
        }
    }

    /// Keep the read-only rule derived from the state only. `closedAt`, role strings,
    /// and action arrays are metadata/capabilities, not a second state machine.
    var isReadOnly: Bool {
        state.isReadOnly
    }

    func replacingImage(_ image: String?) -> APIClub {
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
            viewerMembership: viewerMembership,
            availableActions: availableActions,
            isRestricted: isRestricted
        )
    }
}

extension APIClubMembership {
    var typedAvailableActions: [MembershipAction] {
        availableActions ?? []
    }

    func can(_ action: MembershipAction) -> Bool {
        typedAvailableActions.contains(action)
    }
}

extension APIClubInvitation {
    var typedStatus: InvitationStatus { InvitationStatus(rawValue: status) }
    var typedCloseReason: InvitationCloseReason? {
        closeReason.map(InvitationCloseReason.init(rawValue:))
    }
}

extension APIClubReading {
    var isLifecycleActive: Bool { lifecycle == nil || lifecycle == "active" }
    var typedOutcome: ClubReadingOutcome? {
        outcome.map(ClubReadingOutcome.init(rawValue:))
    }
}

// MARK: - Handwritten scoped facade

struct APIPastReadMember: Decodable, Hashable, Sendable {
    let membershipId: String
    let outcome: String
}

struct APIPastReadReview: Decodable, Hashable, Sendable, Identifiable {
    let clubBookId: String
    let membershipId: String
    let outcome: String
    let pendingReview: Bool
    let readingRecordId: String?
    let readOn: String?
    let pastReadAt: String
    let book: APIBook

    var id: String { "\(clubBookId):\(membershipId)" }
    var isRead: Bool { outcome == "read" }
}

struct APIPastReadReviewsPage: Decodable, Sendable {
    let page: Int
    let limit: Int
    let hasNextPage: Bool
    let reviews: [APIPastReadReview]
}

private struct ContractMutationRequest: Encodable {
    let clientMutationId: String
}

private struct PastReadMemberCompletionRequest: Encodable {
    let selection: String
    let notReadMembershipIds: [String]

    private enum CodingKeys: String, CodingKey {
        case selection, notReadMembershipIds
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encode(selection, forKey: .selection)
        if selection == "some_not_read" {
            try container.encode(notReadMembershipIds, forKey: .notReadMembershipIds)
        }
    }
}

private struct PastReadClubBookRequest: Encodable {
    let source: String
    let externalId: String
    let readOn: PartialDate?
    let memberCompletion: PastReadMemberCompletionRequest
    let rereadMembershipIds: [String]
    let clientMutationId: String

    private enum CodingKeys: String, CodingKey {
        case source, externalId, readOn, readOnPrecision, memberCompletion, rereadMembershipIds, clientMutationId
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encode(source, forKey: .source)
        try container.encode(externalId, forKey: .externalId)
        try container.encodeIfPresent(readOn?.wireValue, forKey: .readOn)
        try container.encodeIfPresent(readOn?.precision.rawValue, forKey: .readOnPrecision)
        try container.encode(memberCompletion, forKey: .memberCompletion)
        if !rereadMembershipIds.isEmpty {
            try container.encode(rereadMembershipIds, forKey: .rereadMembershipIds)
        }
        try container.encode(clientMutationId, forKey: .clientMutationId)
    }
}

private struct ResolvePastReadReviewRequest: Encodable {
    let outcome: String
    let clientMutationId: String
}

private struct ContractOwnershipPreviewRequest: Encodable {
    let candidateMembershipId: String
}

private struct ContractOwnershipTransferRequest: Encodable {
    let candidateMembershipId: String
    let clientMutationId: String
}

/// Rejection values are part of the ownership-transfer preview contract. Keep a
/// raw-value case for a server value added after this client ships so a perfectly
/// valid preview remains decodable and the coordinator can fail closed.
enum OwnershipTransferRejectionReason: Hashable, Sendable, Codable {
    case membershipNotFound
    case membershipNotActive
    case membershipRoleConflict
    case userClubLimitReached
    case unknown(String)

    init(rawValue: String) {
        switch rawValue {
        case "MEMBERSHIP_NOT_FOUND": self = .membershipNotFound
        case "MEMBERSHIP_NOT_ACTIVE": self = .membershipNotActive
        case "MEMBERSHIP_ROLE_CONFLICT": self = .membershipRoleConflict
        case "USER_CLUB_LIMIT_REACHED": self = .userClubLimitReached
        default: self = .unknown(rawValue)
        }
    }

    var rawValue: String {
        switch self {
        case .membershipNotFound: "MEMBERSHIP_NOT_FOUND"
        case .membershipNotActive: "MEMBERSHIP_NOT_ACTIVE"
        case .membershipRoleConflict: "MEMBERSHIP_ROLE_CONFLICT"
        case .userClubLimitReached: "USER_CLUB_LIMIT_REACHED"
        case let .unknown(raw): raw
        }
    }

    init(from decoder: Decoder) throws {
        self.init(rawValue: try decoder.singleValueContainer().decode(String.self))
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.singleValueContainer()
        try container.encode(rawValue)
    }
}

struct OwnershipTransferPolicy: Decodable, Hashable, Sendable {
    let maxOpenOwnedClubs: Int
    let openOwnedClubs: Int
    let openOwnedClubsAfterTransfer: Int

    private enum CodingKeys: String, CodingKey {
        case maxOpenOwnedClubs
        case openOwnedClubs
        case openOwnedClubsAfterTransfer
    }

    init(
        maxOpenOwnedClubs: Int,
        openOwnedClubs: Int,
        openOwnedClubsAfterTransfer: Int
    ) {
        self.maxOpenOwnedClubs = maxOpenOwnedClubs
        self.openOwnedClubs = openOwnedClubs
        self.openOwnedClubsAfterTransfer = openOwnedClubsAfterTransfer
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        // Counts are server policy values, not client validation constants. The
        // decoder is strict about the required keys and integer JSON shape while
        // leaving the authoritative values untouched.
        maxOpenOwnedClubs = try container.decode(Int.self, forKey: .maxOpenOwnedClubs)
        openOwnedClubs = try container.decode(Int.self, forKey: .openOwnedClubs)
        openOwnedClubsAfterTransfer = try container.decode(Int.self, forKey: .openOwnedClubsAfterTransfer)
    }
}

struct OwnershipTransferPreview: Decodable, Hashable, Sendable {
    let candidateMembershipID: String
    let eligible: Bool
    let rejectionReason: OwnershipTransferRejectionReason?
    let policy: OwnershipTransferPolicy

    private enum CodingKeys: String, CodingKey {
        case candidateMembershipID = "candidateMembershipId"
        case eligible
        case rejectionReason
        case policy
    }

    init(
        candidateMembershipID: String,
        eligible: Bool,
        rejectionReason: OwnershipTransferRejectionReason?,
        policy: OwnershipTransferPolicy
    ) {
        self.candidateMembershipID = candidateMembershipID
        self.eligible = eligible
        self.rejectionReason = rejectionReason
        self.policy = policy
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        candidateMembershipID = try container.decode(String.self, forKey: .candidateMembershipID)
        eligible = try container.decode(Bool.self, forKey: .eligible)
        // The key is required by OpenAPI even when the response is eligible and
        // therefore carries `null`; decode(_:forKey:) intentionally rejects omission.
        rejectionReason = try container.decode(OwnershipTransferRejectionReason?.self, forKey: .rejectionReason)
        policy = try container.decode(OwnershipTransferPolicy.self, forKey: .policy)
    }

    /// Compatibility spelling for the wire-shaped property used by older callers.
    /// New domain code should use Swift's `ID` initialism spelling above.
    var candidateMembershipId: String { candidateMembershipID }
}

private struct OwnershipTransferUserResponse: Decodable {
    let id: String
    let name: String
    let image: String?
    let isRestricted: Bool

    private enum CodingKeys: String, CodingKey {
        case id, name, image, isRestricted
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        id = try container.decode(String.self, forKey: .id)
        name = try container.decode(String.self, forKey: .name)
        // The nullable key is required by the contract; a missing image is not a
        // valid ownership-transfer result.
        image = try container.decode(String?.self, forKey: .image)
        isRestricted = try container.decodeIfPresent(Bool.self, forKey: .isRestricted) ?? false
    }
}

private struct OwnershipTransferMembershipResponse: Decodable {
    let id: String
    let role: String
    let state: String
    let joinedAt: String
    let blockedAt: String?
    let createdAt: String
    let updatedAt: String
    let user: OwnershipTransferUserResponse
    let availableActions: [MembershipAction]

    private enum CodingKeys: String, CodingKey {
        case id, role, state, joinedAt, blockedAt, createdAt, updatedAt, user, availableActions
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        id = try container.decode(String.self, forKey: .id)
        role = try container.decode(String.self, forKey: .role)
        state = try container.decode(String.self, forKey: .state)
        joinedAt = try container.decode(String.self, forKey: .joinedAt)
        // Required nullable fields reject omission while accepting `null`.
        blockedAt = try container.decode(String?.self, forKey: .blockedAt)
        createdAt = try container.decode(String.self, forKey: .createdAt)
        updatedAt = try container.decode(String.self, forKey: .updatedAt)
        user = try container.decode(OwnershipTransferUserResponse.self, forKey: .user)
        availableActions = try container.decode([MembershipAction].self, forKey: .availableActions)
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
            user: APIClubUser(
                id: user.id,
                name: user.name,
                image: user.image,
                isRestricted: user.isRestricted
            ),
            availableActions: availableActions
        )
    }
}

struct OwnershipTransferResult: Decodable, Hashable, Sendable {
    let club: APIClub
    let previousOwnerMembership: APIClubMembership
    let newOwnerMembership: APIClubMembership

    private enum CodingKeys: String, CodingKey {
        case club, previousOwnerMembership, newOwnerMembership
    }

    init(
        club: APIClub,
        previousOwnerMembership: APIClubMembership,
        newOwnerMembership: APIClubMembership
    ) {
        self.club = club
        self.previousOwnerMembership = previousOwnerMembership
        self.newOwnerMembership = newOwnerMembership
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        club = try container.decode(APIClubSuccessResponse.self, forKey: .club).asAPIClub()
        previousOwnerMembership = try container
            .decode(OwnershipTransferMembershipResponse.self, forKey: .previousOwnerMembership)
            .asAPIClubMembership()
        newOwnerMembership = try container
            .decode(OwnershipTransferMembershipResponse.self, forKey: .newOwnerMembership)
            .asAPIClubMembership()
    }
}

// Preserve the names already used by the club transport while exposing the
// domain-facing names to the ownership-transfer feature.
typealias ClubOwnershipTransferPolicy = OwnershipTransferPolicy
typealias ClubOwnershipTransferPreview = OwnershipTransferPreview
typealias ClubOwnershipTransferResult = OwnershipTransferResult
typealias ClubOwnershipTransferRejectionReason = OwnershipTransferRejectionReason

enum SafetyReportReason: String, CaseIterable, Codable, Hashable, Sendable {
    case harassment
    case hate
    case sexualContent = "sexual_content"
    case threats
    case privacy
    case spam
    case other
}

enum SafetyReportTarget: Encodable, Hashable, Sendable {
    case sharedNote(clubID: String, clubBookID: String, membershipID: String, annotationID: String)
    case pageReaction(clubID: String, clubBookID: String, membershipID: String, reactionID: String)
    case memberProfile(clubID: String, membershipID: String)
    case clubDetails(clubID: String)
    /// A community note is addressed by book and opaque note id only; the author is never
    /// part of the request, so reporting cannot reveal who wrote it.
    case communityNote(bookID: String, noteID: String)

    private enum CodingKeys: String, CodingKey {
        case type, clubId, clubBookId, membershipId, annotationId, reactionId, bookId, noteId
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        switch self {
        case let .sharedNote(clubID, clubBookID, membershipID, annotationID):
            try container.encode("shared_note", forKey: .type)
            try container.encode(clubID, forKey: .clubId)
            try container.encode(clubBookID, forKey: .clubBookId)
            try container.encode(membershipID, forKey: .membershipId)
            try container.encode(annotationID, forKey: .annotationId)
        case let .pageReaction(clubID, clubBookID, membershipID, reactionID):
            try container.encode("page_reaction", forKey: .type)
            try container.encode(clubID, forKey: .clubId)
            try container.encode(clubBookID, forKey: .clubBookId)
            try container.encode(membershipID, forKey: .membershipId)
            try container.encode(reactionID, forKey: .reactionId)
        case let .memberProfile(clubID, membershipID):
            try container.encode("member_profile", forKey: .type)
            try container.encode(clubID, forKey: .clubId)
            try container.encode(membershipID, forKey: .membershipId)
        case let .clubDetails(clubID):
            try container.encode("club_details", forKey: .type)
            try container.encode(clubID, forKey: .clubId)
        case let .communityNote(bookID, noteID):
            try container.encode("community_note", forKey: .type)
            try container.encode(bookID, forKey: .bookId)
            try container.encode(noteID, forKey: .noteId)
        }
    }
}

struct SafetyReportSubmission: Equatable, Sendable {
    let target: SafetyReportTarget
    let reason: SafetyReportReason
    let explanation: String?
    let clientMutationID: String
}

/// Owns the report draft and its idempotency identity independently of the SwiftUI sheet.
/// Connectivity retries replay the same submission; editing a failed draft starts a new intent.
struct SafetyReportDraft: Equatable, Sendable {
    enum Phase: Equatable, Sendable {
        case editing
        case submitting
        case failed
        case sent
        case cancelled
    }

    let target: SafetyReportTarget
    private(set) var reason: SafetyReportReason?
    private(set) var explanation: String
    private(set) var clientMutationID: String
    private(set) var phase: Phase = .editing

    init(
        target: SafetyReportTarget,
        reason: SafetyReportReason? = nil,
        explanation: String = "",
        clientMutationID: String = UUID().uuidString
    ) {
        self.target = target
        self.reason = reason
        self.explanation = String(explanation.prefix(1000))
        self.clientMutationID = clientMutationID
    }

    mutating func setReason(_ value: SafetyReportReason?) {
        guard phase == .editing || phase == .failed else { return }
        reason = value
        resetAfterPayloadEdit()
    }

    mutating func setExplanation(_ value: String) {
        guard phase == .editing || phase == .failed else { return }
        explanation = String(value.prefix(1000))
        resetAfterPayloadEdit()
    }

    mutating func beginSubmission() -> SafetyReportSubmission? {
        guard phase == .editing, let reason else { return nil }
        phase = .submitting
        return submission(reason: reason)
    }

    mutating func retry() -> SafetyReportSubmission? {
        guard phase == .failed, let reason else { return nil }
        phase = .submitting
        return submission(reason: reason)
    }

    mutating func markSent() {
        guard phase == .submitting else { return }
        phase = .sent
    }

    mutating func markFailed() {
        guard phase == .submitting else { return }
        phase = .failed
    }

    mutating func markCancelled() {
        guard phase == .submitting else { return }
        // A cancelled network attempt may have reached the server. Keep its
        // idempotency identity retryable instead of silently reusing it for edits.
        phase = .failed
    }

    @discardableResult
    mutating func cancel() -> Bool {
        guard phase != .submitting else { return false }
        phase = .cancelled
        return true
    }

    private func submission(reason: SafetyReportReason) -> SafetyReportSubmission {
        let normalizedExplanation = explanation.trimmingCharacters(in: .whitespacesAndNewlines)
        return SafetyReportSubmission(
            target: target,
            reason: reason,
            explanation: normalizedExplanation.isEmpty
                ? nil
                : normalizedExplanation,
            clientMutationID: clientMutationID
        )
    }

    private mutating func resetAfterPayloadEdit() {
        guard phase == .failed else { return }
        clientMutationID = UUID().uuidString
        phase = .editing
    }
}

private struct SafetyReportRequest: Encodable {
    let target: SafetyReportTarget
    let reason: SafetyReportReason
    let explanation: String?
    let clientMutationId: String
}

struct APISafetyReportReceipt: Decodable, Hashable, Sendable {
    let reportID: String
    let status: String
    let submittedAt: String
    let closedAt: String?
    let expiresAt: String

    private enum CodingKeys: String, CodingKey {
        case reportID = "reportId", status, submittedAt, closedAt, expiresAt
    }

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        reportID = try c.decode(String.self, forKey: .reportID)
        status = try c.decode(String.self, forKey: .status)
        submittedAt = try c.decode(String.self, forKey: .submittedAt)
        closedAt = try c.decode(String?.self, forKey: .closedAt)
        expiresAt = try c.decode(String.self, forKey: .expiresAt)
    }
}

struct APIClubLeaderboardEntry: Decodable, Hashable, Sendable, Identifiable {
    let rank: Int
    let membershipID: String
    let user: APIClubUser
    let trackedPages: Int
    let activeDays: Int
    let currentStreak: Int
    let longestStreak: Int
    let completedBooks: Int

    var id: String { membershipID }

    private enum CodingKeys: String, CodingKey {
        case rank, membershipID = "membershipId", user, trackedPages, activeDays
        case currentStreak, longestStreak, completedBooks
    }
}

struct APIClubLeaderboard: Decodable, Hashable, Sendable {
    let metric: String
    let entries: [APIClubLeaderboardEntry]
}

/// The contract-facing facade intentionally accepts mutation IDs from its caller. A
/// retry must reuse the same ID and payload; generating one inside this layer would make
/// an otherwise safe retry look like a new user intent to the API.
@MainActor
final class ClubContractService {
    private let client: APIClient

    init(client: APIClient) {
        self.client = client
    }

    func clubLeaderboard(clubID: String, metric: String = "tracked_pages") async throws -> APIClubLeaderboard {
        let safeClubID = try Self.pathComponent(clubID)
        let response = try await client.get(
            path: "v1/clubs/\(safeClubID)/leaderboard",
            query: [URLQueryItem(name: "metric", value: metric)],
            response: APIClubLeaderboard.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else { throw APIClientError.invalidResponse }
        return response.value
    }

    /// Loads the original Club image through the authenticated Membership boundary.
    func clubImage(clubID: String, revision: String? = nil) async throws -> APIClubImageResponse {
        let safeClubID = try Self.pathComponent(clubID)
        let response = try await client.get(
            path: "v1/clubs/\(safeClubID)/image",
            query: revision.map { [URLQueryItem(name: "v", value: $0)] } ?? [],
            response: APIClubImageResponse.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else { throw APIClientError.invalidResponse }
        return response.value
    }

    func submitSafetyReport(
        target: SafetyReportTarget,
        reason: SafetyReportReason,
        explanation: String? = nil,
        clientMutationID: String
    ) async throws -> APISafetyReportReceipt {
        let normalizedExplanation = explanation?.trimmingCharacters(in: .whitespacesAndNewlines)
        guard normalizedExplanation == nil || normalizedExplanation!.count <= 1000 else {
            throw APIClientError.invalidResponse
        }
        let response = try await client.post(
            path: "v1/safety/reports",
            body: SafetyReportRequest(
                target: target,
                reason: reason,
                explanation: normalizedExplanation?.isEmpty == true ? nil : normalizedExplanation,
                clientMutationId: clientMutationID
            ),
            response: APISafetyReportReceipt.self,
            authenticated: true
        )
        guard response.response.statusCode == 201 else { throw APIClientError.invalidResponse }
        return response.value
    }

    func safetyReport(reportID: String) async throws -> APISafetyReportReceipt {
        let safeReportID = try Self.pathComponent(reportID)
        let response = try await client.get(
            path: "v1/safety/reports/\(safeReportID)",
            response: APISafetyReportReceipt.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else { throw APIClientError.invalidResponse }
        return response.value
    }

    func createClubInvitation(
        clubID: String,
        clientMutationId: String
    ) async throws -> APIIssuedClubInvitation {
        let safeClubID = try Self.pathComponent(clubID)
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/invitations",
            body: ContractMutationRequest(clientMutationId: clientMutationId),
            response: APIIssuedClubInvitation.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 || response.response.statusCode == 201 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    func listClubInvitations(clubID: String) async throws -> [APIClubInvitation] {
        let safeClubID = try Self.pathComponent(clubID)
        var page = 1
        var invitations: [APIClubInvitation] = []
        while true {
            let response = try await client.get(
                path: "v1/clubs/\(safeClubID)/invitations",
                query: [
                    URLQueryItem(name: "page", value: String(page)),
                    URLQueryItem(name: "limit", value: "100")
                ],
                response: APIClubInvitationsPage.self,
                authenticated: true
            )
            guard response.response.statusCode == 200 else {
                throw APIClientError.invalidResponse
            }
            invitations.append(contentsOf: response.value.invitations)
            guard response.value.hasNextPage else { break }
            page += 1
        }
        return invitations
    }

    func acceptClubInvitation(
        token: String,
        clientMutationId: String
    ) async throws -> APIClub {
        let response = try await client.post(
            path: "v1/club-invitations/\(token)/accept",
            body: ContractMutationRequest(clientMutationId: clientMutationId),
            response: APIClubSuccessResponse.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 || response.response.statusCode == 201 else {
            throw APIClientError.invalidResponse
        }
        return response.value.asAPIClub()
    }

    func revokeClubInvitation(
        clubID: String,
        invitationID: String,
        clientMutationId: String
    ) async throws -> APIClubInvitation {
        let safeClubID = try Self.pathComponent(clubID)
        let safeInvitationID = try Self.pathComponent(invitationID)
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/invitations/\(safeInvitationID)/revoke",
            body: ContractMutationRequest(clientMutationId: clientMutationId),
            response: APIClubInvitation.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    /// Club, invitation, membership, book and reading identifiers are UUIDs in the
    /// contract. Validate the exact hyphenated UUID spelling before constructing a path;
    /// URL escaping is not a substitute for contract validation because an escaped local
    /// identifier is still an invalid resource identifier.
    private static func pathComponent(_ value: String) throws -> String {
        let bytes = Array(value.utf8)
        let hyphenPositions: Set<Int> = [8, 13, 18, 23]
        let isAllZeroException = value == "00000000-0000-0000-0000-000000000000"
        let isAllFException = value == "ffffffff-ffff-ffff-ffff-ffffffffffff"
        guard bytes.count == 36,
              bytes.enumerated().allSatisfy({ index, byte in
                  if hyphenPositions.contains(index) { return byte == 45 }
                  return (byte >= 48 && byte <= 57)
                      || (byte >= 65 && byte <= 70)
                      || (byte >= 97 && byte <= 102)
              }),
              (isAllZeroException
                  || isAllFException
                  || (bytes[14] >= 49 && bytes[14] <= 56
                      && [56, 57, 65, 66, 97, 98].contains(bytes[19]))),
              UUID(uuidString: value) != nil else {
            throw APIClientError.invalidIdentifier
        }
        return value
    }

    private static func stableUnique(_ values: [String]) -> [String] {
        var seen = Set<String>()
        return values.filter { seen.insert($0).inserted }
    }

    func closeClub(clubID: String, clientMutationId: String) async throws -> APIClub {
        let safeClubID = try Self.pathComponent(clubID)
        return try await mutateClub(
            path: "v1/clubs/\(safeClubID)/close",
            clientMutationId: clientMutationId
        )
    }

    func reopenClub(clubID: String, clientMutationId: String) async throws -> APIClub {
        let safeClubID = try Self.pathComponent(clubID)
        return try await mutateClub(
            path: "v1/clubs/\(safeClubID)/reopen",
            clientMutationId: clientMutationId
        )
    }

    func previewOwnershipTransfer(
        clubID: String,
        candidateMembershipID: String
    ) async throws -> OwnershipTransferPreview {
        let safeClubID = try Self.pathComponent(clubID)
        let safeMembershipID = try Self.pathComponent(candidateMembershipID)
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/ownership-transfer/preview",
            body: ContractOwnershipPreviewRequest(candidateMembershipId: safeMembershipID),
            response: OwnershipTransferPreview.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    func transferOwnership(
        clubID: String,
        candidateMembershipID: String,
        mutationID: String
    ) async throws -> OwnershipTransferResult {
        let safeClubID = try Self.pathComponent(clubID)
        let safeMembershipID = try Self.pathComponent(candidateMembershipID)
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/ownership-transfer",
            body: ContractOwnershipTransferRequest(
                candidateMembershipId: safeMembershipID,
                clientMutationId: mutationID
            ),
            response: OwnershipTransferResult.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    /// Operation-ID-shaped aliases retained for callers that still use the
    /// transport contract spelling. Both routes share the same strict domain
    /// boundary above.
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

    func leaveClub(clubID: String, clientMutationId: String) async throws {
        let safeClubID = try Self.pathComponent(clubID)
        let result = try await client.postResponse(
            path: "v1/clubs/\(safeClubID)/leave",
            body: ContractMutationRequest(clientMutationId: clientMutationId),
            authenticated: true
        )
        // `leaveClub` is the contract's strict empty success. A 200/201 with an
        // accidentally decoded or synthesized body is not a successful departure.
        guard result.response.statusCode == 204, result.data.isEmpty else {
            throw APIClientError.invalidResponse
        }
    }

    func archiveClubBook(
        clubID: String,
        clubBookID: String,
        clientMutationId: String
    ) async throws -> APIClubBook {
        let safeClubID = try Self.pathComponent(clubID)
        let safeBookID = try Self.pathComponent(clubBookID)
        return try await mutateClubBook(
            path: "v1/clubs/\(safeClubID)/club-books/\(safeBookID)/archive",
            clientMutationId: clientMutationId
        )
    }

    func unarchiveClubBook(
        clubID: String,
        clubBookID: String,
        clientMutationId: String
    ) async throws -> APIClubBook {
        let safeClubID = try Self.pathComponent(clubID)
        let safeBookID = try Self.pathComponent(clubBookID)
        return try await mutateClubBook(
            path: "v1/clubs/\(safeClubID)/club-books/\(safeBookID)/unarchive",
            clientMutationId: clientMutationId
        )
    }

    func deleteClubBook(
        clubID: String,
        clubBookID: String,
        clientMutationId: String
    ) async throws {
        let safeClubID = try Self.pathComponent(clubID)
        let safeBookID = try Self.pathComponent(clubBookID)
        let result = try await client.deleteResponse(
            path: "v1/clubs/\(safeClubID)/club-books/\(safeBookID)",
            body: ContractMutationRequest(clientMutationId: clientMutationId),
            authenticated: true
        )
        guard result.response.statusCode == 204, result.data.isEmpty else {
            throw APIClientError.invalidResponse
        }
    }

    func createPastReadClubBook(
        clubID: String,
        externalID: String,
        memberCompletion: String = "all_read",
        notReadMembershipIds: [String] = [],
        readOn: PartialDate? = nil,
        rereadMembershipIds: [String] = [],
        clientMutationId: String
    ) async throws -> APIClubBook {
        guard memberCompletion == "all_read" || memberCompletion == "some_not_read" else {
            throw APIClientError.invalidResponse
        }
        guard memberCompletion == "all_read" || !notReadMembershipIds.isEmpty else {
            throw APIClientError.invalidResponse
        }
        let safeClubID = try Self.pathComponent(clubID)
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/past-reads",
            body: PastReadClubBookRequest(
                source: "google_books",
                externalId: externalID,
                readOn: readOn,
                memberCompletion: PastReadMemberCompletionRequest(
                    selection: memberCompletion,
                    notReadMembershipIds: memberCompletion == "some_not_read"
                        ? Self.stableUnique(notReadMembershipIds)
                        : []
                ),
                rereadMembershipIds: Self.stableUnique(rereadMembershipIds),
                clientMutationId: clientMutationId
            ),
            response: APIClubBook.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 || response.response.statusCode == 201 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    func listPastReadReviews(
        clubID: String,
        pageLimit: Int = 1_000
    ) async throws -> [APIPastReadReview] {
        guard pageLimit > 0 else { throw APIPaginationError.invalidPageLimit }
        let maximumPages = min(pageLimit, 1_000)
        let safeClubID = try Self.pathComponent(clubID)
        var reviews: [APIPastReadReview] = []
        var page = 1

        while page <= maximumPages {
            let response = try await client.get(
                path: "v1/clubs/\(safeClubID)/past-read-reviews",
                query: [
                    URLQueryItem(name: "page", value: String(page)),
                    URLQueryItem(name: "limit", value: "100")
                ],
                response: APIPastReadReviewsPage.self,
                authenticated: true
            )
            guard response.response.statusCode == 200 else {
                throw APIClientError.invalidResponse
            }
            let value = response.value
            guard value.page == page else {
                throw APIPaginationError.malformedPage(expected: page, received: value.page)
            }
            reviews.append(contentsOf: value.reviews)
            guard value.hasNextPage else { break }
            guard !value.reviews.isEmpty else { throw APIPaginationError.nonProgressingPage }
            guard page < maximumPages else { throw APIPaginationError.safetyLimitExceeded }
            page += 1
        }

        return reviews
    }

    func resolvePastReadReview(
        clubID: String,
        clubBookID: String,
        outcome: String,
        clientMutationId: String
    ) async throws -> APIPastReadReview {
        guard outcome == "read" || outcome == "not_read" else {
            throw APIClientError.invalidResponse
        }
        let safeClubID = try Self.pathComponent(clubID)
        let safeBookID = try Self.pathComponent(clubBookID)
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/past-read-reviews/\(safeBookID)",
            body: ResolvePastReadReviewRequest(
                outcome: outcome,
                clientMutationId: clientMutationId
            ),
            response: APIPastReadReview.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    func finishClubBook(
        clubID: String,
        clubBookID: String,
        clientMutationId: String
    ) async throws -> APIClubBook {
        let safeClubID = try Self.pathComponent(clubID)
        let safeBookID = try Self.pathComponent(clubBookID)
        return try await finishOrExtendClubBook(
            path: "v1/clubs/\(safeClubID)/club-books/\(safeBookID)/finish",
            clientMutationId: clientMutationId
        )
    }

    func extendClubBookGrace(
        clubID: String,
        clubBookID: String,
        clientMutationId: String
    ) async throws -> APIClubBook {
        let safeClubID = try Self.pathComponent(clubID)
        let safeBookID = try Self.pathComponent(clubBookID)
        return try await finishOrExtendClubBook(
            path: "v1/clubs/\(safeClubID)/club-books/\(safeBookID)/grace",
            clientMutationId: clientMutationId
        )
    }

    func withdrawClubReading(
        clubID: String,
        readingID: String,
        clientMutationId: String
    ) async throws -> APIClubReading {
        let safeClubID = try Self.pathComponent(clubID)
        let safeReadingID = try Self.pathComponent(readingID)
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/readings/\(safeReadingID)/withdraw",
            body: ContractMutationRequest(clientMutationId: clientMutationId),
            response: APIClubReading.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    private func mutateClub(path: String, clientMutationId: String) async throws -> APIClub {
        let response = try await client.post(
            path: path,
            body: ContractMutationRequest(clientMutationId: clientMutationId),
            response: APIClubSuccessResponse.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value.asAPIClub()
    }

    private func mutateClubBook(path: String, clientMutationId: String) async throws -> APIClubBook {
        let response = try await client.post(
            path: path,
            body: ContractMutationRequest(clientMutationId: clientMutationId),
            response: APIClubBook.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    private func finishOrExtendClubBook(path: String, clientMutationId: String) async throws -> APIClubBook {
        let response = try await client.post(
            path: path,
            body: ContractMutationRequest(clientMutationId: clientMutationId),
            response: APIClubBook.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }
}

// MARK: - Shared reading rounds

enum ClubReadingMode: String, Codable, CaseIterable, Identifiable, Sendable {
    case freeChoice = "free_choice"
    case sharedReading = "shared_reading"
    var id: String { rawValue }
}

enum SharedReadingRoundState: Hashable, Sendable, Codable {
    case scheduled
    case active
    case finalized
    case unknown(String)

    init(rawValue: String) {
        switch rawValue {
        case "scheduled": self = .scheduled
        case "active": self = .active
        case "finalized": self = .finalized
        default: self = .unknown(rawValue)
        }
    }

    var rawValue: String {
        switch self {
        case .scheduled: "scheduled"
        case .active: "active"
        case .finalized: "finalized"
        case let .unknown(raw): raw
        }
    }

    init(from decoder: Decoder) throws {
        self.init(rawValue: try decoder.singleValueContainer().decode(String.self))
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.singleValueContainer()
        try container.encode(rawValue)
    }
}

struct APISharedReadingRound: Decodable, Hashable, Sendable, Identifiable {
    let id: String
    let clubId: String
    let clubBookId: String
    let state: SharedReadingRoundState
    let startsAt: String
    let deadlineAt: String
    let durationDays: Int
    let lateJoinPolicySnapshot: String?
    let startedAt: String?
    let finalizedAt: String?
    let readings: [APIClubReading]
}

struct APISharedReadingRoundsResponse: Decodable, Sendable { let rounds: [APISharedReadingRound] }

private struct APISharedReadingRoundsPage: Decodable, Sendable {
    let rounds: [APISharedReadingRound]
    let page: Int
    let limit: Int
    let hasNextPage: Bool
}

enum SharedReadingPollState: Hashable, Sendable, Codable {
    case open
    case closed
    case unknown(String)

    init(rawValue: String) {
        switch rawValue {
        case "open": self = .open
        case "closed": self = .closed
        default: self = .unknown(rawValue)
        }
    }

    var rawValue: String {
        switch self {
        case .open: "open"
        case .closed: "closed"
        case let .unknown(raw): raw
        }
    }

    init(from decoder: Decoder) throws {
        self.init(rawValue: try decoder.singleValueContainer().decode(String.self))
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.singleValueContainer()
        try container.encode(rawValue)
    }
}

struct APISharedReadingPollOption: Decodable, Hashable, Sendable {
    let clubBookId: String
    let voteCount: Int
}

struct APISharedReadingPoll: Decodable, Hashable, Sendable, Identifiable {
    let id: String
    let clubId: String
    let state: SharedReadingPollState
    let selectedClubBookId: String?
    let options: [APISharedReadingPollOption]
    let totalVotes: Int
    let viewerVoteClubBookId: String?
    let createdAt: String
    let closedAt: String?
}

struct APISharedReadingPollsResponse: Decodable, Sendable {
    let polls: [APISharedReadingPoll]
}

private struct APISharedReadingPollsPage: Decodable, Sendable {
    let polls: [APISharedReadingPoll]
    let page: Int
    let limit: Int
    let hasNextPage: Bool
}

private struct APIClubInvitationsPage: Decodable, Sendable {
    let invitations: [APIClubInvitation]
    let page: Int
    let limit: Int
    let hasNextPage: Bool
}

private struct SharedReadingPollCreateRequest: Encodable {
    let clubBookIds: [String]
    let clientMutationId: String
}

private struct SharedReadingPollVoteRequest: Encodable {
    let clubBookId: String
    let clientMutationId: String
}

private struct SharedReadingRoundRequest: Encodable {
    let clubBookId: String
    let startsAt: String?
    let durationDays: Int?
    let clientMutationId: String
}
private struct SharedReadingRoundPatchRequest: Encodable {
    let clubBookId: String?
    let startsAt: String?
    let durationDays: Int?
    let clientMutationId: String
}
private struct SharedReadingExtendRequest: Encodable {
    let days: Int
    let clientMutationId: String
}

private enum SharedReadingRoundAction: String {
    case start
    case finalize
}

private struct PendingClubReadingSelectionRequest: Encodable {
    let selection: String
    let readingRecordId: String?
    let clientMutationId: String
    private enum CodingKeys: String, CodingKey { case selection, readingRecordId, clientMutationId }
    func encode(to encoder: Encoder) throws {
        var c = encoder.container(keyedBy: CodingKeys.self)
        try c.encode(selection, forKey: .selection)
        try c.encodeIfPresent(readingRecordId, forKey: .readingRecordId)
        try c.encode(clientMutationId, forKey: .clientMutationId)
    }
}

extension ClubContractService {
    func listSharedReadingPolls(clubID: String) async throws -> [APISharedReadingPoll] {
        let safeClubID = try Self.pathComponent(clubID)
        var page = 1
        var polls: [APISharedReadingPoll] = []
        while true {
            let response = try await client.get(
                path: "v1/clubs/\(safeClubID)/shared-reading-polls",
                query: [
                    URLQueryItem(name: "page", value: String(page)),
                    URLQueryItem(name: "limit", value: "100")
                ],
                response: APISharedReadingPollsPage.self,
                authenticated: true
            )
            guard response.response.statusCode == 200 else {
                throw APIClientError.invalidResponse
            }
            polls.append(contentsOf: response.value.polls)
            guard response.value.hasNextPage else { break }
            page += 1
        }
        return polls
    }

    func getSharedReadingPoll(
        clubID: String,
        pollID: String
    ) async throws -> APISharedReadingPoll {
        let safeClubID = try Self.pathComponent(clubID)
        let safePollID = try Self.pathComponent(pollID)
        let response = try await client.get(
            path: "v1/clubs/\(safeClubID)/shared-reading-polls/\(safePollID)",
            response: APISharedReadingPoll.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    func createSharedReadingPoll(
        clubID: String,
        clubBookIDs: [String],
        clientMutationID: String
    ) async throws -> APISharedReadingPoll {
        guard (2...4).contains(clubBookIDs.count),
              Set(clubBookIDs).count == clubBookIDs.count else {
            throw APIClientError.invalidResponse
        }

        let safeClubID = try Self.pathComponent(clubID)
        let safeBookIDs = try clubBookIDs.map(Self.pathComponent)
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/shared-reading-polls",
            body: SharedReadingPollCreateRequest(
                clubBookIds: safeBookIDs,
                clientMutationId: clientMutationID
            ),
            response: APISharedReadingPoll.self,
            authenticated: true
        )
        guard response.response.statusCode == 201 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    func castSharedReadingPollVote(
        clubID: String,
        pollID: String,
        clubBookID: String,
        clientMutationID: String
    ) async throws -> APISharedReadingPoll {
        let safeClubID = try Self.pathComponent(clubID)
        let safePollID = try Self.pathComponent(pollID)
        let safeBookID = try Self.pathComponent(clubBookID)
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/shared-reading-polls/\(safePollID)/vote",
            body: SharedReadingPollVoteRequest(
                clubBookId: safeBookID,
                clientMutationId: clientMutationID
            ),
            response: APISharedReadingPoll.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    func cancelSharedReadingPoll(
        clubID: String,
        pollID: String,
        clientMutationID: String
    ) async throws {
        let safeClubID = try Self.pathComponent(clubID)
        let safePollID = try Self.pathComponent(pollID)
        let response = try await client.postResponse(
            path: "v1/clubs/\(safeClubID)/shared-reading-polls/\(safePollID)/cancel",
            body: ContractMutationRequest(clientMutationId: clientMutationID),
            authenticated: true
        )
        guard response.response.statusCode == 204, response.data.isEmpty else {
            throw APIClientError.invalidResponse
        }
    }

    func listSharedReadingRounds(clubID: String) async throws -> [APISharedReadingRound] {
        let safeClubID = try Self.pathComponent(clubID)
        var page = 1
        var rounds: [APISharedReadingRound] = []
        while true {
            let response = try await client.get(
                path: "v1/clubs/\(safeClubID)/shared-reading-rounds",
                query: [
                    URLQueryItem(name: "page", value: String(page)),
                    URLQueryItem(name: "limit", value: "100")
                ],
                response: APISharedReadingRoundsPage.self,
                authenticated: true
            )
            guard response.response.statusCode == 200 else {
                throw APIClientError.invalidResponse
            }
            rounds.append(contentsOf: response.value.rounds)
            guard response.value.hasNextPage else { break }
            page += 1
        }
        return rounds
    }

    func createSharedReadingRound(
        clubID: String,
        clubBookID: String,
        startsAt: String? = nil,
        durationDays: Int? = nil,
        clientMutationID: String
    ) async throws -> APISharedReadingRound {
        let safeClubID = try Self.pathComponent(clubID)
        let safeBookID = try Self.pathComponent(clubBookID)
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/shared-reading-rounds",
            body: SharedReadingRoundRequest(
                clubBookId: safeBookID,
                startsAt: startsAt,
                durationDays: durationDays,
                clientMutationId: clientMutationID
            ),
            response: APISharedReadingRound.self,
            authenticated: true
        )
        guard response.response.statusCode == 201 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    func patchSharedReadingRound(
        clubID: String,
        roundID: String,
        clubBookID: String? = nil,
        startsAt: String? = nil,
        durationDays: Int? = nil,
        clientMutationID: String
    ) async throws -> APISharedReadingRound {
        let safeClubID = try Self.pathComponent(clubID)
        let safeRoundID = try Self.pathComponent(roundID)
        let safeBookID = try clubBookID.map(Self.pathComponent)
        let response = try await client.patch(
            path: "v1/clubs/\(safeClubID)/shared-reading-rounds/\(safeRoundID)",
            body: SharedReadingRoundPatchRequest(
                clubBookId: safeBookID,
                startsAt: startsAt,
                durationDays: durationDays,
                clientMutationId: clientMutationID
            ),
            response: APISharedReadingRound.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    private func mutateSharedReadingRound(
        clubID: String,
        roundID: String,
        action: SharedReadingRoundAction,
        clientMutationID: String
    ) async throws -> APISharedReadingRound {
        let safeClubID = try Self.pathComponent(clubID)
        let safeRoundID = try Self.pathComponent(roundID)
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/shared-reading-rounds/\(safeRoundID)/\(action.rawValue)",
            body: ContractMutationRequest(clientMutationId: clientMutationID),
            response: APISharedReadingRound.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    func startSharedReadingRound(
        clubID: String,
        roundID: String,
        clientMutationID: String
    ) async throws -> APISharedReadingRound {
        try await mutateSharedReadingRound(
            clubID: clubID,
            roundID: roundID,
            action: .start,
            clientMutationID: clientMutationID
        )
    }

    func cancelSharedReadingRound(
        clubID: String,
        roundID: String,
        clientMutationID: String
    ) async throws {
        let safeClubID = try Self.pathComponent(clubID)
        let safeRoundID = try Self.pathComponent(roundID)
        let response = try await client.postResponse(
            path: "v1/clubs/\(safeClubID)/shared-reading-rounds/\(safeRoundID)/cancel",
            body: ContractMutationRequest(clientMutationId: clientMutationID),
            authenticated: true
        )
        guard response.response.statusCode == 204, response.data.isEmpty else {
            throw APIClientError.invalidResponse
        }
    }

    func finalizeSharedReadingRound(
        clubID: String,
        roundID: String,
        clientMutationID: String
    ) async throws -> APISharedReadingRound {
        try await mutateSharedReadingRound(
            clubID: clubID,
            roundID: roundID,
            action: .finalize,
            clientMutationID: clientMutationID
        )
    }

    func extendSharedReadingRound(
        clubID: String,
        roundID: String,
        days: Int,
        clientMutationID: String
    ) async throws -> APISharedReadingRound {
        let safeClubID = try Self.pathComponent(clubID)
        let safeRoundID = try Self.pathComponent(roundID)
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/shared-reading-rounds/\(safeRoundID)/extend",
            body: SharedReadingExtendRequest(
                days: days,
                clientMutationId: clientMutationID
            ),
            response: APISharedReadingRound.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    func selectPendingClubReading(
        clubID: String,
        readingID: String,
        selection: ClubReadingSelection,
        readingRecordID: String? = nil,
        clientMutationID: String
    ) async throws -> APIClubReading {
        let safeClubID = try Self.pathComponent(clubID)
        let safeReadingID = try Self.pathComponent(readingID)
        let safeRecordID = try readingRecordID.map(Self.pathComponent)
        switch selection {
        case .startNew where safeRecordID == nil:
            break
        case .importExisting where safeRecordID != nil:
            break
        default:
            throw APIClientError.invalidResponse
        }
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/readings/\(safeReadingID)/select",
            body: PendingClubReadingSelectionRequest(
                selection: selection.rawValue,
                readingRecordId: safeRecordID,
                clientMutationId: clientMutationID
            ),
            response: APIClubReading.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    func activateClubReading(
        clubID: String,
        readingID: String,
        clientMutationID: String
    ) async throws -> APIClubReading {
        let safeClubID = try Self.pathComponent(clubID)
        let safeReadingID = try Self.pathComponent(readingID)
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/readings/\(safeReadingID)/activate",
            body: ContractMutationRequest(clientMutationId: clientMutationID),
            response: APIClubReading.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }
}
