import Foundation

extension BadgesStore {
    func startSeenAcknowledgement(for item: BadgeDefinition) {
        let id = item.id
        guard item.earnedAt != nil,
              item.seenAt == nil,
              seenAcknowledgementTasks[id] == nil else {
            return
        }
        let intent = seenIntent(for: id)
        let accountID = activeAccountID
        let mutationID: String
        if let pendingMutationJournal, !accountID.isEmpty {
            if pendingMutationJournal.isExpired(intent: intent, accountID: accountID) {
                // A server-idempotency window has expired. The successful GET above
                // is the explicit reconciliation point; begin a fresh window rather
                // than silently replaying the old client mutation ID.
                mutationID = UUID().uuidString
                pendingMutationJournal.reconcileExpired(
                    intent: intent,
                    accountID: accountID,
                    newMutationID: mutationID,
                    createdAt: Date()
                )
            } else {
                mutationID = pendingSeenMutationIDs[id]
                    ?? pendingMutationJournal.mutationID(for: intent, accountID: accountID)
                    ?? UUID().uuidString
                pendingMutationJournal.save(
                    mutationID: mutationID,
                    intent: intent,
                    accountID: accountID,
                    createdAt: Date()
                )
            }
        } else {
            mutationID = pendingSeenMutationIDs[id] ?? UUID().uuidString
        }
        pendingSeenMutationIDs[id] = mutationID
        let requestSessionGeneration = sessionGeneration
        let requestAccountID = accountID
        seenAcknowledgementTasks[id] = Task { [weak self] in
            guard let self else { return }
            do {
                let receipt = try await self.service.markBadgeSeen(
                    id: id,
                    clientMutationID: mutationID
                )
                guard receipt.id == id else {
                    throw BadgesServiceError.invalidSeenReceipt
                }
                self.finishSeenAcknowledgement(
                    id: id,
                    seenAt: receipt.seenAt,
                    sessionGeneration: requestSessionGeneration,
                    accountID: requestAccountID
                )
            } catch is CancellationError {
                // Session loss cancels this task and clears its mutation identity.
            } catch {
                self.failSeenAcknowledgement(
                    id: id,
                    error: error,
                    sessionGeneration: requestSessionGeneration,
                    accountID: requestAccountID
                )
            }
        }
    }

    var activeAccountID: String {
        pendingMutationAccountScope?.accountID ?? initialAccountID ?? ""
    }

    func seenIntent(for id: String) -> PendingMutationIntentDescriptor {
        PendingMutationIntentDescriptor(operation: "badge.markSeen", target: id)
    }

    func hydratePendingSeenMutationID(for id: String) {
        guard pendingSeenMutationIDs[id] == nil, !activeAccountID.isEmpty else { return }
        let intent = seenIntent(for: id)
        if let recovery = pendingMutationJournal?.latest(for: intent, accountID: activeAccountID),
           recovery.phase == .pending || recovery.phase == .retryable {
            // `mutationID(for:)` deliberately excludes expired entries. Keep the
            // original identity long enough for startSeenAcknowledgement to notice
            // expiry and reconcile it into a fresh idempotency window.
            pendingSeenMutationIDs[id] = recovery.mutationID
        }
    }

    func markSeenIntent(
        _ id: String,
        phase: PendingMutationPhase,
        mutationID: String? = nil,
        accountID requestedAccountID: String? = nil
    ) {
        let accountID = requestedAccountID ?? activeAccountID
        guard !accountID.isEmpty else { return }
        let intent = seenIntent(for: id)
        let idToMark = mutationID
            ?? pendingSeenMutationIDs[id]
            ?? pendingMutationJournal?.mutationID(for: intent, accountID: accountID)
        guard let idToMark else { return }
        pendingMutationJournal?.mark(
            mutationID: idToMark,
            intent: intent,
            accountID: accountID,
            phase: phase
        )
    }

    func finishSeenAcknowledgement(
        id: String,
        seenAt: String,
        sessionGeneration: Int,
        accountID: String
    ) {
        guard sessionGeneration == self.sessionGeneration, accountID == activeAccountID else { return }
        seenAcknowledgementTasks[id] = nil
        // A GET that already returned the durable server timestamp can race a
        // response from the older POST. Never let that late receipt replace the
        // authoritative value with an older timestamp.
        guard items.first(where: { $0.id == id })?.seenAt == nil else {
            pendingSeenMutationIDs[id] = nil
            return
        }
        markSeenIntent(id, phase: .completed, mutationID: pendingSeenMutationIDs[id], accountID: accountID)
        pendingSeenMutationIDs[id] = nil
        confirmedSeenAtByID[id] = seenAt
        let update = { (item: BadgeDefinition) in item.withSeenAt(seenAt) }
        items = items.map { $0.id == id ? update($0) : $0 }
        awardQueue = awardQueue.map { $0.id == id ? update($0) : $0 }
    }

    func failSeenAcknowledgement(
        id: String,
        error: Error,
        sessionGeneration: Int,
        accountID: String
    ) {
        guard sessionGeneration == self.sessionGeneration, accountID == activeAccountID else { return }
        seenAcknowledgementTasks[id] = nil
        guard isAmbiguousSeenAcknowledgementError(error) else {
            // A response was received for validation/authentication/conflict or the
            // receipt was malformed. The intent is known to have failed, so do not
            // replay it on every later collection refresh.
            markSeenIntent(id, phase: .abandoned, mutationID: pendingSeenMutationIDs[id], accountID: accountID)
            pendingSeenMutationIDs[id] = nil
            return
        }
        // The request had no authoritative outcome. Keep the ID for a deliberate
        // retry from the next successful GET; it is safe to retain in memory because
        // a successful GET returns the durable seenAt and suppresses any replay.
        markSeenIntent(id, phase: .retryable, mutationID: pendingSeenMutationIDs[id], accountID: accountID)
    }

    func isAmbiguousSeenAcknowledgementError(_ error: Error) -> Bool {
        if error is URLError { return true }
        if case APIClientError.transport = error { return true }
        return false
    }
}
