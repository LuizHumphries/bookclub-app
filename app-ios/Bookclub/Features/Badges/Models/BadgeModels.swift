import Foundation

extension Notification.Name {
    /// Posted after an authenticated mutation that can change the server-owned badge
    /// projection. The payload is intentionally empty; badge state remains read-only
    /// and is always confirmed by a subsequent GET /v1/badges.
    static let bookclubBadgeAffectingMutationSucceeded = Notification.Name(
        "bookclub.badgeAffectingMutationSucceeded"
    )
}

/// The server's stable family names. Unknown values remain visible instead of making the
/// entire response undecodable when the catalogue grows.
enum BadgeFamily: Hashable, Sendable {
    case firstEvents
    case specials
    case libraryMilestones
    case readingMilestones
    case duration
    case streakMilestones
    case unknown(String)

    init(rawValue: String) {
        switch rawValue.trimmingCharacters(in: .whitespacesAndNewlines).lowercased() {
        case "first_events": self = .firstEvents
        case "special", "specials": self = .specials
        case "library_milestones": self = .libraryMilestones
        case "reading_milestones": self = .readingMilestones
        case "duration": self = .duration
        case "streak_milestones": self = .streakMilestones
        default: self = .unknown(rawValue)
        }
    }

    var rawValue: String {
        switch self {
        case .firstEvents: "first_events"
        case .specials: "specials"
        case .libraryMilestones: "library_milestones"
        case .readingMilestones: "reading_milestones"
        case .duration: "duration"
        case .streakMilestones: "streak_milestones"
        case let .unknown(value): value
        }
    }
}

extension BadgeFamily: Decodable {
    init(from decoder: any Decoder) throws {
        self.init(rawValue: try decoder.singleValueContainer().decode(String.self))
    }
}

struct BadgeDefinition: Decodable, Hashable, Sendable, Identifiable {
    let id: String
    let family: BadgeFamily
    /// API copy remains available as a safe fallback for a newly returned definition.
    let title: String
    let description: String
    let threshold: Int?
    /// Keep the wire value so the durable first-award instant is not rounded or localized
    /// before the UI chooses how to present it.
    let earnedAt: String?
    /// The server-owned presentation acknowledgement. A non-null value suppresses the
    /// award across launches and sessions; clients never manufacture this timestamp.
    let seenAt: String?

    init(
        id: String,
        family: BadgeFamily,
        title: String,
        description: String,
        threshold: Int?,
        earnedAt: String?,
        seenAt: String? = nil
    ) {
        self.id = id
        self.family = family
        self.title = title
        self.description = description
        self.threshold = threshold
        self.earnedAt = earnedAt
        self.seenAt = seenAt
    }

    init(from decoder: any Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        self.init(
            id: try container.decode(String.self, forKey: .id),
            family: try container.decode(BadgeFamily.self, forKey: .family),
            title: try container.decode(String.self, forKey: .title),
            description: try container.decode(String.self, forKey: .description),
            threshold: try container.decodeIfPresent(Int.self, forKey: .threshold),
            earnedAt: try container.decodeIfPresent(String.self, forKey: .earnedAt),
            // The contract requires this nullable key to be present, so `null` is
            // accepted while an omitted field is rejected as a malformed response.
            seenAt: try container.decode(String?.self, forKey: .seenAt)
        )
    }

    private enum CodingKeys: String, CodingKey {
        case id, family, title, description, threshold, earnedAt, seenAt
    }
}

struct BadgeSeenReceipt: Decodable, Hashable, Sendable {
    let id: String
    let seenAt: String
}

struct BadgeFamilyProgress: Decodable, Hashable, Sendable {
    let family: BadgeFamily
    let current: Int?
    let nextThreshold: Int?
    let nextBadgeId: String?
}

struct BadgesResponse: Decodable, Hashable, Sendable {
    let items: [BadgeDefinition]
    let families: [BadgeFamilyProgress]
}

enum BadgeDisplayState: Equatable, Sendable {
    case earned
    case inProgress
    case locked
}

extension BadgeDefinition {
    func withSeenAt(_ seenAt: String?) -> BadgeDefinition {
        BadgeDefinition(
            id: id,
            family: family,
            title: title,
            description: description,
            threshold: threshold,
            earnedAt: earnedAt,
            seenAt: seenAt
        )
    }

    /// Only the server's next milestone can be shown as in progress. First-event
    /// counts and duration records do not describe per-item progress.
    func displayState(familyProgress: BadgeFamilyProgress?) -> BadgeDisplayState {
        guard earnedAt == nil else { return .earned }
        guard family == .libraryMilestones || family == .readingMilestones || family == .streakMilestones,
              let familyProgress,
              familyProgress.family == family,
              let current = familyProgress.current,
              current > 0,
              familyProgress.nextBadgeId == id,
              let nextThreshold = familyProgress.nextThreshold,
              let threshold,
              threshold == nextThreshold,
              current < threshold else {
            return .locked
        }
        return .inProgress
    }
}
