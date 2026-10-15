import SwiftUI

/// The pages the reader has recorded on the current reading, in the order they were
/// recorded. The API orders them; this view only asks and shows.
struct ProgressHistorySection: View {
    let recordID: String
    /// Changes when a page is recorded, so the list reloads after a save.
    let refreshToken: String
    let store: LibraryStore

    @Environment(AppSettings.self) private var settings

    @State private var pages = ProgressHistoryPages()
    @State private var phase = Phase.loading
    @State private var isShowingSheet = false
    @State private var contentHeight: CGFloat = 0

    private var entries: [APIProgressEntry] { pages.entries }
    private var hasMore: Bool { pages.hasMore }

    private enum Phase { case loading, loaded, failed }

    private var currentKey: ProgressHistoryLoadKey {
        ProgressHistoryLoadKey(recordID: recordID, order: .recorded, token: refreshToken)
    }

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }

    /// A small register entry, not a card: the history is a record to look up, so it
    /// stays one quiet line and opens in a sheet.
    var body: some View {
        Button { isShowingSheet = true } label: {
            HStack(spacing: BookclubSpace.micro) {
                Image(systemName: "clock.arrow.circlepath")
                    .bookclubIcon(BookclubIcon.sm)
                Text(copy.bookProgressHistoryTitle)
                    .bookclubText(.labelBold)
                Spacer(minLength: 0)
                Image(systemName: "chevron.right")
                    .bookclubIcon(BookclubIcon.sm)
            }
            .foregroundStyle(BookclubColor.onSurfaceVariant)
            .frame(minHeight: BookclubSpace.tapTarget)
            .contentShape(Rectangle())
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityIdentifier("reading.history.open")
        .sheet(isPresented: $isShowingSheet) {
            sheet
        }
    }

    private var sheet: some View {
        NavigationStack {
            BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.stackSm) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    switch phase {
                    case .loading where entries.isEmpty:
                        BookclubNotice(text: copy.bookProgressHistoryLoading, tone: .info, leading: .progress)
                    case .failed where entries.isEmpty:
                        BookclubNotice(text: copy.bookProgressHistoryFailed, isError: true)
                        Button(copy.retryAction) { Task { await load(reset: true) } }
                            .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
                    case _ where entries.isEmpty:
                        BookclubNotice(text: copy.bookProgressHistoryEmpty, tone: .info)
                    default:
                        list
                    }
                }
                .background {
                    GeometryReader { proxy in
                        Color.clear.preference(
                            key: ProgressHistorySheetHeightKey.self,
                            value: proxy.size.height
                        )
                    }
                }
            }
            .onPreferenceChange(ProgressHistorySheetHeightKey.self) { contentHeight = $0 }
            .navigationTitle(copy.bookProgressHistoryTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(copy.bookNoteAudienceDone) { isShowingSheet = false }
                }
            }
            .task(id: currentKey) {
                await load(reset: true)
            }
        }
        .bookclubSheet([.height(sheetHeight), .large])
    }

    /// Opens at what the list needs (a short history is not stretched to half the
    /// screen) and caps at the medium height; the large detent takes over beyond that.
    private var sheetHeight: CGFloat {
        let needed = contentHeight + BookclubSheetMetric.historyChromeHeight
        return min(max(needed, BookclubSheetMetric.historyMinimumHeight), BookclubWindow.height * 0.5)
    }

    private var list: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubCard {
                VStack(spacing: 0) {
                    ForEach(Array(entries.enumerated()), id: \.element.id) { index, entry in
                        row(entry)
                        if index < entries.count - 1 {
                            BookclubRowDivider()
                        }
                    }
                }
            }
            .accessibilityIdentifier("reading.history.list")

            if phase == .failed {
                BookclubNotice(text: copy.bookProgressHistoryFailed, isError: true)
            }
            if hasMore {
                Button(copy.bookProgressHistoryMore) { Task { await load(reset: false) } }
                    .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
                    .disabled(phase == .loading)
                    .accessibilityIdentifier("reading.history.more")
            }
        }
    }

    private func row(_ entry: APIProgressEntry) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            Text(copy.bookProgressEntryPage(entry.page))
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurface)
            if let readDate = entry.readDate {
                Text(copy.bookProgressReadOn(readDate.displayText(locale: settings.language.locale)))
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurface)
            }
            if let recorded = APITimestamp.parse(entry.recordedAt) {
                Text(copy.bookProgressRecordedOn(recorded))
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal, BookclubSpace.cardPadding)
        .padding(.vertical, BookclubSpace.stackSm)
        .accessibilityElement(children: .combine)
    }

    private func load(reset: Bool) async {
        // A response only lands if the record, sort and refresh token it was
        // requested for are still the ones on screen. Load-more runs in an
        // unstructured Task, so the .task(id:) cancellation does not reach it.
        let requestKey = currentKey
        let page = reset ? 1 : pages.nextPage
        phase = .loading
        do {
            let result = try await store.progressHistory(
                recordID: requestKey.recordID,
                order: requestKey.order,
                page: page
            )
            guard !Task.isCancelled,
                  pages.apply(result, page: page, reset: reset, requestKey: requestKey, currentKey: currentKey)
            else { return }
            phase = .loaded
        } catch is CancellationError {
            return
        } catch {
            guard !Task.isCancelled, requestKey == currentKey else { return }
            if reset { pages = ProgressHistoryPages() }
            phase = .failed
        }
    }
}

private struct ProgressHistorySheetHeightKey: PreferenceKey {
    static let defaultValue: CGFloat = 0
    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) { value = max(value, nextValue()) }
}

/// What a progress-history request was made for. A response is stale unless
/// this still matches what the view is showing.
struct ProgressHistoryLoadKey: Equatable {
    let recordID: String
    let order: ProgressHistorySort
    let token: String
}

/// The loaded pages of a progress history, and the rule for accepting a response.
struct ProgressHistoryPages: Equatable {
    var entries: [APIProgressEntry] = []
    var hasMore = false
    var nextPage = 1

    /// Applies a response and returns true, or ignores it and returns false when
    /// the request key no longer matches the current one.
    @discardableResult
    mutating func apply(
        _ result: APIProgressHistory,
        page: Int,
        reset: Bool,
        requestKey: ProgressHistoryLoadKey,
        currentKey: ProgressHistoryLoadKey
    ) -> Bool {
        guard requestKey == currentKey else { return false }
        entries = reset ? result.progressEntries : entries + result.progressEntries
        hasMore = result.hasMoreProgress
        nextPage = page + 1
        return true
    }
}
