import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit


struct ClubBooks: View {
    let club: APIClub
    let books: [APIClubBook]
    let readings: [APIClubReading]
    let store: LibraryStore
    let copy: BookclubCopy
    let canStartReading: Bool
    let canAddBook: Bool
    let onOpenBook: (String) -> Void
    let onAddBook: () -> Void
    let onStartReading: (APIClubBook) -> Void
    let onResumeReading: (APIClubReading) -> Void

    @Binding var isShowingBookDrawer: Bool
    @State private var pendingOpenBookID: String?
    @State private var pendingStartBook: APIClubBook?
    @State private var pendingResumeReading: APIClubReading?

    /// The reader's own status for each club book, keyed by club book id.
    ///
    /// The club readings endpoint cannot answer this and is not meant to: it reports
    /// `outcome`, which stays null for as long as a reading is open, and the server
    /// presents club progress "without private ReadingRecord data". But starting a club
    /// reading pauses the *reading records* behind the reader's other open club readings
    /// — their `outcome` is untouched — so every other club book arrived here
    /// indistinguishable from the one actually being read, and a club with four books
    /// claimed the reader was reading all four.
    ///
    /// The fact lives in the reader's own records, which the library already holds. Two
    /// dictionaries and one pass: matching by catalogue id, or by external id for a book
    /// the shelf picked up from search rather than from the club. Resolved here rather
    /// than per row, because the per-row version scanned the whole library once per book.
    private var viewerStatuses: [String: ReadingStatus] {
        var byBookID: [String: ReadingStatus] = [:]
        var byExternalID: [String: ReadingStatus] = [:]
        for entry in store.books {
            guard let status = entry.status else { continue }
            byBookID[entry.book.id] = status
            if let external = entry.book.externalId, !external.isEmpty {
                byExternalID[external] = status
            }
        }

        var result: [String: ReadingStatus] = [:]
        for book in books {
            if let status = byBookID[book.book.id] {
                result[book.id] = status
            } else if let external = book.book.externalId, let status = byExternalID[external] {
                result[book.id] = status
            }
        }
        return result
    }

    private var orderedBooks: [APIClubBook] {
        books.sorted { left, right in
            bookRank(left) < bookRank(right)
        }
    }

