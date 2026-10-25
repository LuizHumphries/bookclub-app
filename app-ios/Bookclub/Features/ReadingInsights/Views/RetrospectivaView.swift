import SwiftUI
struct RetrospectivaView: View {
    let store: ReadingInsightsStore
    let shareIdentity: String?
    @Environment(AppSettings.self) private var settings
    @Environment(\.colorScheme) private var colorScheme
    @State private var page = RetrospectivaStoryPageKind.totals
    @State private var includeIdentity = false
    @State private var isRendering = false
    @State private var shareFailed = false
    @State private var shareFile: ShareFile?
    @State private var temporaryShareURL: URL?
    private struct ShareFile: Identifiable { let id = UUID(); let url: URL }
    private var copy: BookclubCopy { .init(language: settings.language) }
    private var pages: [RetrospectivaStoryPageKind] { RetrospectivaStoryPageKind.allCases }
    var body: some View {
        BookclubPage(flow: .page, backdrop: .achievements) {
            RetrospectivaYearPicker(years: store.years, selectedYear: store.selectedYear, copy: copy) { year in
                page = .totals; Task { await store.openRetrospectiva(year: year) }
            }
            if let snapshot = store.retrospectiva {
                if store.retrospectivaErrorCode != nil { retry }
                TabView(selection: $page) {
                    ForEach(pages) { kind in RetrospectivaStoryPage(kind: kind, snapshot: snapshot, copy: copy).tag(kind) }
                }.tabViewStyle(.page(indexDisplayMode: .never))
                    .frame(height: BookclubPerksMetric.storyHeight).accessibilityIdentifier("retrospectiva.story")
                HStack(spacing: BookclubSpace.s1) {
                    Button(copy.retrospectivaPreviousPage) { move(-1) }.disabled(page == pages.first)
                        .accessibilityIdentifier("retrospectiva.page.previous")
                    Spacer(minLength: 0)
                    Text(copy.retrospectivaPagePosition(current: (pages.firstIndex(of: page) ?? 0) + 1, total: pages.count))
                        .bookclubText(.labelSm).accessibilityIdentifier("retrospectiva.page.position")
                    Spacer(minLength: 0)
                    Button(copy.retrospectivaNextPage) { move(1) }.disabled(page == pages.last)
                        .accessibilityIdentifier("retrospectiva.page.next")
                }.buttonStyle(BookclubButtonStyle(variant: .text, size: .sm))
                RetrospectivaShareSection(snapshot: snapshot, includeIdentity: includeIdentity, identity: shareIdentity,
                    isRendering: isRendering, shareFailed: shareFailed, copy: copy,
                    onIncludeIdentityChange: { includeIdentity = $0 }, onShare: { render(snapshot) })
            } else if store.retrospectivaErrorCode != nil || store.yearsFailed { retry } else {
                BookclubSkeletonLine(.headlineSm).bookclubSkeleton(label: copy.retrospectivaLoading)
            }
        }
        .accessibilityIdentifier("retrospectiva.content")
        .navigationTitle(copy.retrospectivaTitle).navigationBarTitleDisplayMode(.inline).toolbar(.visible, for: .navigationBar)
        .task { await store.refreshUnlockedYears(); await store.openRetrospectiva() }
        .sheet(item: $shareFile, onDismiss: cleanShare) { item in RetrospectivaShareSheet(url: item.url, onFinished: { shareFile = nil }) }
        .onDisappear(perform: cleanShare)
    }
    private var retry: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubNotice(text: store.retrospectivaErrorCode == "RETROSPECTIVA_LOCKED" ? copy.retrospectivaNotAvailable : copy.retrospectivaLoadFailed, isError: false)
            Button(copy.retryAction) { Task { await store.refreshUnlockedYears(); await store.openRetrospectiva() } }
                .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md)).accessibilityIdentifier("retrospectiva.retry")
        }
    }
    private func move(_ offset: Int) {
        let index = (pages.firstIndex(of: page) ?? 0) + offset
        if pages.indices.contains(index) { page = pages[index] }
    }
    private func render(_ snapshot: RetrospectivaSnapshot) {
        guard !isRendering else { return }
        isRendering = true; shareFailed = false
        defer { isRendering = false }
        let renderer = ImageRenderer(content: RetrospectivaShareCard(snapshot: snapshot, identity: includeIdentity ? shareIdentity : nil, copy: copy).environment(settings).environment(\.colorScheme, colorScheme))
        renderer.scale = BookclubPerksMetric.shareScale
        guard let data = renderer.uiImage?.pngData() else { shareFailed = true; return }
        let url = FileManager.default.temporaryDirectory.appendingPathComponent("retrospectiva-\(UUID().uuidString).png")
        do { try data.write(to: url, options: .completeFileProtection); cleanShare(); temporaryShareURL = url; shareFile = .init(url: url) }
        catch { shareFailed = true }
    }
    private func cleanShare() {
        if let url = temporaryShareURL { try? FileManager.default.removeItem(at: url) }; temporaryShareURL = nil
    }
}
