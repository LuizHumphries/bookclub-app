import SwiftUI

extension ClubVaultView {
    func beginLoadGeneration() -> UInt64 {
        loadGeneration &+= 1
        return loadGeneration
    }

    /// The detail snapshot and shared vault are both fenced by one generation. A
    /// response that began before a confirmed withdrawal cannot repaint the action
    /// as active after the 200 response has been installed.
    func load() async {
        let generation = beginLoadGeneration()

        // Club detail can be entered from a warm Club snapshot while the personal
        // collection is still unresolved. Hydrate the shared LibraryStore first so a
        // missing local row is never mistaken for a missing UserBook.
        await store.loadIfNeeded()

        if let cached = service.snapshot(for: clubID) {
            clubSnapshot = cached
            book = cached.books.first { $0.id == clubBookID }
        }

        do {
            let fetched = try await service.fetchSnapshot(for: clubID)
            guard generation == loadGeneration, !Task.isCancelled else { return }
            service.store(fetched)
            // `store` applies any confirmed ClubBook overlay/tombstone. Adopt the
            // fenced projection, not the raw response, so a load that began after a
            // mutation but returned an older collection cannot repaint the vault.
            let adopted = service.snapshot(for: clubID) ?? fetched
            clubSnapshot = adopted
            book = adopted.books.first { $0.id == clubBookID }
            loadError = book == nil ? copy.clubLoadFailed : nil
        } catch is CancellationError {
            return
        } catch {
            guard generation == loadGeneration else { return }
            loadError = book == nil ? localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.clubLoadFailed) : nil
        }

        _ = await refreshShared()
        isInitialLoad = false
    }

    @discardableResult
    func refreshShared() async -> Bool {
        let generation = beginLoadGeneration()
        do {
            let refreshedEntries = try await service.shared(
                clubID: clubID,
                clubBookID: clubBookID
            )
            guard generation == loadGeneration, !Task.isCancelled else { return false }
            entries = refreshedEntries
            vaultError = nil
            isInitialLoad = false
            return true
        } catch is CancellationError {
            return false
        } catch {
            guard generation == loadGeneration else { return false }
            // A vault already on screen stays; only a first load that lands on nothing
            // is allowed to say so, because an empty vault and a failed one look
            // identical and only one of them is true.
            if entries.isEmpty { vaultError = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.clubLoadFailed) }
            isInitialLoad = false
            return false
        }
    }

    func beginWithdrawal() {
        guard let snapshot = clubSnapshot,
              snapshot.viewerActiveReading(for: clubBookID) != nil,
              withdrawalCoordinator == nil else {
            return
        }

        let detailService = service
        let detailStore = store
        let detailClubID = clubID
        let detailBookID = clubBookID

        let coordinator = ClubReadingWithdrawalCoordinator(
            snapshot: snapshot,
            clubBookID: clubBookID,
            withdraw: { clubID, readingID, mutationID in
                try await detailService.withdrawReading(
                    clubID: clubID,
                    readingID: readingID,
                    mutationID: mutationID
                )
            },
            refresh: {
                try await detailService.fetchSnapshot(for: detailClubID)
            },
            installSnapshot: { updated in
                // This invalidates any older vault GET before publishing the response
                // or refresh, while preserving personal LibraryStore data untouched.
                _ = self.beginLoadGeneration()
                self.clubSnapshot = updated
                self.book = updated.books.first { $0.id == detailBookID }
                detailService.store(updated)
            },
            reloadLibrary: {
                await detailStore.reload()
            },
            refreshShared: {
                await self.refreshShared()
            }
        )

        guard coordinator.requestConfirmation() else { return }
        withdrawalCoordinator = coordinator
        isShowingWithdrawal = true
    }

    func beginArchive(_ book: APIClubBook) {
        guard let coordinator = makeManagementCoordinator(for: book),
              coordinator.requestArchiveConfirmation() else { return }
        managementCoordinator = coordinator
        isShowingBookManagement = true
    }

    func beginDelete(_ book: APIClubBook) {
        guard let coordinator = makeManagementCoordinator(for: book),
              coordinator.requestDeleteConfirmation() else { return }
        managementCoordinator = coordinator
        isShowingBookManagement = true
    }

    func beginUnarchive(_ book: APIClubBook) {
        guard let coordinator = makeManagementCoordinator(for: book),
              coordinator.requestMakeAvailable() else { return }
        managementCoordinator = coordinator
        isShowingBookManagement = true
        Task { await coordinator.executePending() }
    }

    private func makeManagementCoordinator(
        for book: APIClubBook
    ) -> ClubBookManagementCoordinator? {
        guard let snapshot = clubSnapshot,
              book.id == clubBookID,
              ClubBookManagementCapability.canManage(snapshot: snapshot) else {
            return nil
        }

        let detailService = service
        let detailStore = store
        let detailClubID = clubID
        let detailBookID = clubBookID

        return ClubBookManagementCoordinator(
            snapshot: snapshot,
            clubBookID: detailBookID,
            archive: { clubID, bookID, mutationID in
                try await detailService.archiveClubBook(
                    clubID: clubID,
                    clubBookID: bookID,
                    mutationID: mutationID
                )
            },
            unarchive: { clubID, bookID, mutationID in
                try await detailService.unarchiveClubBook(
                    clubID: clubID,
                    clubBookID: bookID,
                    mutationID: mutationID
                )
            },
            delete: { clubID, bookID, mutationID in
                try await detailService.deleteClubBook(
                    clubID: clubID,
                    clubBookID: bookID,
                    mutationID: mutationID
                )
            },
            refresh: {
                let refreshed = try await detailService.fetchSnapshot(for: detailClubID)
                // Reconcile only after this fresh collection response. An older
                // response that still has the previous state remains behind the
                // service's overlay/tombstone fence.
                return detailService.storeAuthoritative(
                    refreshed,
                    reconciledClubBookID: detailBookID,
                    deletedClubBookID: detailBookID
                )
            },
            installSnapshot: { updated in
                adoptManagementSnapshot(updated)
            },
            installReturnedBook: { returned in
                if let adopted = detailService.adoptReturnedClubBook(
                    returned,
                    clubID: detailClubID
                ) {
                    adoptManagementSnapshot(adopted)
                } else if let current = clubSnapshot,
                          let replaced = current.replacingClubBook(
                              returned,
                              matching: detailBookID
                          ) {
                    adoptManagementSnapshot(replaced)
                }
            },
            removeBook: {
                // The coordinator calls this only after the accepted DELETE has
                // passed both the authoritative club refresh and library reload.
                let removed = detailService.adoptDeletedClubBook(
                    clubID: detailClubID,
                    clubBookID: detailBookID
                ) ?? clubSnapshot?.removingClubBook(id: detailBookID)
                loadGeneration &+= 1
                clubSnapshot = removed
                self.book = nil
                isShowingBookManagement = false
                dismiss()
            },
            reloadLibrary: {
                await detailStore.reload()
            }
        )
    }

    private func adoptManagementSnapshot(_ updated: ClubSnapshot) {
        loadGeneration &+= 1
        let reconciled = service.store(updated)
        clubSnapshot = reconciled
        book = reconciled.books.first { $0.id == clubBookID }
    }
}
