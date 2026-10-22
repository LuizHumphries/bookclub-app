import Foundation

extension LibraryStore {
    /// Puts a freshly added book at the top of the shelf and hands it back, so the
    /// caller can open it. A new UserBook has no reading record yet, so this is the
    /// want-to-read state until the reader starts a first pass.
    @discardableResult
    func insert(_ userBook: APIUserBook) -> LibraryBook {
        let entry = LibraryBook(userBook: userBook, record: nil)
        if let index = books.firstIndex(where: { $0.id == entry.id }) {
            books[index].userBook = userBook
            return books[index]
        }
        books.insert(entry, at: 0)
        return entry
    }

    /// Starts the book if it was never opened, then moves it to `page`. The two-step is
    /// the API's shape: a page belongs to a reading record, and an unopened book has none.
    @discardableResult
    func setPage(_ page: Int, readAt: PartialDate? = nil, for id: String) async throws -> LibraryBook? {
        guard let service, let entry = book(id: id) else { return nil }
        if page > entry.currentPage {
            try await service.prepareForReadingProgress()
        }
        let record: APIReadingRecord
        var acceptedStartGeneration: UInt64? = nil
        if let existing = entry.record {
            record = existing
        } else {
            let startKey = "reading-start:\(id)"
            let started = try await service.startReading(
                userBookId: id,
                mutationID: try mutationID(for: startKey)
            )
            // Install the first phase immediately. If the progress request fails, the
            // next explicit retry has a concrete record and only replays that phase.
            acceptedStartGeneration = acceptPersonalMutationBoundary()
            _ = apply(record: started)
            completeMutation(startKey)
            record = started
        }
        // A different read date is a different command, so it must not replay the old id.
        let progressKey = "reading-progress:\(record.id):\(page)"
            + (readAt.map { ":\($0.wireValue):\($0.precision.rawValue)" } ?? "")
        let updated: APIReadingRecord
        do {
            updated = try await service.setPage(
                recordId: record.id,
                page: page,
                readAt: readAt,
                mutationID: try mutationID(for: progressKey)
            )
        } catch {
            // The start phase may already have been accepted. Reconcile that accepted
            // identity even when the follow-up page command fails, without converting
            // a successful personal mutation into an overall mutation failure.
            if let acceptedStartGeneration {
                await refreshClubProjectionsAfterLibraryMutation(
                    for: record.book,
                    generation: acceptedStartGeneration
                )
            }
            throw error
        }
        completeMutation(progressKey)
        let acceptedGeneration = acceptPersonalMutationBoundary()
        let applied = apply(record: updated)
        await refreshClubProjectionsAfterLibraryMutation(
            for: updated.book,
            generation: acceptedGeneration
        )
        return applied
    }

    @discardableResult
    func startReading(id: String) async throws -> LibraryBook? {
        guard let service, let entry = book(id: id) else { return nil }
        // If completion correction already deleted the old record, finish that exact
        // journaled replacement instead of creating an unrelated new reading pass.
        if hasPendingCompletionCorrection(for: id) {
            return try await correctMistakenCompletion(id: id)
        }
        if let record = entry.record {
            switch record.status {
            case .paused:
                let key = "reading-transition:\(record.id):resume"
                let updated = try await service.transition(
                    recordId: record.id,
                    to: .resume,
                    mutationID: try mutationID(for: key)
                )
                completeMutation(key)
                let acceptedGeneration = acceptPersonalMutationBoundary()
                let applied = apply(record: updated)
                await refreshClubProjectionsAfterLibraryMutation(
                    for: updated.book,
                    generation: acceptedGeneration
                )
                return applied
            case .reading:
                return entry
            case .completed, .abandoned, .unknown:
                break
            }
        }
        // Completed and abandoned records are final. Starting again creates a new pass,
        // preserving the spent record as history instead of sending an invalid transition.
        let key = "reading-start:\(id):\(entry.record?.id ?? "new")"
        let started = try await service.startReading(
            userBookId: id,
            mutationID: try mutationID(for: key)
        )
        completeMutation(key)
        let acceptedGeneration = acceptPersonalMutationBoundary()
        let applied = apply(record: started)
        await refreshClubProjectionsAfterLibraryMutation(
            for: started.book,
            generation: acceptedGeneration
        )
        return applied
    }

