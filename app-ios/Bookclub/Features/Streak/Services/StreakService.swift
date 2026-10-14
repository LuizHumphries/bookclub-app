import Foundation
import Observation

@MainActor
protocol StreakFetching: Sendable {
    func getStats() async throws -> ReadingStreakStats
    func getCalendar(from: CalendarDay, to: CalendarDay) async throws -> ReadingCalendarResponse
}

@MainActor
final class StreakService: StreakFetching {
    private let client: APIClient

    init(client: APIClient) {
        self.client = client
    }

    func getStats() async throws -> ReadingStreakStats {
        try await client.get(
            path: "v1/reading-stats",
            cachePolicy: .reloadRevalidatingCacheData,
            response: ReadingStreakStats.self,
            authenticated: true
        ).value
    }

    func getCalendar(from: CalendarDay, to: CalendarDay) async throws -> ReadingCalendarResponse {
        try await client.get(
            path: "v1/reading-calendar",
            query: [
                URLQueryItem(name: "from", value: from.iso),
                URLQueryItem(name: "to", value: to.iso)
            ],
            cachePolicy: .reloadRevalidatingCacheData,
            response: ReadingCalendarResponse.self,
            authenticated: true
        ).value
    }
}
