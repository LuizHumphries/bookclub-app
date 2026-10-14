import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit


@MainActor
final class ClubService {
    private let client: APIClient
    /// Invitation list/revoke transport lives in the contract adapter so this feature
    /// cannot accidentally drift from the pinned OpenAPI response shape. ClubService
    /// still owns capability gates, duplicate-command suppression, and snapshot state.
    let contractService: ClubContractService
    /// Keyed by club id. A list request returns snapshots to `LibraryStore`; only that
    /// store may publish them after its generation fence accepts the response.
    private var snapshots: [String: ClubSnapshot] = [:]
    /// A confirmed ClubBook response is stronger than any collection load that
    /// started before it. Keep the returned row as an overlay until a post-mutation
    /// authoritative list agrees, so an older load cannot revert archive state.
    private var clubBookOverlays: [String: APIClubBook] = [:]
    /// An accepted member action is stronger than a roster GET that may lag behind it.
    /// The row stays overlaid (`nil` = removed) until a fetched roster agrees. Keyed by
    /// "clubID:membershipID".
    private var memberOverlays: [String: APIClubMembership?] = [:]
    /// A confirmed delete tombstones the row until a newer list confirms absence.
    /// This prevents an older list response from re-inserting a deleted ClubBook.
    private var clubBookTombstones: Set<String> = []
    /// Monotonic per-club mutation epochs let a collection response identify whether
    /// it began before or after the mutation that installed an overlay/tombstone.
    private var clubBookMutationEpochs: [String: UInt64] = [:]
    /// Every collection load gets its own generation, even when two loads begin in
    /// the same mutation epoch. Only the newest started generation may publish.
    private var clubBookLoadGenerations: [String: UInt64] = [:]
    private var clubBookOverlayEpochs: [String: UInt64] = [:]
    private var clubBookTombstoneEpochs: [String: UInt64] = [:]
    /// A detail request can outlive a leave/delete mutation. Keep its result from
    /// repopulating the cache after the mutation invalidated this club. An explicit
    /// invitation acceptance calls `allowSnapshot` before publishing the rejoin.
    private var invalidatedSnapshotIDs: Set<String> = []
    /// Detail entry points can arrive from both a list tap and a deep link. One task per
    /// Club/session keeps those paths from issuing duplicate authoritative fan-outs.
    private var snapshotTasks: [String: Task<ClubSnapshot, Error>] = [:]
    /// Commands in flight, and commands that have just landed, keyed by what they do to
    /// what. See `command(_:_:)`.
    private var inFlight: Set<String> = []
    private var settled: [String: Date] = [:]
    private let hydratedClubImages = NSCache<NSString, NSString>()
    /// Invitation acceptance is the one mutation whose view can be replaced by an
    /// incoming link while a request is unresolved. Keep a service-wide gate as a
    /// second line of defence so the manual token form and the received-link sheet
    /// cannot create two accept POSTs on the same session.
    private(set) var activeAccepts = 0
    private(set) var maxConcurrentAccepts = 0
    /// A force refresh cancels the coalesced request that was already in flight, then
    /// installs a replacement. The generation check keeps the canceled request from
    /// removing the replacement when its outer await resumes later.
    private var snapshotTaskGenerations: [String: UInt64] = [:]
    private var nextSnapshotTaskGeneration: UInt64 = 0
    /// Long enough to cover a double tap and a refresh landing under the thumb, short
    /// enough that a reader who genuinely meant it twice is not told no.
    private static let commandCooldown: TimeInterval = 1.2

    init(client: APIClient) {
        self.client = client
        self.contractService = ClubContractService(client: client)
        hydratedClubImages.countLimit = 12
        hydratedClubImages.totalCostLimit = 12_000_000
    }

