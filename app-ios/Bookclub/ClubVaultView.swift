import SwiftUI
import UIKit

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
    @Environment(BookclubToastCenter.self) private var toasts
    @Environment(\.dismiss) private var dismiss
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    @State private var book: APIClubBook?
    @State private var clubSnapshot: ClubSnapshot?
    @State private var entries: [APIClubBookShared] = []
    /// `.task` runs after the first render, so a screen gated on "is a request in
    /// flight" paints one frame of "nobody has read this" before anything has been
    /// asked. True from construction until the first answer lands.
    @State private var isInitialLoad = true
    @State private var loadError: String?
    @State private var vaultError: String?
    @State private var pageError: String?
    @State private var isShowingSafetyReport = false
    @State private var safetyReportAnnotation: APIClubBookAnnotation?
    @State private var isEditingPage = false
    @State private var noteComposerContext: ClubVaultNoteContext?
    @State private var vaultTab: UserBookAnnotationKind = .note
    @State private var isShowingAllEntries = false
    @State private var openedReview: OpenedClubReview?
    @State private var allEntriesPage = 1
    @State private var isPreparingNote = false
    /// Which of the two add buttons was tapped, so only that one shows the spinner.
    @State private var preparingFromEmptyState = false
    @State private var notePreparationError: String?
    @State private var isPersonalMutationInFlight = false
    @State private var personalMutationError: String?
    @State private var withdrawalCoordinator: ClubReadingWithdrawalCoordinator?
    @State private var isShowingWithdrawal = false
    @State private var managementCoordinator: ClubBookManagementCoordinator?
    @State private var isShowingBookManagement = false
    @State private var isAddingToLibrary = false
    @State private var addToLibraryError: String?
    @State private var addToLibraryMutationID: String?
    @State private var isShowingFinishConfirmation = false
    @State private var isShowingGraceConfirmation = false
    @State private var isShelfMutationInFlight = false
    @State private var shelfMutationError: String?
    @State private var finishMutationID: String?
    @State private var graceMutationID: String?
    @State private var loadGeneration: UInt64 = 0
    @State private var lastClubDataRefreshRevision: UInt64 = 0
    @AccessibilityFocusState private var accessibilityFocus: ClubVaultAccessibilityFocus?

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

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    /// The reader's own copy of this book, matched the same way the club book row
    /// matches it: by catalogue id, or by the external id when the library holds a row
    /// that came in from search rather than from the club.
    private var localBook: LibraryBook? {
        guard let book else { return nil }
        return store.books.first {
            ($0.book.source == book.book.source && $0.book.id == book.book.id) ||
                ($0.book.source == book.book.source &&
                    $0.book.externalId != nil &&
                    $0.book.externalId == book.book.externalId)
        }
    }

    private var viewerActiveReading: APIClubReading? {
        guard !isInitialLoad,
              let book,
              book.typedState != .pastRead else { return nil }
        return clubSnapshot?.viewerActiveReading(for: clubBookID)
    }

    private var canManageClubBooks: Bool {
        ClubBookManagementCapability.canManage(snapshot: clubSnapshot)
    }

    private var isSharedReadingBook: Bool {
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

    private var needsSharedReadingSelection: Bool {
        isSharedReadingBook && viewerPendingReading != nil
    }

    /// A ClubReading is already backed by a server-side personal record. A missing
    /// local record means the library projection is stale, so page editing must wait
    /// for it instead of creating a second unlinked record.
    private var needsLibraryHydration: Bool {
        viewerActiveReading != nil && localBook?.record == nil
    }

    /// An empty match is only actionable after the shared library projection has
    /// reached a terminal state. A first-load failure or an in-flight reload cannot
    /// prove that this ClubBook is absent from the shelf.
    private var libraryProjectionUnavailable: Bool {
        localBook == nil && (store.isInitialLoad || store.isLoading || store.loadFailed)
    }

    private var managementIsWorking: Bool {
        managementCoordinator?.isWorking == true || isShelfMutationInFlight
    }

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
    private func content(_ book: APIClubBook) -> some View {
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

    /// One review per member: once the reader has one, the review tab edits it.
    private var viewerHasReview: Bool { localBook?.reviewAnnotation != nil }

    private var addActionLabel: String {
        switch vaultTab {
        case .note: copy.clubVaultAddNote
        case .review: viewerHasReview ? copy.bookEditReviewShort : copy.clubVaultAddReview
        }
    }

    /// Members who have something to show on the selected tab. Rating-only members stay
    /// on Notes (as "still reading" / stars) so the roster does not vanish; the Reviews
    /// tab lists only those who wrote one.
    private var tabEntries: [APIClubBookShared] {
        entries.filter { entry in
            let hasReview = entry.annotations.contains { $0.isReview && !$0.notesRestricted && $0.text != nil }
            switch vaultTab {
            case .review: return hasReview
            case .note: return !hasReview || entry.annotations.contains { !$0.isReview } || entry.annotations.isEmpty
            }
        }
    }

    @ViewBuilder
    private var notesSectionHeader: some View {
        HStack(alignment: .firstTextBaseline, spacing: BookclubSpace.stackSm) {
            Image(systemName: "quote.bubble")
                .bookclubIcon(BookclubIcon.lg)
                .foregroundStyle(BookclubGrade.goldDeep)
                .accessibilityHidden(true)

            Text(copy.bookNotesTitle)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)
                .accessibilityAddTraits(.isHeader)

            Spacer(minLength: 0)

            if let localBook {
                Button {
                    preparingFromEmptyState = false
                    prepareNoteComposer(for: localBook, kind: vaultTab)
                } label: {
                    Text(addActionLabel)
                }
                .buttonStyle(
                    BookclubButtonStyle(
                        variant: .text,
                        size: .sm,
                        fullWidth: false,
                        isLoading: isPreparingNote && !preparingFromEmptyState
                    )
                )
                .accessibilityHint(copy.bookNoteAudienceTitle)
                .accessibilityIdentifier(vaultTab == .review ? "club.review.create" : "club.note.create")
            }
        }
    }

    /// Everything the reader can do with this book is one group, so it stacks on the
    /// component rhythm rather than the page-section rhythm that separates the header,
    /// the verdict, and the vault. Hierarchy stays in the variants: at most one solid
    /// action leads and its alternative sits directly beneath it, close enough to read
    /// as the same decision.
    @ViewBuilder
    private func actions(_ book: APIClubBook) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            if needsSharedReadingSelection {
                NavigationLink(value: AppRoute.sharedReading(clubID)) {
                    Label(copy.sharedReadingLinkProgress, systemImage: "link")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
                .accessibilityHint(copy.sharedReadingPending)
            }

            if libraryProjectionUnavailable {
                libraryProjectionRecovery
            } else if let localBook {
                if needsLibraryHydration {
                    libraryHydrationRecovery
                } else if !needsSharedReadingSelection {
                    if localBook.status == .completed || localBook.status == .abandoned {
                        NavigationLink(value: AppRoute.book(localBook.id)) {
                            Label(copy.bookStartAgain, systemImage: "book.closed")
                                .frame(maxWidth: .infinity)
                        }
                        .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md))
                    } else {
                        ClubVaultProgress(entry: localBook, copy: copy) {
                            pageError = nil
                            isEditingPage = true
                        }
                        .accessibilityFocused($accessibilityFocus, equals: .personalProgress)
                    }
                }
            } else if needsLibraryHydration {
                // A confirmed Club reading means the server already owns the
                // corresponding personal record. If the library refresh missed it,
                // never offer Add or a page editor that could create a second record.
                libraryHydrationRecovery
            } else {
                addToLibraryAction(for: book)
            }

            // The page editor lives in the progress card above, so its failure belongs
            // inside the same group instead of a page-section away from what failed.
            if let pageError {
                BookclubNotice(text: pageError, isError: true)
            }
        }
    }

    @ViewBuilder
    private var libraryProjectionRecovery: some View {
        if store.isInitialLoad || store.isLoading {
            Text(copy.libraryLoading)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .frame(maxWidth: .infinity, alignment: .leading)
        } else {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubNotice(text: copy.libraryLoadFailed, isError: true)
                Button(copy.libraryRetry) {
                    Task { _ = await store.reload() }
                }
                .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md))
            }
        }
    }

    /// Stale-projection recovery, shared by the two branches that can reach it.
    private var libraryHydrationRecovery: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubNotice(text: copy.libraryLoadFailed, isError: true)
            Button(copy.libraryRetry) {
                Task { _ = await store.reload() }
            }
            .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md))
            .disabled(store.isLoading)
        }
    }

    @ViewBuilder
    private func addToLibraryAction(for book: APIClubBook) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            if let addToLibraryError {
                BookclubNotice(text: addToLibraryError, isError: true)
            }

            Text(copy.clubVaultPersonalEditBody)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)

            Button {
                Task { await addToLibrary(book) }
            } label: {
                Text(isAddingToLibrary ? copy.clubVaultAddingToLibrary : copy.clubVaultAddToLibrary)
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(
                BookclubButtonStyle(
                    variant: needsSharedReadingSelection ? .tonal : .solid,
                    size: needsSharedReadingSelection ? .md : .lg,
                    isLoading: isAddingToLibrary
                )
            )
            .disabled(
                isAddingToLibrary ||
                    book.book.source != "google_books" ||
                    book.book.externalId?.isEmpty != false
            )
        }
    }

    private func header(_ book: APIClubBook) -> some View {
        HStack(alignment: .top, spacing: BookclubSpace.stackMd) {
            BookclubCover(title: book.book.title, url: book.book.coverURL, size: .hero)

            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                Text(book.book.title)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .fixedSize(horizontal: false, vertical: true)
                    .accessibilityFocused($accessibilityFocus, equals: .bookState)

                Text(book.book.authorLine)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                if book.typedState == .archived {
                    BookclubStatusBadge(label: copy.clubArchivedBook, tone: .neutral)
                } else if book.typedState == .pastRead {
                    BookclubStatusBadge(label: copy.clubReadingFinished, tone: .progress)
                } else if case .unknown = book.typedState {
                    BookclubStatusBadge(label: copy.clubBookStateUnavailable, tone: .neutral)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    @ViewBuilder
    private func managementMenu(for book: APIClubBook) -> some View {
        Menu {
            switch book.typedState {
            case .available:
                if !isSharedReadingBook {
                    Button(copy.clubBookFinishAction) {
                        isShowingFinishConfirmation = true
                    }
                    Button(copy.clubBookGraceAction) {
                        isShowingGraceConfirmation = true
                    }
                }
                Button(copy.clubBookArchiveAction) {
                    beginArchive(book)
                }
                Button(copy.clubBookDeleteAction, role: .destructive) {
                    beginDelete(book)
                }
            case .archived:
                Button(copy.clubBookUnarchiveAction) {
                    beginUnarchive(book)
                }
                Button(copy.clubBookDeleteAction, role: .destructive) {
                    beginDelete(book)
                }
            case .pastRead:
                Button(copy.clubBookDeleteAction, role: .destructive) {
                    beginDelete(book)
                }
            case .unknown:
                EmptyView()
            }
        } label: {
            Image(systemName: "ellipsis")
                .bookclubIcon(BookclubIcon.md)
                .foregroundStyle(BookclubColor.primary)
                .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
        }
        .disabled(managementIsWorking)
        .accessibilityLabel(
            copy.clubBookManagementMenuAccessibility(book.book.title, book.typedState)
        )
    }

    private func savePage(_ page: Int, readAt: PartialDate?, finishing: Bool, for bookID: String) async -> Bool {
        pageError = nil

        do {
            let updated = try await store.setPage(page, readAt: readAt, for: bookID)
            if finishing, updated?.isFinished != true {
                _ = try await store.transition(id: bookID, to: .complete)
            }
            await store.reload()
            toasts.show(copy.savedToast)
            return true
        } catch {
            pageError = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.bookUpdateFailed)
            return false
        }
    }

    private func saveRating(_ rating: Double?, for bookID: String) {
        guard !isPersonalMutationInFlight else { return }
        isPersonalMutationInFlight = true
        personalMutationError = nil
        Task { @MainActor in
            defer { isPersonalMutationInFlight = false }
            do {
                _ = try await store.setRating(rating, for: bookID)
                toasts.show(copy.savedToast)
            } catch is CancellationError {
                return
            } catch {
                personalMutationError = localizedAPIErrorMessage(
                    for: error,
                    copy: copy,
                    fallback: copy.bookUpdateFailed
                )
            }
        }
    }

    private func prepareNoteComposer(for entry: LibraryBook, kind: UserBookAnnotationKind) {
        guard !isPreparingNote, !isPersonalMutationInFlight, let currentBook = book else { return }
        isPreparingNote = true
        notePreparationError = nil

        Task { @MainActor in
            defer { isPreparingNote = false }
            do {
                // A summary may carry a legacy notes array without the stable annotation
                // identities required by the create operation. Always hydrate that detail
                // before the Club vault can publish a note.
                if entry.userBook.annotations == nil {
                    try await store.loadBookDetails(id: entry.id)
                }
                guard let hydrated = store.book(id: entry.id), hydrated.userBook.annotations != nil else {
                    throw BookNoteDeletionError.unavailable
                }

                let options = await store.annotationAudienceOptions(for: hydrated.book)
                noteComposerContext = ClubVaultNoteContext(
                    book: currentBook,
                    userBookID: hydrated.id,
                    clubID: clubID,
                    clubBookID: clubBookID,
                    clubName: clubSnapshot?.club.name,
                    kind: kind,
                    editing: kind == .review ? hydrated.reviewAnnotation : nil,
                    initialRating: hydrated.rating,
                    audienceOptions: options,
                    initialAudience: clubVaultDefaultNoteAudience(
                        options: options,
                        currentClubBookID: clubBookID
                    )
                )
            } catch is CancellationError {
                return
            } catch {
                notePreparationError = localizedAPIErrorMessage(
                    for: error,
                    copy: copy,
                    fallback: copy.bookLoadFailed
                )
            }
        }
    }

    private func noteAudienceSummary(
        _ audience: UserBookAnnotationAudience,
        options: [ClubBookAudienceOption]
    ) -> String {
        switch audience.visibility {
        case .allClubs:
            return copy.bookNoteAudienceAllClubs
        case .private, .unknown:
            return copy.bookNoteAudiencePrivate
        case .club:
            let names = options
                .filter { audience.clubBookIDs.contains($0.clubBookID) }
                .map(\.clubName)
            if names.count == 1, let name = names.first { return name }
            return copy.bookNoteAudiencePerClub + " (\(audience.clubBookIDs.count))"
        }
    }

    private func addToLibrary(_ book: APIClubBook) async {
        guard !isAddingToLibrary,
              localBook == nil,
              book.book.source == "google_books",
              let externalID = book.book.externalId,
              !externalID.isEmpty else { return }

        isAddingToLibrary = true
        addToLibraryError = nil
        let mutationID = addToLibraryMutationID ?? UUID().uuidString
        addToLibraryMutationID = mutationID
        defer { isAddingToLibrary = false }

        do {
            let userBook = try await bookSearchService.addToLibrary(
                externalId: externalID,
                mutationID: mutationID
            )
            store.insert(userBook)
            addToLibraryMutationID = nil
            toasts.show(copy.savedToast)
        } catch is CancellationError {
            return
        } catch {
            addToLibraryError = localizedAPIErrorMessage(
                for: error,
                copy: copy,
                fallback: copy.searchAddFailed
            )
        }
    }

    @ViewBuilder
    private var vault: some View {
        if isInitialLoad {
            ClubVaultLoadingRows(label: copy.clubVaultLoading)
        } else if let vaultError, entries.isEmpty {
            BookclubNotice(text: vaultError, isError: true)
        } else {
            VStack(spacing: BookclubSpace.gutter) {
                if let vaultError {
                    BookclubNotice(text: vaultError, isError: true)
                }
                if tabEntries.isEmpty {
                    BookclubEmptyState(
                        title: vaultTab == .review ? copy.clubVaultReviewsEmptyTitle : copy.clubVaultEmptyTitle,
                        message: vaultTab == .review ? copy.clubVaultReviewsEmptyBody : copy.clubVaultEmptyBody,
                        glyph: vaultTab == .review ? "star.bubble" : "quote.bubble",
                        accent: vaultTab == .review ? .lagoon : .amber
                    ) {
                        if let localBook {
                            Button(addActionLabel) {
                                preparingFromEmptyState = true
                                prepareNoteComposer(for: localBook, kind: vaultTab)
                            }
                            .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md, isLoading: isPreparingNote && preparingFromEmptyState))
                        }
                    }
                } else {
                    let viewerMembershipID = clubSnapshot?.club.viewerMembership?.id
                    let viewerTrackedPages = viewerActiveReading?.trackedPages
                    ForEach(tabEntries.prefix(1)) { entry in
                        ClubVaultEntry(
                            entry: entry,
                            kind: vaultTab,
                            copy: copy,
                            isViewer: entry.membershipId == viewerMembershipID,
                            viewerRating: localBook?.rating,
                            viewerTrackedPages: viewerTrackedPages,
                            onReport: reportAnnotation
                        )
                    }
                    if tabEntries.count > 1 {
                        Button(copy.bookViewMore) {
                            allEntriesPage = 1
                            isShowingAllEntries = true
                        }
                        .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md))
                        .accessibilityIdentifier("club.annotations.view-more")
                    }
                }
            }
        }
    }

    @ViewBuilder
    private func loadFailureState(message: String) -> some View {
        BookclubEmptyState(
            title: copy.clubLoadFailedTitle,
            message: message,
            glyph: "book.closed",
            accent: .lagoon
        ) {
            Button(copy.clubRetry) { Task { await load() } }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
        }
    }

    /// A report opens from whichever sheet is on top, since a sheet cannot stack from its parent.
    private func safetyReportBinding(inEntriesSheet: Bool) -> Binding<Bool> {
        Binding(
            get: { isShowingSafetyReport && isShowingAllEntries == inEntriesSheet },
            set: { isShowingSafetyReport = $0 }
        )
    }

    @ViewBuilder
    private var safetyReportSheet: some View {
        if let annotation = safetyReportAnnotation {
            SafetyReportSheet(
                target: .sharedNote(
                    clubID: clubID,
                    clubBookID: clubBookID,
                    membershipID: annotation.membershipId,
                    annotationID: annotation.annotationId
                ),
                service: service.contractService
            )
        }
    }

    private static let entriesPageSize = 5

    private var allEntriesPageCount: Int {
        max(1, (tabEntries.count + Self.entriesPageSize - 1) / Self.entriesPageSize)
    }

    /// Every member's entry for the selected tab, five per page, so the club page itself
    /// only ever shows one.
    private var allEntriesSheet: some View {
        let page = min(max(allEntriesPage, 1), allEntriesPageCount)
        let start = (page - 1) * Self.entriesPageSize
        let pageEntries = Array(tabEntries.dropFirst(start).prefix(Self.entriesPageSize))
        let viewerMembershipID = clubSnapshot?.club.viewerMembership?.id
        return NavigationStack {
            ScrollViewReader { proxy in
                BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.stackSm) {
                    VStack(alignment: .leading, spacing: BookclubSpace.gutter) {
                        Color.clear.frame(height: 0).id("club.entries.sheet.top")
                        ForEach(pageEntries) { entry in
                            ClubVaultEntry(
                                entry: entry,
                                kind: vaultTab,
                                copy: copy,
                                isViewer: entry.membershipId == viewerMembershipID,
                                viewerRating: localBook?.rating,
                                viewerTrackedPages: viewerActiveReading?.trackedPages,
                                reviewDisplay: .preview(open: { annotation in
                                    openedReview = OpenedClubReview(entry: entry, annotationID: annotation.id)
                                }),
                                onReport: reportAnnotation
                            )
                        }
                        if allEntriesPageCount > 1 {
                            entriesPager(page: page)
                        }
                    }
                }
                .onChange(of: allEntriesPage) {
                    proxy.scrollTo("club.entries.sheet.top", anchor: .top)
                }
            }
            .navigationTitle(vaultTab == .review ? copy.bookTabReviews : copy.bookTabNotes)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(copy.bookNoteAudienceDone) { isShowingAllEntries = false }
                }
            }
        }
        .sheet(isPresented: safetyReportBinding(inEntriesSheet: true)) {
            safetyReportSheet
        }
        .sheet(item: $openedReview) { opened in
            openedReviewSheet(opened)
        }
        .bookclubSheet([.large])
        .accessibilityIdentifier("club.entries.sheet")
    }

    private func openedReviewSheet(_ opened: OpenedClubReview) -> some View {
        let viewerMembershipID = clubSnapshot?.club.viewerMembership?.id
        return NavigationStack {
            BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.stackSm) {
                ClubVaultEntry(
                    entry: opened.entry,
                    kind: .review,
                    copy: copy,
                    isViewer: opened.entry.membershipId == viewerMembershipID,
                    viewerRating: localBook?.rating,
                    viewerTrackedPages: viewerActiveReading?.trackedPages,
                    reviewDisplay: .full(annotationID: opened.annotationID),
                    onReport: reportAnnotation
                )
            }
            .navigationTitle(copy.bookTabReviews)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(copy.bookNoteAudienceDone) { openedReview = nil }
                }
            }
        }
        .bookclubSheet([.large])
        .accessibilityIdentifier("club.review.sheet")
    }

    private func entriesPager(page: Int) -> some View {
        let previous = Button { allEntriesPage = page - 1 } label: {
            Label(copy.communityNotesPreviousPage, systemImage: "chevron.left")
        }
        .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md, fullWidth: false))
        .disabled(page <= 1)
        .accessibilityIdentifier("club.entries.previous")
        let label = Text(copy.homePageOf(page, allEntriesPageCount))
            .bookclubText(.labelBold)
            .foregroundStyle(BookclubColor.onSurfaceVariant)
            .frame(maxWidth: .infinity)
            .accessibilityIdentifier("club.entries.page")
        let next = Button { allEntriesPage = page + 1 } label: {
            Label(copy.communityNotesNextPage, systemImage: "chevron.right")
                .labelStyle(.titleAndIcon)
        }
        .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md, fullWidth: false))
        .disabled(page >= allEntriesPageCount)
        .accessibilityIdentifier("club.entries.next")
        return ViewThatFits(in: .horizontal) {
            HStack(spacing: BookclubSpace.stackSm) {
                previous
                label
                next
            }
            VStack(spacing: BookclubSpace.stackSm) {
                label
                HStack(spacing: BookclubSpace.stackSm) {
                    previous
                    next
                }
            }
        }
    }

    private func reportAnnotation(_ annotation: APIClubBookAnnotation) {
        safetyReportAnnotation = annotation
        isShowingSafetyReport = true
    }

    private func beginLoadGeneration() -> UInt64 {
        loadGeneration &+= 1
        return loadGeneration
    }

    /// The detail snapshot and shared vault are both fenced by one generation. A
    /// response that began before a confirmed withdrawal cannot repaint the action
    /// as active after the 200 response has been installed.
    private func load() async {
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
    private func refreshShared() async -> Bool {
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

    private func beginWithdrawal() {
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

    private func beginArchive(_ book: APIClubBook) {
        guard let coordinator = makeManagementCoordinator(for: book),
              coordinator.requestArchiveConfirmation() else { return }
        managementCoordinator = coordinator
        isShowingBookManagement = true
    }

    private func beginDelete(_ book: APIClubBook) {
        guard let coordinator = makeManagementCoordinator(for: book),
              coordinator.requestDeleteConfirmation() else { return }
        managementCoordinator = coordinator
        isShowingBookManagement = true
    }

    private func beginUnarchive(_ book: APIClubBook) {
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

func isRetryableShelfMutationError(_ error: Error) -> Bool {
    if error is URLError { return true }
    if case APIClientError.transport = error { return true }
    return false
}

func safetyReportSubmissionMessage(for error: Error, copy: BookclubCopy) -> String {
    guard case let APIClientError.http(status, _, _) = error else {
        return copy.safetyReportFailed
    }
    switch status {
    case 400: return copy.safetyReportBadRequest
    case 403: return copy.safetyReportForbidden
    case 404: return copy.safetyReportNotFound
    case 409: return copy.safetyReportConflict
    case 429: return copy.safetyReportRateLimited
    default: return copy.safetyReportFailed
    }
}

private enum ClubVaultAccessibilityFocus: Hashable {
    case personalProgress
    case bookState
}

/// The local sheet identity is intentionally made from the current UserBook and
/// ClubBook. The sheet is a child of the vault, so saving never changes the route or
/// the scroll position behind it.
private struct ClubVaultNoteContext: Identifiable {
    let book: APIClubBook
    let userBookID: String
    let clubID: String
    let clubBookID: String
    let clubName: String?
    let kind: UserBookAnnotationKind
    /// The reader's existing review, when this sheet edits it instead of creating one.
    let editing: APIUserBookAnnotation?
    let initialRating: Double?
    let audienceOptions: [ClubBookAudienceOption]
    let initialAudience: UserBookAnnotationAudience

    var id: String { "\(userBookID):\(clubBookID):\(kind.rawValue)" }
}

/// A Club-local note starts scoped to this Club only when the server has confirmed
/// that this concrete ClubBook is an eligible audience target. Otherwise the safe
/// Library default remains all clubs; a closed/restricted/unknown Club must not be
/// smuggled into an explicit audience just because the reader is viewing its cache.
func clubVaultDefaultNoteAudience(
    options: [ClubBookAudienceOption],
    currentClubBookID: String
) -> UserBookAnnotationAudience {
    options.contains(where: { $0.clubBookID == currentClubBookID })
        ? .selectedClubs([currentClubBookID])
        : .allClubs
}

private struct ClubVaultNoteSheet: View {
    private enum AudienceMode: Hashable {
        case allClubs
        case privateNotes
        case perClub
    }

    let context: ClubVaultNoteContext
    let store: LibraryStore
    let copy: BookclubCopy
    /// Nil when an existing review's text was edited (no audience was chosen).
    let onSaved: (UserBookAnnotationAudience?) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var draft: String
    @State private var rating: Double?
    @State private var audienceMode: AudienceMode
    @State private var selectedClubBookIDs: Set<String>
    @State private var sharesWithCommunity = false
    @State private var isSaving = false
    @State private var errorMessage: String?
    @State private var isConfirmingDiscard = false

    init(
        context: ClubVaultNoteContext,
        store: LibraryStore,
        copy: BookclubCopy,
        onSaved: @escaping (UserBookAnnotationAudience?) -> Void
    ) {
        self.context = context
        _draft = State(initialValue: context.editing?.text ?? "")
        _rating = State(initialValue: context.initialRating)
        self.store = store
        self.copy = copy
        self.onSaved = onSaved

        switch context.initialAudience.visibility {
        case .allClubs:
            _audienceMode = State(initialValue: .allClubs)
        case .private:
            _audienceMode = State(initialValue: .privateNotes)
        case .club, .unknown:
            _audienceMode = State(initialValue: .perClub)
        }
        _selectedClubBookIDs = State(initialValue: Set(context.initialAudience.clubBookIDs))
    }

    private var trimmedDraft: String {
        draft.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    private var audience: UserBookAnnotationAudience? {
        switch audienceMode {
        case .allClubs:
            return .allClubs
        case .privateNotes:
            return .private
        case .perClub:
            let selection = UserBookAnnotationAudience.selectedClubs(Array(selectedClubBookIDs))
            return selection.isValid ? selection : nil
        }
    }

    private var isEditing: Bool { context.editing != nil }
    private var isReview: Bool { context.kind == .review }

    private var sheetTitle: String {
        switch (isEditing, context.kind) {
        case (true, _): copy.bookReviewEdit
        case (false, .review): copy.bookNewReviewTitle
        case (false, .note): copy.bookNewNoteTitle
        }
    }

    private var canSave: Bool {
        !trimmedDraft.isEmpty &&
            trimmedDraft.unicodeScalars.count <= context.kind.characterLimit &&
            (isEditing || audience != nil) &&
            !isSaving
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
                    contextCard

                    if isReview {
                        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                            Text(copy.bookRatingTitle)
                                .bookclubText(.labelBold)
                                .foregroundStyle(BookclubColor.onSurface)
                            BookclubRatingStars(
                                rating: rating,
                                onChange: isSaving ? nil : { rating = $0 },
                                accessibilityLabel: copy.bookRatingTitle
                            )
                        }
                    }

                    if !isEditing {
                    VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                        Text(copy.bookNoteAudienceTitle)
                            .bookclubText(.labelBold)
                            .foregroundStyle(BookclubColor.onSurface)

                        Picker(copy.bookNoteAudienceTitle, selection: $audienceMode) {
                            Text(copy.bookNoteAudienceAllClubs).tag(AudienceMode.allClubs)
                            Text(copy.bookNoteAudiencePrivate).tag(AudienceMode.privateNotes)
                            Text(copy.bookNoteAudiencePerClub).tag(AudienceMode.perClub)
                        }
                        .pickerStyle(.menu)
                        .accessibilityLabel(copy.bookNoteAudienceTitle)
                        .accessibilityValue(audienceDescription)

                        if audienceMode == .perClub {
                            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                                if context.audienceOptions.isEmpty {
                                    Text(copy.bookNoteAudienceNoClubs)
                                        .bookclubText(.bodyMd)
                                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                                } else {
                                    ForEach(context.audienceOptions) { option in
                                        Toggle(
                                            option.clubName,
                                            isOn: Binding(
                                                get: { selectedClubBookIDs.contains(option.clubBookID) },
                                                set: { isSelected in
                                                    if isSelected {
                                                        selectedClubBookIDs.insert(option.clubBookID)
                                                    } else {
                                                        selectedClubBookIDs.remove(option.clubBookID)
                                                    }
                                                }
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        if audienceMode != .privateNotes {
                            VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                                Toggle(copy.shareWithCommunityLabel, isOn: $sharesWithCommunity)
                                    .bookclubText(.labelBold)
                                    .tint(BookclubColor.primary)
                                    .disabled(isSaving)
                                    .accessibilityIdentifier("note.share-community.draft")
                                Text(copy.shareWithCommunityHelp)
                                    .bookclubText(.labelSm)
                                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                                    .fixedSize(horizontal: false, vertical: true)
                            }
                        }
                    }
                    }

                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        Text(isReview ? copy.bookReviewLabel : copy.bookNotePlaceholder)
                            .bookclubText(.labelBold)
                            .foregroundStyle(BookclubColor.onSurface)

                        TextEditor(text: $draft)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurface)
                            .frame(minHeight: 132)
                            .padding(BookclubSpace.s1)
                            .background(BookclubColor.surfaceContainerHigh)
                            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
                            .accessibilityLabel(isReview ? copy.bookReviewPlaceholder : copy.bookNotePlaceholder)
                            .accessibilityIdentifier("club.note.composer.text")

                        Text(copy.bookTextCounter(count: trimmedDraft.unicodeScalars.count, max: context.kind.characterLimit))
                            .bookclubText(.labelSm)
                            .foregroundStyle(
                                trimmedDraft.unicodeScalars.count > context.kind.characterLimit
                                    ? BookclubColor.error : BookclubColor.onSurfaceVariant
                            )
                            .monospacedDigit()
                            .frame(maxWidth: .infinity, alignment: .trailing)
                    }

                    if let errorMessage {
                        BookclubNotice(text: errorMessage, isError: true)
                    }
                }
                .padding(.horizontal, BookclubSpace.gutter)
                .padding(.vertical, BookclubSpace.stackMd)
            }
            .scrollDismissesKeyboard(.interactively)
            .background { BookclubNookArtBackground() }
            .navigationTitle(sheetTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(copy.bookCancel) { requestDismissal() }
                        .disabled(isSaving)
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(copy.bookNoteSave) { Task { await save() } }
                        .disabled(!canSave)
                }
            }
            .interactiveDismissDisabled(isSaving || !trimmedDraft.isEmpty)
            .confirmationDialog(
                copy.bookNoteDiscardTitle,
                isPresented: $isConfirmingDiscard,
                titleVisibility: .visible
            ) {
                Button(copy.bookNoteDiscard, role: .destructive) { dismiss() }
                Button(copy.bookCancel, role: .cancel) {}
            } message: {
                Text(copy.bookNoteDiscardBody)
            }
        }
    }

    private var contextCard: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            HStack(alignment: .top, spacing: BookclubSpace.stackMd) {
                BookclubCover(title: context.book.book.title, url: context.book.book.coverURL, size: .sm)
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(context.book.book.title)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)
                        .fixedSize(horizontal: false, vertical: true)
                    Text(context.book.book.authorLine)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                    if let clubName = context.clubName {
                        Text(clubName)
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .accessibilityElement(children: .combine)
    }

    private var audienceDescription: String {
        switch audienceMode {
        case .allClubs:
            return copy.bookNoteAudienceAllClubs
        case .privateNotes:
            return copy.bookNoteAudiencePrivate
        case .perClub:
            let names = context.audienceOptions
                .filter { selectedClubBookIDs.contains($0.clubBookID) }
                .map(\.clubName)
            if names.count == 1, let name = names.first { return name }
            return copy.bookNoteAudiencePerClub + " (\(selectedClubBookIDs.count))"
        }
    }

    private func requestDismissal() {
        if trimmedDraft.isEmpty {
            dismiss()
        } else {
            isConfirmingDiscard = true
        }
    }

    private func save() async {
        guard canSave else { return }
        isSaving = true
        errorMessage = nil
        do {
            guard store.book(id: context.userBookID)?.userBook.annotations != nil else {
                throw BookNoteDeletionError.unavailable
            }
            if isReview, rating != context.initialRating {
                _ = try await store.setRating(rating, for: context.userBookID)
            }
            if let editing = context.editing {
                _ = try await store.updateAnnotationText(
                    trimmedDraft,
                    annotationID: editing.annotationId,
                    for: context.userBookID
                )
                onSaved(nil)
            } else if let audience {
                _ = try await store.addNote(
                    trimmedDraft,
                    kind: context.kind,
                    for: context.userBookID,
                    audience: audience,
                    sharedWithCommunity: sharesWithCommunity
                )
                onSaved(audience)
            }
            dismiss()
        } catch is CancellationError {
            isSaving = false
            return
        } catch {
            errorMessage = localizedAPIErrorMessage(
                for: error,
                copy: copy,
                fallback: copy.bookUpdateFailed
            )
            isSaving = false
        }
    }
}

/// Where the club landed, counted once.
///
/// The viewer's own rating is folded in: this is the club's number, and the reader is in
/// the club. Halves round to the nearest rung for the rail — a 3.5 is drawn on 4 — while
/// the average keeps them, because that is where the halves show up as anything.
private struct ClubVaultVerdicts {
    /// Counts per rung, index 0 for one star through index 4 for five.
    let histogram: [Int]
    let count: Int
    let average: Double
    /// Highest rating minus lowest. Zero means the club agreed, which is news.
    let spread: Double

    init(shared: [APIClubBookShared], viewerRating: Double?) {
        var histogram = [Int](repeating: 0, count: 5)
        var total: Double = 0
        var count = 0
        var lowest = Double.greatestFiniteMagnitude
        var highest = -Double.greatestFiniteMagnitude

        for rating in shared.compactMap(\.rating) + [viewerRating].compactMap({ $0 }) {
            let rung = min(5, max(1, Int(rating.rounded())))
            histogram[rung - 1] += 1
            total += rating
            count += 1
            lowest = min(lowest, rating)
            highest = max(highest, rating)
        }

        self.histogram = histogram
        self.count = count
        average = count == 0 ? 0 : total / Double(count)
        spread = count == 0 ? 0 : highest - lowest
    }
}

/// The club's number, the club's mood, and how the club got there.
private struct ClubVaultVerdict: View {
    let verdicts: ClubVaultVerdicts
    let copy: BookclubCopy

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                if verdicts.count > 0 {
                    HStack(alignment: .lastTextBaseline, spacing: BookclubSpace.stackSm) {
                        BookclubGradeNumeral(value: verdicts.average)

                        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                            Text(copy.clubVaultOutOfFive)
                                .bookclubText(.labelSm)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)

                            Text(copy.clubVaultVerdicts(verdicts.count))
                                .bookclubText(.labelBold)
                                .foregroundStyle(BookclubColor.onSurface)
                        }

                        Spacer(minLength: 0)
                    }
                    .accessibilityElement(children: .combine)
                } else {
                    Text(copy.clubVaultUnrated)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }

                // The one line on the screen that is not a fact the reader could have
                // worked out. It is also the whole reason the average is worth showing:
                // a club that agrees and a club that has split are different news.
                Text(copy.clubVaultMood(
                    count: verdicts.count,
                    average: verdicts.average,
                    spread: verdicts.spread
                ))
                .bookclubText(.headlineSm)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)

                // One reader is not a distribution.
                if verdicts.count >= 2 {
                    ClubVaultSpread(histogram: verdicts.histogram, copy: copy)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}

