import Foundation

extension LibraryStore {
    func beginReload() -> UInt64 {
        reloadGeneration &+= 1
        return reloadGeneration
    }

    /// Reserves one token for a reconciliation's affected Clubs. A newer mutation that
    /// touches the same Club replaces the token; an older helper can still finish its
    /// transport work, but it cannot overwrite the newer Club's signal or failure state.
    func beginClubDataRefresh(for clubIDs: [String]) -> UInt64? {
        guard !clubIDs.isEmpty else { return nil }
        nextClubDataRefreshGeneration &+= 1
        let generation = nextClubDataRefreshGeneration
        for clubID in clubIDs {
            clubDataRefreshGenerations[clubID] = generation
        }
        return generation
    }

    /// Publishes the global trigger and the latest per-Club state. The old sets remain
    /// available for diagnostics and existing callers, while views use the per-Club
    /// revision so an unrelated or coalesced mutation cannot hide this one.
    func publishClubDataRefresh(
        clubIDs: Set<String>,
        failedClubIDs: Set<String>,
        generation: UInt64?
    ) {
        var publishedClubIDs = Set<String>()
        var publishedFailures = Set<String>()

        for clubID in clubIDs {
            if let generation,
               clubDataRefreshGenerations[clubID] != generation {
                continue
            }

            clubDataRefreshRevisions[clubID, default: 0] &+= 1
            clubDataRefreshFailureStates[clubID] = failedClubIDs.contains(clubID)
            publishedClubIDs.insert(clubID)
            if failedClubIDs.contains(clubID) {
                publishedFailures.insert(clubID)
            }
        }

        // A stale helper must not clear the diagnostic signal published by a newer
        // helper. An empty current set still intentionally clears it for a mutation
        // that had no cached detail projections to signal.
        if generation == nil || clubIDs.isEmpty || !publishedClubIDs.isEmpty {
            clubDataRefreshClubIDs = publishedClubIDs
            clubDataRefreshFailures = publishedFailures
        }
        clubDataRevision &+= 1
    }

    /// Publishes one successful club-list response. A response from an older request is
    /// ignored entirely, so it cannot erase a newer list or an accepted overlay.
    func applyClubSnapshot(
        _ fetched: [ClubSummary],
        snapshots: [String: ClubSnapshot] = [:],
        generation: UInt64
    ) {
        guard generation == reloadGeneration else { return }

        var summaries: [ClubSummary] = []
        var seenIDs = Set<String>()
        for summary in fetched where seenIDs.insert(summary.id).inserted {
            // A removed club stays absent even when the first eventually-consistent
            // response after removal still contains it. The tombstone is retired only
            // by a later response that confirms absence, not by this filtered result.
            if clubRemovalTombstones[summary.id] != nil { continue }
            summaries.append(summary)
        }

        let fetchedIDs = Set(fetched.map(\.id))
        let retiredTombstoneIDs = clubRemovalTombstones.compactMap { id, removalGeneration in
            if generation > removalGeneration, !fetchedIDs.contains(id) {
                // This response was initiated after the removal and confirms that the
                // server no longer returns the club. It is now safe to forget the tombstone.
                return id
            }
            return nil
        }
        for id in retiredTombstoneIDs {
            clubRemovalTombstones.removeValue(forKey: id)
        }

        var overlaysMissingFromFetch: [ClubSummary] = []
        let overlayIDs = acceptedClubOverlayOrder
        for id in overlayIDs {
            guard let overlay = acceptedClubOverlays[id] else { continue }

            if let index = summaries.firstIndex(where: { $0.id == id }) {
                if generation >= overlay.minimumReconcileGeneration {
                    // This is a later, applicable response. The server projection now
                    // contains the accepted club, so the local overlay can retire.
                    acceptedClubOverlays.removeValue(forKey: id)
                    acceptedClubOverlayOrder.removeAll { $0 == id }
                } else {
                    // The response began before acceptance. It cannot be trusted to
                    // replace the authoritative acceptance, even though it contains X.
                    summaries[index] = overlay.summary
                }
            } else {
                // Eventual consistency: retain X exactly once while the list catches up.
                overlaysMissingFromFetch.append(overlay.summary)
            }
        }

        var lifecycleOverlaysMissingFromFetch: [ClubSummary] = []
        var lifecycleOverlayIDsToKeep = Set<String>()
        let lifecycleOverlayIDs = authoritativeClubOverlayOrder
        for id in lifecycleOverlayIDs {
            guard let overlay = authoritativeClubOverlays[id] else { continue }

            let fetchedSnapshot = snapshots[id]
            let hasConverged = generation >= overlay.minimumReconcileGeneration
                && fetchedSnapshot.map { snapshotMatchesOverlay($0.club, overlay.club) } == true

            if hasConverged {
                authoritativeClubOverlays.removeValue(forKey: id)
                authoritativeClubOverlayOrder.removeAll { $0 == id }
                continue
            }

            lifecycleOverlayIDsToKeep.insert(id)
            if let index = summaries.firstIndex(where: { $0.id == id }) {
                summaries[index] = overlay.summary
            } else {
                lifecycleOverlaysMissingFromFetch.append(overlay.summary)
            }
        }

        // Accepted overlays are newest-first and remain at the front when the list does
        // not contain them yet. Fetched summaries retain their server ordering.
        clubs = lifecycleOverlaysMissingFromFetch + overlaysMissingFromFetch + summaries
        // This is deliberately after the generation and tombstone checks. An old list
        // cannot repopulate ClubService's detail cache after leave/delete.
        let snapshotsToStore = snapshots.filter { id, _ in
            !lifecycleOverlayIDsToKeep.contains(id)
        }
        clubService?.storeSnapshots(snapshotsToStore)
    }

    private func snapshotMatchesOverlay(_ fetched: APIClub, _ overlay: APIClub) -> Bool {
        fetched.state == overlay.state
            && Set(fetched.availableActions) == Set(overlay.availableActions)
            && fetched.closedAt == overlay.closedAt
    }
}