    var body: some View {
        // Counted once per render. `activeReaderCounts` used to be a computed
        // property read once per row *and* once by `leadingBookID`, and each read
        // built a fresh grouping dictionary over every reading in the club — so a
        // ten-book club built twenty dictionaries per pass.
        let counts = activeReaderCounts
        let leader = leadingBookID(in: counts)
        let statuses = viewerStatuses
        let ordered = orderedBooks
        let current = ordered.filter { $0.typedState != .pastRead }
        let past = ordered.filter { $0.typedState == .pastRead }

        Group {
            if current.isEmpty {
                if past.isEmpty {
                    if canAddBook {
                        BookclubEmptyState(
                            title: copy.clubNoBooksTitle,
                            message: copy.clubNoBooks,
                            glyph: "books.vertical",
                            accent: .cobalt
                        ) {
                            Button(copy.clubAddBookAction, action: onAddBook)
                                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                        }
                    } else {
                        // intentionally no CTA: read-only Club members cannot add a book.
                        BookclubEmptyState(
                            title: copy.clubNoBooksTitle,
                            message: copy.clubNoBooks,
                            glyph: "books.vertical",
                            accent: .cobalt
                        ) { EmptyView() }
                    }
                }
            } else {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    BookclubSectionHeader(title: copy.clubAddBookMode)

                    switch ClubBookCollectionPresentation.resolve(bookCount: current.count) {
                    case .empty:
                        EmptyView()

                    case .single:
                        if let book = current.first {
                            bookRow(
                                book,
                                counts: counts,
                                leader: leader,
                                statuses: statuses,
                                onOpen: nil,
                                onStart: onStartReading,
                                onResume: onResumeReading
                            )
                        }

                    case .deck:
                        Button {
                            isShowingBookDrawer = true
                        } label: {
                            ClubBookDeckCard(
                                books: current,
                                totalBookCount: current.count,
                                copy: copy
                            )
                        }
                        .buttonStyle(BookclubPressStyle())
                        .accessibilityElement(children: .ignore)
                        .accessibilityLabel(copy.clubAddBookMode)
                        .accessibilityValue(copy.clubBookCount(current.count))
                        .accessibilityHint(copy.clubBookDrawerOpenHint)
                    }
                }
            }

            if !past.isEmpty {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    BookclubSectionHeader(title: copy.clubPastReadsTitle, count: past.count)
                    ForEach(past) { book in
                        bookRow(
                            book,
                            counts: counts,
                            leader: leader,
                            statuses: statuses,
                            onOpen: { onOpenBook(book.id) },
                            onStart: onStartReading,
                            onResume: onResumeReading
                        )
                    }
                }
            }
        }
        .onChange(of: club.id) { _, _ in
            isShowingBookDrawer = false
            pendingOpenBookID = nil
            pendingStartBook = nil
            pendingResumeReading = nil
        }
        .sheet(isPresented: $isShowingBookDrawer, onDismiss: completePendingDrawerAction) {
            ClubBooksDrawer(title: copy.clubBooksTitle, closeLabel: copy.closeAction) {
                ClubBookCollectionDrawerContent(
                    club: club,
                    books: books,
                    readings: readings,
                    store: store,
                    copy: copy,
                    canStartReading: canStartReading,
                    onOpenBook: { bookID in
                        pendingOpenBookID = bookID
                        isShowingBookDrawer = false
                    },
                    onStartReading: { book in
                        pendingStartBook = book
                        isShowingBookDrawer = false
                    },
                    onResumeReading: { reading in
                        pendingResumeReading = reading
                        isShowingBookDrawer = false
                    }
                )
            }
        }
    }

    private func completePendingDrawerAction() {
        if let reading = pendingResumeReading {
            pendingResumeReading = nil
            onResumeReading(reading)
            return
        }

        if let book = pendingStartBook {
            pendingStartBook = nil
            onStartReading(book)
            return
        }

        guard let bookID = pendingOpenBookID else { return }
        pendingOpenBookID = nil
        onOpenBook(bookID)
    }

    private func bookRow(
        _ book: APIClubBook,
        counts: [String: Int],
        leader: String?,
        statuses: [String: ReadingStatus],
        onOpen: (() -> Void)?,
        onStart: @escaping (APIClubBook) -> Void,
        onResume: @escaping (APIClubReading) -> Void
    ) -> some View {
        ClubBookRow(
            club: club,
            book: book,
            readings: readings,
            viewerStatus: statuses[book.id],
            copy: copy,
            canStartReading: canStartReading,
            activeReaderCount: counts[book.id] ?? 0,
            isMostRead: leader == book.id,
            onOpen: onOpen,
            onStartReading: onStart,
            onResumeReading: onResume
        )
    }

    private func bookRank(_ book: APIClubBook) -> Int {
        switch book.typedState {
        case .available: return 0
        case .archived: return 2
        case .pastRead: return 3
        case .unknown: return 1
        }
    }

    /// A member counts once, on the book they are actually on.
    ///
    /// This used to add up every open reading, so a member who had ever started three
    /// books was three readers and every book in the club claimed readers — while the
    /// stats strip directly above counted *people* and reported a smaller number. Two
    /// answers to the same question, 200pt apart. A club member reads one book at a
    /// time, so each member is attributed to their most recently started open reading
    /// and to nothing else; the per-book counts now sum to the strip.
    private var activeReaderCounts: [String: Int] {
        var counts: [String: Int] = [:]
        for reading in latestOpenClubReadingsByMembership(readings).values {
            counts[reading.clubBookId, default: 0] += 1
        }
        return counts
    }

    /// Ties break on the book id so the fire mark does not hop between two books
    /// between launches.
    private func leadingBookID(in counts: [String: Int]) -> String? {
        counts.max {
            $0.value == $1.value ? $0.key > $1.key : $0.value < $1.value
        }?.key
    }
}