/// Five bars, one per rung, in the rung's own gold. A club's taste has a shape, and this
/// is the only place in the app that draws it.
private struct ClubVaultSpread: View {
    let histogram: [Int]
    let copy: BookclubCopy

    private var tallest: Int { max(1, histogram.max() ?? 1) }

    var body: some View {
        HStack(alignment: .bottom, spacing: BookclubSpace.s1) {
            ForEach(Array(histogram.enumerated()), id: \.offset) { index, count in
                let star = index + 1

                VStack(spacing: BookclubSpace.s1) {
                    // Bottom-aligned inside a fixed track, so the bars share a floor and
                    // the tallest is always the full height rather than a fraction of a
                    // number the reader cannot see.
                    ZStack(alignment: .bottom) {
                        Color.clear

                        RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                            .fill(
                                count > 0
                                    ? BookclubGrade.style(forStar: star)
                                    : AnyShapeStyle(BookclubColor.surfaceContainerHigh)
                            )
                            .frame(
                                height: count > 0
                                    ? BookclubSpace.s6 * CGFloat(count) / CGFloat(tallest)
                                    : BookclubRadius.ghostBorder
                            )
                    }
                    .frame(height: BookclubSpace.s6)

                    Text(star.formatted())
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .monospacedDigit()
                }
                .frame(maxWidth: .infinity)
                .accessibilityElement(children: .ignore)
                .accessibilityLabel(copy.clubVaultStarCount(star, count))
            }
        }
    }
}

