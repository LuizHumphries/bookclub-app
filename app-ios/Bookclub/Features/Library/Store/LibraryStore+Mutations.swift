import Foundation

extension LibraryStore {
    func correctionDeletionIntent(
        bookID: String,
        oldRecordID: String
    ) -> PendingMutationIntentDescriptor {
        PendingMutationIntentDescriptor(
            operation: "reading.correction.delete",
            target: oldRecordID,
            payload: bookID
        )
    }

    func correctionReplacementIntent(
        bookID: String,
        oldRecordID: String
    ) -> PendingMutationIntentDescriptor {
        PendingMutationIntentDescriptor(
            operation: "reading.correction.start",
            target: bookID,
            payload: oldRecordID
        )
    }

    func recoverableCompletionCorrection(
        for bookID: String
    ) -> (
        correction: PendingCompletionCorrection,
        accountID: String
    )? {
        guard let accountID = activeAccountID else { return nil }
        guard let replacement = pendingMutationJournal?.allIntents(accountID: accountID)
            .last(where: {
                $0.operation == "reading.correction.start" &&
                    $0.target == bookID &&
                    $0.payload != nil
            }),
            replacement.phase == .pending || replacement.phase == .retryable || replacement.phase == .expired,
            let oldRecordID = replacement.payload else {
            return nil
        }
        let deletionIntent = correctionDeletionIntent(bookID: bookID, oldRecordID: oldRecordID)
        guard let deletion = pendingMutationJournal?.latest(for: deletionIntent, accountID: accountID),
              deletion.phase == .pending || deletion.phase == .retryable ||
                  deletion.phase == .completed || deletion.phase == .expired else {
            return nil
        }
        return (
            PendingCompletionCorrection(
                bookID: bookID,
                oldRecordID: oldRecordID,
                deletionMutationID: deletion.mutationID,
                replacementMutationID: replacement.mutationID,
                deletionCompleted: deletion.phase == .completed
            ),
            accountID
        )
    }

    func savePendingMutation(
        _ mutationID: String,
        intent: PendingMutationIntentDescriptor,
        accountID: String?
    ) {
        pendingMutationJournal?.save(
            mutationID: mutationID,
            intent: intent,
            accountID: accountID ?? "",
            createdAt: Date()
        )
    }

    func markMutation(
        _ mutationID: String,
        intent: PendingMutationIntentDescriptor,
        accountID: String?,
        phase: PendingMutationPhase
    ) {
        pendingMutationJournal?.mark(
            mutationID: mutationID,
            intent: intent,
            accountID: accountID ?? "",
            phase: phase
        )
    }

    func mutationID(for key: String) throws -> String {
        let intent = PendingMutationIntentDescriptor.library(key: key)
        if let intent,
           pendingMutationJournal?.isExpired(intent: intent, accountID: activeAccountID ?? "") == true {
            mutationReconciliationRequired = true
            throw PendingMutationExpiredError(operation: intent.operation, target: intent.target)
        }
        if let existing = pendingMutationIDs[key] { return existing }
        let created = intent.flatMap {
            pendingMutationJournal?.mutationID(for: $0, accountID: activeAccountID ?? "")
        } ?? UUID().uuidString
        pendingMutationIDs[key] = created
        if let intent {
            pendingMutationJournal?.save(
                mutationID: created,
                intent: intent,
                accountID: activeAccountID ?? "",
                createdAt: Date()
            )
        }
        return created
    }

    func mutationID(for intent: PendingMutationIntentDescriptor) throws -> String {
        guard intent.classification == .safe else { return UUID().uuidString }
        let accountID = activeAccountID ?? ""
        if pendingMutationJournal?.isExpired(intent: intent, accountID: accountID) == true {
            mutationReconciliationRequired = true
            throw PendingMutationExpiredError(operation: intent.operation, target: intent.target)
        }
        let key = "descriptor:\(intent.operation):\(intent.target):\(intent.payload ?? "")"
        if let existing = pendingMutationIDs[key] { return existing }
        let created = pendingMutationJournal?.mutationID(for: intent, accountID: accountID) ?? UUID().uuidString
        pendingMutationIDs[key] = created
        pendingMutationJournal?.save(
            mutationID: created,
            intent: intent,
            accountID: accountID,
            createdAt: Date()
        )
        return created
    }

    func completeMutation(_ key: String) {
        let mutationID = pendingMutationIDs.removeValue(forKey: key)
        guard let intent = PendingMutationIntentDescriptor.library(key: key), let mutationID else { return }
        markMutation(mutationID, intent: intent, accountID: activeAccountID, phase: .completed)
    }

    /// A response-less transport failure has no authoritative outcome, so the same
    /// idempotency key remains available for an explicit retry. HTTP, decoding,
    /// validation, and other deterministic failures abandon the key immediately; a
    /// subsequent tap must get a fresh identifier.
    func settleFailedMutation(_ key: String, error: Error) {
        guard let mutationID = pendingMutationIDs[key],
              let intent = PendingMutationIntentDescriptor.library(key: key) else {
            return
        }
        let retryable = isAmbiguousMutationError(error)
        markMutation(
            mutationID,
            intent: intent,
            accountID: activeAccountID,
            phase: retryable ? .retryable : .abandoned
        )
        if !retryable {
            pendingMutationIDs.removeValue(forKey: key)
        }
    }

    private func isAmbiguousMutationError(_ error: Error) -> Bool {
        if error is URLError { return true }
        if case APIClientError.transport = error { return true }
        return false
    }

    /// A successful personal response becomes the new local authority before any GET is
    /// started. This fences a reload that began before the mutation, and stops its stale
    /// terminal state from leaving the shelf's loading indicator stuck on.
    func acceptPersonalMutationBoundary() -> UInt64 {
        if !hasLoaded && isLoading {
            initialLoadRecoveryPending = true
            loadTask?.cancel()
        }
        let generation = beginReload()
        isLoading = false
        return generation
    }
}
