import SwiftUI

/// One club book, and everything the club has said about it.
///
/// The club screen lists books; this is the room behind a book. It opens with the club's
/// number — the average, typeset large enough to be the point of the screen — then one
/// card per reader holding their stars and, in their own colour, whatever they wrote.
///
/// Two sources, on purpose. `GET /v1/clubs/{id}/club-books/{id}/shared` answers member
/// ratings and progress while the paginated annotations projection answers every note the
/// server allows in this ClubBook, including the viewer's explicitly shared notes. The
/// viewer's rating still comes from the library because the shared metadata omits it.
///
/// The club book itself is read from `ClubService`'s snapshot rather than fetched: coming
/// here from the club screen the cache always has it, so the common path costs exactly
/// one request. Only a cold entry pays for the shelf.
struct ClubVaultView: View {
    let clubID: String
    let clubBookID: String
    let store: LibraryStore
    let service: ClubService
    let bookSearchService: BookSearchService

    @Environment(AppSettings.self) private var settings
    @Environment(BookclubToastCenter.self) var toasts
    @Environment(\.dismiss) var dismiss
    @Environment(\.accessibilityReduceMotion) var reduceMotion

    @State var book: APIClubBook?
    @State var clubSnapshot: ClubSnapshot?
    @State var entries: [APIClubBookShared] = []
    /// `.task` runs after the first render, so a screen gated on "is a request in
    /// flight" paints one frame of "nobody has read this" before anything has been
    /// asked. True from construction until the first answer lands.
    @State var isInitialLoad = true
    @State var loadError: String?
    @State var vaultError: String?
    @State var pageError: String?
    @State var isShowingSafetyReport = false
    @State var safetyReportAnnotation: APIClubBookAnnotation?
    @State var isEditingPage = false
    @State var noteComposerContext: ClubVaultNoteContext?
    @State var vaultTab: UserBookAnnotationKind = .note
    @State var isShowingAllEntries = false
    @State var openedReview: OpenedClubReview?
    @State var allEntriesPage = 1
    @State var isPreparingNote = false
    /// Which of the two add buttons was tapped, so only that one shows the spinner.
    @State var preparingFromEmptyState = false
    @State var notePreparationError: String?
    @State var isPersonalMutationInFlight = false
    @State var personalMutationError: String?
    @State var withdrawalCoordinator: ClubReadingWithdrawalCoordinator?
    @State var isShowingWithdrawal = false
    @State var managementCoordinator: ClubBookManagementCoordinator?
    @State var isShowingBookManagement = false
    @State var isAddingToLibrary = false
    @State var addToLibraryError: String?
    @State var addToLibraryMutationID: String?
    @State var isShowingFinishConfirmation = false
    @State var isShowingGraceConfirmation = false
    @State var isShelfMutationInFlight = false
    @State var shelfMutationError: String?
    @State var finishMutationID: String?
    @State var graceMutationID: String?
    @State var loadGeneration: UInt64 = 0
    @State var lastClubDataRefreshRevision: UInt64 = 0
    @AccessibilityFocusState var accessibilityFocus: ClubVaultAccessibilityFocus?

    @MainActor
    init(
        clubID: String,
        clubBookID: String,
        store: LibraryStore,
        service: ClubService,
        bookSearchService: BookSearchService,
        initialSharedEntries: [APIClubBookShared]? = nil
    ) {
        self.clubID = clubID
        self.clubBookID = clubBookID
        self.store = store
        self.service = service
        self.bookSearchService = bookSearchService

        // A Club detail route normally starts with a loading state and hydrates its
        // cached snapshot in `.task`. Deterministic previews can provide the already
        // loaded shared rows so they exercise the same production content without a
        // network dependency or a first-frame skeleton.
        let cached = service.snapshot(for: clubID)
        _clubSnapshot = State(initialValue: cached)
        _book = State(initialValue: cached?.books.first { $0.id == clubBookID })
        _entries = State(initialValue: initialSharedEntries ?? [])
        _isInitialLoad = State(initialValue: initialSharedEntries == nil)
    }

