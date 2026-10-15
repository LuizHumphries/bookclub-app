import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

extension ClubService {
    func listClubs() async throws -> [APIClub] {
        let responses = try await listClubItems()
        return try await hydrateClubImages(responses.map { $0.club.asAPIClub() })
    }

    func listClubItems() async throws -> [APIClubListItemResponse] {
        try await client.get(
            path: "v1/clubs",
            response: [APIClubListItemResponse].self,
            authenticated: true
        ).value
    }

    /// The list endpoint carries the bounded member/book/reader summary needed by the
    /// collection surfaces. Full memberships, ClubBooks, and readings remain a detail-only
    /// fetch, so entering a Club can reconcile its complete snapshot without making the list
    /// fan out once per Club.
    func fetchClubSummaries() async throws -> ClubSummaryFetch {
        let items = try await listClubItems()
        return ClubSummaryFetch(
            summaries: items.map { $0.asSummary() },
            snapshots: [:]
        )
    }

    /// Compatibility wrapper for callers that only need the list projection. It is
    /// intentionally cache-free: a caller that is not holding the LibraryStore
    /// generation cannot publish stale detail snapshots.
    func listClubSummaries() async throws -> [ClubSummary] {
        let result = try await fetchClubSummaries()
        return result.summaries
    }

    /// Everything one club's detail screen shows, in one concurrent fetch.
    func snapshot(of club: APIClub) async -> ClubSnapshot {
        let loadEpoch = clubBookMutationEpochs[club.id] ?? 0
        let loadGeneration = beginClubBookCollectionLoad(for: club.id)
        async let membershipRequest = memberships(clubID: club.id)
        async let booksRequest = clubBooksResult(
            clubID: club.id,
            loadGeneration: loadGeneration
        )
        async let readingsRequest = readings(clubID: club.id)

        let membershipResult = try? await membershipRequest
        let booksResult = try? await booksRequest

        return ClubSnapshot(
            club: club,
            memberships: membershipResult?.memberships ?? [],
            membershipPolicy: membershipResult?.policy,
            clubBookPolicy: booksResult?.policy,
            clubBookLoadEpoch: loadEpoch,
            clubBookLoadGeneration: loadGeneration,
            books: booksResult?.clubBooks ?? [],
            readings: (try? await readingsRequest) ?? []
        )
    }

    /// What the club list already paid for. The detail screen seeds from this and refreshes
    /// behind it, rather than opening on a skeleton over data the app is holding already.
    func snapshot(for clubID: String) -> ClubSnapshot? { snapshots[clubID] }

    /// Returns detail projections that already contain this catalogue book. Personal
    /// library mutations use this small index to reconcile only the Club screens that can
    /// be affected, while the list projection is refreshed separately.
    func loadedSnapshotIDs(matching book: APIBook) -> [String] {
        snapshots.compactMap { clubID, snapshot in
            guard !invalidatedSnapshotIDs.contains(clubID) else { return nil }
            return snapshot.books.contains(where: { clubBook in
                clubBook.book.id == book.id ||
                    (clubBook.book.source == book.source &&
                        clubBook.book.externalId?.isEmpty == false &&
                        clubBook.book.externalId == book.externalId)
            }) ? clubID : nil
        }
        .sorted()
    }

    /// Fetches one coherent Club projection for a detail surface or a mutation
    /// reconciliation. Unlike the list fan-out, any failed request is surfaced so a
    /// caller cannot mistake a partial snapshot for authoritative state.
    func fetchSnapshot(for clubID: String, force: Bool = false) async throws -> ClubSnapshot {
        if force {
            snapshotTasks[clubID]?.cancel()
            snapshotTasks.removeValue(forKey: clubID)
            snapshotTaskGenerations.removeValue(forKey: clubID)
        } else if let task = snapshotTasks[clubID] {
            return try await task.value
        }

        nextSnapshotTaskGeneration &+= 1
        let taskGeneration = nextSnapshotTaskGeneration
        let loadGeneration = beginClubBookCollectionLoad(for: clubID)
        let task = Task { @MainActor [weak self] in
            guard let self else { throw ClubServiceError.unavailable }
            return try await self.fetchSnapshotUncoalesced(
                for: clubID,
                requestedLoadGeneration: loadGeneration
            )
        }
        snapshotTasks[clubID] = task
        snapshotTaskGenerations[clubID] = taskGeneration
        do {
            let snapshot = try await task.value
            if snapshotTaskGenerations[clubID] == taskGeneration {
                snapshotTasks.removeValue(forKey: clubID)
                snapshotTaskGenerations.removeValue(forKey: clubID)
            }
            return snapshot
        } catch {
            if snapshotTaskGenerations[clubID] == taskGeneration {
                snapshotTasks.removeValue(forKey: clubID)
                snapshotTaskGenerations.removeValue(forKey: clubID)
            }
            throw error
        }
    }