struct ClubBooksDrawer<Content: View>: View {
    let title: String
    let closeLabel: String
    @ViewBuilder let content: () -> Content

    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            BookclubPage(
                flow: .form,
                backdrop: .none,
                topPadding: BookclubSpace.s2,
                bottomPadding: BookclubSpace.s3
            ) {
                content()
            }
            .navigationTitle(title)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button { dismiss() } label: {
                        Image(systemName: "xmark")
                            .bookclubIcon(BookclubIcon.sm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                            .contentShape(Rectangle())
                    }
                    .accessibilityLabel(closeLabel)
                }
            }
        }
        .bookclubSheet([.medium, .large])
    }
}

struct ClubBookDeckCard: View {
    let books: [APIClubBook]
    let totalBookCount: Int
    let copy: BookclubCopy

    var body: some View {
        BookclubCard(padding: 0) {
            ZStack(alignment: .bottom) {
                ClubBookDeckArtwork(books: books)

                Rectangle()
                    .fill(.ultraThinMaterial)
                    .mask {
                        LinearGradient(
                            stops: [
                                .init(color: .clear, location: 0),
                                .init(
                                    color: .black.opacity(BookclubBookDeck.blendMaskMidAlpha),
                                    location: BookclubBookDeck.blendMaskMidStop
                                ),
                                .init(color: .black, location: 1)
                            ],
                            startPoint: .top,
                            endPoint: .bottom
                        )
                    }
                    .frame(height: BookclubBookDeck.blendHeight)

                LinearGradient(
                    stops: [
                        .init(color: BookclubColor.surfaceContainerLowest.opacity(0), location: 0),
                        .init(
                            color: BookclubColor.surfaceContainerLowest.opacity(BookclubBookDeck.blendSurfaceSoftAlpha),
                            location: BookclubBookDeck.blendSurfaceSoftStop
                        ),
                        .init(color: BookclubColor.surfaceContainerLowest, location: BookclubBookDeck.blendSurfaceSolidStop),
                        .init(color: BookclubColor.surfaceContainerLowest, location: 1)
                    ],
                    startPoint: .top,
                    endPoint: .bottom
                )
                .frame(height: BookclubBookDeck.blendHeight)

                labels
            }
            .frame(maxWidth: .infinity)
            .frame(height: BookclubBookDeck.cardHeight)
        }
    }

    private var labels: some View {
        HStack(alignment: .firstTextBaseline, spacing: BookclubSpace.stackSm) {
            Text(copy.clubBookCount(totalBookCount))
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurface)

            Spacer(minLength: 0)

            Text(copy.clubBookDrawerOpenAction)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.primary)
        }
        .padding(.horizontal, BookclubSpace.cardPadding)
        .padding(.bottom, BookclubSpace.stackMd)
    }
}

struct ClubBookDeckArtwork: View {
    let books: [APIClubBook]

    var body: some View {
        ZStack(alignment: .bottom) {
            ForEach(Array(books.enumerated()), id: \.element.id) { index, book in
                BookclubCover(title: book.book.title, url: book.book.coverURL, size: .lg)
                    .scaleEffect(
                        BookclubBookDeck.scale(index: index, count: books.count),
                        anchor: .bottom
                    )
                    .rotationEffect(
                        BookclubBookDeck.rotation(index: index, count: books.count),
                        anchor: .bottom
                    )
                    .offset(
                        x: BookclubBookDeck.horizontalOffset(index: index, count: books.count)
                    )
                    .zIndex(BookclubBookDeck.zIndex(index: index, count: books.count))
            }
        }
        .frame(maxWidth: .infinity)
        .frame(height: BookclubBookDeck.cardHeight, alignment: .bottom)
        .clipped()
        .accessibilityHidden(true)
    }
}

enum ClubBookCollectionTab: Hashable {
    case toRead
    case pastRead
}

let clubBookGridColumns = Array(
    repeating: GridItem(.flexible(), spacing: BookclubLibraryCardMetric.gridGap, alignment: .top),
    count: BookclubLibraryCardMetric.gridColumnCount
)

