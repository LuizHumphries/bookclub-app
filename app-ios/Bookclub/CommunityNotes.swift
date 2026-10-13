import Observation
import SwiftUI

// MARK: - Services

/// What the book screens need to show anonymous community notes and let a reader report
/// one. Injected through the environment so the search detail and the personal book
/// screen share one wiring point; absent in previews and fixtures that do not need it.
struct BookCommunityServices {
    let notes: BookSearchService
    let safety: ClubContractService
}

private struct BookCommunityServicesKey: EnvironmentKey {
    static let defaultValue: BookCommunityServices? = nil
}

extension EnvironmentValues {
    var bookCommunityServices: BookCommunityServices? {
        get { self[BookCommunityServicesKey.self] }
        set { self[BookCommunityServicesKey.self] = newValue }
    }
}

// MARK: - Share switch rules

/// When "Share with community" exists and what it may hold. The server stays the
/// authority (a private note can never be shared and the server clears the flag when a
/// note turns private); these rules keep the UI from offering or sending the impossible.
enum CommunityShareRules {
    /// A new note created under this policy lands in All clubs only for `allClubs`;
    /// `perClub` notes start private until clubs are picked, and `allPrivate` is private.
    static func isOffered(forNewNoteIn mode: UserBookNotePrivacyMode) -> Bool {
        UserBookAnnotationVisibility.isSharable(mode.defaultNewNoteAudience.visibility)
    }

    /// A saved note offers the switch for All clubs and Per club audiences, never Private.
    static func isOffered(for annotation: APIUserBookAnnotation) -> Bool {
        annotation.canShareWithCommunity
    }

    /// What the draft switch holds after the policy changes: cleared the moment the
    /// policy stops offering it, so a hidden "on" can never be submitted.
    static func draft(_ current: Bool, afterChangingTo mode: UserBookNotePrivacyMode) -> Bool {
        current && isOffered(forNewNoteIn: mode)
    }
}

extension UserBookAnnotationVisibility {
    static func isSharable(_ visibility: UserBookAnnotationVisibility) -> Bool {
        switch visibility {
        case .allClubs, .club: true
        case .private, .unknown: false
        }
    }
}

// MARK: - State

/// Anonymous "Notes from readers" for one book: the first page feeds the inline preview, and
/// the "See more notes" sheet pages through them five at a time.
///
/// Every request is tagged with the generation that started it. A reload, or a response for
/// any other page than the one last requested, is dropped, so a slow load can never overwrite
/// a newer one. A 404 is terminal: the book is gone, so nothing already shown for it is kept.
@MainActor
@Observable
final class CommunityNotesModel {
    enum Phase: Equatable {
        case idle
        case loading
        case loaded
        case failed
        /// The book no longer exists for this reader. Not retryable.
        case notFound
    }

    static let pageSize = 5
    /// The notes endpoint rejects `page` above 1,000, so the pager never advertises more.
    static let maxPage = 1000

    let bookID: String
    /// Page one, for the inline preview.
    private(set) var notes: [CommunityNote] = []
    private(set) var phase: Phase = .idle
    private(set) var hasNextPage = false
    /// Every shared note for the book; nil when an older API does not send it.
    private(set) var total: Int?
    /// What the sheet shows, with its own page so paging never disturbs the preview.
    private(set) var sheetNotes: [CommunityNote] = []
    private(set) var sheetPage = 1
    private(set) var sheetHasNextPage = false
    private(set) var isLoadingSheet = false
    private(set) var sheetFailed = false

    @ObservationIgnored private let fetch: @MainActor (String, Int, Int) async throws -> CommunityNotesPage
    @ObservationIgnored private var generation = UUID()
    @ObservationIgnored private var sheetGeneration = UUID()

    init(
        bookID: String,
        fetch: @escaping @MainActor (String, Int, Int) async throws -> CommunityNotesPage
    ) {
        self.bookID = bookID
        self.fetch = fetch
    }

    /// Pages of five. Without a total only the next page is known, so the count grows one at a time.
    var sheetPageCount: Int {
        if let total { return min(Self.maxPage, max(1, (total + Self.pageSize - 1) / Self.pageSize)) }
        return sheetHasNextPage ? min(sheetPage + 1, Self.maxPage) : sheetPage
    }

    /// Starts over from page one. Safe to call again: the older request is ignored.
    func reload() async {
        let token = UUID()
        generation = token
        isLoadingSheet = false
        sheetFailed = false
        phase = .loading
        do {
            let page = try await fetch(bookID, 1, Self.pageSize)
            guard token == generation else { return }
            notes = Self.unique(page.items)
            hasNextPage = page.hasNextPage
            total = page.total
            sheetNotes = notes
            sheetPage = 1
            sheetHasNextPage = page.hasNextPage
            phase = .loaded
        } catch {
            guard token == generation else { return }
            settle(error, isFirstPage: true)
        }
    }

