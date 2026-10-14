import SwiftUI

extension ClubVaultView {
    var body: some View {
        BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.stackSm) {
            Group {
                if let book {
                    content(book)
                        .transition(.opacity)
                } else if let loadError {
                    loadFailureState(message: loadError)
                        .transition(.opacity)
                } else {
                    ClubVaultLoadingState(label: copy.clubVaultLoading)
                        .transition(.opacity)
                }
            }
            .animation(reduceMotion ? nil : BookclubMotion.standard, value: book?.id)
            .animation(reduceMotion ? nil : BookclubMotion.standard, value: loadError)
        }
        // The book's title is the screen title and it is set in the content, beside the
        // cover. Repeating it in the navigation bar would be the same words twice.
        .navigationTitle("")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            if let book, canManageClubBooks, book.typedState.isKnown {
                ToolbarItem(placement: .topBarTrailing) {
                    managementMenu(for: book)
                }
            }
        }
        .confirmationDialog(
            copy.clubBookFinishConfirm,
            isPresented: $isShowingFinishConfirmation,
            titleVisibility: .visible
        ) {
            Button(copy.clubBookFinishConfirm, role: .destructive) {
                Task { await finishClubBook() }
            }
        } message: {
            Text(copy.clubBookFinishBody)
        }
        .confirmationDialog(
            copy.clubBookGraceAction,
            isPresented: $isShowingGraceConfirmation,
            titleVisibility: .visible
        ) {
            Button(copy.clubBookGraceAction) {
                Task { await extendClubBookGrace() }
            }
        } message: {
            Text(copy.clubBookGraceBody)
        }
        .task(id: clubBookID) { await load() }
        .refreshable { await load() }
        .onAppear {
            guard book != nil else { return }
            Task { await load() }
        }
        .onChange(of: store.clubDataRevision) { _, _ in
            let revision = store.clubDataRefreshRevision(for: clubID)
            guard revision != lastClubDataRefreshRevision else { return }
            lastClubDataRefreshRevision = revision

            // LibraryStore has already installed the accepted personal response and
            // reconciled this Club's snapshot. Adopt that cache before refreshing the
            // separate shared-vault projection, so the page and Club-reading actions
            // move together without starting a second Club detail fan-out.
            _ = beginLoadGeneration()
            if let snapshot = service.snapshot(for: clubID) {
                clubSnapshot = snapshot
                book = snapshot.books.first { $0.id == clubBookID }
                loadError = book == nil ? copy.clubLoadFailed : nil
            }
            Task { @MainActor in
                _ = await refreshShared()
            }
        }
        .sheet(isPresented: $isEditingPage) {
            if let entry = localBook {
                BookPageSheet(entry: entry, copy: copy) { page, finish, readAt in
                    await savePage(page, readAt: readAt, finishing: finish, for: entry.id)
                }
                .bookclubSheet([.large])
            }
        }
        .sheet(item: $noteComposerContext) { context in
            ClubVaultNoteSheet(
                context: context,
                store: store,
                copy: copy,
                onSaved: { audience in
                    if let audience {
                        toasts.show(copy.bookNoteSaved(for: noteAudienceSummary(audience, options: context.audienceOptions)))
                    } else {
                        toasts.show(copy.clubVaultReviewUpdated)
                    }
                }
            )
            .bookclubSheet([.medium, .large])
        }
        .sheet(isPresented: safetyReportBinding(inEntriesSheet: false)) {
            safetyReportSheet
        }
        .sheet(isPresented: $isShowingAllEntries) {
            allEntriesSheet
        }
        .sheet(isPresented: $isShowingWithdrawal, onDismiss: {
            guard let coordinator = withdrawalCoordinator else { return }
            if coordinator.canDismiss {
                coordinator.cancel()
                withdrawalCoordinator = nil
            } else {
                isShowingWithdrawal = true
            }
        }) {
            if let coordinator = withdrawalCoordinator,
               let currentBook = book,
               let currentClub = clubSnapshot?.club {
                ClubReadingWithdrawalSheet(
                    bookTitle: currentBook.book.title,
                    clubName: currentClub.name,
                    copy: copy,
                    phase: coordinator.phase,
                    failure: coordinator.failure,
                    retryTarget: coordinator.retryTarget,
                    requiresExplicitResolution: coordinator.requiresExplicitResolution,
                    onConfirm: {
                        await coordinator.confirm()
                    },
                    onRetry: {
                        await coordinator.retry()
                    },
                    onCancel: {
                        coordinator.cancel()
                        isShowingWithdrawal = false
                        withdrawalCoordinator = nil
                    }
                )
            }
        }
        .sheet(isPresented: $isShowingBookManagement, onDismiss: {
            guard let coordinator = managementCoordinator else { return }
            if coordinator.cancel() {
                managementCoordinator = nil
            } else {
                isShowingBookManagement = true
            }
        }) {
            if let coordinator = managementCoordinator,
               let currentBook = book,
               let currentClub = clubSnapshot?.club {
                ClubBookManagementSheet(
                    bookTitle: currentBook.book.title,
                    clubName: currentClub.name,
                    copy: copy,
                    intent: coordinator.intent,
                    phase: coordinator.phase,
                    failure: coordinator.failure,
                    retryTarget: coordinator.retryTarget,
                    canDismiss: coordinator.canDismiss,
                    policy: coordinator.snapshot.clubBookPolicy,
                    isPastRead: currentBook.typedState == .pastRead,
                    canOfferArchiveAlternative: coordinator.canOfferArchiveAlternative,
                    onConfirm: {
                        await coordinator.confirm()
                    },
                    onRetry: {
                        await coordinator.retry()
                    },
                    onArchiveAlternative: {
                        _ = coordinator.requestArchiveAlternative()
                    },
                    onCancel: {
                        guard coordinator.cancel() else { return }
                        isShowingBookManagement = false
                        managementCoordinator = nil
                    }
                )
            }
        }
        .onChange(of: withdrawalCoordinator?.phase) { _, phase in
            guard phase == .succeeded,
                  let coordinator = withdrawalCoordinator else { return }

            switch coordinator.completionEvent {
            case .succeeded:
                toasts.show(copy.clubRemoveReadingSuccess)
            case .converged:
                toasts.show(copy.clubRemoveReadingConverged)
            default:
                break
            }

            isShowingWithdrawal = false
            Task { @MainActor in
                await Task.yield()
                accessibilityFocus = .personalProgress
            }
        }
        .onChange(of: managementCoordinator?.phase) { _, phase in
            guard let coordinator = managementCoordinator else { return }

            switch phase {
            case .succeeded:
                switch coordinator.completionEvent {
                case .archived:
                    toasts.show(copy.clubBookArchivedToast)
                case .unarchived:
                    toasts.show(copy.clubBookUnarchivedToast)
                case .deleted:
                    toasts.show(copy.clubBookDeletedToast)
                    isShowingBookManagement = false
                    dismiss()
                default:
                    break
                }

                if coordinator.completionEvent != .deleted {
                    isShowingBookManagement = false
                    Task { @MainActor in
                        await Task.yield()
                        accessibilityFocus = .bookState
                    }
                }
            case .deterministicFailure:
                // Unarchive failures and CLUB_BOOK_IN_USE are stable, focalizable
                // outcomes. Surface them in the same sheet without inventing a retry.
                isShowingBookManagement = true
            case .retryableFailure where coordinator.intent == .unarchive:
                // Unarchive starts directly from the menu, so only its failure needs
                // to present the retry surface after the request has already begun.
                isShowingBookManagement = true
            default:
                break
            }
        }
    }

    @ViewBuilder
    func content(_ book: APIClubBook) -> some View {
        let verdicts = ClubVaultVerdicts(shared: entries, viewerRating: localBook?.rating)

        VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
            header(book)

            if let shelfMutationError {
                BookclubNotice(text: shelfMutationError, tone: .error)
            }

            actions(book)

            if let personalMutationError {
                BookclubNotice(text: personalMutationError, isError: true)
            }

            if let localBook {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    BookclubSectionHeader(title: copy.clubVaultPersonalRatingTitle)
                    BookclubRatingStars(
                        rating: localBook.rating,
                        onChange: isPersonalMutationInFlight ? nil : { value in
                            saveRating(value, for: localBook.id)
                        },
                        accessibilityLabel: copy.clubVaultPersonalRatingTitle
                    )
                }
            }

            if viewerActiveReading != nil {
                ClubReadingWithdrawalAction(
                    bookTitle: book.book.title,
                    copy: copy,
                    action: beginWithdrawal
                )
                .disabled(managementIsWorking)
            }

            if isInitialLoad || vaultError == nil || !entries.isEmpty {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    BookclubSectionHeader(title: copy.clubVaultVerdictTitle)
                    if isInitialLoad {
                        ClubVaultVerdictLoading()
                            .bookclubSkeleton(label: copy.clubVaultLoading)
                    } else {
                        ClubVaultVerdict(verdicts: verdicts, copy: copy)
                    }
                }
            }

            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                notesSectionHeader

                Picker(copy.bookNotesTitle, selection: $vaultTab) {
                    Text(copy.bookTabNotes).tag(UserBookAnnotationKind.note)
                    Text(copy.bookTabReviews).tag(UserBookAnnotationKind.review)
                }
                .pickerStyle(.segmented)
                .accessibilityIdentifier("club.annotations.tab")

                if let notePreparationError {
                    BookclubNotice(text: notePreparationError, isError: true)
                }

                vault
            }

            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSectionHeader(title: copy.clubReactionsTitle)
                NavigationLink(value: AppRoute.reactions(
                    ReactionsRoute(
                        userBookID: localBook?.id,
                        clubID: clubID,
                        clubBookID: clubBookID,
                        initialScope: .club
                    )
                )) {
                    ClubReactionsCard(label: copy.reactionsSeeAll)
                }
                .buttonStyle(BookclubPressStyle())
                .accessibilityLabel(copy.reactionsSeeAll)
                .accessibilityHint(copy.reactionsOpenBody)
            }
        }
    }

    private func installShelfBook(_ returned: APIClubBook) {
        guard returned.id == clubBookID, returned.clubId == clubID else { return }
        book = returned
        if let adopted = service.adoptReturnedClubBook(returned, clubID: clubID) {
            clubSnapshot = adopted
        } else if let snapshot = service.snapshot(for: clubID),
                  let updated = snapshot.replacingClubBook(returned, matching: clubBookID) {
            clubSnapshot = service.store(updated)
        }
    }

    private func finishClubBook() async {
        guard canManageClubBooks,
              !isSharedReadingBook,
              book?.typedState == .available,
              !isShelfMutationInFlight else { return }
        isShelfMutationInFlight = true
        shelfMutationError = nil
        defer { isShelfMutationInFlight = false }
        let mutationID = finishMutationID ?? UUID().uuidString
        finishMutationID = mutationID
        do {
            let returned = try await service.finishClubBook(
                clubID: clubID,
                clubBookID: clubBookID,
                mutationID: mutationID
            )
            guard returned.id == clubBookID,
                  returned.clubId == clubID,
                  returned.typedState == .pastRead else {
                throw ClubServiceError.unavailable
            }
            installShelfBook(returned)
            finishMutationID = nil
            toasts.show(copy.clubBookFinishedToast)
            _ = await store.reload()
        } catch is CancellationError {
            return
        } catch {
            if !isRetryableShelfMutationError(error) {
                finishMutationID = nil
            }
            shelfMutationError = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.clubBookFinishBody)
        }
    }

    private func extendClubBookGrace() async {
        guard canManageClubBooks,
              !isSharedReadingBook,
              book?.typedState == .available,
              !isShelfMutationInFlight else { return }
        isShelfMutationInFlight = true
        shelfMutationError = nil
        defer { isShelfMutationInFlight = false }
        let mutationID = graceMutationID ?? UUID().uuidString
        graceMutationID = mutationID
        do {
            let returned = try await service.extendClubBookGrace(
                clubID: clubID,
                clubBookID: clubBookID,
                mutationID: mutationID
            )
            guard returned.id == clubBookID,
                  returned.clubId == clubID,
                  returned.typedState == .available else {
                throw ClubServiceError.unavailable
            }
            installShelfBook(returned)
            graceMutationID = nil
            toasts.show(copy.clubBookGraceToast)
        } catch is CancellationError {
            return
        } catch {
            if !isRetryableShelfMutationError(error) {
                graceMutationID = nil
            }
            shelfMutationError = localizedAPIErrorMessage(
                for: error,
                copy: copy,
                fallback: copy.clubBookGraceBody
            )
        }
    }
}
