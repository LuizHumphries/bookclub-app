import SwiftUI

/// One club book, and everything the club has said about it.
///
/// The club screen lists books; this is the room behind a book. It opens with the club's
/// number — the average, typeset large enough to be the point of the screen — then one
/// card per reader holding their stars and, in their own colour, whatever they wrote.
///
/// Two sources, on purpose. `GET /v1/clubs/{id}/club-books/{id}/shared` answers what the
/// *rest* of the club said and deliberately leaves the viewer out, so the reader's own
/// verdict comes from the library the app already holds. A vault the reader is not in is
/// a display case, and their own line is the one they are most likely to want to change.
///
/// The club book itself is read from `ClubService`'s snapshot rather than fetched: coming
/// here from the club screen the cache always has it, so the common path costs exactly
/// one request. Only a cold entry pays for the shelf.
struct ClubVaultView: View {
    let clubID: String
    let clubBookID: String
    let store: LibraryStore
    let service: ClubService

    @Environment(AppSettings.self) private var settings
    @Environment(BookclubToastCenter.self) private var toasts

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
    @State private var isEditingPage = false
    @State private var withdrawalCoordinator: ClubReadingWithdrawalCoordinator?
    @State private var isShowingWithdrawal = false
    @State private var loadGeneration: UInt64 = 0
    @AccessibilityFocusState private var accessibilityFocus: ClubVaultAccessibilityFocus?

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    /// The reader's own copy of this book, matched the same way the club book row
    /// matches it: by catalogue id, or by the external id when the library holds a row
    /// that came in from search rather than from the club.
    private var localBook: LibraryBook? {
        guard let book else { return nil }
        return store.books.first {
            $0.book.id == book.book.id ||
                ($0.book.externalId != nil && $0.book.externalId == book.book.externalId)
        }
    }

    private var viewerActiveReading: APIClubReading? {
        guard !isInitialLoad else { return nil }
        return clubSnapshot?.viewerActiveReading(for: clubBookID)
    }

    var body: some View {
        BookclubPage(topPadding: BookclubSpace.stackSm, showsPattern: false) {
            if let book {
                content(book)
            } else if let loadError {
                BookclubEmptyState(
                    title: copy.clubLoadFailedTitle,
                    message: loadError,
                    glyph: "book.closed",
                    accent: .lagoon
                ) {
                    Button(copy.clubRetry) { Task { await load() } }
                        .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                }
            } else {
                ClubVaultLoadingState(label: copy.clubVaultLoading)
            }
        }
        // The book's title is the screen title and it is set in the content, beside the
        // cover. Repeating it in the navigation bar would be the same words twice.
        .navigationTitle("")
        .navigationBarTitleDisplayMode(.inline)
        .task(id: clubBookID) { await load() }
        .refreshable { await load() }
        .onAppear {
            guard book != nil else { return }
            Task { await load() }
        }
        .sheet(isPresented: $isEditingPage) {
            if let entry = localBook {
                BookPageSheet(entry: entry, copy: copy) { page, finish in
                    await savePage(page, finishing: finish, for: entry.id)
                }
                .presentationDetents([.height(420)])
                .presentationDragIndicator(.visible)
            }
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
    }

    @ViewBuilder
    private func content(_ book: APIClubBook) -> some View {
        let verdicts = ClubVaultVerdicts(shared: entries, viewerRating: localBook?.rating)

        VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
            header(book)

            if let localBook {
                ClubVaultProgress(entry: localBook, copy: copy) {
                    pageError = nil
                    isEditingPage = true
                }
                .accessibilityFocused($accessibilityFocus, equals: .personalProgress)
            }

            if viewerActiveReading != nil {
                ClubReadingWithdrawalAction(
                    bookTitle: book.book.title,
                    copy: copy,
                    action: beginWithdrawal
                )
            }

            if let pageError {
                BookclubNotice(text: pageError, isError: true)
            }

            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSectionHeader(title: copy.clubVaultVerdictTitle)

                ClubVaultVerdict(verdicts: verdicts, copy: copy)
            }

            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSectionHeader(title: copy.clubVaultTitle)

                vault
            }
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

