import Foundation

struct APIPage<Item: Decodable & Sendable>: Decodable, Sendable {
    let items: [Item]
    let page: Int
    /// The server echoes the requested page size. Older list fixtures omitted it,
    /// so the client keeps this optional while still retaining the transport field.
    let limit: Int?
    let hasNextPage: Bool
}

enum APIPaginationError: Error, Equatable {
    case invalidPageLimit
    case malformedPage(expected: Int, received: Int)
    case nonProgressingPage
    case safetyLimitExceeded
}
