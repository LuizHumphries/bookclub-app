import Foundation

@MainActor
protocol EntitlementFetching {
    func getCapabilities() async throws -> EntitlementCapabilities
}

@MainActor
final class EntitlementService: EntitlementFetching {
    private let client: APIClient
    init(client: APIClient) { self.client = client }

    /// getEntitlementCapabilities. Even foreground reads must bypass an older cached response.
    func getCapabilities() async throws -> EntitlementCapabilities {
        try await client.get(path: "v1/entitlements", cachePolicy: .reloadIgnoringLocalCacheData,
                             response: EntitlementCapabilities.self, authenticated: true).value
    }
}
