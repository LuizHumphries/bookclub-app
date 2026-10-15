import Foundation

@MainActor
protocol BadgesFetching: Sendable {
    func getBadges() async throws -> BadgesResponse
    func markBadgeSeen(id: String, clientMutationID: String) async throws -> BadgeSeenReceipt
}

enum BadgesServiceError: Error, Equatable {
    case seenAcknowledgementUnavailable
    case invalidSeenReceipt
}

extension BadgesFetching {
    /// Fixtures and read-only probes can opt into only GET behavior. Production's
    /// `BadgeService` implements the contract operation below.
    func markBadgeSeen(id: String, clientMutationID: String) async throws -> BadgeSeenReceipt {
        throw BadgesServiceError.seenAcknowledgementUnavailable
    }
}

/// Transport for the contract's authenticated badge projection and its
/// server-backed presentation acknowledgement.
@MainActor
final class BadgeService: BadgesFetching {
    private let client: APIClient

    init(client: APIClient) {
        self.client = client
    }

    func getBadges() async throws -> BadgesResponse {
        try await client.get(
            path: "v1/badges",
            cachePolicy: .reloadRevalidatingCacheData,
            response: BadgesResponse.self,
            authenticated: true
        ).value
    }

    func markBadgeSeen(id: String, clientMutationID: String) async throws -> BadgeSeenReceipt {
        try await client.post(
            path: "v1/badges/\(id)/seen",
            body: BadgeSeenRequest(clientMutationId: clientMutationID),
            response: BadgeSeenReceipt.self,
            authenticated: true
        ).value
    }
}

private struct BadgeSeenRequest: Encodable {
    let clientMutationId: String
}