/// The viewer's progress stays at the top of the vault, before the club's verdicts.
/// It is the same control as the personal book screen: a mint dial, one page readout,
/// and a single tap target that opens the page sheet. The vault still owns the notes and
/// rating below, so adding this does not move or duplicate any of that club data.
private struct ClubVaultProgress: View {
    let entry: LibraryBook
    let copy: BookclubCopy
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            BookclubCard(
                padding: BookclubSpace.cardPadding,
                fill: BookclubColor.tertiaryTint10
            ) {
                HStack(spacing: BookclubSpace.gutter) {
                    BookclubReadingDial(
                        page: entry.hasStarted ? entry.currentPage : nil,
                        pageCount: entry.pageCount,
                        label: copy.bookUpdatePrompt,
                        showsPercent: true
                    )

                    VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                        Text(entry.hasStarted ? copy.bookUpdatePrompt : copy.bookStartPrompt)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .multilineTextAlignment(.leading)
                            .fixedSize(horizontal: false, vertical: true)

                        if entry.hasStarted {
                            Text(copy.homePageOf(entry.currentPage, entry.pageCount))
                                .bookclubText(.bodyMd)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                                .monospacedDigit()
                                .contentTransition(.numericText(value: Double(entry.currentPage)))
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)

                    Image(systemName: "chevron.right")
                        .bookclubIcon(BookclubIcon.xs)
                        .foregroundStyle(BookclubColor.tertiary)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityHint(copy.bookUpdatePrompt)
    }
}

/// How a review is laid out: clamped on the club page, a short tappable preview in the
/// View more list, or the whole text in the detail sheet the preview opens.
private enum ClubReviewDisplay {
    case inline
    case preview(open: (APIClubBookAnnotation) -> Void)
    case full(annotationID: String)
}

private extension ClubReviewDisplay {
    var isFull: Bool { if case .full = self { true } else { false } }
    var openAction: ((APIClubBookAnnotation) -> Void)? {
        if case .preview(let open) = self { open } else { nil }
    }
}

private struct OpenedClubReview: Identifiable {
    let entry: APIClubBookShared
    let annotationID: String
    var id: String { annotationID }
}

/// One member's verdict: who, how far, what they gave it, what they wrote.
private struct ClubVaultEntry: View {
    let entry: APIClubBookShared
    let kind: UserBookAnnotationKind
    let copy: BookclubCopy
    let isViewer: Bool
    let viewerRating: Double?
    let viewerTrackedPages: Int?
    var reviewDisplay: ClubReviewDisplay = .inline
    let onReport: (APIClubBookAnnotation) -> Void

