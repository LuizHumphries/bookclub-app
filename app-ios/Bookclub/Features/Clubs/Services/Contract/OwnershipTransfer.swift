import Foundation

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