    var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    /// The reader's own copy of this book, matched the same way the club book row
    /// matches it: by catalogue id, or by the external id when the library holds a row
    /// that came in from search rather than from the club.
    var localBook: LibraryBook? {
        guard let book else { return nil }
        return store.books.first {
            ($0.book.source == book.book.source && $0.book.id == book.book.id) ||
                ($0.book.source == book.book.source &&
                    $0.book.externalId != nil &&
                    $0.book.externalId == book.book.externalId)
        }
    }

    var viewerActiveReading: APIClubReading? {
        guard !isInitialLoad,
              let book,
              book.typedState != .pastRead else { return nil }
        return clubSnapshot?.viewerActiveReading(for: clubBookID)
    }

    var canManageClubBooks: Bool {
        ClubBookManagementCapability.canManage(snapshot: clubSnapshot)
    }

    var isSharedReadingBook: Bool {
        clubSnapshot?.club.readingMode == ClubReadingMode.sharedReading.rawValue
    }

    /// Pending is deliberately looked up separately from `viewerActiveReading`: the
    /// latter is the withdrawal projection and excludes pending rows by design. A
    /// pending row is the server-owned handoff to `start_new`/`import_existing`, so the
    /// vault must surface that decision before offering ordinary page controls.
    private var viewerPendingReading: APIClubReading? {
        guard !isInitialLoad,
              let book,
              book.typedState != .pastRead,
              let snapshot = clubSnapshot,
              snapshot.club.state == .open,
              let viewerMembership = snapshot.club.viewerMembership,
              viewerMembership.state == "active",
              let rosterMembership = snapshot.memberships.first(where: { $0.id == viewerMembership.id }),
              rosterMembership.state == "active",
              rosterMembership.role == viewerMembership.role else {
            return nil
        }
        return snapshot.readings.first {
            $0.clubBookId == clubBookID &&
                $0.clubMembershipId == viewerMembership.id &&
                $0.lifecycle == "pending" &&
                $0.outcome == nil
        }
    }

    var needsSharedReadingSelection: Bool {
        isSharedReadingBook && viewerPendingReading != nil
    }

    /// A ClubReading is already backed by a server-side personal record. A missing
    /// local record means the library projection is stale, so page editing must wait
    /// for it instead of creating a second unlinked record.
    var needsLibraryHydration: Bool {
        viewerActiveReading != nil && localBook?.record == nil
    }

    /// An empty match is only actionable after the shared library projection has
    /// reached a terminal state. A first-load failure or an in-flight reload cannot
    /// prove that this ClubBook is absent from the shelf.
    var libraryProjectionUnavailable: Bool {
        localBook == nil && (store.isInitialLoad || store.isLoading || store.loadFailed)
    }

    var managementIsWorking: Bool {
        managementCoordinator?.isWorking == true || isShelfMutationInFlight
    }

    var viewerMembershipID: String? {
        clubSnapshot?.club.viewerMembership?.id
    }

    /// One review per member: once the reader has one, the review tab edits it.
    private var viewerHasReview: Bool { localBook?.reviewAnnotation != nil }

    var addActionLabel: String {
        switch vaultTab {
        case .note: copy.clubVaultAddNote
        case .review: viewerHasReview ? copy.bookEditReviewShort : copy.clubVaultAddReview
        }
    }

    /// Members who have something to show on the selected tab. Rating-only members stay
    /// on Notes (as "still reading" / stars) so the roster does not vanish; the Reviews
    /// tab lists only those who wrote one.
    var tabEntries: [APIClubBookShared] {
        entries.filter { entry in
            let hasReview = entry.annotations.contains { $0.isReview && !$0.notesRestricted && $0.text != nil }
            switch vaultTab {
            case .review: return hasReview
            case .note: return !hasReview || entry.annotations.contains { !$0.isReview } || entry.annotations.isEmpty
            }
        }
    }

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