    private var name: String {
        entry.user.isRestricted
            ? copy.clubMemberRestrictedFallback
            : (entry.user.name ?? copy.clubMemberFallback)
    }

    /// Hashed from the name, so a member's notes are the same colour as the initials in
    /// their avatar and the same colour on every launch.
    private var accent: BookclubAccent { BookclubAccent.forKey(name) }
    private var displayedRating: Double? { isViewer ? viewerRating : entry.rating }
    private var reviewAnnotations: [APIClubBookAnnotation] {
        entry.annotations.filter { annotation in
            guard annotation.isReview, !annotation.notesRestricted, annotation.text != nil else { return false }
            if case .full(let id) = reviewDisplay { return annotation.id == id }
            return true
        }
    }
    private var displayedTrackedPages: Int? { isViewer ? viewerTrackedPages : entry.trackedPages }

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                HStack(spacing: BookclubSpace.stackSm) {
                    BookclubAvatar(
                        image: nil,
                        remoteImage: entry.user.isRestricted ? nil : entry.user.image?.bookclubImage,
                        remoteURL: entry.user.isRestricted ? nil : entry.user.image?.bookclubImageURL,
                        name: name,
                        size: BookclubSpace.tapTarget
                    )

                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        Text(name)
                            .bookclubText(.bodyMd)
                            .fontWeight(.medium)
                            .foregroundStyle(BookclubColor.onSurface)
                            .lineLimit(1)

                        if let trackedPages = displayedTrackedPages {
                            Text(copy.clubPages(trackedPages))
                                .bookclubText(.labelSm)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)

                    // A rating is the loudest thing here, so it takes the trailing slot
                    // when there is one. Without one the slot says which kind of entry
                    // this is instead of leaving the row looking unfinished.
                    if let rating = displayedRating {
                        BookclubRatingMark(
                            rating: rating,
                            accessibilityLabel: copy.clubVaultRatingValue(name, rating)
                        )
                    } else if entry.notes.isEmpty {
                        BookclubStatusBadge(label: copy.clubVaultStillReading, tone: .progress)
                    } else {
                        Image(systemName: "star.slash")
                            .bookclubIcon(BookclubIcon.md)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .accessibilityElement(children: .ignore)
                            .accessibilityLabel(copy.clubVaultNotesOnly)
                    }

                }

