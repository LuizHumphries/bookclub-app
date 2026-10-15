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