                Text(book.book.authorLine)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                if book.state == "archived" {
                    BookclubBadge(label: copy.clubArchivedBook, tone: .neutral)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    private func savePage(_ page: Int, finishing: Bool, for bookID: String) async {
        pageError = nil

        do {
            let updated = try await store.setPage(page, for: bookID)
            if finishing, updated?.isFinished != true {
                _ = try await store.transition(id: bookID, to: .complete)
            }
            await store.reload()
            toasts.show(copy.savedToast)
        } catch {
            pageError = copy.bookUpdateFailed
        }
    }

    @ViewBuilder
    private var vault: some View {
        if isInitialLoad {
            ClubVaultLoadingRows(label: copy.clubVaultLoading)
        } else if let vaultError {
            BookclubNotice(text: vaultError, isError: true)
        } else {
            VStack(spacing: BookclubSpace.gutter) {
                if let localBook {
                    ClubVaultYours(entry: localBook, copy: copy)
                }

                if entries.isEmpty {
                    BookclubEmptyState(
                        title: copy.clubVaultEmptyTitle,
                        message: copy.clubVaultEmptyBody,
                        glyph: "quote.bubble",
                        accent: .amber
                    ) {
                        EmptyView()
                    }
                } else {
                    ForEach(entries) { entry in
                        ClubVaultEntry(entry: entry, copy: copy)
                    }
                }
            }
        }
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

        if let cached = service.snapshot(for: clubID) {
            clubSnapshot = cached
            book = cached.books.first { $0.id == clubBookID }
        }

        do {
            let fetched = try await service.fetchSnapshot(for: clubID)
            guard generation == loadGeneration, !Task.isCancelled else { return }
            clubSnapshot = fetched
            service.store(fetched)
            book = fetched.books.first { $0.id == clubBookID }
            loadError = book == nil ? copy.clubLoadFailed : nil
        } catch is CancellationError {
            return
        } catch {
            guard generation == loadGeneration else { return }
            loadError = book == nil ? copy.clubLoadFailed : nil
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
            if entries.isEmpty { vaultError = copy.clubLoadFailed }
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
}

private enum ClubVaultAccessibilityFocus: Hashable {
    case personalProgress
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

/// The reader's own line in the vault.
///
/// Quiet on purpose: the badge says whose it is, and the fill stays inert rather than
/// taking an accent pair. The accents identify *other people* here, so a cobalt block
/// meaning "you" would make a colour carry a fact — which is a role, not an accent.
private struct ClubVaultYours: View {
    let entry: LibraryBook
    let copy: BookclubCopy

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                HStack(spacing: BookclubSpace.stackSm) {
                    BookclubBadge(label: copy.clubVaultYou, tone: .primary)

                    Spacer(minLength: 0)

                    if let rating = entry.rating {
                        BookclubRatingMark(
                            rating: rating,
                            accessibilityLabel: copy.clubVaultRatingValue(copy.clubVaultYou, rating)
                        )
                    }
                }

                if entry.rating == nil && entry.notes.isEmpty {
                    Text(copy.clubVaultYouEmpty)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                } else {
                    ForEach(Array(entry.notes.enumerated()), id: \.offset) { _, note in
                        ClubVaultNote(text: note, accent: nil)
                    }
                }

                // The one writable thing on this screen is the reader's own entry, and
                // it is written on the book's own screen. This is the way back to it.
                NavigationLink(value: AppRoute.book(entry.id)) {
                    Text(copy.clubVaultYourNotes)
                }
                .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .sm, fullWidth: false))
                .accessibilityHint(copy.clubOpenBookHint)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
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
            BookclubCard(padding: BookclubSpace.cardPadding, fill: BookclubColor.tertiaryTint10) {
                HStack(spacing: BookclubSpace.gutter) {
                    BookclubReadingDial(
                        page: entry.hasStarted ? entry.currentPage : nil,
                        pageCount: entry.pageCount,
                        label: copy.bookUpdatePrompt,
                        showsPercent: true
                    )

                    VStack(alignment: .leading, spacing: 2) {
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
                        .font(.system(size: 13, weight: .semibold))
                        .foregroundStyle(BookclubColor.tertiary)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityHint(copy.bookUpdatePrompt)
    }
}

/// One other member's verdict: who, how far, what they gave it, what they wrote.
private struct ClubVaultEntry: View {
    let entry: APIClubBookShared
    let copy: BookclubCopy

    private var name: String { entry.user.name ?? copy.clubMemberFallback }

    /// Hashed from the name, so a member's notes are the same colour as the initials in
    /// their avatar and the same colour on every launch.
    private var accent: BookclubAccent { BookclubAccent.forKey(name) }

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                HStack(spacing: BookclubSpace.stackSm) {
                    BookclubAvatar(
                        image: nil,
                        remoteImage: entry.user.image?.bookclubImage,
                        remoteURL: entry.user.image?.bookclubImageURL,
                        name: name,
                        size: BookclubSpace.tapTarget
                    )

                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        Text(name)
                            .bookclubText(.bodyMd)
                            .fontWeight(.medium)
                            .foregroundStyle(BookclubColor.onSurface)
                            .lineLimit(1)

                        Text(copy.clubPages(entry.trackedPages))
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)

                    // A rating is the loudest thing here, so it takes the trailing slot
                    // when there is one. Without one the slot says which kind of entry
                    // this is instead of leaving the row looking unfinished.
                    if let rating = entry.rating {
                        BookclubRatingMark(
                            rating: rating,
                            accessibilityLabel: copy.clubVaultRatingValue(name, rating)
                        )
                    } else if entry.notes.isEmpty {
                        BookclubBadge(label: copy.clubVaultStillReading, tone: .progress)
                    } else {
                        BookclubBadge(label: copy.clubVaultNotesOnly, tone: .neutral)
                    }
                }

                ForEach(Array(entry.notes.enumerated()), id: \.offset) { _, note in
                    ClubVaultNote(text: note, accent: accent)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}

/// A note, as its writer's own block of colour.
///
/// `body-lg` — the largest body size in the system — because what someone wrote about a
/// book is the reason this screen exists, and it should not be typeset smaller than the
/// author's name above it. Ink on its own fill, never a role colour at low opacity; the
/// reader's own notes pass `nil` and take the inert fill instead.
private struct ClubVaultNote: View {
    let text: String
    let accent: BookclubAccent?

    var body: some View {
        Text(text)
            .bookclubText(.bodyLg)
            .foregroundStyle(accent?.ink ?? BookclubColor.onSurface)
            .fixedSize(horizontal: false, vertical: true)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(BookclubSpace.stackSm)
            .background(accent?.fill ?? BookclubColor.surfaceContainerHigh)
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
    }
}

/// A cold entry — a deep link rather than a tap from the club — has no book to draw yet.
private struct ClubVaultLoadingState: View {
    let label: String

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
            HStack(alignment: .top, spacing: BookclubSpace.stackMd) {
                RoundedRectangle(cornerRadius: BookclubRadius.cover, style: .continuous)
                    .fill(BookclubColor.surfaceContainerHigh)
                    .frame(width: BookclubSpace.s6 * 2, height: BookclubSpace.s6 * 3)

                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                        .fill(BookclubColor.surfaceContainerHigh)
                        .frame(height: BookclubSpace.stackSm)
                    RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                        .fill(BookclubColor.surfaceContainerHigh)
                        .frame(width: BookclubSpace.s6 * 2, height: BookclubSpace.s1)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }

            ClubVaultLoadingRows(label: label)
        }
        .redacted(reason: .placeholder)
        .accessibilityLabel(label)
    }
}

private struct ClubVaultLoadingRows: View {
    let label: String

    var body: some View {
        VStack(spacing: BookclubSpace.gutter) {
            ForEach(0..<2, id: \.self) { _ in
                RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous)
                    .fill(BookclubColor.surfaceContainerLowest)
                    .frame(height: BookclubSpace.s6 * 2)
            }
        }
        .redacted(reason: .placeholder)
        .accessibilityLabel(label)
    }
}