                if entry.notesRestricted {
                    BookclubNotice(text: copy.clubVaultNotesRestrictedNotice, tone: .info)
                }

                if kind == .review {
                    ForEach(reviewAnnotations) { annotation in
                        ClubVaultReview(
                            text: annotation.text ?? "",
                            accent: accent,
                            viewMoreLabel: copy.bookViewMore,
                            display: reviewDisplay,
                            reportLabel: isViewer || reviewDisplay.isFull ? nil : copy.safetyReportNotesAction,
                            onReport: isViewer || reviewDisplay.isFull ? nil : { onReport(annotation) },
                            onOpen: reviewDisplay.openAction.map { open in { open(annotation) } }
                        )
                    }
                } else if entry.annotations.isEmpty {
                    // Compatibility previews may still provide only presentation text.
                    // The live annotation projection always carries IDs for reporting.
                    ForEach(Array(entry.notes.enumerated()), id: \.offset) { _, note in
                        ClubVaultNote(text: note, accent: accent)
                    }
                } else {
                    ForEach(entry.annotations.filter { !$0.isReview && !$0.notesRestricted && $0.text != nil }) { annotation in
                        let reportLabel = isViewer ? nil : copy.safetyReportNotesAction
                        let reportAction: (() -> Void)? = isViewer ? nil : { onReport(annotation) }
                        ClubVaultNote(
                            text: annotation.text ?? "",
                            accent: accent,
                            reportLabel: reportLabel,
                            onReport: reportAction
                        )
                    }
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}

/// A member's review: the same colour block as a note, but set apart by a quote glyph.
/// On the club page it clamps with a "View more" that opens the rest in place; in the
/// View more list it is only a short preview that opens the full review in its own sheet.
private struct ClubVaultReview: View {
    let text: String
    let accent: BookclubAccent
    let viewMoreLabel: String
    let display: ClubReviewDisplay
    let reportLabel: String?
    let onReport: (() -> Void)?
    let onOpen: (() -> Void)?