/// The all-books drawer has the same two collection modes as the add-book flow.
/// The category and the book's state are intentionally different pieces of UI:
/// the former filters the collection, while a past-read card says "Finished".
struct ClubBookCollectionTabs: View {
    let selected: ClubBookCollectionTab
    let copy: BookclubCopy
    let onSelect: (ClubBookCollectionTab) -> Void

    var body: some View {
        HStack(spacing: BookclubRadius.hairline) {
            tab(
                .toRead,
                label: copy.clubAddBookMode,
                selectedFill: BookclubColor.primaryFixed,
                selectedInk: BookclubColor.onPrimaryFixedVariant
            )
            tab(
                .pastRead,
                label: copy.clubPastReadsTitle,
                selectedFill: BookclubColor.tertiary,
                selectedInk: BookclubColor.onTertiary
            )
        }
        .padding(BookclubRadius.hairline)
        .background(BookclubColor.surfaceContainerLow)
        .clipShape(Capsule())
        .accessibilityElement(children: .contain)
    }

    private func tab(
        _ tab: ClubBookCollectionTab,
        label: String,
        selectedFill: Color,
        selectedInk: Color
    ) -> some View {
        Button {
            onSelect(tab)
        } label: {
            Text(label)
                .bookclubText(.labelBold)
                .foregroundStyle(selected == tab ? selectedInk : BookclubColor.onSurfaceVariant)
                .lineLimit(2)
                .multilineTextAlignment(.center)
                .fixedSize(horizontal: false, vertical: true)
                .frame(maxWidth: .infinity)
                .frame(minHeight: BookclubSpace.tapTarget)
                .background(selected == tab ? selectedFill : Color.clear)
                .clipShape(Capsule())
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
        .accessibilityAddTraits(selected == tab ? [.isSelected] : [])
    }
}

struct ClubBookCollectionDrawerContent: View {
    let club: APIClub
    let books: [APIClubBook]
    let readings: [APIClubReading]
    let store: LibraryStore
    let copy: BookclubCopy
    let canStartReading: Bool
    let onOpenBook: (String) -> Void
    let onStartReading: (APIClubBook) -> Void
    let onResumeReading: (APIClubReading) -> Void

    @State private var selectedTab: ClubBookCollectionTab = .toRead
    @State private var viewMode: BookclubViewMode = .list

    private var orderedBooks: [APIClubBook] {
        books.sorted { left, right in
            bookRank(left) < bookRank(right)
        }
    }

    private var viewerStatuses: [String: ReadingStatus] {
        var byBookID: [String: ReadingStatus] = [:]
        var byExternalID: [String: ReadingStatus] = [:]
        for entry in store.books {
            guard let status = entry.status else { continue }
            byBookID[entry.book.id] = status
            if let external = entry.book.externalId, !external.isEmpty {
                byExternalID[external] = status
            }
        }

        var result: [String: ReadingStatus] = [:]
        for book in books {
            if let status = byBookID[book.book.id] {
                result[book.id] = status
            } else if let external = book.book.externalId,
                      let status = byExternalID[external] {
                result[book.id] = status
            }
        }
        return result
    }

    private var activeReaderCounts: [String: Int] {
        var counts: [String: Int] = [:]
        for reading in latestOpenClubReadingsByMembership(readings).values {
            counts[reading.clubBookId, default: 0] += 1
        }
        return counts
    }

    private var leadingBookID: String? {
        activeReaderCounts.max {
            $0.value == $1.value ? $0.key > $1.key : $0.value < $1.value
        }?.key
    }

