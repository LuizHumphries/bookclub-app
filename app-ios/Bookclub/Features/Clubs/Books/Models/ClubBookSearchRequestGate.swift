import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct ClubBookSearchRequestGate {
    enum Decision {
        case start(generation: UInt64)
        case cached([BookSearchItem])
        case inFlight
    }

    private var generation: UInt64 = 0
    private var inFlightQuery: String?
    /// Community ratings change whenever any reader rates, so a cached answer is only
    /// reusable briefly; after that the term is searched again.
    private var cache: [String: (results: [BookSearchItem], storedAt: Date)] = [:]
    private let now: @Sendable () -> Date
    private let lifetime: TimeInterval

    init(
        now: @escaping @Sendable () -> Date = { Date() },
        lifetime: TimeInterval = SearchViewModel.cachedPageLifetime
    ) {
        self.now = now
        self.lifetime = lifetime
    }

    mutating func begin(query: String) -> Decision {
        if inFlightQuery == query { return .inFlight }

        generation &+= 1
        if let cached = cache[query] {
            if now().timeIntervalSince(cached.storedAt) < lifetime {
                inFlightQuery = nil
                return .cached(cached.results)
            }
            cache[query] = nil
        }

        inFlightQuery = query
        return .start(generation: generation)
    }

    mutating func complete(
        query: String,
        generation: UInt64,
        results: [BookSearchItem]
    ) -> Bool {
        guard self.generation == generation, inFlightQuery == query else { return false }
        cache[query] = (results, now())
        inFlightQuery = nil
        return true
    }

    mutating func fail(query: String, generation: UInt64) -> Bool {
        guard self.generation == generation, inFlightQuery == query else { return false }
        inFlightQuery = nil
        return true
    }

    mutating func cancel() {
        generation &+= 1
        inFlightQuery = nil
    }
}