    /// Shows one page in the sheet; the page that was showing stays until the new one arrives.
    func showSheetPage(_ requested: Int) async {
        guard phase == .loaded, !isLoadingSheet, requested >= 1, requested <= sheetPageCount else { return }
        let token = generation
        let sheetToken = sheetGeneration
        isLoadingSheet = true
        sheetFailed = false
        do {
            let page = try await fetch(bookID, requested, Self.pageSize)
            guard token == generation, sheetToken == sheetGeneration else { return }
            isLoadingSheet = false
            sheetNotes = Self.unique(page.items)
            sheetHasNextPage = page.hasNextPage
            total = page.total ?? total
            // A smaller total (notes unshared meanwhile) must not leave "Page 3 of 1".
            sheetPage = total == nil ? page.page : max(1, min(page.page, sheetPageCount))
        } catch {
            guard token == generation, sheetToken == sheetGeneration else { return }
            isLoadingSheet = false
            settle(error, isFirstPage: false)
        }
    }

    /// Opening the sheet always starts on page one, which the preview already holds.
    func resetSheet() {
        // A page still in flight from the last time the sheet was open must not land on this one.
        sheetGeneration = UUID()
        isLoadingSheet = false
        sheetNotes = notes
        sheetPage = 1
        sheetHasNextPage = hasNextPage
        sheetFailed = false
    }

    private func settle(_ error: any Error, isFirstPage: Bool) {
        if error is CancellationError { phase = notes.isEmpty ? .idle : .loaded; return }
        if let client = error as? APIClientError, client.errorCode?.rawValue == "NOT_FOUND" {
            notes = []
            sheetNotes = []
            hasNextPage = false
            sheetHasNextPage = false
            phase = .notFound
            return
        }
        if isFirstPage {
            notes = []
            sheetNotes = []
            hasNextPage = false
            sheetHasNextPage = false
            phase = .failed
        } else {
            sheetFailed = true
        }
    }

    private static func unique(_ items: [CommunityNote]) -> [CommunityNote] {
        var seen = Set<String>()
        return items.filter { seen.insert($0.noteID).inserted }
    }
}

// MARK: - View

/// Reads the services from the environment; draws nothing when there are none.
struct BookCommunityNotesSection: View {
    let bookID: String

    @Environment(\.bookCommunityServices) private var services

    var body: some View {
        if let services {
            CommunityNotesSection(bookID: bookID, services: services)
                .id(bookID)
        }
    }
}

struct CommunityNotesSection: View {
    let services: BookCommunityServices

    @Environment(AppSettings.self) private var settings
    @State private var noteModel: CommunityNotesModel
    @State private var reviewModel: CommunityNotesModel
    @State private var tab: UserBookAnnotationKind = .note
    @State private var reportTarget: SafetyReportTarget?
    @State private var openedReview: CommunityNote?
    @State private var isShowingAll = false

    /// The page shows a handful of notes and a single review; the rest lives in a sheet so
    /// a popular book does not turn its own screen into a feed.
    static let previewCount = 3
    static let reviewPreviewCount = 1

    private var model: CommunityNotesModel { tab == .review ? reviewModel : noteModel }
    private var inlineCount: Int { tab == .review ? Self.reviewPreviewCount : Self.previewCount }