    var body: some View {
        let ordered = orderedBooks
        let current = ordered.filter { $0.typedState != .pastRead }
        let past = ordered.filter { $0.typedState == .pastRead }
        let hasBothCategories = !current.isEmpty && !past.isEmpty
        let visibleTab = hasBothCategories
            ? selectedTab
            : (current.isEmpty ? .pastRead : .toRead)
        let visibleBooks = visibleTab == .pastRead ? past : current
        let counts = activeReaderCounts
        let leader = leadingBookID
        let statuses = viewerStatuses

        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            if books.isEmpty {
                // intentionally no CTA: this drawer only exposes the existing collection; Club detail owns Add book.
                BookclubEmptyState(
                    title: copy.clubNoBooksTitle,
                    message: copy.clubNoBooks,
                    glyph: "books.vertical",
                    accent: .cobalt
                ) { EmptyView() }
            } else {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    if hasBothCategories {
                        ClubBookCollectionTabs(selected: selectedTab, copy: copy) {
                            selectedTab = $0
                        }
                    }

                    HStack {
                        Spacer(minLength: 0)
                        BookclubViewModeToggle(
                            mode: $viewMode,
                            gridLabel: copy.libraryGridView,
                            listLabel: copy.libraryListView
                        )
                    }
                }

                if viewMode == .grid {
                    LazyVGrid(
                        columns: clubBookGridColumns,
                        alignment: .leading,
                        spacing: BookclubLibraryCardMetric.gridGap
                    ) {
                        ForEach(visibleBooks) { book in
                            bookRow(
                                book,
                                counts: counts,
                                leader: leader,
                                statuses: statuses
                            )
                        }
                    }
                } else {
                    VStack(spacing: BookclubSpace.gutter) {
                        ForEach(visibleBooks) { book in
                            bookRow(
                                book,
                                counts: counts,
                                leader: leader,
                                statuses: statuses
                            )
                        }
                    }
                }
            }
        }
    }

    private func bookRow(
        _ book: APIClubBook,
        counts: [String: Int],
        leader: String?,
        statuses: [String: ReadingStatus]
    ) -> some View {
        ClubBookRow(
            club: club,
            book: book,
            readings: readings,
            viewerStatus: statuses[book.id],
            copy: copy,
            canStartReading: canStartReading,
            activeReaderCount: counts[book.id] ?? 0,
            isMostRead: leader == book.id,
            layout: viewMode,
            onOpen: { onOpenBook(book.id) },
            onStartReading: onStartReading,
            onResumeReading: onResumeReading
        )
    }

    private func bookRank(_ book: APIClubBook) -> Int {
        switch book.typedState {
        case .available: return 0
        case .archived: return 2
        case .pastRead: return 3
        case .unknown: return 1
        }
    }
}

struct ClubBookRow: View {
    let club: APIClub
    let book: APIClubBook
    let readings: [APIClubReading]
    /// Where the reader's own reading record for this book stands, when they have one.
    let viewerStatus: ReadingStatus?
    let copy: BookclubCopy
    let canStartReading: Bool
    let activeReaderCount: Int
    let isMostRead: Bool
    var layout: BookclubViewMode = .list
    let onOpen: (() -> Void)?
    let onStartReading: (APIClubBook) -> Void
    let onResumeReading: (APIClubReading) -> Void

    /// What this reader has done with this book. Resolved once and passed down.
    ///
    /// It used to be two computed properties over a third — `activeReading` and
    /// `latestReading` both read `ownReadings`, which filtered *and sorted* every
    /// reading in the club. `body`, `statusLabel`, `cardContent` and `actionView`
    /// between them read those seven times per render, so one row re-sorted the club's
    /// readings seven times and a ten-book club seventy.
    private struct ViewerReadings {
        var active: APIClubReading?
        var latest: APIClubReading?
    }

    /// One pass, no sort, no allocation: "latest" only needs the maximum `startedAt`,
    /// and a reader has at most one open reading of a given book.
    private var viewerReadings: ViewerReadings {
        guard let membershipID = club.viewerMembership?.id else { return ViewerReadings() }

        var result = ViewerReadings()
        for reading in readings
        where reading.clubMembershipId == membershipID && reading.clubBookId == book.id {
            if reading.outcome == nil && reading.isLifecycleActive { result.active = reading }
            if result.latest == nil || (reading.startedAt ?? "") > (result.latest?.startedAt ?? "") {
                result.latest = reading
            }
        }
        return result
    }