    @State private var isExpanded = false
    private var isLong: Bool { text.unicodeScalars.count > BookclubReviewMetric.clubClampCharacters }
    private var isPreview: Bool { onOpen != nil }
    private var shownText: String {
        guard isPreview, text.unicodeScalars.count > BookclubReviewMetric.clubPreviewCharacters else { return text }
        let head = String(String.UnicodeScalarView(text.unicodeScalars.prefix(BookclubReviewMetric.clubPreviewCharacters)))
        return head.trimmingCharacters(in: .whitespacesAndNewlines)
    }
    private var isCut: Bool { isPreview && text.unicodeScalars.count > BookclubReviewMetric.clubPreviewCharacters }
    private var lineLimit: Int? {
        if isPreview { return BookclubReviewMetric.clubPreviewLines }
        if display.isFull || isExpanded || !isLong { return nil }
        return BookclubReviewMetric.clubClampLines
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
                Image(systemName: "quote.opening")
                    .bookclubIcon(BookclubIcon.md)
                    .foregroundStyle(accent.ink.opacity(0.6))
                    .accessibilityHidden(true)
                Text(shownText)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(accent.ink)
                    .lineLimit(lineLimit)
                    .fixedSize(horizontal: false, vertical: true)
                    .mask {
                        if isCut {
                            VStack(spacing: 0) {
                                Color.black
                                LinearGradient(colors: [.black, .clear], startPoint: .top, endPoint: .bottom)
                                    .frame(height: BookclubReviewMetric.previewFadeHeight)
                            }
                        } else {
                            Color.black
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .contentShape(Rectangle())
                    .onTapGesture {
                        if isPreview { onOpen?() } else if isLong { isExpanded = true }
                    }
                if let onReport, let reportLabel {
                    Menu {
                        Button(reportLabel, systemImage: "flag", action: onReport)
                    } label: {
                        Image(systemName: "ellipsis")
                            .bookclubIcon(BookclubIcon.sm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    }
                    .accessibilityLabel(reportLabel)
                }
            }
            if isPreview {
                if isCut {
                    Button(viewMoreLabel) { onOpen?() }
                        .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
                        .accessibilityIdentifier("club.review.view-more")
                }
            } else if isLong && !isExpanded && !display.isFull {
                Button(viewMoreLabel) { isExpanded = true }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
                    .accessibilityIdentifier("club.review.view-more")
            }
        }
        .padding(BookclubSpace.stackSm)
        .background(accent.messageFill)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.reactionMessage, style: .continuous))
    }
}

/// A note, as its writer's own block of colour. Viewer notes use the same row and accent
/// treatment as every other Club-visible annotation; only the display-only rating/progress
/// override differs because shared metadata omits those fields.
///
/// `body-lg` — the largest body size in the system — because what someone wrote about a
/// book is the reason this screen exists, and it should not be typeset smaller than the
/// author's name above it. Ink on its own fill, never a role colour at low opacity.
private struct ClubVaultNote: View {
    let text: String
    let accent: BookclubAccent?
    let reviewLabel: String?
    let reportLabel: String?
    let onReport: (() -> Void)?

