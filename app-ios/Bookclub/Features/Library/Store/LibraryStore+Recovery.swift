import Foundation

extension LibraryStore {
    /// Reissues only the personal collection after a mutation interrupted the first
    /// full load. Clubs were already reconciled by the caller, so fetching their list a
    /// second time here would add latency and could replace a stronger Club response with
    /// an eventually consistent one. The new generation fences any older collection load.
    private func recoverInitialPersonalCollectionIfNeeded() async {
        guard initialLoadRecoveryPending,
              !hasLoaded,
              let service,
              !Task.isCancelled else {
            return
        }

        initialLoadRecoveryPending = false
        let generation = beginReload()
        isLoading = true
        defer {
            if generation == reloadGeneration {
                isLoading = false
            }
        }

        async let userBooks = service.listUserBooks()
        async let records = service.listReadingRecords()

        var loadedUserBooks: [APIUserBook]?
        var loadedRecords: [APIReadingRecord]?
        var didFail = false
        var wasCancelled = false

        do {
            loadedUserBooks = try await userBooks
        } catch is CancellationError {
            wasCancelled = true
        } catch {
            didFail = true
        }

        do {
            loadedRecords = try await records
        } catch is CancellationError {
            wasCancelled = true
        } catch {
            didFail = true
        }

        guard !wasCancelled, generation == reloadGeneration else { return }

        if let loadedUserBooks, let loadedRecords {
            let summaries = loadedUserBooks.map { summary in
                var merged = summary
                if merged.annotations == nil,
                   let current = book(id: summary.id)?.userBook {
                    merged.notes = current.notes
                    merged.annotations = current.annotations
                }
                return merged
            }
            books = Self.join(userBooks: summaries, records: loadedRecords)
        }
        loadFailed = didFail
        hasLoaded = hasLoaded || !didFail
    }