    /// Five states, and the tone is what tells them apart. They were all drawn as bare
    /// `label-bold` in `primary`, so "Reading now" and "Not started" were the same
    /// colour at the same weight and the row said nothing at a glance. Mint is reading
    /// progress, the cobalt container is a finished book, and neither paused, started
    /// nor archived earns emphasis.
    ///
    /// An open club reading is not the same as a book the reader is turning pages in.
    /// Starting one club book pauses the reading records behind all the others while
    /// their club readings stay open, so "is it open" comes from the club and "is it
    /// moving" comes from the reader's own record. Paused takes the neutral tone, not
    /// mint: mint is progress, and a paused book is the absence of it.
    private func statusBadge(_ status: ClubBookParticipationPresentation.Status) -> BookclubStatusBadge {
        switch status {
        case .archived:
            return BookclubStatusBadge(label: copy.clubArchivedBook, tone: .neutral)
        case .pastRead:
            return BookclubStatusBadge(label: copy.clubReadingFinished, tone: .progress)
        case .unavailable:
            return BookclubStatusBadge(label: copy.clubBookStateUnavailable, tone: .neutral)
        case .pending:
            return BookclubStatusBadge(label: copy.sharedReadingPending, tone: .neutral)
        case .notStarted:
            return BookclubStatusBadge(label: copy.clubBookNotStarted, tone: .neutral)
        case .reading:
            return BookclubStatusBadge(label: copy.clubReadingNow, tone: .progress)
        case .paused:
            return BookclubStatusBadge(label: copy.clubReadingPaused, tone: .neutral)
        case .read:
            return BookclubStatusBadge(label: copy.clubReadingRead, tone: .primary)
        case .abandoned:
            return BookclubStatusBadge(label: copy.clubReadingAbandoned, tone: .neutral)
        case .withdrawn:
            return BookclubStatusBadge(label: copy.clubReadingWithdrawn, tone: .neutral)
        case .unknownOutcome:
            return BookclubStatusBadge(label: copy.clubReadingUnavailable, tone: .neutral)
        }
    }

    var body: some View {
        let viewer = viewerReadings
        let participation = ClubBookParticipationPresentation.resolve(
            bookState: book.typedState,
            activeReading: viewer.active,
            latestReading: viewer.latest,
            personalStatus: viewerStatus
        )
        let resumableReading = viewer.latest.flatMap { reading in
            reading.lifecycle == "suspended" && reading.outcome == nil ? reading : nil
        }

        // Every row opens, and every row opens the same screen: the club's side of this
        // book. It used to push the reader's *own* book screen, and only when they owned
        // the book — so a title nobody had added yet was a dead card, and a club book you
        // had finished sent you somewhere with nothing about the club on it.
        //
        // The vault carries a link back to the reader's own book screen, so nothing that
        // used to be reachable from here stopped being reachable; it is one tap further
        // on, behind the screen that is actually about the club.
        Group {
            if let onOpen {
                Button(action: onOpen) {
                    cardContent(participation, resumableReading: resumableReading)
                }
            } else {
                NavigationLink(value: AppRoute.clubBook(club: club.id, book: book.id)) {
                    cardContent(participation, resumableReading: resumableReading)
                }
            }
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityHint(copy.clubVaultOpenHint)
    }

    @ViewBuilder
    private func inlineSignals(_ participation: ClubBookParticipationPresentation) -> some View {
        statusBadge(participation.status)

        if activeReaderCount > 0 {
            ClubBookSignal(
                text: copy.clubReadingNowCount(activeReaderCount),
                systemImage: "person.2",
                tint: BookclubColor.onSurfaceVariant
            )
        }
    }

    @ViewBuilder
    private func cardContent(
        _ participation: ClubBookParticipationPresentation,
        resumableReading: APIClubReading?
    ) -> some View {
        if layout == .grid {
            gridCardContent(participation, resumableReading: resumableReading)
        } else {
            listCardContent(participation, resumableReading: resumableReading)
        }
    }

    private func gridCardContent(
        _ participation: ClubBookParticipationPresentation,
        resumableReading: APIClubReading?
    ) -> some View {
        BookclubCard(
            padding: BookclubLibraryCardMetric.cardInset
        ) {
            VStack(alignment: .leading, spacing: BookclubLibraryCardMetric.contentGap) {
                BookclubCover(
                    title: book.book.title,
                    url: book.book.coverURL,
                    size: .md,
                    fillsWidth: true
                )
                .padding(.horizontal, BookclubLibraryCardMetric.coverInlineInset)

                VStack(alignment: .leading, spacing: BookclubLibraryCardMetric.metadataGap) {
                    Text(book.book.title)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.onSurface)
                        .lineLimit(BookclubLibraryCardMetric.titleLineCount)
                        .fixedSize(horizontal: false, vertical: true)

                    Text(book.book.authorLine)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .lineLimit(BookclubLibraryCardMetric.authorLineCount)
                }

                ViewThatFits(in: .horizontal) {
                    HStack(spacing: BookclubSpace.stackSm) { inlineSignals(participation) }

                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        inlineSignals(participation)
                    }
                }

                if canStartReading, participation.action == .start {
                    Button {
                        onStartReading(book)
                    } label: {
                        Text(copy.clubStartReading)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .sm, fullWidth: false))
                }

                if canStartReading,
                   participation.action == .resume,
                   let resumableReading {
                    Button {
                        onResumeReading(resumableReading)
                    } label: {
                        Text(copy.clubResumeReading)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .sm, fullWidth: false))
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .overlay(alignment: .topTrailing) {
            if isMostRead {
                BookclubFlameMark(accessibilityLabel: copy.clubMostReaders)
                    .padding(BookclubLibraryCardMetric.cardInset)
            }
        }
    }

