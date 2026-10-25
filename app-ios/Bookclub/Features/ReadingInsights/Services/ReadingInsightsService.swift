import Foundation

@MainActor
protocol ReadingInsightsFetching {
    func getAdvancedStats(range: ReadingInsightsRange?) async throws -> AdvancedStatsSnapshot
    func getRetrospectiva(year: Int) async throws -> RetrospectivaSnapshot
    func getUnlockedYears() async throws -> UnlockedRetrospectivaYears
}
@MainActor
final class ReadingInsightsService: ReadingInsightsFetching {
    private let client: APIClient
    init(client: APIClient) { self.client = client }
    func getAdvancedStats(range: ReadingInsightsRange?) async throws -> AdvancedStatsSnapshot {
        try await client.get(path: "v1/advanced-stats", query: range.map {
            [URLQueryItem(name: "from", value: $0.from), URLQueryItem(name: "to", value: $0.to)]
        } ?? [], cachePolicy: .reloadIgnoringLocalCacheData, response: AdvancedStatsSnapshot.self, authenticated: true).value
    }
    func getRetrospectiva(year: Int) async throws -> RetrospectivaSnapshot {
        try await client.get(path: "v1/retrospectiva", query: [URLQueryItem(name: "year", value: String(year))],
                             cachePolicy: .reloadIgnoringLocalCacheData, response: RetrospectivaSnapshot.self, authenticated: true).value
    }
    func getUnlockedYears() async throws -> UnlockedRetrospectivaYears {
        try await client.get(path: "v1/retrospectiva/years", cachePolicy: .reloadIgnoringLocalCacheData,
                             response: UnlockedRetrospectivaYears.self, authenticated: true).value
    }
}
