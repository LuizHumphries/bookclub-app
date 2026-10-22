import Foundation

struct AccountExportRequest: Decodable, Equatable {
    let id: String
    let format: String
    let status: String
    let requestedAt: String
    let nextAllowedAt: String
    let completedAt: String?
    let failureCode: String?

    var nextAllowedDate: Date? {
        Self.date(from: nextAllowedAt)
    }

    private static func date(from value: String) -> Date? {
        let fractional = ISO8601DateFormatter()
        fractional.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
        if let date = fractional.date(from: value) { return date }
        let standard = ISO8601DateFormatter()
        standard.formatOptions = [.withInternetDateTime]
        return standard.date(from: value)
    }
}

private struct AccountExportResponse: Decodable {
    let request: AccountExportRequest?
}

private struct CreateAccountExportRequest: Encodable {
    let format: String
    let clientMutationId: String
}

@MainActor
protocol AccountExportServicing {
    func getStatus() async throws -> AccountExportRequest?
    func request(format: String, mutationID: String) async throws -> AccountExportRequest?
}

@MainActor
final class AccountExportService: AccountExportServicing {
    private let client: APIClient

    init(client: APIClient) {
        self.client = client
    }

    func getStatus() async throws -> AccountExportRequest? {
        let response = try await client.get(
            path: "v1/account/data-export",
            cachePolicy: .reloadIgnoringLocalCacheData,
            response: AccountExportResponse.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else { throw APIClientError.invalidResponse }
        return response.value.request
    }

    func request(format: String, mutationID: String = UUID().uuidString) async throws -> AccountExportRequest? {
        guard ["csv", "json"].contains(format) else { throw APIClientError.invalidResponse }
        let response = try await client.post(
            path: "v1/account/data-export",
            body: CreateAccountExportRequest(format: format, clientMutationId: mutationID),
            response: AccountExportResponse.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else { throw APIClientError.invalidResponse }
        return response.value.request
    }
}