    private func listCardContent(
        _ participation: ClubBookParticipationPresentation,
        resumableReading: APIClubReading?
    ) -> some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                    BookclubCover(title: book.book.title, url: book.book.coverURL, size: .md)

                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        Text(book.book.title)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .fixedSize(horizontal: false, vertical: true)

                        Text(book.book.authorLine)
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .lineLimit(2)

                        Spacer(minLength: 0)

                        // The activity row belongs to the cover's baseline, not to the
                        // title's last line. The spacer keeps a one-line title from
                        // leaving the badge stranded in the middle of the card.
                        ViewThatFits(in: .horizontal) {
                            HStack(spacing: BookclubSpace.stackSm) { inlineSignals(participation) }

                            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                                inlineSignals(participation)
                            }
                        }
                        .padding(.top, BookclubSpace.s1)
                    }
                    .frame(minHeight: BookclubCover.Size.md.height, alignment: .top)
                    .frame(maxWidth: .infinity, alignment: .leading)

                    // The fire is the single status signal for this book, so keep it in the
                    // card's corner.
                    if isMostRead {
                        BookclubFlameMark(accessibilityLabel: copy.clubMostReaders)
                    }
                }

                if canStartReading, participation.action == .start {
                    // Ghost, not filled. A solid cobalt block on every unread book turned
                    // the list into a column of buttons with the books behind them, and the
                    // `book.closed` glyph next to the words "Start reading" was decoration
                    // repeating the label — `foundations.md`: an icon earns its place by
                    // saying something the words do not.
                    Button {
                        onStartReading(book)
                    } label: {
                        Text(copy.clubStartReading)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .sm, fullWidth: false))
                }

                if canStartReading,
                   participation.action == .resume,
                   let resumableReading {
                    Button {
                        onResumeReading(resumableReading)
                    } label: {
                        Text(copy.clubResumeReading)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .sm, fullWidth: false))
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}

struct ClubBookSignal: View {
    let text: String
    let systemImage: String
    let tint: Color

    var body: some View {
        Label(text, systemImage: systemImage)
            .bookclubText(.labelSm)
            .foregroundStyle(tint)
            .lineLimit(1)
            .fixedSize(horizontal: true, vertical: false)
    }
}
