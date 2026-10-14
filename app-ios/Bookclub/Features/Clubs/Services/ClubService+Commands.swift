import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

extension ClubService {
    /// Resolves only the API's compact Club image reference. External artwork remains
    /// an unauthenticated URL and therefore never receives the app bearer token.
    func hydrateClubImage(_ club: APIClub) async throws -> APIClub {
        guard !club.isRestricted,
              let reference = club.image,
              let components = URLComponents(string: reference),
              components.path == "/v1/clubs/\(club.id)/image" else {
            return club
        }

        let cacheKey = reference as NSString
        if let cached = hydratedClubImages.object(forKey: cacheKey) {
            return club.replacingImage(cached as String)
        }

        do {
            let revision = URLComponents(string: reference)?.queryItems?.first {
                $0.name == "v"
            }?.value
            let image = try await contractService.clubImage(
                clubID: club.id,
                revision: revision
            ).image
            hydratedClubImages.setObject(
                image as NSString,
                forKey: cacheKey,
                cost: image.utf8.count
            )
            return club.replacingImage(image)
        } catch {
            // The Club projection remains authoritative if optional artwork is down.
            // Its managed reference cannot become an unauthenticated URL, so the view
            // falls back to initials and a later normal reload can try again.
            return club
        }
    }

    func hydrateClubImages(_ clubs: [APIClub]) async throws -> [APIClub] {
        var hydrated: [APIClub] = []
        for start in stride(from: 0, to: clubs.count, by: 2) {
            let end = min(start + 2, clubs.count)
            let chunk = Array(clubs[start..<end].enumerated())
            let values = try await withThrowingTaskGroup(of: (Int, APIClub).self) { group in
                for (offset, club) in chunk {
                    group.addTask { (offset, try await self.hydrateClubImage(club)) }
                }
                var results: [(Int, APIClub)] = []
                for try await result in group { results.append(result) }
                return results.sorted { $0.0 < $1.0 }.map(\.1)
            }
            hydrated.append(contentsOf: values)
        }
        return hydrated
    }

    /// Every mutation runs through here.
    ///
    /// Nothing debounced these: "Promote to admin" had no in-flight guard at all, so two
    /// taps were two POSTs, and a reader taps again when a button has not visibly moved
    /// yet. A key already in flight — or one that landed a moment ago — is dropped
    /// instead of sent.
    ///
    /// Dropped throws `CancellationError`, which every club call site already swallows in
    /// silence. That is deliberate: a repeat the app chose not to send is not a failure
    /// and must not raise a notice, and it must not fire a success toast either.
    func command<Value>(
        _ key: String,
        _ work: () async throws -> Value
    ) async throws -> Value {
        guard !inFlight.contains(key) else { throw CancellationError() }
        if let landed = settled[key], Date().timeIntervalSince(landed) < Self.commandCooldown {
            throw CancellationError()
        }

        inFlight.insert(key)
        defer {
            inFlight.remove(key)
            let now = Date()
            // A cooldown, not a history: anything past it is dropped on the way through.
            settled = settled.filter { now.timeIntervalSince($0.value) < Self.commandCooldown }
        }

        let value = try await work()
        settled[key] = Date()
        return value
    }

    func acceptCommand<Value>(_ work: () async throws -> Value) async throws -> Value {
        guard activeAccepts == 0 else { throw CancellationError() }
        activeAccepts = 1
        maxConcurrentAccepts = max(maxConcurrentAccepts, activeAccepts)
        defer { activeAccepts = 0 }
        return try await work()
    }
}
