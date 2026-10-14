import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct APIClubBooksResponse: Decodable, Sendable {
    let clubBooks: [APIClubBook]
    let policy: ClubBookPolicy?
}

struct APIClubBooksPage: Decodable, Sendable {
    let clubBooks: [APIClubBook]
    let policy: ClubBookPolicy?
    let page: Int
    let limit: Int
    let hasNextPage: Bool
}

struct ClubBookPolicy: Decodable, Sendable {
    let maxAvailableClubBooks: Int?
    let availableClubBooks: Int?

    /// Capacity is authoritative only when both values arrived together. An older
    /// server that omits either field keeps the existing server-enforced fallback;
    /// a complete policy at or above its limit removes the add entry points.
    var isAtCapacity: Bool {
        guard let maximum = maxAvailableClubBooks,
              let available = availableClubBooks else {
            return false
        }
        return available >= maximum
    }
}

/// The list endpoint's collection and capacity policy travel together. Keep the
/// policy at this boundary so a caller cannot accidentally throw away the server's
/// authoritative capacity values while projecting only the rows.
struct ClubBooksResult: Sendable {
    let clubBooks: [APIClubBook]
    let policy: ClubBookPolicy?
}