    /// Personal mutations are accepted before this reconciliation starts. Refresh the
    /// list projection for Home/Clubs and force a new detail request for every loaded Club
    /// snapshot containing the same catalogue book. Reconciliation failures stay separate
    /// from the mutation result: the confirmed personal response remains visible and the
    /// previous valid Club snapshot remains in the service cache.
    func refreshClubProjectionsAfterLibraryMutation(
        for book: APIBook,
        generation: UInt64
    ) async {
        guard let clubService else {
            guard !Task.isCancelled else { return }
            publishClubDataRefresh(
                clubIDs: [],
                failedClubIDs: [],
                generation: nil
            )
            await recoverInitialPersonalCollectionIfNeeded()
            return
        }

        let accountID = activeAccountID
        guard !Task.isCancelled else { return }

        // Capture the affected set before any request can replace or invalidate a cached
        // snapshot. Uncached Clubs still receive the list summary refresh below.
        let loadedSnapshotIDs = clubService.loadedSnapshotIDs(matching: book)
        let clubRefreshGeneration = beginClubDataRefresh(for: loadedSnapshotIDs)
        var refreshedSnapshots: [String: ClubSnapshot] = [:]
        var failedSnapshotIDs = Set<String>()

        // Start the list request with the cached detail requests. A failed Club should not
        // prevent the other cached Clubs, or the list summary, from reconciling, and a slow
        // Club must not add its latency to every other Club in the affected set.
        async let loadedListResult: ClubListRefreshResult = {
            guard !Task.isCancelled else {
                return .cancelled
            }
            do {
                return .success(try await clubService.fetchClubSummaries())
            } catch is CancellationError {
                return .cancelled
            } catch {
                return .failed
            }
        }()

        let detailResults = await withTaskGroup(of: ClubDetailRefreshResult.self) { group in
            for clubID in loadedSnapshotIDs {
                group.addTask {
                    await self.refreshClubSnapshot(
                        for: clubID,
                        accountID: accountID,
                        using: clubService
                    )
                }
            }

            var results: [ClubDetailRefreshResult] = []
            for await result in group {
                results.append(result)
            }
            return results
        }

        let loadedList = await loadedListResult
        guard accountID == activeAccountID, !Task.isCancelled else {
            return
        }

        if case .cancelled = loadedList {
            // Do not turn cancellation of the list request into a partial success. The
            // accepted personal response is already installed locally; the next explicit
            // refresh can retry the Club projection in the current session.
            await recoverInitialPersonalCollectionIfNeeded()
            return
        }

        if detailResults.contains(where: {
            if case .cancelled = $0 { return true }
            return false
        }) {
            // Cancellation is a session or task boundary, not a failed GET. Stop here so
            // a canceled request from the previous session cannot trigger another list
            // request or turn its cached data into a visible refresh failure.
            await recoverInitialPersonalCollectionIfNeeded()
            return
        }

        for result in detailResults {
            switch result {
            case let .success(clubID, snapshot):
                refreshedSnapshots[clubID] = snapshot
            case let .failed(clubID):
                failedSnapshotIDs.insert(clubID)
            case .superseded, .cancelled:
                break
            }
        }

        // Keep list publication generation-fenced. Detail requests store their complete
        // snapshots in ClubService, so a later unrelated reload may still consume the
        // current cache through the signal below without allowing an old list response to
        // replace a newer Club collection.
        if generation == reloadGeneration {
            if case let .success(loadedList) = loadedList {
                applyClubSnapshot(
                    loadedList.summaries,
                    snapshots: loadedList.snapshots,
                    generation: generation
                )
            }

            // Apply the bounded list first, then let successful complete snapshots replace
            // their summaries. This preserves detail-derived tracked pages if list and
            // detail responses cross or the list is eventually consistent.
            for snapshot in refreshedSnapshots.values {
                guard clubRemovalTombstones[snapshot.club.id] == nil,
                      let index = clubs.firstIndex(where: { $0.id == snapshot.club.id }) else {
                    continue
                }
                clubs[index] = snapshot.summary
            }
        }

        // An unrelated reload can make this helper's generation old after its detail GETs
        // have already settled. Publish the current, still-live cache anyway so an open
        // detail view cannot miss an accepted personal mutation. The list remains fenced
        // above, and removed Clubs are filtered out of the signal.
        let signalClubIDs = loadedSnapshotIDs.filter {
            clubRemovalTombstones[$0] == nil && clubService.snapshot(for: $0) != nil
        }
        publishClubDataRefresh(
            clubIDs: Set(signalClubIDs),
            failedClubIDs: failedSnapshotIDs,
            generation: clubRefreshGeneration
        )
        await recoverInitialPersonalCollectionIfNeeded()
    }

    /// Performs one detail reconciliation on the store's actor. Keeping this hop in a
    /// named method avoids an inline `@MainActor` task-group closure that the Swift 6
    /// region-based isolation checker cannot analyze.
    private func refreshClubSnapshot(
        for clubID: String,
        accountID: String?,
        using clubService: ClubService
    ) async -> ClubDetailRefreshResult {
        guard !Task.isCancelled, accountID == activeAccountID else {
            return .cancelled(clubID)
        }
        do {
            guard let refreshed = try await clubService.refreshSnapshot(
                for: clubID,
                force: true
            ) else {
                return .failed(clubID)
            }
            guard !Task.isCancelled, accountID == activeAccountID else {
                return .cancelled(clubID)
            }
            return .success(clubID, refreshed)
        } catch is CancellationError {
            // `refreshSnapshot(force:)` can cancel this child because a newer personal
            // mutation installed a replacement request for the same Club. Let that newer
            // child own the result; only cancellation of this reconciliation task or a
            // session change should stop the helper as a whole.
            if Task.isCancelled || accountID != activeAccountID {
                return .cancelled(clubID)
            }
            return .superseded(clubID)
        } catch {
            return .failed(clubID)
        }
    }
}