    init(
        text: String,
        accent: BookclubAccent?,
        reviewLabel: String? = nil,
        reportLabel: String? = nil,
        onReport: (() -> Void)? = nil
    ) {
        self.text = text
        self.accent = accent
        self.reviewLabel = reviewLabel
        self.reportLabel = reportLabel
        self.onReport = onReport
    }

    var body: some View {
        HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
            VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                if let reviewLabel {
                    Text(reviewLabel)
                        .bookclubText(.labelBold)
                        .foregroundStyle(accent?.ink ?? BookclubColor.onSurfaceVariant)
                }
                Text(text)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(accent?.ink ?? BookclubColor.onSurface)
                    .fixedSize(horizontal: false, vertical: true)
            }
            .frame(maxWidth: .infinity, alignment: .leading)

            if let onReport, let reportLabel {
                Menu {
                    Button(reportLabel, systemImage: "flag", action: onReport)
                } label: {
                    Image(systemName: "ellipsis")
                        .bookclubIcon(BookclubIcon.sm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                }
                .accessibilityLabel(reportLabel)
            }
        }
        .padding(BookclubSpace.stackSm)
        .background(accent?.messageFill ?? BookclubColor.surfaceContainerHigh)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
    }
}

func clubReactionLabelOpacity(reducingTransparency: Bool, highContrast: Bool) -> Double {
    reducingTransparency || highContrast
        ? BookclubClubReactionCardColor.opaqueLabelOpacity
        : BookclubClubReactionCardColor.labelOpacity
}

/// Decorative artwork and a localized label; the containing NavigationLink owns the action.
struct ClubReactionsCard: View {
    let label: String
    var artwork: String = "ClubReactionsCard"
    var artworkWidthToHeight: CGFloat = BookclubClubReactionCardMetric.artworkWidthToHeight
    var artworkFocalY: CGFloat = BookclubClubReactionCardMetric.artworkFocalY

    @Environment(\.colorSchemeContrast) private var colorSchemeContrast
    @Environment(\.accessibilityReduceTransparency) private var reduceTransparency

    private var labelOpacity: Double {
        clubReactionLabelOpacity(
            reducingTransparency: reduceTransparency,
            highContrast: colorSchemeContrast == .increased
        )
    }

    var body: some View {
        ZStack(alignment: .bottomLeading) {
            HStack(spacing: BookclubSpace.micro) {
                Text(label)
                    .bookclubText(.clubReactionAction)
                    .foregroundStyle(BookclubClubReactionCardColor.labelInk)
                    .multilineTextAlignment(.center)
                    .fixedSize(horizontal: false, vertical: true)

                Image(systemName: "chevron.forward")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(BookclubClubReactionCardColor.labelInk)
            }
            .padding(.horizontal, BookclubClubReactionCardMetric.labelHorizontalPadding)
            .frame(minHeight: BookclubClubReactionCardMetric.labelMinimumHeight)
            .background(
                BookclubClubReactionCardColor.labelFill.opacity(labelOpacity),
                in: Capsule()
            )
            .shadow(
                color: BookclubShadow.clubReactionLabel.color,
                radius: BookclubShadow.clubReactionLabel.radius,
                x: 0,
                y: BookclubShadow.clubReactionLabel.y
            )
            .padding(.leading, BookclubClubReactionCardMetric.labelInset)
            .padding(.bottom, BookclubClubReactionCardMetric.labelInset)
        }
        .frame(
            maxWidth: .infinity,
            minHeight: BookclubClubReactionCardMetric.minimumHeight,
            alignment: .bottomLeading
        )
        .background {
            GeometryReader { geometry in
                let size = geometry.size
                let scaledHeight = max(
                    size.width / artworkWidthToHeight,
                    size.height
                )
                let scaledWidth = scaledHeight * artworkWidthToHeight
                let overflow = max(0, scaledHeight - size.height)

                ZStack {
                    BookclubClubReactionCardColor.fallback

                    Image(artwork)
                        .resizable()
                        .frame(width: scaledWidth, height: scaledHeight)
                        .position(
                            x: size.width * BookclubClubReactionCardMetric.artworkFocalX,
                            y: scaledHeight / 2 - overflow * artworkFocalY
                        )
                        .accessibilityHidden(true)

                    BookclubClubReactionCardColor.overlay
                        .opacity(BookclubClubReactionCardColor.veilOpacity)
                        .accessibilityHidden(true)

                    LinearGradient(
                        stops: [
                            .init(
                                color: BookclubClubReactionCardColor.overlay.opacity(
                                    BookclubClubReactionCardColor.fadeStartOpacity
                                ),
                                location: BookclubClubReactionCardMetric.fadeStartLocation
                            ),
                            .init(
                                color: BookclubClubReactionCardColor.overlay.opacity(
                                    BookclubClubReactionCardColor.fadeEndOpacity
                                ),
                                location: BookclubClubReactionCardMetric.fadeEndLocation
                            )
                        ],
                        startPoint: .top,
                        endPoint: .bottom
                    )
                    .accessibilityHidden(true)
                }
                .frame(width: size.width, height: size.height)
            }
            .accessibilityHidden(true)
        }
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
        .shadow(
            color: BookclubShadow.clubReactionCard.color,
            radius: BookclubShadow.clubReactionCard.radius,
            x: 0,
            y: BookclubShadow.clubReactionCard.y
        )
        .accessibilityElement(children: .contain)
    }
}

/// A cold entry — a deep link rather than a tap from the club — has no book to draw yet.
struct ClubVaultLoadingState: View {
    let label: String

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
            HStack(alignment: .top, spacing: BookclubSpace.stackMd) {
                BookclubSkeletonCover(size: .hero)
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    BookclubSkeletonLine(.headlineMd)
                    BookclubSkeletonLine(.headlineMd)
                    BookclubSkeletonLine(.bodyMd, width: BookclubSpace.s6 * 2)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSkeletonLine(.headlineLg, width: BookclubSpace.s6 * 3)
                ClubVaultVerdictLoading()
            }
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSkeletonLine(.headlineLg, width: BookclubSpace.s6 * 4)
                ClubVaultLoadingRows(label: label)
            }
        }
        .bookclubSkeleton(label: label)
    }
}

struct ClubVaultVerdictLoading: View {
    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                HStack(alignment: .bottom, spacing: BookclubSpace.stackSm) {
                    BookclubSkeletonLine(.displayLg, width: BookclubSpace.s6)
                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6)
                        BookclubSkeletonLine(.labelBold, width: BookclubSpace.s6 * 2)
                    }
                    Spacer(minLength: 0)
                }
                BookclubSkeletonLine(.headlineSm)
            }
        }
    }
}

struct ClubVaultLoadingRows: View {
    let label: String

