import SwiftUI

extension ClubVaultView {
    var body: some View {
        BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.stackSm) {
            Group {
                if let book {
                    content(book)
                        .transition(.opacity)
                } else if let loadError {
                    ClubVaultLoadError(copy: copy, message: loadError) {
                        Task { await load() }
                    }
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
            ClubVaultToolbar(
                book: book,
                canManage: canManageClubBooks,
                copy: copy,
                isSharedReadingBook: isSharedReadingBook,
                isWorking: managementIsWorking,
                onFinish: { isShowingFinishConfirmation = true },
                onExtendGrace: { isShowingGraceConfirmation = true },
                onArchive: beginArchive,
                onUnarchive: beginUnarchive,
                onDelete: beginDelete
            )
        }
        .modifier(ClubVaultConfirmations(
            copy: copy,
            isShowingFinish: $isShowingFinishConfirmation,
            isShowingGrace: $isShowingGraceConfirmation,
            onFinish: { Task { await finishClubBook() } },
            onExtendGrace: { Task { await extendClubBookGrace() } }
        ))
        .task(id: clubBookID) { await load() }
        .refreshable { await load() }
        .onAppear {
            guard book != nil else { return }
            Task { await load() }
        }
        .onChange(of: store.clubDataRevision) { _, _ in
            adoptClubDataRevision()
        }
        .modifier(ClubVaultPersonalSheets(
            localBook: localBook,
            store: store,
            copy: copy,
            isEditingPage: $isEditingPage,
            noteComposerContext: $noteComposerContext,
            onSavePage: { entry, page, finish, readAt in
                await savePage(page, readAt: readAt, finishing: finish, for: entry.id)
            },
            onNoteSaved: { context, audience in
                if let audience {
                    toasts.show(copy.bookNoteSaved(for: noteAudienceSummary(audience, options: context.audienceOptions)))
                } else {
                    toasts.show(copy.clubVaultReviewUpdated)
                }
            }
        ))
        .modifier(ClubVaultEntrySheets(
            clubID: clubID,
            clubBookID: clubBookID,
            service: service,
            copy: copy,
            entries: tabEntries,
            kind: vaultTab,
            viewerMembershipID: viewerMembershipID,
            viewerRating: localBook?.rating,
            viewerTrackedPages: viewerActiveReading?.trackedPages,
            safetyReportAnnotation: safetyReportAnnotation,
            isShowingSafetyReport: $isShowingSafetyReport,
            isShowingAllEntries: $isShowingAllEntries,
            openedReview: $openedReview,
            page: $allEntriesPage,
            onReport: reportAnnotation
        ))
        .modifier(ClubVaultCoordinatorSheets(
            book: book,
            club: clubSnapshot?.club,
            copy: copy,
            withdrawalCoordinator: $withdrawalCoordinator,
            isShowingWithdrawal: $isShowingWithdrawal,
            managementCoordinator: $managementCoordinator,
            isShowingBookManagement: $isShowingBookManagement
        ))
        .onChange(of: withdrawalCoordinator?.phase) { _, phase in
            handleWithdrawalPhase(phase)
        }
        .onChange(of: managementCoordinator?.phase) { _, phase in
            handleManagementPhase(phase)
        }
    }

    private func content(_ book: APIClubBook) -> some View {
        let verdicts = ClubVaultVerdicts(shared: entries, viewerRating: localBook?.rating)

        return VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
            ClubVaultBookHeader(book: book, copy: copy, focus: $accessibilityFocus)

            if let shelfMutationError {
                BookclubNotice(text: shelfMutationError, tone: .error)
            }

            ClubVaultReaderActions(
                clubID: clubID,
                book: book,
                localBook: localBook,
                copy: copy,
                needsSharedReadingSelection: needsSharedReadingSelection,
                libraryProjectionUnavailable: libraryProjectionUnavailable,
                isLibraryLoading: store.isInitialLoad || store.isLoading,
                isLibraryReloading: store.isLoading,
                needsLibraryHydration: needsLibraryHydration,
                isAddingToLibrary: isAddingToLibrary,
                addToLibraryError: addToLibraryError,
                pageError: pageError,
                focus: $accessibilityFocus,
                onRetryLibrary: { Task { _ = await store.reload() } },
                onEditPage: {
                    pageError = nil
                    isEditingPage = true
                },
                onAddToLibrary: { Task { await addToLibrary(book) } }
            )

            if let personalMutationError {
                BookclubNotice(text: personalMutationError, isError: true)
            }

            if let localBook {
                ClubVaultPersonalRating(
                    rating: localBook.rating,
                    isSaving: isPersonalMutationInFlight,
                    copy: copy,
                    onChange: { saveRating($0, for: localBook.id) }
                )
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
                ClubVaultVerdictSection(isInitialLoad: isInitialLoad, verdicts: verdicts, copy: copy)
            }

            ClubVaultNotesSection(
                copy: copy,
                tab: $vaultTab,
                canAdd: localBook != nil,
                addLabel: addActionLabel,
                isPreparingFromHeader: isPreparingNote && !preparingFromEmptyState,
                preparationError: notePreparationError,
                isInitialLoad: isInitialLoad,
                errorMessage: vaultError,
                hasEntries: !entries.isEmpty,
                tabEntries: tabEntries,
                isPreparingFromEmptyState: isPreparingNote && preparingFromEmptyState,
                viewerMembershipID: viewerMembershipID,
                viewerRating: localBook?.rating,
                viewerTrackedPages: viewerActiveReading?.trackedPages,
                onAddFromHeader: { openComposer(fromEmptyState: false) },
                onAddFromEmptyState: { openComposer(fromEmptyState: true) },
                onViewMore: {
                    allEntriesPage = 1
                    isShowingAllEntries = true
                },
                onReport: reportAnnotation
            )

            ClubVaultReactionsLink(
                clubID: clubID,
                clubBookID: clubBookID,
                userBookID: localBook?.id,
                copy: copy
            )
        }
    }

    private func openComposer(fromEmptyState: Bool) {
        guard let localBook else { return }
        preparingFromEmptyState = fromEmptyState
        prepareNoteComposer(for: localBook, kind: vaultTab)
    }

    private func reportAnnotation(_ annotation: APIClubBookAnnotation) {
        safetyReportAnnotation = annotation
        isShowingSafetyReport = true
    }
}