    /// Resolves only the API's compact Club image reference. External artwork remains
    /// an unauthenticated URL and therefore never receives the app bearer token.
    private func hydrateClubImage(_ club: APIClub) async throws -> APIClub {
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

    private func hydrateClubImages(_ clubs: [APIClub]) async throws -> [APIClub] {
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

    private func acceptCommand<Value>(_ work: () async throws -> Value) async throws -> Value {
        guard activeAccepts == 0 else { throw CancellationError() }
        activeAccepts = 1
        maxConcurrentAccepts = max(maxConcurrentAccepts, activeAccepts)
        defer { activeAccepts = 0 }
        return try await work()
    }

    func listClubs() async throws -> [APIClub] {
        let responses = try await listClubItems()
        return try await hydrateClubImages(responses.map { $0.club.asAPIClub() })
    }

    private func listClubItems() async throws -> [APIClubListItemResponse] {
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
    private func snapshot(of club: APIClub) async -> ClubSnapshot {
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

    private func fetchSnapshotUncoalesced(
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

    func clubBookLoadEpoch(for clubID: String) -> UInt64 {
        clubBookMutationEpochs[clubID] ?? 0
    }

    func clubBookLoadGeneration(for clubID: String) -> UInt64 {
        clubBookLoadGenerations[clubID] ?? 0
    }

    /// Marks the instant a ClubBook collection load begins. The caller passes this
    /// token through to the eventual snapshot so completion order cannot determine
    /// which concurrent response is published.
    @discardableResult
    func beginClubBookCollectionLoad(for clubID: String) -> UInt64 {
        let next = (clubBookLoadGenerations[clubID] ?? 0) &+ 1
        clubBookLoadGenerations[clubID] = next
        return next
    }

    private func acceptsClubBookLoad(_ snapshot: ClubSnapshot) -> Bool {
        guard let generation = snapshot.clubBookLoadGeneration,
              let latestGeneration = clubBookLoadGenerations[snapshot.club.id] else {
            return true
        }
        return generation >= latestGeneration
    }

    @discardableResult
    func store(_ snapshot: ClubSnapshot) -> ClubSnapshot {
        guard acceptsClubBookLoad(snapshot),
              !invalidatedSnapshotIDs.contains(snapshot.club.id) else {
            return snapshots[snapshot.club.id] ?? snapshot
        }

        if snapshot.club.isRestricted {
            // A fresh masking response retires any locally selected artwork. The
            // restricted projection must win over an image loaded before access changed.
            ClubImageCache.shared.remove(for: snapshot.club.id)
        }

        reconcilePostMutationCollection(snapshot)
        let reconciled = applyingMemberOverlays(to: applyingClubBookOverlays(to: snapshot))
        snapshots[snapshot.club.id] = reconciled
        return reconciled
    }

    /// Stores a list response while allowing a caller that just completed a
    /// mutation to retire the matching overlay/tombstone when the server agrees.
    /// A response that still contains the old row remains fenced by the overlay.
    @discardableResult
    func storeAuthoritative(
        _ snapshot: ClubSnapshot,
        reconciledClubBookID: String? = nil,
        deletedClubBookID: String? = nil
    ) -> ClubSnapshot {
        guard acceptsClubBookLoad(snapshot),
              !invalidatedSnapshotIDs.contains(snapshot.club.id) else {
            return snapshots[snapshot.club.id] ?? snapshot
        }

        if let reconciledClubBookID,
           snapshot.books.contains(where: { $0.id == reconciledClubBookID }) {
            let key = bookKey(snapshot.club.id, reconciledClubBookID)
            clubBookOverlays.removeValue(forKey: key)
            clubBookOverlayEpochs.removeValue(forKey: key)
        }

        if let deletedClubBookID,
           clubBookTombstones.contains(bookKey(snapshot.club.id, deletedClubBookID)),
           !snapshot.books.contains(where: { $0.id == deletedClubBookID }) {
            let key = bookKey(snapshot.club.id, deletedClubBookID)
            clubBookTombstones.remove(key)
            clubBookTombstoneEpochs.removeValue(forKey: key)
            clubBookOverlays.removeValue(forKey: key)
            clubBookOverlayEpochs.removeValue(forKey: key)
        }

        return store(snapshot)
    }

    /// Installs the exact object returned by archive/unarchive and records the
    /// overlay before any follow-up refresh begins.
    @discardableResult
    func adoptReturnedClubBook(_ returned: APIClubBook, clubID: String) -> ClubSnapshot? {
        guard returned.clubId == clubID,
              let current = snapshots[clubID],
              let replaced = current.replacingClubBook(returned, matching: returned.id) else {
            return nil
        }

        let key = bookKey(clubID, returned.id)
        clubBookTombstones.remove(key)
        clubBookTombstoneEpochs.removeValue(forKey: key)
        clubBookOverlays[key] = returned
        clubBookOverlayEpochs[key] = advanceClubBookMutationEpoch(for: clubID)
        snapshots[clubID] = replaced
        return replaced
    }

    /// Installs the exact response from a successful create command and fences older
    /// collection responses with the same overlay mechanism as archive/unarchive.
    @discardableResult
    func adoptCreatedClubBook(_ returned: APIClubBook, clubID: String) -> ClubSnapshot? {
        guard returned.clubId == clubID,
              let current = snapshots[clubID],
              let inserted = current.insertingClubBook(returned) else {
            return nil
        }

        let key = bookKey(clubID, returned.id)
        let mutationEpoch = advanceClubBookMutationEpoch(for: clubID)
        clubBookTombstones.remove(key)
        clubBookTombstoneEpochs.removeValue(forKey: key)
        clubBookOverlays[key] = returned
        clubBookOverlayEpochs[key] = mutationEpoch
        snapshots[clubID] = inserted
        return inserted
    }

    /// Installs the exact response from pending Shared Reading selection before the
    /// eventual-consistency refresh begins. A later successful GET may replace it;
    /// callers re-apply this response after that GET so the accepted selection cannot
    /// regress to the old pending state.
    @discardableResult
    func adoptReturnedClubReading(
        _ returned: APIClubReading,
        matching expected: APIClubReading,
        clubID: String
    ) -> ClubSnapshot? {
        guard let current = snapshots[clubID],
              let installed = current.installingClubReading(returned, matching: expected) else {
            return nil
        }

        snapshots[clubID] = installed
        return installed
    }

    /// Marks a ClubBook deleted only after the transport has accepted its 204.
    /// The tombstone remains until a newer collection response confirms absence.
    @discardableResult
    func adoptDeletedClubBook(clubID: String, clubBookID: String) -> ClubSnapshot? {
        let mutationEpoch = advanceClubBookMutationEpoch(for: clubID)
        let key = bookKey(clubID, clubBookID)
        guard let current = snapshots[clubID] else {
            clubBookTombstones.insert(key)
            clubBookTombstoneEpochs[key] = mutationEpoch
            return nil
        }

        clubBookOverlays.removeValue(forKey: key)
        clubBookOverlayEpochs.removeValue(forKey: key)
        clubBookTombstones.insert(key)
        clubBookTombstoneEpochs[key] = mutationEpoch
        let removed = current.removingClubBook(id: clubBookID)
        snapshots[clubID] = removed
        return removed
    }

    private func bookKey(_ clubID: String, _ clubBookID: String) -> String {
        "\(clubID):\(clubBookID)"
    }

    private func advanceClubBookMutationEpoch(for clubID: String) -> UInt64 {
        let next = (clubBookMutationEpochs[clubID] ?? 0) &+ 1
        clubBookMutationEpochs[clubID] = next
        return next
    }

    /// A request carrying an epoch from before a mutation is fenced by the
    /// overlay/tombstone. A request carrying the current epoch started after the
    /// mutation and is allowed to reconcile it, including an external opposite state.
    private func reconcilePostMutationCollection(_ snapshot: ClubSnapshot) {
        guard let requestEpoch = snapshot.clubBookLoadEpoch else { return }
        let clubID = snapshot.club.id
        let prefix = "\(clubID):"

        let overlayKeys = clubBookOverlayEpochs.keys.filter { $0.hasPrefix(prefix) }
        for key in overlayKeys {
            guard let overlayEpoch = clubBookOverlayEpochs[key],
                  overlayEpoch <= requestEpoch,
                  let bookID = key.split(separator: ":", maxSplits: 1).last,
                  snapshot.books.contains(where: { $0.id == String(bookID) }) else { continue }
            clubBookOverlays.removeValue(forKey: key)
            clubBookOverlayEpochs.removeValue(forKey: key)
        }

        let tombstoneKeys = clubBookTombstoneEpochs.keys.filter { $0.hasPrefix(prefix) }
        for key in tombstoneKeys {
            guard let tombstoneEpoch = clubBookTombstoneEpochs[key],
                  tombstoneEpoch <= requestEpoch,
                  let bookID = key.split(separator: ":", maxSplits: 1).last,
                  !snapshot.books.contains(where: { $0.id == String(bookID) }) else { continue }
            clubBookTombstones.remove(key)
            clubBookTombstoneEpochs.removeValue(forKey: key)
        }
    }

    private func applyingClubBookOverlays(to snapshot: ClubSnapshot) -> ClubSnapshot {
        var books = snapshot.books.filter {
            !clubBookTombstones.contains(bookKey(snapshot.club.id, $0.id))
        }

        for (key, overlay) in clubBookOverlays {
            let parts = key.split(separator: ":", maxSplits: 1).map(String.init)
            guard parts.first == snapshot.club.id,
                  let index = books.firstIndex(where: { $0.id == overlay.id }) else { continue }
            books[index] = overlay
        }

        return ClubSnapshot(
            club: snapshot.club,
            memberships: snapshot.memberships,
            membershipPolicy: snapshot.membershipPolicy,
            clubBookPolicy: snapshot.clubBookPolicy,
            clubBookLoadEpoch: snapshot.clubBookLoadEpoch,
            clubBookLoadGeneration: snapshot.clubBookLoadGeneration,
            books: books,
            readings: snapshot.readings
        )
    }

    /// Publishes an authoritative Club mutation without discarding the detail data that
    /// is still visible while memberships, ClubBooks, and ClubReadings refresh.
    func applyUpdatedClub(_ club: APIClub) {
        let existing = snapshots[club.id]
        store(
            ClubSnapshot(
                club: club,
                memberships: existing?.memberships ?? [],
                membershipPolicy: existing?.membershipPolicy,
                clubBookPolicy: existing?.clubBookPolicy,
                clubBookLoadEpoch: existing?.clubBookLoadEpoch,
                clubBookLoadGeneration: existing?.clubBookLoadGeneration,
                books: existing?.books ?? [],
                readings: existing?.readings ?? []
            )
        )
    }

    /// Publishes a list's detail cache only after `LibraryStore` has accepted the same
    /// request generation. Invalidated clubs stay absent even if an old response lands.
    func storeSnapshots(_ snapshots: [String: ClubSnapshot]) {
        for snapshot in snapshots.values {
            store(snapshot)
        }
    }

    /// Publishes an accepted member action to the cached Club so every screen that reads
    /// the snapshot agrees, even when the follow-up refresh fails. `nil` means removed.
    @discardableResult
    func applyMemberChange(
        clubID: String,
        membershipID: String,
        updated: APIClubMembership?
    ) -> ClubSnapshot? {
        guard let snapshot = snapshots[clubID] else { return nil }
        if let updated, !snapshot.memberships.contains(where: { $0.id == updated.id }) {
            return snapshot
        }
        memberOverlays["\(clubID):\(membershipID)"] = .some(updated)
        let next = applyingMemberOverlays(to: snapshot)
        snapshots[clubID] = next
        return next
    }

    /// Re-applies every unretired member action to a roster, retiring the ones the
    /// roster already agrees with.
    private func applyingMemberOverlays(to snapshot: ClubSnapshot) -> ClubSnapshot {
        let clubID = snapshot.club.id
        let prefix = "\(clubID):"
        var memberships = snapshot.memberships
        var policy = snapshot.membershipPolicy
        for (key, overlay) in memberOverlays where key.hasPrefix(prefix) {
            let membershipID = String(key.dropFirst(prefix.count))
            guard let index = memberships.firstIndex(where: { $0.id == membershipID }) else {
                memberOverlays.removeValue(forKey: key)
                continue
            }
            if let overlay {
                if memberships[index].role == overlay.role, memberships[index].state == overlay.state {
                    memberOverlays.removeValue(forKey: key)
                } else {
                    memberships[index] = overlay
                }
            } else {
                memberships.remove(at: index)
                if let current = policy, let total = current.totalMemberships {
                    policy = ClubMembershipPolicy(
                        maxMembershipsPerClub: current.maxMembershipsPerClub,
                        totalMemberships: max(0, total - 1)
                    )
                }
            }
        }
        return ClubSnapshot(
            club: snapshot.club,
            memberships: memberships,
            membershipPolicy: policy,
            clubBookPolicy: snapshot.clubBookPolicy,
            clubBookLoadEpoch: snapshot.clubBookLoadEpoch,
            clubBookLoadGeneration: snapshot.clubBookLoadGeneration,
            books: snapshot.books,
            readings: snapshot.readings
        )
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

    /// Lifecycle mutations retain their caller-owned id all the way to the contract
    /// adapter. Close and reopen deliberately use separate command keys so a stale
    /// close cannot suppress a later, explicit reopen intent.
    func closeClub(id: String, mutationID: String) async throws -> APIClub {
        try await command("closeClub:\(id)") {
            try await self.hydrateClubImage(
                self.contractService.closeClub(
                    clubID: id,
                    clientMutationId: mutationID
                )
            )
        }
    }

    func reopenClub(id: String, mutationID: String) async throws -> APIClub {
        try await command("reopenClub:\(id)") {
            try await self.hydrateClubImage(
                self.contractService.reopenClub(
                    clubID: id,
                    clientMutationId: mutationID
                )
            )
        }
    }

    /// Label-compatible aliases for callers that use the transport vocabulary. The
    /// public lifecycle seam remains `id`/`mutationID`, while older feature seams can
    /// migrate without generating a second mutation key or UUID.
    func closeClub(clubID: String, clientMutationId: String) async throws -> APIClub {
        try await closeClub(id: clubID, mutationID: clientMutationId)
    }

    func reopenClub(clubID: String, clientMutationId: String) async throws -> APIClub {
        try await reopenClub(id: clubID, mutationID: clientMutationId)
    }

    /// Permanent departure is keyed only by Club ID. The caller owns the mutation ID
    /// so a connectivity retry can replay the exact same intent; `command` suppresses
    /// duplicate taps while the request is active without manufacturing a replacement
    /// UUID.
    func leaveClub(id: String, mutationID: String) async throws {
        try await command("leaveClub:\(id)") {
            try await self.contractService.leaveClub(
                clubID: id,
                clientMutationId: mutationID
            )
        }
    }

    /// Operation-ID-shaped spelling retained for transport-facing callers.
    func leaveClub(clubID: String, clientMutationId: String) async throws {
        try await leaveClub(id: clubID, mutationID: clientMutationId)
    }

    /// Ownership preview is read-only evidence at one point in time. It must not
    /// share the mutation cooldown: selecting a different candidate needs an
    /// independent request even when another preview just completed.
    func previewOwnershipTransfer(
        clubID: String,
        candidateMembershipID: String
    ) async throws -> OwnershipTransferPreview {
        try await contractService.previewOwnershipTransfer(
            clubID: clubID,
            candidateMembershipID: candidateMembershipID
        )
    }

    /// The caller owns the mutation ID so an ambiguous connectivity retry can
    /// replay the same intent. Duplicate suppression is scoped to Club/candidate,
    /// while a different candidate remains a distinct command.
    func transferOwnership(
        clubID: String,
        candidateMembershipID: String,
        mutationID: String
    ) async throws -> OwnershipTransferResult {
        try await command("ownershipTransfer:\(clubID):\(candidateMembershipID)") {
            try await self.contractService.transferOwnership(
                clubID: clubID,
                candidateMembershipID: candidateMembershipID,
                mutationID: mutationID
            )
        }
    }

    /// Operation-ID aliases for feature callers that still use the contract's
    /// `previewClubOwnershipTransfer` / `transferClubOwnership` naming.
    func previewClubOwnershipTransfer(
        clubID: String,
        candidateMembershipID: String
    ) async throws -> OwnershipTransferPreview {
        try await previewOwnershipTransfer(
            clubID: clubID,
            candidateMembershipID: candidateMembershipID
        )
    }

    func transferClubOwnership(
        clubID: String,
        candidateMembershipID: String,
        clientMutationId: String
    ) async throws -> OwnershipTransferResult {
        try await transferOwnership(
            clubID: clubID,
            candidateMembershipID: candidateMembershipID,
            mutationID: clientMutationId
        )
    }

    func createClub(name: String, description: String?, image: String? = nil, readingMode: ClubReadingMode = .freeChoice, sharedReadingDurationDays: Int? = nil, lateJoinPolicy: ClubLateJoinPolicy? = nil, allowsReadingImport: Bool? = nil) async throws -> APIClub {
        try await command("createClub:\(name)") {
            let response = try await client.post(
                path: "v1/clubs",
                body: ClubMutationRequest(
                    name: name,
                    description: description,
                    image: image,
                    clientMutationId: UUID().uuidString,
                    readingMode: readingMode.rawValue,
                    sharedReadingDurationDays: sharedReadingDurationDays,
                    lateJoinPolicy: lateJoinPolicy?.rawValue,
                    allowsReadingImport: allowsReadingImport
                ),
                response: APICreateClubResponse.self,
                authenticated: true
            )
            return try await self.hydrateClubImage(response.value.asAPIClub())
        }
    }

    func updateClub(
        id: String,
        name: String? = nil,
        description: String?? = nil,
        image: String?? = nil,
        allowsReadingImport: Bool? = nil,
        readingMode: ClubReadingMode? = nil,
        sharedReadingDurationDays: Int? = nil,
        lateJoinPolicy: ClubLateJoinPolicy? = nil
    ) async throws -> APIClub {
        try await command("updateClub:\(id)") {
            let updated = try await client.patch(
                path: "v1/clubs/\(id)",
                body: ClubUpdateRequest(
                    name: name,
                    description: description,
                    image: image,
                    allowsReadingImport: allowsReadingImport,
                    clientMutationId: UUID().uuidString,
                    readingMode: readingMode,
                    sharedReadingDurationDays: sharedReadingDurationDays,
                    lateJoinPolicy: lateJoinPolicy
                ),
                response: APIClubSuccessResponse.self,
                authenticated: true
            ).value.asAPIClub()
            return try await self.hydrateClubImage(updated)
        }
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

    func clubBooksResult(
        clubID: String,
        loadGeneration: UInt64? = nil
    ) async throws -> ClubBooksResult {
        if loadGeneration == nil {
            _ = beginClubBookCollectionLoad(for: clubID)
        }
        var page = 1
        var clubBooks: [APIClubBook] = []
        var policy: ClubBookPolicy?
        while true {
            let response = try await client.get(
                path: "v1/clubs/\(clubID)/club-books",
                query: [
                    URLQueryItem(name: "page", value: String(page)),
                    URLQueryItem(name: "limit", value: "100")
                ],
                response: APIClubBooksPage.self,
                authenticated: true
            ).value
            clubBooks.append(contentsOf: response.clubBooks)
            if let responsePolicy = response.policy {
                policy = responsePolicy
            }
            guard response.hasNextPage else { break }
            page += 1
        }

        return ClubBooksResult(
            clubBooks: clubBooks,
            policy: policy
        )
    }

    /// Compatibility projection for existing callers that only render rows.
    func books(clubID: String) async throws -> [APIClubBook] {
        let result = try await clubBooksResult(clubID: clubID)
        return result.clubBooks
    }

    /// Operation-shaped compatibility alias for callers that only render rows.
    func listClubBooks(clubID: String) async throws -> [APIClubBook] {
        try await books(clubID: clubID)
    }

    /// What the Club said about one of its books.
    ///
    /// Ratings and progress come from `listClubBookShared`; the current contract keeps
    /// public note text on its own paginated `listClubBookAnnotations` operation. Join
    /// the two projections here so the view remains independent of transport details.
    func shared(clubID: String, clubBookID: String) async throws -> [APIClubBookShared] {
        let shared = try await client.get(
            path: "v1/clubs/\(clubID)/club-books/\(clubBookID)/shared",
            response: [APIClubBookShared].self,
            authenticated: true
        ).value

        let annotations = try await listClubBookAnnotations(
            clubID: clubID,
            clubBookID: clubBookID
        )
        let sharedMemberships = Set(shared.map(\.membershipId))
        let annotationsByMembership = Dictionary(grouping: annotations) { $0.membershipId }

        var merged = shared.map { member in
            // The annotations endpoint may carry a fresher restriction projection than
            // the shared metadata response. Once the server masks a profile, discard
            // the identity that may still be present in the other response.
            let memberAnnotations = annotationsByMembership[member.membershipId] ?? []
            let profile = memberAnnotations.first(where: { $0.profileRestricted })?.user
                ?? memberAnnotations.first?.user
            let notesRestricted = member.notesRestricted
                || memberAnnotations.contains(where: { $0.notesRestricted })
            let notes = memberAnnotations
                .filter { !$0.notesRestricted }
                .compactMap(\.text)

            return APIClubBookShared(
                membershipId: member.membershipId,
                user: profile ?? member.user,
                rating: member.rating,
                notes: notes,
                trackedPages: member.trackedPages,
                notesRestricted: notesRestricted,
                annotations: memberAnnotations
            )
        }

        // An annotation author can be absent from the shared metadata projection
        // (for example, a restricted member with no active reading). Keep that public
        // note visible with the identity carried by the annotation, while leaving
        // rating/progress unknown instead of manufacturing values.
        var unknownMembershipOrder: [String] = []
        for annotation in annotations where !sharedMemberships.contains(annotation.membershipId)
            && !unknownMembershipOrder.contains(annotation.membershipId) {
            unknownMembershipOrder.append(annotation.membershipId)
        }
        for membershipID in unknownMembershipOrder {
            guard let memberAnnotations = annotationsByMembership[membershipID] else { continue }
            guard let first = memberAnnotations.first else { continue }
            let notes = memberAnnotations
                .filter { !$0.notesRestricted }
                .compactMap(\.text)
            merged.append(APIClubBookShared(
                membershipId: membershipID,
                user: memberAnnotations.first(where: { $0.profileRestricted })?.user ?? first.user,
                rating: nil,
                notes: notes,
                trackedPages: nil,
                notesRestricted: memberAnnotations.contains(where: { $0.notesRestricted }),
                annotations: memberAnnotations
            ))
        }

        return merged
    }

    /// Public note annotations for one ClubBook. Follow every page because the vault
    /// renders the complete server order and the endpoint defaults to only twenty rows.
    func listClubBookAnnotations(
        clubID: String,
        clubBookID: String,
        pageLimit: Int = 1_000
    ) async throws -> [APIClubBookAnnotation] {
        guard pageLimit > 0 else { throw APIPaginationError.invalidPageLimit }
        let maximumPages = min(pageLimit, 1_000)
        var page = 1
        var collected: [APIClubBookAnnotation] = []

        while page <= maximumPages {
            let response = try await client.get(
                path: "v1/clubs/\(clubID)/club-books/\(clubBookID)/annotations",
                query: [
                    URLQueryItem(name: "page", value: String(page)),
                    URLQueryItem(name: "limit", value: "100")
                ],
                response: APIClubBookAnnotationsPage.self,
                authenticated: true
            ).value

            guard response.page == page else {
                throw ClubServiceError.malformedAnnotationsPage(
                    expected: page,
                    received: response.page
                )
            }
            let identities = response.items.map(\.annotationId)
            guard identities.allSatisfy({ !$0.isEmpty }),
                  Set(identities).count == identities.count,
                  collected.allSatisfy({ !identities.contains($0.annotationId) }) else {
                throw APIPaginationError.nonProgressingPage
            }
            collected.append(contentsOf: response.items)
            guard response.hasNextPage else { break }
            guard !response.items.isEmpty else {
                throw ClubServiceError.nonProgressingAnnotationsPage
            }
            guard page < maximumPages else {
                throw ClubServiceError.annotationPaginationLimitExceeded
            }
            page += 1
        }

        return collected
    }

    // MARK: PageReaction

    /// Club reactions use the same complete, bounded pagination contract as personal
    /// reactions. The route returns public projections; restricted content stays nil and
    /// is never reconstructed from the legacy annotation endpoint.
    func listClubBookReactions(
        clubID: String,
        clubBookID: String,
        pageLimit: Int = 1_000
    ) async throws -> [APIPageReaction] {
        guard pageLimit > 0 else { throw APIPaginationError.invalidPageLimit }
        let maximumPages = min(pageLimit, 1_000)
        var page = 1
        var collected: [APIPageReaction] = []
        var seenIDs = Set<String>()
        while page <= maximumPages {
            let pageResponse = try await client.get(
                path: "v1/clubs/\(clubID)/club-books/\(clubBookID)/reactions",
                query: [
                    URLQueryItem(name: "page", value: String(page)),
                    URLQueryItem(name: "limit", value: "100")
                ],
                response: APIPage<APIPageReaction>.self,
                authenticated: true
            )
            guard pageResponse.response.statusCode == 200 else {
                throw APIClientError.invalidResponse
            }
            let response = pageResponse.value
            guard response.page == page else {
                throw APIPaginationError.malformedPage(expected: page, received: response.page)
            }
            let ids = response.items.map(\.reactionId)
            guard ids.allSatisfy({ !$0.isEmpty }),
                  Set(ids).count == ids.count,
                  ids.allSatisfy({ seenIDs.insert($0).inserted }) else {
                throw APIPaginationError.nonProgressingPage
            }
            collected.append(contentsOf: response.items)
            guard response.hasNextPage else { break }
            guard !response.items.isEmpty else { throw APIPaginationError.nonProgressingPage }
            guard page < maximumPages else { throw APIPaginationError.safetyLimitExceeded }
            page += 1
        }
        return collected
    }

    func createClubBookPageReaction(
        clubID: String,
        clubBookID: String,
        page: Int,
        pageEnd: Int? = nil,
        content: PageReactionContent,
        visibility: PageReactionVisibility = .club,
        clubBookIDs: [String] = [],
        mutationID: String
    ) async throws -> APIPageReaction {
        guard page > 0, pageEnd.map({ $0 >= page && $0 > 0 }) ?? true else {
            throw UserBookAnnotationServiceError.invalidContent
        }
        let targets = visibility == .club && clubBookIDs.isEmpty ? [clubBookID] : clubBookIDs
        try validatePageReactionInput(
            page: page,
            pageEnd: pageEnd,
            content: content,
            visibility: visibility,
            clubBookIDs: targets
        )
        let response = try await client.post(
            path: "v1/clubs/\(clubID)/club-books/\(clubBookID)/pages/\(page)/reactions",
            body: CreatePageReactionRequest(
                content: content,
                bookPageEnd: pageEnd,
                visibility: visibility,
                clubBookIds: targets,
                clientMutationId: mutationID
            ),
            response: APIPageReaction.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 || response.response.statusCode == 201 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    func listClubBookPageReactions(
        clubID: String,
        clubBookID: String,
        page: Int,
        pageLimit: Int = 100
    ) async throws -> [APIPageReaction] {
        guard page > 0 else { throw UserBookAnnotationServiceError.invalidContent }
        guard pageLimit > 0 else { throw APIPaginationError.invalidPageLimit }
        let maximumPages = min(pageLimit, 1_000)
        var requestPage = 1
        var collected: [APIPageReaction] = []
        while requestPage <= maximumPages {
            let pageResponse = try await client.get(
                path: "v1/clubs/\(clubID)/club-books/\(clubBookID)/pages/\(page)/reactions",
                query: [
                    URLQueryItem(name: "page", value: String(requestPage)),
                    URLQueryItem(name: "limit", value: "100")
                ],
                response: APIPage<APIPageReaction>.self,
                authenticated: true
            )
            guard pageResponse.response.statusCode == 200 else {
                throw APIClientError.invalidResponse
            }
            let response = pageResponse.value
            guard response.page == requestPage else {
                throw APIPaginationError.malformedPage(expected: requestPage, received: response.page)
            }
            let ids = response.items.map(\.reactionId)
            guard ids.allSatisfy({ !$0.isEmpty }),
                  Set(ids).count == ids.count,
                  collected.allSatisfy({ !ids.contains($0.reactionId) }) else {
                throw APIPaginationError.nonProgressingPage
            }
            collected.append(contentsOf: response.items)
            guard response.hasNextPage else { break }
            guard !response.items.isEmpty else { throw APIPaginationError.nonProgressingPage }
            guard requestPage < maximumPages else { throw APIPaginationError.safetyLimitExceeded }
            requestPage += 1
        }
        return collected
    }

    func updateClubBookPageReaction(
        clubID: String,
        clubBookID: String,
        page: Int,
        reactionID: String,
        content: PageReactionContent? = nil,
        visibility: PageReactionVisibility? = nil,
        clubBookIDs: [String]? = nil,
        mutationID: String
    ) async throws -> APIPageReaction {
        guard page > 0 else { throw UserBookAnnotationServiceError.invalidContent }
        guard content != nil || visibility != nil || clubBookIDs != nil else {
            throw UserBookAnnotationServiceError.invalidContent
        }
        try validatePageReactionPatch(
            content: content,
            visibility: visibility,
            clubBookIDs: clubBookIDs
        )
        let response = try await client.patch(
            path: "v1/clubs/\(clubID)/club-books/\(clubBookID)/pages/\(page)/reactions/\(reactionID)",
            body: UpdatePageReactionRequest(
                content: content,
                visibility: visibility,
                clubBookIds: clubBookIDs,
                clientMutationId: mutationID
            ),
            response: APIPageReaction.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else { throw APIClientError.invalidResponse }
        return response.value
    }

    func deleteClubBookPageReaction(
        clubID: String,
        clubBookID: String,
        page: Int,
        reactionID: String,
        mutationID: String
    ) async throws {
        guard page > 0 else { throw UserBookAnnotationServiceError.invalidContent }
        let response = try await client.delete(
            path: "v1/clubs/\(clubID)/club-books/\(clubBookID)/pages/\(page)/reactions/\(reactionID)",
            body: PageReactionDeleteRequest(clientMutationId: mutationID),
            authenticated: true
        )
        guard response.statusCode == 204 else { throw APIClientError.invalidResponse }
    }

    func getClubBookPageReactionMedia(
        clubID: String,
        clubBookID: String,
        page: Int,
        reactionID: String
    ) async throws -> APIResponse<Data> {
        guard page > 0 else { throw UserBookAnnotationServiceError.invalidContent }
        return try await client.getData(
            path: "v1/clubs/\(clubID)/club-books/\(clubBookID)/pages/\(page)/reactions/\(reactionID)/media",
            authenticated: true
        )
    }

    func createClubBook(clubID: String, externalID: String) async throws -> APIClubBook {
        try await command("createClubBook:\(clubID):\(externalID)") {
            try await client.post(
                path: "v1/clubs/\(clubID)/club-books",
                body: ClubBookMutationRequest(
                    externalId: externalID,
                    clientMutationId: UUID().uuidString
                ),
                response: APIClubBook.self,
                authenticated: true
            ).value
        }
    }

    func createInvitation(
        clubID: String,
        clientMutationID: String? = nil
    ) async throws -> APIIssuedClubInvitation {
        let mutationID = clientMutationID ?? UUID().uuidString
        return try await command("createInvitation:\(clubID):\(mutationID)") {
            let response = try await client.post(
                path: "v1/clubs/\(clubID)/invitations",
                body: ClubInvitationRequest(clientMutationId: mutationID),
                response: APIIssuedClubInvitation.self,
                authenticated: true
            )
            guard response.response.statusCode == 200 || response.response.statusCode == 201 else {
                throw APIClientError.invalidResponse
            }
            return response.value
        }
    }

    func listInvitations(clubID: String) async throws -> [APIClubInvitation] {
        try await contractService.listClubInvitations(clubID: clubID)
    }

    /// One user intent owns one mutation ID. The command key is deliberately scoped to
    /// both club and invitation, so two different clubs can revoke independently while
    /// a second tap for the same row is suppressed until the first command settles.
    func revokeInvitation(
        clubID: String,
        invitationID: String,
        clientMutationID: String
    ) async throws -> APIClubInvitation {
        try await command("revokeInvitation:\(clubID):\(invitationID)") {
            try await self.contractService.revokeClubInvitation(
                clubID: clubID,
                invitationID: invitationID,
                clientMutationId: clientMutationID
            )
        }
    }

    func acceptInvitation(
        token: String,
        clientMutationID: String? = nil
    ) async throws -> APIClub {
        let token = token.trimmingCharacters(in: .whitespacesAndNewlines)
        guard InvitationTokenPolicy.isValid(token) else {
            throw ClubServiceError.emptyInvitationToken
        }

        let mutationID = clientMutationID ?? UUID().uuidString
        return try await acceptCommand {
            try await command("acceptInvitation:\(mutationID)") {
                let response = try await client.post(
                    path: "v1/club-invitations/\(token)/accept",
                    body: ClubCommandRequest(clientMutationId: mutationID),
                    response: APIClubSuccessResponse.self,
                    authenticated: true
                )
                guard response.response.statusCode == 200 || response.response.statusCode == 201 else {
                    throw APIClientError.invalidResponse
                }
                return try await self.hydrateClubImage(response.value.asAPIClub())
            }
        }
    }

    func readings(clubID: String) async throws -> [APIClubReading] {
        try await client.get(
            path: "v1/clubs/\(clubID)/readings",
            response: APIClubReadingsResponse.self,
            authenticated: true
        ).value.readings
    }

    /// Withdraws only the Club context. The caller owns the mutation ID so a
    /// connectivity retry repeats the same intent. The command gate is scoped to
    /// Club + reading, allowing unrelated Clubs/readings to proceed independently.
    /// The cached target supplies the expected membership and ClubBook identities;
    /// all three identities are checked before a response can reach a caller.
    func withdrawReading(
        clubID: String,
        readingID: String,
        mutationID: String
    ) async throws -> APIClubReading {
        try await command("withdrawClubReading:\(clubID):\(readingID)") {
            guard let snapshot = self.snapshots[clubID],
                  snapshot.club.id == clubID,
                  let expected = snapshot.readings.first(where: { $0.id == readingID }),
                  snapshot.viewerActiveReading(for: expected.clubBookId)?.id == readingID else {
                throw ClubServiceError.withdrawalTargetUnavailable
            }

            let returned = try await self.contractService.withdrawClubReading(
                clubID: clubID,
                readingID: readingID,
                clientMutationId: mutationID
            )

            guard returned.id == expected.id,
                  returned.clubMembershipId == expected.clubMembershipId,
                  returned.clubBookId == expected.clubBookId else {
                throw ClubServiceError.withdrawalResponseMismatch
            }
            return returned
        }
    }

    func deleteClub(id: String) async throws {
        try await command("deleteClub:\(id)") {
            _ = try await client.delete(
                path: "v1/clubs/\(id)",
                body: ClubCommandRequest(clientMutationId: UUID().uuidString),
                authenticated: true
            )
        }
    }

    func promoteMembership(clubID: String, membershipID: String) async throws -> APIClubMembership {
        try await changeMembership(
            clubID: clubID,
            membershipID: membershipID,
            action: .promote
        )
    }

    func demoteMembership(clubID: String, membershipID: String) async throws -> APIClubMembership {
        try await changeMembership(
            clubID: clubID,
            membershipID: membershipID,
            action: .demote
        )
    }

    /// Blocking keeps the seat. The server withdraws the member's open club readings and
    /// closes any invite they sent, then hands back the same membership with `state`
    /// flipped — which is why this returns a row and `removeMembership` does not.
    func blockMembership(clubID: String, membershipID: String) async throws -> APIClubMembership {
        try await changeMembership(
            clubID: clubID,
            membershipID: membershipID,
            action: .block
        )
    }

    func unblockMembership(clubID: String, membershipID: String) async throws -> APIClubMembership {
        try await changeMembership(
            clubID: clubID,
            membershipID: membershipID,
            action: .unblock
        )
    }

    func removeMembership(clubID: String, membershipID: String) async throws {
        try await command("membership:remove:\(clubID):\(membershipID)") {
            _ = try await client.post(
                path: "v1/clubs/\(clubID)/memberships/\(membershipID)/remove",
                body: ClubCommandRequest(clientMutationId: UUID().uuidString),
                authenticated: true
            )
        }
    }

    private func changeMembership(
        clubID: String,
        membershipID: String,
        action: MembershipAction
    ) async throws -> APIClubMembership {
        try await command("membership:\(action.rawValue):\(clubID):\(membershipID)") {
            try await client.post(
                path: "v1/clubs/\(clubID)/memberships/\(membershipID)/\(action.rawValue)",
                body: ClubCommandRequest(clientMutationId: UUID().uuidString),
                response: APIClubMembership.self,
                authenticated: true
            ).value
        }
    }

    func createClubReading(
        clubID: String,
        clubBookID: String,
        selection: ClubReadingSelection,
        readingRecordID: String? = nil
    ) async throws -> APIClubReading {
        try await command("createClubReading:\(clubID):\(clubBookID)") {
            try await client.post(
                path: "v1/clubs/\(clubID)/readings",
                body: ClubReadingRequest(
                    selection: selection.rawValue,
                    clubBookId: clubBookID,
                    readingRecordId: readingRecordID,
                    clientMutationId: UUID().uuidString
                ),
                response: APIClubReading.self,
                authenticated: true
            ).value
        }
    }
}

enum ClubReadingSelection: String, Hashable, Sendable {
    case startNew = "start_new"
    case importExisting = "import_existing"
}

struct ClubReadingRequest: Encodable {
    let selection: String
    let clubBookId: String
    let readingRecordId: String?
    let clientMutationId: String

    private enum CodingKeys: String, CodingKey {
        case selection, clubBookId, readingRecordId, clientMutationId
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encode(selection, forKey: .selection)
        try container.encode(clubBookId, forKey: .clubBookId)
        try container.encodeIfPresent(readingRecordId, forKey: .readingRecordId)
        try container.encode(clientMutationId, forKey: .clientMutationId)
    }
}

// MARK: - Club list
