import Foundation

@MainActor
protocol ReadingGoalFetching: Sendable {
    func getGoal(year: Int, page: Int) async throws -> ReadingGoalSnapshot
    func putGoal(year: Int, targetBooks: Int, selectedBookIds: [String]?) async throws -> ReadingGoalSnapshot
}

@MainActor
final class ReadingGoalService: ReadingGoalFetching {
    private let client: APIClient

    init(client: APIClient) {
        self.client = client
    }

    func getGoal(year: Int, page: Int = 1) async throws -> ReadingGoalSnapshot {
        try await client.get(
            path: "v1/reading-goals/\(year)",
            query: page > 1 ? [URLQueryItem(name: "page", value: String(page))] : [],
            cachePolicy: .reloadRevalidatingCacheData,
            response: ReadingGoalSnapshot.self,
            authenticated: true
        ).value
    }

    func putGoal(year: Int, targetBooks: Int, selectedBookIds: [String]?) async throws -> ReadingGoalSnapshot {
        try await client.put(
            path: "v1/reading-goals/\(year)",
            body: PutReadingGoalRequest(targetBooks: selectedBookIds == nil ? targetBooks : nil, selectedBookIds: selectedBookIds),
            response: ReadingGoalSnapshot.self,
            authenticated: true
        ).value
    }
}
