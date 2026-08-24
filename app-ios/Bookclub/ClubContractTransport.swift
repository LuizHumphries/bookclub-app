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
    case unknown(String)

    static var allCases: [ClubReadingOutcome] { [.read, .abandoned, .withdrawn] }

    init(rawValue: String) {
        switch rawValue {
        case "read": self = .read
        case "abandoned": self = .abandoned
        case "withdrawn": self = .withdrawn
        default: self = .unknown(rawValue)
        }
    }

    var rawValue: String {
        switch self {
        case .read: "read"
        case .abandoned: "abandoned"
        case .withdrawn: "withdrawn"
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
    var typedOutcome: ClubReadingOutcome? {
        outcome.map(ClubReadingOutcome.init(rawValue:))
    }
}

// MARK: - Handwritten scoped facade

private struct ContractMutationRequest: Encodable {
    let clientMutationId: String
}

private struct ContractOwnershipPreviewRequest: Encodable {
    let candidateMembershipId: String
}

private struct ContractOwnershipTransferRequest: Encodable {
    let candidateMembershipId: String
    let clientMutationId: String
}

struct ClubOwnershipTransferPolicy: Decodable, Hashable, Sendable {
    let maxOpenOwnedClubs: Int
    let openOwnedClubs: Int
    let openOwnedClubsAfterTransfer: Int
}

struct ClubOwnershipTransferPreview: Decodable, Hashable, Sendable {
    let candidateMembershipId: String
    let eligible: Bool
    let rejectionReason: String?
    let policy: ClubOwnershipTransferPolicy
}

struct ClubOwnershipTransferResult: Decodable, Hashable, Sendable {
    let club: APIClub
    let previousOwnerMembership: APIClubMembership
    let newOwnerMembership: APIClubMembership

    private enum CodingKeys: String, CodingKey {
        case club, previousOwnerMembership, newOwnerMembership
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        club = try container.decode(APIClubSuccessResponse.self, forKey: .club).asAPIClub()
        previousOwnerMembership = try container.decode(APIClubMembership.self, forKey: .previousOwnerMembership)
        newOwnerMembership = try container.decode(APIClubMembership.self, forKey: .newOwnerMembership)
    }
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

    func createClubInvitation(
        clubID: String,
        clientMutationId: String
    ) async throws -> APIIssuedClubInvitation {
        try await client.post(
            path: "v1/clubs/\(clubID)/invitations",
            body: ContractMutationRequest(clientMutationId: clientMutationId),
            response: APIIssuedClubInvitation.self,
            authenticated: true
        ).value
    }

    func listClubInvitations(clubID: String) async throws -> [APIClubInvitation] {
        try await client.get(
            path: "v1/clubs/\(clubID)/invitations",
            response: [APIClubInvitation].self,
            authenticated: true
        ).value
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
        ).value
        return response.asAPIClub()
    }

    func revokeClubInvitation(
        clubID: String,
        invitationID: String,
        clientMutationId: String
    ) async throws -> APIClubInvitation {
        try await client.post(
            path: "v1/clubs/\(clubID)/invitations/\(invitationID)/revoke",
            body: ContractMutationRequest(clientMutationId: clientMutationId),
            response: APIClubInvitation.self,
            authenticated: true
        ).value
    }

    func closeClub(clubID: String, clientMutationId: String) async throws -> APIClub {
        try await mutateClub(
            path: "v1/clubs/\(clubID)/close",
            clientMutationId: clientMutationId
        )
    }

    func reopenClub(clubID: String, clientMutationId: String) async throws -> APIClub {
        try await mutateClub(
            path: "v1/clubs/\(clubID)/reopen",
            clientMutationId: clientMutationId
        )
    }

    func previewClubOwnershipTransfer(
        clubID: String,
        candidateMembershipID: String
    ) async throws -> ClubOwnershipTransferPreview {
        try await client.post(
            path: "v1/clubs/\(clubID)/ownership-transfer/preview",
            body: ContractOwnershipPreviewRequest(candidateMembershipId: candidateMembershipID),
            response: ClubOwnershipTransferPreview.self,
            authenticated: true
        ).value
    }

    func transferClubOwnership(
        clubID: String,
        candidateMembershipID: String,
        clientMutationId: String
    ) async throws -> ClubOwnershipTransferResult {
        try await client.post(
            path: "v1/clubs/\(clubID)/ownership-transfer",
            body: ContractOwnershipTransferRequest(
                candidateMembershipId: candidateMembershipID,
                clientMutationId: clientMutationId
            ),
            response: ClubOwnershipTransferResult.self,
            authenticated: true
        ).value
    }

    func leaveClub(clubID: String, clientMutationId: String) async throws {
        _ = try await client.post(
            path: "v1/clubs/\(clubID)/leave",
            body: ContractMutationRequest(clientMutationId: clientMutationId),
            authenticated: true
        )
    }

    func archiveClubBook(
        clubID: String,
        clubBookID: String,
        clientMutationId: String
    ) async throws -> APIClubBook {
        try await mutateClubBook(
            path: "v1/clubs/\(clubID)/club-books/\(clubBookID)/archive",
            clientMutationId: clientMutationId
        )
    }

    func unarchiveClubBook(
        clubID: String,
        clubBookID: String,
        clientMutationId: String
    ) async throws -> APIClubBook {
        try await mutateClubBook(
            path: "v1/clubs/\(clubID)/club-books/\(clubBookID)/unarchive",
            clientMutationId: clientMutationId
        )
    }

    func deleteClubBook(
        clubID: String,
        clubBookID: String,
        clientMutationId: String
    ) async throws {
        _ = try await client.delete(
            path: "v1/clubs/\(clubID)/club-books/\(clubBookID)",
            body: ContractMutationRequest(clientMutationId: clientMutationId),
            authenticated: true
        )
    }

    func withdrawClubReading(
        clubID: String,
        readingID: String,
        clientMutationId: String
    ) async throws -> APIClubReading {
        try await client.post(
            path: "v1/clubs/\(clubID)/readings/\(readingID)/withdraw",
            body: ContractMutationRequest(clientMutationId: clientMutationId),
            response: APIClubReading.self,
            authenticated: true
        ).value
    }

    private func mutateClub(path: String, clientMutationId: String) async throws -> APIClub {
        let response = try await client.post(
            path: path,
            body: ContractMutationRequest(clientMutationId: clientMutationId),
            response: APIClubSuccessResponse.self,
            authenticated: true
        ).value
        return response.asAPIClub()
    }

    private func mutateClubBook(path: String, clientMutationId: String) async throws -> APIClubBook {
        try await client.post(
            path: path,
            body: ContractMutationRequest(clientMutationId: clientMutationId),
            response: APIClubBook.self,
            authenticated: true
        ).value
    }
}
