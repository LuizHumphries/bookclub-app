import Foundation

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