    /// Corrects an accidental completion without turning it into reading history.
    ///
    /// Completed records are final in the API, so this cannot use `reset`. Delete runs
    /// first: if it is rejected, the completed reading stays untouched. Once deletion
    /// lands, the local current record is cleared before opening its page-zero replacement
    /// so a failed second request cannot make a retry delete an older, legitimate pass.
    @discardableResult
    func correctMistakenCompletion(id: String) async throws -> LibraryBook? {
        guard let service else { return nil }
        // Recover the journaled correction by book and original record before looking at
        // today's current record. A reload can promote an older legitimate completion;
        // that record must never become the target of the resumed undo.
        if let pending = pendingCompletionCorrections[id], pending.deletionCompleted {
            let accountID = activeAccountID
            let intent = correctionReplacementIntent(bookID: id, oldRecordID: pending.oldRecordID)
            if pendingMutationJournal?.isExpired(intent: intent, accountID: accountID ?? "") == true {
                mutationReconciliationRequired = true
                throw PendingMutationExpiredError(operation: intent.operation, target: intent.target)
            }
            let replacementMutationID = try mutationID(for: intent)
            let started = try await service.startReading(
                userBookId: id,
                mutationID: replacementMutationID
            )
            guard accountID == activeAccountID else { return nil }
            markMutation(
                replacementMutationID,
                intent: intent,
                accountID: accountID,
                phase: .completed
            )
            pendingCompletionCorrections.removeValue(forKey: id)
            let acceptedGeneration = acceptPersonalMutationBoundary()
            let applied = apply(record: started)
            await refreshClubProjectionsAfterLibraryMutation(
                for: started.book,
                generation: acceptedGeneration
            )
            return applied
        }
        if let recovered = recoverableCompletionCorrection(for: id) {
            var correction = recovered.correction
            let deletionIntent = correctionDeletionIntent(bookID: id, oldRecordID: correction.oldRecordID)
            if !correction.deletionCompleted {
                let deletionMutationID = try mutationID(for: deletionIntent)
                try await service.deleteReadingRecord(
                    recordID: correction.oldRecordID,
                    mutationID: deletionMutationID
                )
                guard recovered.accountID == activeAccountID else { return nil }
                let acceptedGeneration = acceptPersonalMutationBoundary()
                correction.deletionCompleted = true
                markMutation(
                    deletionMutationID,
                    intent: deletionIntent,
                    accountID: recovered.accountID,
                    phase: .completed
                )
                if let index = books.firstIndex(where: { $0.id == id }) {
                    books[index].history.removeAll { $0.id == correction.oldRecordID }
                    if books[index].record?.id == correction.oldRecordID {
                        books[index].record = nil
                    }
                }
                if let book = books.first(where: { $0.id == id })?.book {
                    await refreshClubProjectionsAfterLibraryMutation(
                        for: book,
                        generation: acceptedGeneration
                    )
                }
            }
            let replacementIntent = correctionReplacementIntent(bookID: id, oldRecordID: correction.oldRecordID)
            let replacementMutationID = try mutationID(for: replacementIntent)
            let started = try await service.startReading(
                userBookId: id,
                mutationID: replacementMutationID
            )
            guard recovered.accountID == activeAccountID else { return nil }
            markMutation(
                replacementMutationID,
                intent: replacementIntent,
                accountID: recovered.accountID,
                phase: .completed
            )
            pendingCompletionCorrections.removeValue(forKey: id)
            let acceptedGeneration = acceptPersonalMutationBoundary()
            let applied = apply(record: started)
            await refreshClubProjectionsAfterLibraryMutation(
                for: started.book,
                generation: acceptedGeneration
            )
            return applied
        }
        if let accountID = activeAccountID,
           pendingMutationJournal?.expiredIntents(accountID: accountID).contains(where: {
               ($0.operation == "reading.correction.start" && $0.target == id) ||
                   ($0.operation == "reading.correction.delete" && $0.payload == id)
           }) == true {
            mutationReconciliationRequired = true
            throw PendingMutationExpiredError(operation: "reading.correction", target: id)
        }
        guard let entry = book(id: id), let record = entry.record else { return nil }
        guard record.status == .completed else { return entry }

        let accountID = activeAccountID
        let deletionIntent = correctionDeletionIntent(bookID: id, oldRecordID: record.id)
        let replacementIntent = correctionReplacementIntent(bookID: id, oldRecordID: record.id)
        if pendingMutationJournal?.isExpired(intent: deletionIntent, accountID: accountID ?? "") == true {
            mutationReconciliationRequired = true
            throw PendingMutationExpiredError(operation: deletionIntent.operation, target: deletionIntent.target)
        }
        if pendingMutationJournal?.isExpired(intent: replacementIntent, accountID: accountID ?? "") == true {
            mutationReconciliationRequired = true
            throw PendingMutationExpiredError(operation: replacementIntent.operation, target: replacementIntent.target)
        }
        let deletionState = pendingMutationJournal?.latest(
            for: deletionIntent,
            accountID: accountID ?? ""
        )
        let replacementState = pendingMutationJournal?.latest(
            for: replacementIntent,
            accountID: accountID ?? ""
        )
        var pending = pendingCompletionCorrections[id] ?? PendingCompletionCorrection(
            bookID: id,
            oldRecordID: record.id,
            deletionMutationID: deletionState?.mutationID ?? UUID().uuidString,
            replacementMutationID: replacementState?.phase == .pending || replacementState?.phase == .retryable
                ? replacementState?.mutationID ?? UUID().uuidString
                : UUID().uuidString,
            deletionCompleted: deletionState?.phase == .completed
        )
        pendingCompletionCorrections[id] = pending

        // Record both phases before the first request so a process death between
        // DELETE and POST can resume the replacement with its original ID.
        savePendingMutation(
            pending.replacementMutationID,
            intent: replacementIntent,
            accountID: accountID
        )
        if !pending.deletionCompleted {
            savePendingMutation(
                pending.deletionMutationID,
                intent: deletionIntent,
                accountID: accountID
            )
            try await service.deleteReadingRecord(
                recordID: pending.oldRecordID,
                mutationID: pending.deletionMutationID
            )
            guard accountID == activeAccountID else { return nil }
            let acceptedGeneration = acceptPersonalMutationBoundary()
            pending.deletionCompleted = true
            pendingCompletionCorrections[id] = pending
            markMutation(
                pending.deletionMutationID,
                intent: deletionIntent,
                accountID: accountID,
                phase: .completed
            )

            // Re-find by the stable book/record identity after the await. A reload may
            // have reordered the shelf while DELETE was in flight.
            if let index = books.firstIndex(where: { $0.id == pending.bookID }) {
                books[index].history.removeAll { $0.id == pending.oldRecordID }
                if books[index].record?.id == pending.oldRecordID {
                    books[index].record = nil
                }
            }
            if let book = books.first(where: { $0.id == pending.bookID })?.book {
                await refreshClubProjectionsAfterLibraryMutation(
                    for: book,
                    generation: acceptedGeneration
                )
            }
        }

        let started = try await service.startReading(
            userBookId: id,
            mutationID: pending.replacementMutationID
        )
        guard accountID == activeAccountID else { return nil }
        markMutation(
            pending.replacementMutationID,
            intent: replacementIntent,
            accountID: accountID,
            phase: .completed
        )
        pendingCompletionCorrections.removeValue(forKey: id)
        let acceptedGeneration = acceptPersonalMutationBoundary()
        let applied = apply(record: started)
        await refreshClubProjectionsAfterLibraryMutation(
            for: started.book,
            generation: acceptedGeneration
        )
        return applied
    }

    @discardableResult
    func transition(id: String, to transition: ReadingTransition) async throws -> LibraryBook? {
        guard let service, let record = book(id: id)?.record else { return nil }
        if transition == .complete {
            try await service.prepareForReadingProgress()
        }
        let key = "reading-transition:\(record.id):\(transition.rawValue)"
        let updated = try await service.transition(
            recordId: record.id,
            to: transition,
            mutationID: try mutationID(for: key)
        )
        completeMutation(key)
        let acceptedGeneration = acceptPersonalMutationBoundary()
        let applied = apply(
            record: updated,
            removingRecordID: transition == .reset ? record.id : nil
        )
        await refreshClubProjectionsAfterLibraryMutation(
            for: updated.book,
            generation: acceptedGeneration
        )
        return applied
    }
}
