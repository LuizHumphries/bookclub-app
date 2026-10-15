import Foundation

extension BadgesStore {
    func publish(_ response: BadgesResponse, generation: Int) {
        guard generation == self.generation else { return }
        var seenIDs = Set<String>()
        let normalizedItems = response.items.filter { seenIDs.insert($0.id).inserted }
        let mergedItems = normalizedItems.map { item in
            if let serverSeenAt = item.seenAt {
                confirmedSeenAtByID[item.id] = serverSeenAt
                markSeenIntent(item.id, phase: .completed)
                pendingSeenMutationIDs[item.id] = nil
                seenAcknowledgementTasks[item.id]?.cancel()
                seenAcknowledgementTasks[item.id] = nil
                return item
            }
            guard let confirmedSeenAt = confirmedSeenAtByID[item.id] else { return item }
            return item.withSeenAt(confirmedSeenAt)
        }
        // `seenAt` is durable server state. Every earned item without it belongs in
        // the pending queue, including an award that was earned before this launch.
        enqueueAwards(mergedItems.filter { $0.earnedAt != nil && $0.seenAt == nil })
        // Keep the latest server copy in a queued item while it waits for dismissal.
        let latestByID = Dictionary(uniqueKeysWithValues: mergedItems.map { ($0.id, $0) })
        awardQueue = awardQueue.compactMap { item in
            let latest = latestByID[item.id] ?? item
            return latest.seenAt != nil && !presentedAwardIDs.contains(item.id) ? nil : latest
        }
        // Only an ambiguous transport failure is retryable. Retry directly from the
        // pending map even after dismissal, when the item has left awardQueue.
        for item in mergedItems where item.earnedAt != nil && item.seenAt == nil {
            hydratePendingSeenMutationID(for: item.id)
            if pendingSeenMutationIDs[item.id] != nil, seenAcknowledgementTasks[item.id] == nil {
                startSeenAcknowledgement(for: item)
            }
        }
        items = mergedItems
        families = response.families
        error = nil
        state = .loaded
        if awardQueue.isEmpty, !awardDismissalInFlight {
            isAwardPresented = false
        }
        if let selectedID, !items.contains(where: { $0.id == selectedID }) {
            self.selectedID = nil
        }
    }

    func enqueueAwards(_ awards: [BadgeDefinition]) {
        let queuedIDs = Set(awardQueue.map(\.id))
        let newAwards = awards.filter {
            !queuedIDs.contains($0.id) && !presentedAwardIDs.contains($0.id)
        }
        guard !newAwards.isEmpty else { return }
        awardQueue.append(contentsOf: newAwards)
        if !isAwardPresented, !awardDismissalInFlight {
            isAwardPresented = true
        }
    }

    func publish(error: Error, generation: Int) {
        guard generation == self.generation else { return }
        self.error = error
        // A failed refresh keeps the last valid snapshot visible, but must not keep
        // advertising an in-flight refresh forever. The collection surface renders
        // this as a recoverable inline error with the same retry action.
        state = .failed
    }
}
