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

/// Paginated, anonymous "Notes from readers" for one book.
///
/// Every request is tagged with the generation that started it and the page it asked
/// for. A reload, or a response for any other page than the one expected next, is
/// dropped, so a slow first load can never overwrite a newer one and a retried or
/// repeated "show more" can never append a page twice. A 404 is terminal: the book is
/// gone, so nothing already shown for it is kept.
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

    static let pageSize = 20

    let bookID: String
    private(set) var notes: [CommunityNote] = []
    private(set) var phase: Phase = .idle
    private(set) var hasNextPage = false
    private(set) var isLoadingMore = false
    private(set) var loadMoreFailed = false

    @ObservationIgnored private let fetch: @MainActor (String, Int, Int) async throws -> CommunityNotesPage
    @ObservationIgnored private var generation = UUID()
    @ObservationIgnored private var nextPage = 1

    init(
        bookID: String,
        fetch: @escaping @MainActor (String, Int, Int) async throws -> CommunityNotesPage
    ) {
        self.bookID = bookID
        self.fetch = fetch
    }

    /// Starts over from page one. Safe to call again: the older request is ignored.
    func reload() async {
        let token = UUID()
        generation = token
        nextPage = 1
        isLoadingMore = false
        loadMoreFailed = false
        phase = .loading
        do {
            let page = try await fetch(bookID, 1, Self.pageSize)
            guard token == generation else { return }
            notes = Self.unique(page.items)
            hasNextPage = page.hasNextPage
            nextPage = page.page + 1
            phase = .loaded
        } catch {
            guard token == generation else { return }
            settle(error, isFirstPage: true)
        }
    }

    func loadMore() async {
        guard phase == .loaded, hasNextPage, !isLoadingMore else { return }
        let token = generation
        let requested = nextPage
        isLoadingMore = true
        loadMoreFailed = false
        do {
            let page = try await fetch(bookID, requested, Self.pageSize)
            guard token == generation, requested == nextPage else { return }
            isLoadingMore = false
            let known = Set(notes.map(\.noteID))
            notes.append(contentsOf: Self.unique(page.items).filter { !known.contains($0.noteID) })
            hasNextPage = page.hasNextPage
            nextPage = page.page + 1
        } catch {
            guard token == generation else { return }
            isLoadingMore = false
            settle(error, isFirstPage: false)
        }
    }

    private func settle(_ error: any Error, isFirstPage: Bool) {
        if error is CancellationError { phase = notes.isEmpty ? .idle : .loaded; return }
        if let client = error as? APIClientError, client.errorCode?.rawValue == "NOT_FOUND" {
            notes = []
            hasNextPage = false
            phase = .notFound
            return
        }
        if isFirstPage {
            notes = []
            hasNextPage = false
            phase = .failed
        } else {
            loadMoreFailed = true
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
    @State private var model: CommunityNotesModel
    @State private var reportTarget: SafetyReportTarget?
    @State private var isShowingAll = false

    /// The page shows a handful; the rest lives in a sheet so a popular book does not
    /// turn its own screen into a feed.
    static let previewCount = 3

    init(bookID: String, services: BookCommunityServices) {
        self.services = services
        let notes = services.notes
        _model = State(
            initialValue: CommunityNotesModel(bookID: bookID) { id, page, limit in
                try await notes.communityNotes(bookID: id, page: page, limit: limit)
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
        .task { await model.reload() }
        .sheet(item: reportTargetBinding(inNotesSheet: false)) { target in
            SafetyReportSheet(target: target, service: services.safety)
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

    private var allNotesSheet: some View {
        NavigationStack {
            BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.stackSm) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    ForEach(model.notes) { note in
                        noteRow(note)
                    }
                    if model.loadMoreFailed {
                        BookclubNotice(text: copy.communityNotesError, isError: true)
                    }
                    if model.hasNextPage {
                        Button(copy.communityNotesLoadMore) { Task { await model.loadMore() } }
                            .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md, fullWidth: false))
                            .disabled(model.isLoadingMore)
                            .accessibilityIdentifier("community-notes.more")
                    }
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
        .bookclubSheet([.large])
        .accessibilityIdentifier("community-notes.sheet")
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
            if model.notes.isEmpty {
                Text(copy.communityNotesEmpty)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .accessibilityIdentifier("community-notes.empty")
            } else {
                ForEach(model.notes.prefix(Self.previewCount)) { note in
                    noteRow(note)
                }
                if model.notes.count > Self.previewCount || model.hasNextPage {
                    Button { isShowingAll = true } label: {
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
    private func noteRow(_ note: CommunityNote) -> some View {
        // Colour comes from the note itself (stable per id), never from who wrote it.
        let isRestricted = note.restricted || note.text == nil
        let accent = BookclubAccent.forKey(note.noteID)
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
                Text(text)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .fixedSize(horizontal: false, vertical: true)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .textSelection(.enabled)
                    .accessibilityIdentifier("community-note.\(note.noteID)")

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