    func fetchSnapshotUncoalesced(
        for clubID: String,
        requestedLoadGeneration: UInt64? = nil
    ) async throws -> ClubSnapshot {
        let loadEpoch = clubBookMutationEpochs[clubID] ?? 0
        let loadGeneration = requestedLoadGeneration ?? beginClubBookCollectionLoad(for: clubID)
        async let clubRequest = club(id: clubID)
        async let membershipRequest = memberships(clubID: clubID)
        async let booksRequest = clubBooksResult(
            clubID: clubID,
            loadGeneration: loadGeneration
        )
        async let readingsRequest = readings(clubID: clubID)

        let membershipResult = try await membershipRequest
        let booksResult = try await booksRequest
        return ClubSnapshot(
            club: try await clubRequest,
            memberships: membershipResult.memberships,
            membershipPolicy: membershipResult.policy,
            clubBookPolicy: booksResult.policy,
            clubBookLoadEpoch: loadEpoch,
            clubBookLoadGeneration: loadGeneration,
            books: booksResult.clubBooks,
            readings: try await readingsRequest
        )
    }

    /// Refreshes one cached detail projection. `force` is used after a personal mutation
    /// so a request that began before the mutation cannot be returned from the coalescing
    /// dictionary as if it were the post-mutation state.
    func refreshSnapshot(for clubID: String, force: Bool = false) async throws -> ClubSnapshot? {
        guard !invalidatedSnapshotIDs.contains(clubID) else { return nil }
        let fetched = try await fetchSnapshot(for: clubID, force: force)
        guard !invalidatedSnapshotIDs.contains(clubID) else { return nil }
        return store(fetched)
    }

    /// Publishes a list's detail cache only after `LibraryStore` has accepted the same
    /// request generation. Invalidated clubs stay absent even if an old response lands.
    func storeSnapshots(_ snapshots: [String: ClubSnapshot]) {
        for snapshot in snapshots.values {
            store(snapshot)
        }
    }

    func forgetSnapshot(for clubID: String) {
        snapshotTasks[clubID]?.cancel()
        snapshotTasks.removeValue(forKey: clubID)
        snapshotTaskGenerations.removeValue(forKey: clubID)
        snapshots[clubID] = nil
        memberOverlays = memberOverlays.filter { !$0.key.hasPrefix("\(clubID):") }
        invalidatedSnapshotIDs.insert(clubID)
        let prefix = "\(clubID):"
        clubBookOverlays = clubBookOverlays.filter { !$0.key.hasPrefix(prefix) }
        clubBookTombstones = clubBookTombstones.filter { !$0.hasPrefix(prefix) }
        clubBookOverlayEpochs = clubBookOverlayEpochs.filter { !$0.key.hasPrefix(prefix) }
        clubBookTombstoneEpochs = clubBookTombstoneEpochs.filter { !$0.key.hasPrefix(prefix) }
        clubBookMutationEpochs[clubID] = nil
        clubBookLoadGenerations[clubID] = nil
    }

    /// A successful, explicit invitation acceptance is the only operation allowed to
    /// make a removed club eligible for the cache again.
    func allowSnapshot(for clubID: String) {
        invalidatedSnapshotIDs.remove(clubID)
    }

    func club(id: String) async throws -> APIClub {
        let response = try await client.get(
            path: "v1/clubs/\(id)",
            response: APIClubSuccessResponse.self,
            authenticated: true
        )
        return try await hydrateClubImage(response.value.asAPIClub())
    }

    func memberships(clubID: String) async throws -> ClubMembershipsResult {
        let response = try await client.get(
            path: "v1/clubs/\(clubID)/memberships",
            response: APIClubMembershipsResponse.self,
            authenticated: true
        ).value

        return ClubMembershipsResult(
            memberships: response.memberships,
            policy: response.policy
        )
    }
}