    init(bookID: String, services: BookCommunityServices) {
        self.services = services
        let notes = services.notes
        _noteModel = State(
            initialValue: CommunityNotesModel(bookID: bookID) { id, page, limit in
                try await notes.communityNotes(bookID: id, page: page, limit: limit, kind: .note)
            }
        )
        _reviewModel = State(
            initialValue: CommunityNotesModel(bookID: bookID) { id, page, limit in
                try await notes.communityNotes(bookID: id, page: page, limit: limit, kind: .review)
            }
        )
    }

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubSectionHeader(title: copy.communityNotesTitle)
            Text(copy.communityNotesIntro)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            content
        }
        .accessibilityIdentifier("community-notes")
        .task {
            async let notes: Void = noteModel.reload()
            async let reviews: Void = reviewModel.reload()
            _ = await (notes, reviews)
        }
        .sheet(item: reportTargetBinding(inNotesSheet: false)) { target in
            SafetyReportSheet(target: target, service: services.safety)
        }
        .sheet(item: openedReviewBinding(inNotesSheet: false)) { note in
            openedReviewSheet(note)
        }
        .sheet(isPresented: $isShowingAll) {
            allNotesSheet
        }
    }

    /// A report opens from whichever presenter is on top, since a sheet cannot stack from its parent.
    private func reportTargetBinding(inNotesSheet: Bool) -> Binding<SafetyReportTarget?> {
        Binding(
            get: { isShowingAll == inNotesSheet ? reportTarget : nil },
            set: { reportTarget = $0 }
        )
    }

    private func openedReviewBinding(inNotesSheet: Bool) -> Binding<CommunityNote?> {
        Binding(
            get: { isShowingAll == inNotesSheet ? openedReview : nil },
            set: { openedReview = $0 }
        )
    }

    private func openedReviewSheet(_ note: CommunityNote) -> some View {
        NavigationStack {
            BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.stackSm) {
                noteRow(note, isFull: true)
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
        .accessibilityIdentifier("community-notes.review-sheet")
    }

    private var kindPicker: some View {
        Picker(copy.communityNotesTitle, selection: $tab) {
            Text(copy.bookTabNotes).tag(UserBookAnnotationKind.note)
            Text(copy.bookTabReviews).tag(UserBookAnnotationKind.review)
        }
        .pickerStyle(.segmented)
        .accessibilityIdentifier("community-notes.tab")
    }

    private var allNotesSheet: some View {
        NavigationStack {
            ScrollViewReader { proxy in
            BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.stackSm) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    // A new page starts at its first note, not where the Next button was.
                    Color.clear.frame(height: 0).id("community-notes.sheet.top")
                    kindPicker
                        .onChange(of: tab) { model.resetSheet() }
                    ForEach(model.sheetNotes) { note in
                        noteRow(note)
                    }
                    if model.sheetFailed {
                        BookclubNotice(text: copy.communityNotesError, isError: true)
                    }
                    if model.sheetPageCount > 1 {
                        pager
                    }
                }
            }
            .onChange(of: model.sheetPage) {
                proxy.scrollTo("community-notes.sheet.top", anchor: .top)
            }
            }
            .navigationTitle(copy.communityNotesTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(copy.bookNoteAudienceDone) { isShowingAll = false }
                }
            }
        }
        .sheet(item: reportTargetBinding(inNotesSheet: true)) { target in
            SafetyReportSheet(target: target, service: services.safety)
        }
        .sheet(item: openedReviewBinding(inNotesSheet: true)) { note in
            openedReviewSheet(note)
        }
        .bookclubSheet([.large])
        .accessibilityIdentifier("community-notes.sheet")
    }

    /// Previous, "Page N of M", Next: five notes per page.
    private var pager: some View {
        let previous = Button { Task { await model.showSheetPage(model.sheetPage - 1) } } label: {
            Label(copy.communityNotesPreviousPage, systemImage: "chevron.left")
        }
        .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md, fullWidth: false))
        .disabled(model.sheetPage <= 1 || model.isLoadingSheet)
        .accessibilityIdentifier("community-notes.previous")
        let page = Text(copy.homePageOf(model.sheetPage, model.sheetPageCount))
            .bookclubText(.labelBold)
            .foregroundStyle(BookclubColor.onSurfaceVariant)
            .frame(maxWidth: .infinity)
            .accessibilityIdentifier("community-notes.page")
        let next = Button { Task { await model.showSheetPage(model.sheetPage + 1) } } label: {
            Label(copy.communityNotesNextPage, systemImage: "chevron.right")
                .labelStyle(.titleAndIcon)
        }
        .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md, fullWidth: false))
        .disabled(model.sheetPage >= model.sheetPageCount || model.isLoadingSheet)
        .accessibilityIdentifier("community-notes.next")
        // Large type or longer Portuguese labels stack the page label above the buttons.
        return ViewThatFits(in: .horizontal) {
            HStack(spacing: BookclubSpace.stackSm) {
                previous
                page
                next
            }
            VStack(spacing: BookclubSpace.stackSm) {
                page
                HStack(spacing: BookclubSpace.stackSm) {
                    previous
                    Spacer(minLength: 0)
                    next
                }
            }
        }
    }

    @ViewBuilder
    private var content: some View {
        switch model.phase {
        case .idle, .loading:
            BookclubNotice(text: copy.communityNotesLoading, tone: .info, leading: .progress)
                .accessibilityIdentifier("community-notes.loading")
        case .notFound:
            BookclubNotice(text: copy.communityNotesNotFound, isError: false)
                .accessibilityIdentifier("community-notes.not-found")
        case .failed:
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubNotice(text: copy.communityNotesError, isError: true)
                Button(copy.communityNotesRetry) { Task { await model.reload() } }
                    .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md, fullWidth: false))
                    .accessibilityIdentifier("community-notes.retry")
            }
            .accessibilityIdentifier("community-notes.error")
        case .loaded:
            if noteModel.notes.isEmpty && reviewModel.notes.isEmpty {
                Text(copy.communityNotesEmpty)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .accessibilityIdentifier("community-notes.empty")
            } else {
                kindPicker
                if model.notes.isEmpty {
                    Text(copy.communityNotesEmpty)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .accessibilityIdentifier("community-notes.empty")
                }
                ForEach(model.notes.prefix(inlineCount)) { note in
                    noteRow(note)
                }
                if model.notes.count > inlineCount || model.hasNextPage || (model.total ?? 0) > inlineCount {
                    Button { model.resetSheet(); isShowingAll = true } label: {
                        HStack {
                            Text(copy.communityNotesSeeMore)
                                .bookclubText(.labelBold)
                                .foregroundStyle(BookclubColor.onSurface)
                            Spacer(minLength: 0)
                            Image(systemName: "chevron.right")
                                .bookclubIcon(BookclubIcon.sm)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                        }
                        .frame(minHeight: BookclubSpace.tapTarget)
                        .contentShape(Rectangle())
                    }
                    .buttonStyle(BookclubPressStyle())
                    .accessibilityIdentifier("community-notes.see-more")
                }
            }
        }
    }

    /// No author, avatar or club: the API sends none and a note must stay anonymous.
    private func noteRow(_ note: CommunityNote, isFull: Bool = false) -> some View {
        // Colour comes from the note itself (stable per id), never from who wrote it.
        let isRestricted = note.restricted || note.text == nil
        let accent = BookclubAccent.forKey(note.noteID)
        // A review in a list is a short, blurred-out preview that opens the whole text.
        let previews = !isFull && note.kind == .review
        let scalars = note.text?.unicodeScalars.count ?? 0
        let isCut = previews && scalars > BookclubReviewMetric.clubPreviewCharacters
        return HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
            // A reader's voice: a quote mark gives the note life without naming anyone.
            if !isRestricted {
                Image(systemName: "quote.opening")
                    .bookclubIcon(BookclubIcon.md)
                    .foregroundStyle(accent.ink)
                    .accessibilityHidden(true)
            }
            if isRestricted {
                Text(copy.communityNotesRestricted)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .accessibilityIdentifier("community-note.restricted.\(note.noteID)")
            } else if let text = note.text {
                VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                    if note.kind == .review {
                        Text(copy.bookKindReview)
                            .bookclubText(.labelSm)
                            .foregroundStyle(accent.ink)
                    }
                    Text(isCut ? String(String.UnicodeScalarView(text.unicodeScalars.prefix(BookclubReviewMetric.clubPreviewCharacters))).trimmingCharacters(in: .whitespacesAndNewlines) : text)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurface)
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
                        .textSelection(.enabled)
                        .accessibilityIdentifier("community-note.\(note.noteID)")
                    if isCut {
                        Button(copy.bookViewMore) { openedReview = note }
                            .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
                            .accessibilityIdentifier("community-note.view-more.\(note.noteID)")
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .contentShape(Rectangle())
                .onTapGesture {
                    if isCut { openedReview = note }
                }

                if !isFull {
                Button {
                    reportTarget = .communityNote(bookID: model.bookID, noteID: note.noteID)
                } label: {
                    Image(systemName: "flag")
                        .bookclubIcon(BookclubIcon.md)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                        .contentShape(Rectangle())
                }
                .buttonStyle(BookclubPressStyle())
                .accessibilityLabel(copy.safetyReportAction)
                .accessibilityHint(copy.communityNotesReportHint)
                .accessibilityIdentifier("community-note.report.\(note.noteID)")
                }
            }
        }
        .padding(BookclubSpace.s2)
        .background(isRestricted ? BookclubColor.surfaceContainerLow : accent.messageFill)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
    }
}

extension SafetyReportTarget: Identifiable {
    var id: String {
        switch self {
        case let .sharedNote(club, book, member, annotation): "shared-note:\(club):\(book):\(member):\(annotation)"
        case let .pageReaction(club, book, member, reaction): "page-reaction:\(club):\(book):\(member):\(reaction)"
        case let .memberProfile(club, member): "member:\(club):\(member)"
        case let .clubDetails(club): "club:\(club)"
        case let .communityNote(book, note): "community-note:\(book):\(note)"
        }
    }
}