    var body: some View {
        VStack(spacing: BookclubSpace.gutter) {
            ForEach(0..<2, id: \.self) { _ in
                BookclubCard(padding: BookclubSpace.cardPadding) {
                    VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                        HStack(spacing: BookclubSpace.stackSm) {
                            Circle().fill(BookclubColor.surfaceContainerHigh)
                                .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                                BookclubSkeletonLine(.bodyMd)
                                BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6 * 2)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            BookclubSkeletonLine(.headlineSm, width: BookclubSpace.stackMd)
                        }
                        VStack(alignment: .leading, spacing: 0) {
                            BookclubSkeletonLine(.bodyLg)
                            BookclubSkeletonLine(.bodyLg)
                        }
                        .padding(BookclubSpace.stackSm)
                    }
                }
            }
        }
        .bookclubSkeleton(label: label)
    }
}

/// Shared native intake for safety reports. Every entry point supplies a typed target,
/// so the sheet cannot accidentally report a neighboring note or member after a refresh.
struct SafetyReportSheet: View {
    let target: SafetyReportTarget
    let service: ClubContractService
    let supportURL: URL?

    @Environment(AppSettings.self) private var settings
    @Environment(\.dismiss) private var dismiss
    @Environment(\.openURL) private var openURL
    @State private var draft: SafetyReportDraft
    @State private var errorMessage: String?
    @State private var receipt: APISafetyReportReceipt?
    @State private var didCopyReference = false

    init(
        target: SafetyReportTarget,
        service: ClubContractService,
        supportURL: URL? = LegalAccessConfiguration().supportURL,
        initialReason: SafetyReportReason? = nil,
        initialExplanation: String = "",
        initialErrorMessage: String? = nil,
        initialReceipt: APISafetyReportReceipt? = nil,
        initiallySubmitting: Bool = false,
        initiallyFailed: Bool = false
    ) {
        self.target = target
        self.service = service
        self.supportURL = supportURL
        var initialDraft = SafetyReportDraft(
            target: target,
            reason: initialReason,
            explanation: initialExplanation
        )
        if initiallySubmitting {
            _ = initialDraft.beginSubmission()
        }
        if initiallyFailed {
            _ = initialDraft.beginSubmission()
            initialDraft.markFailed()
        }
        _draft = State(initialValue: initialDraft)
        _errorMessage = State(initialValue: initialErrorMessage)
        _receipt = State(initialValue: initialReceipt)
    }

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }
    private var isSubmitting: Bool { draft.phase == .submitting }

    var body: some View {
        BookclubPage(
            flow: .form,
            backdrop: .none,
            topPadding: BookclubSpace.stackMd,
            bottomPadding: BookclubSpace.stackLg,
            showsTopScrim: false
        ) {
            Text(copy.safetyReportTitle)
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)

            Text(copy.safetyReportBody)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            Text(targetContext)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            if let receipt {
                BookclubNotice(text: copy.safetyReportSent, isError: false)
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Text(copy.safetyReportReference)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.onSurface)
                    Text(receipt.reportID)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurface)
                        .textSelection(.enabled)
                    Button {
                        UIPasteboard.general.string = receipt.reportID
                        didCopyReference = true
                    } label: {
                        Label(
                            didCopyReference ? copy.safetyReportReferenceCopied : copy.safetyReportCopyReference,
                            systemImage: "doc.on.doc"
                        )
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                    Button(copy.safetyReportSupport) {
                        guard let supportURL else {
                            errorMessage = copy.supportUnavailable
                            return
                        }
                        openURL(supportURL) { accepted in
                            errorMessage = accepted ? nil : copy.legalLinkOpenFailed
                        }
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                }
                if let errorMessage {
                    BookclubNotice(text: errorMessage, isError: true)
                }
            } else {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Text(copy.safetyReportReasonLabel)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.onSurface)
                    Picker(
                        copy.safetyReportReasonLabel,
                        selection: Binding(
                            get: { draft.reason },
                            set: {
                                draft.setReason($0)
                                if draft.phase == .editing { errorMessage = nil }
                            }
                        )
                    ) {
                        Text(copy.safetyReportChooseReason).tag(nil as SafetyReportReason?)
                        ForEach(SafetyReportReason.allCases, id: \.self) { value in
                            Text(reasonLabel(value)).tag(Optional(value))
                        }
                    }
                    .pickerStyle(.menu)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .disabled(isSubmitting)
                }

                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Text(copy.safetyReportExplanationLabel)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.onSurface)
                    TextEditor(
                        text: Binding(
                            get: { draft.explanation },
                            set: {
                                draft.setExplanation($0)
                                if draft.phase == .editing { errorMessage = nil }
                            }
                        )
                    )
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurface)
                        .accessibilityLabel(copy.safetyReportExplanationLabel)
                        .frame(minHeight: 120)
                        .padding(BookclubSpace.stackSm)
                        .background(BookclubColor.surfaceContainerLow, in: RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
                        .overlay {
                            RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                                .stroke(BookclubColor.outlineVariant, lineWidth: 1)
                        }
                        .overlay(alignment: .topLeading) {
                            if draft.explanation.isEmpty {
                                Text(copy.safetyReportExplanationPlaceholder)
                                    .bookclubText(.bodyMd)
                                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                                    .padding(.horizontal, BookclubSpace.stackSm + 4)
                                    .padding(.vertical, BookclubSpace.stackSm + 4)
                                    .allowsHitTesting(false)
                            }
                        }
                        .disabled(isSubmitting)
                }

                if let errorMessage {
                    BookclubNotice(text: errorMessage, isError: true)
                }
            }

            if receipt == nil {
                Button {
                    submit()
                } label: {
                    Text(draft.phase == .failed ? copy.safetyReportRetry : copy.safetyReportSubmit)
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg, isLoading: isSubmitting))
                .disabled(isSubmitting || draft.reason == nil)
            }

            Button(receipt == nil ? copy.cancelAction : copy.doneAction) {
                dismiss()
            }
            .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
            .disabled(isSubmitting)
        }
        .interactiveDismissDisabled(isSubmitting)
        // This form is tall enough that the medium detent hides its required
        // dismissal action. Open expanded so Cancel is available immediately;
        // the page remains scrollable for larger accessibility sizes.
        .bookclubSheet([.large])
    }

    private func reasonLabel(_ value: SafetyReportReason) -> String {
        switch value {
        case .harassment: copy.safetyReportHarassment
        case .hate: copy.safetyReportHate
        case .sexualContent: copy.safetyReportSexualContent
        case .threats: copy.safetyReportThreats
        case .privacy: copy.safetyReportPrivacy
        case .spam: copy.safetyReportSpam
        case .other: copy.safetyReportOther
        }
    }

    private func submit() {
        guard !isSubmitting else { return }
        let submission: SafetyReportSubmission?
        if draft.phase == .failed {
            submission = draft.retry()
        } else {
            submission = draft.beginSubmission()
        }
        guard let submission else {
            errorMessage = copy.safetyReportChooseReason
            return
        }
        errorMessage = nil
        Task {
            do {
                let submitted = try await service.submitSafetyReport(
                    target: submission.target,
                    reason: submission.reason,
                    explanation: submission.explanation,
                    clientMutationID: submission.clientMutationID
                )
                receipt = submitted
                draft.markSent()
            } catch is CancellationError {
                draft.markCancelled()
            } catch {
                draft.markFailed()
                errorMessage = submissionMessage(for: error)
            }
        }
    }

    private var targetContext: String {
        switch target {
        case .clubDetails: copy.safetyReportTargetClub
        case .memberProfile: copy.safetyReportTargetMember
        case .sharedNote: copy.safetyReportTargetNote
        case .pageReaction: copy.safetyReportTargetPageReaction
        case .communityNote: copy.safetyReportTargetCommunityNote
        }
    }

    private func submissionMessage(for error: Error) -> String {
        safetyReportSubmissionMessage(for: error, copy: copy)
    }
}
