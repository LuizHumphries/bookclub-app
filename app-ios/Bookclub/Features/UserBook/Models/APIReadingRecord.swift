import Foundation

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
