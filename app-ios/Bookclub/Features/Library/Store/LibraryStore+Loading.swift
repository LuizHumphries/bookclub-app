import Foundation

extension LibraryStore {
    /// Loads once per session. Screens can call this in `.task` without coordinating.
    ///
    /// `hasLoaded` is only set when a load *succeeds*, so it cannot guard re-entry on its
    /// own: a tab switch mid-flight would start a second full fan-out. Callers arriving
    /// while one is running wait on it instead.
    func loadIfNeeded() async {
        guard !hasLoaded else { return }

        if let loadTask {
            await loadTask.value
            return
        }

        let task = Task { _ = await self.reload() }
        loadTask = task
        await task.value
        loadTask = nil
    }

    @discardableResult
    func reload() async -> Bool {
        guard let service else { return false }
        let generation = beginReload()
        isLoading = true
        defer {
            // An older reload must not turn off the spinner for a newer reload that is
            // still in flight. The newest generation owns all terminal phase updates.
            if generation == reloadGeneration {
                isLoading = false
            }
        }

        // Start the three domains together, then observe each one independently. A bad
        // book/read response must not prevent a successful club response from becoming
        // visible, especially immediately after accepting an invitation.
        async let userBooks = service.listUserBooks()
        async let records = service.listReadingRecords()
        async let clubSummaries = clubService?.fetchClubSummaries()

        var loadedUserBooks: [APIUserBook]?
        var loadedRecords: [APIReadingRecord]?
        var loadedClubFetch: ClubSummaryFetch?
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

        do {
            loadedClubFetch = try await clubSummaries
        } catch is CancellationError {
            wasCancelled = true
        } catch {
            didFail = true
        }

        guard !wasCancelled, generation == reloadGeneration else { return false }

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
        if let loadedClubFetch {
            applyClubSnapshot(
                loadedClubFetch.summaries,
                snapshots: loadedClubFetch.snapshots,
                generation: generation
            )
        }
        // These flags are terminal state for this reload, so they are published only
        // after the generation guard above. An old success/error cannot restore an old
        // phase while a newer request is in flight.
        loadFailed = didFail
        hasLoaded = hasLoaded || !didFail
        if !didFail {
            initialLoadRecoveryPending = false
        }
        return !didFail
    }

    /// Refreshes only the club domain. A failed reconciliation deliberately leaves the
    /// current list untouched: an accepted Club response is authoritative and must stay
    /// visible even when the follow-up list request cannot reach the server.
    @discardableResult
    func reloadClubs() async -> Bool {
        guard let clubService else { return false }
        let generation = beginReload()
        isLoading = true
        defer {
            if generation == reloadGeneration {
                isLoading = false
            }
        }

        do {
            let loaded = try await clubService.fetchClubSummaries()
            if generation == reloadGeneration {
                applyClubSnapshot(
                    loaded.summaries,
                    snapshots: loaded.snapshots,
                    generation: generation
                )
            }
            return true
        } catch is CancellationError {
            return false
        } catch {
            return false
        }
    }

    /// Reconciles expired mutation attempts against the complete authenticated projection.
    /// The journal entry is retired only after books, reading records, and Club summaries
    /// all refresh successfully. This leaves the original correction identity available
    /// until the server state has actually been observed.
    @discardableResult
    func reconcileExpiredMutations() async -> Bool {
        let accountID = activeAccountID
        guard let accountID, !accountID.isEmpty else { return false }
        guard await reload(), accountID == activeAccountID else { return false }
        let expired = pendingMutationJournal?.expiredIntents(accountID: accountID) ?? []
        let all = pendingMutationJournal?.allIntents(accountID: accountID) ?? []
        var retiredMutationIDs = Set<String>()
        // An ambiguous DELETE that is absent after the authoritative reload has no
        // destructive work left to replay. Preserve that phase boundary and renew only
        // the replacement on the next explicit Undo tap.
        let latestCorrections = Dictionary(grouping: all.filter {
            $0.operation == "reading.correction.start" && $0.payload != nil
        }, by: \PendingMutationRecovery.target).compactMap { $0.value.last }
        for replacement in latestCorrections {
            guard replacement.phase == .pending || replacement.phase == .retryable || replacement.phase == .expired,
                  let oldRecordID = replacement.payload,
                  let deletion = all.last(where: {
                      $0.operation == "reading.correction.delete" &&
                          $0.target == oldRecordID &&
                          $0.payload == replacement.target
                  }),
                  let book = book(id: replacement.target),
                  !book.history.contains(where: { $0.id == oldRecordID }),
                  book.record?.id != oldRecordID else { continue }
            pendingMutationJournal?.mark(
                mutationID: deletion.mutationID,
                intent: correctionDeletionIntent(bookID: replacement.target, oldRecordID: oldRecordID),
                accountID: accountID,
                phase: .completed
            )
            retiredMutationIDs.insert(deletion.mutationID)
            if let currentRecord = book.record,
               currentRecord.id != oldRecordID,
               currentRecord.status == .reading || currentRecord.status == .paused ||
                   currentRecord.status == .unknown {
                pendingMutationJournal?.mark(
                    mutationID: replacement.mutationID,
                    intent: correctionReplacementIntent(bookID: replacement.target, oldRecordID: oldRecordID),
                    accountID: accountID,
                    phase: .completed
                )
                retiredMutationIDs.insert(replacement.mutationID)
                pendingCompletionCorrections.removeValue(forKey: replacement.target)
            }
        }
        for recovery in expired {
            if recovery.operation == "reading.correction.delete",
               let bookID = recovery.payload,
               let book = book(id: bookID),
               !book.history.contains(where: { $0.id == recovery.target }),
               book.record?.id != recovery.target {
                continue
            }
            pendingMutationJournal?.retireExpired(
                intent: PendingMutationIntentDescriptor(
                    operation: recovery.operation,
                    target: recovery.target,
                    payload: recovery.payload
                ),
                accountID: accountID
            )
            retiredMutationIDs.insert(recovery.mutationID)
        }
        // Keep IDs for non-expired requests that may complete while reconciliation is
        // running. Removing the whole map would make their successful response unable to
        // mark the journal terminal, leaving a later intent attached to the old command.
        pendingMutationIDs = pendingMutationIDs.filter { _, mutationID in
            !retiredMutationIDs.contains(mutationID)
        }
        mutationReconciliationRequired = false
        return true
    }

    /// The newest record drives the current card; older records remain available for the
    /// book screen's reading history.
    static func join(
        userBooks: [APIUserBook],
        records: [APIReadingRecord]
    ) -> [LibraryBook] {
        var grouped: [String: [APIReadingRecord]] = [:]
        for record in records {
            grouped[record.userBookId, default: []].append(record)
        }

        return userBooks
            .map { userBook in
                let history = (grouped[userBook.id] ?? []).sorted {
                    (APITimestamp.parse($0.updatedAt) ?? .distantPast)
                        > (APITimestamp.parse($1.updatedAt) ?? .distantPast)
                }
                return LibraryBook(
                    userBook: userBook,
                    record: history.first,
                    history: history
                )
            }
            .sorted { lhs, rhs in
                switch (lhs.lastActivity, rhs.lastActivity) {
                case let (left?, right?):
                    if left != right { return left > right }
                case (_?, nil): return true
                case (nil, _?): return false
                case (nil, nil): break
                }
                return lhs.id < rhs.id
            }
    }

    // MARK: Writing
}
