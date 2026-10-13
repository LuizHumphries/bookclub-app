import SwiftUI

/// The shared pushed Badges destination. Every entry point opens the collection in the
/// same unselected state so the route never steals focus from the reader's chosen source.
struct BadgesView: View {
    let store: BadgesStore

    @Environment(AppSettings.self) private var settings
    @Environment(\.dismiss) private var dismiss
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }

    init(store: BadgesStore) {
        self.store = store
    }

    var body: some View {
        BookclubPage(flow: .page, backdrop: .achievements) {
            header

            Group {
                if store.isInitialLoading {
                    BadgesLoadingState(label: copy.badgesLoading)
                } else if case .failed = store.state, store.items.isEmpty {
                    BadgesFailureState(copy: copy) { Task { await store.refresh() } }
                } else if store.state == .sessionLost {
                    BadgesSessionLostState(copy: copy)
                } else if store.isSuccessfulEmpty {
                    BadgesEmptyState(copy: copy)
                } else {
                    BadgeCollection(
                        store: store,
                        copy: copy,
                        dynamicTypeSize: dynamicTypeSize
                    )
                }
            }
        }
        .toolbar(.hidden, for: .navigationBar)
        .task {
            await store.loadIfNeeded()
        }
        .onDisappear { store.clearSelection() }
        .refreshable { await store.refresh() }
        .sheet(
            item: Binding(
                get: { store.selectedItem },
                set: { value in
                    if value == nil { store.clearSelection() }
                }
            ),
            onDismiss: { store.clearSelection() }
        ) { item in
            BadgeDetailSheet(
                item: item,
                familyProgress: store.families.first(where: { $0.family == item.family }),
                copy: copy
            )
        }
    }

    private var header: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            Button { dismiss() } label: {
                Image(systemName: "arrow.left")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(BookclubColor.onSurface)
                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    .background(BookclubColor.primaryFixed, in: Circle())
            }
            .accessibilityLabel(copy.backAction)

            VStack(alignment: .leading, spacing: BookclubSpace.inlineIconLabel) {
                Text(copy.badgesTitle)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.primary)
                Text(copy.badgesSubtitle)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
    }

}

/// A global, dismissible celebration shown after the server confirms one or more new
/// badges. The card is a horizontal carousel so a burst of awards stays one calm
/// interruption. Its scrim is a separate layer: it remains fixed to the window while
/// the card exits, then the shell advances the store after the animation completes.
struct BadgeAwardModal: View {
    let items: [BadgeDefinition]
    let copy: BookclubCopy
    var animatesEntrance = true
    var onPageAppeared: ((String) -> Void)?
    var onDone: (([String]) -> Void)?
    var onViewAll: (([String]) -> Void)?

    @Environment(\.dismiss) private var dismiss
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var selectedIndex = 0
    @State private var presentedAwardIDs = Set<String>()
    @State private var pagerHeight: CGFloat = 0
    @State private var cardOpacity = 1.0
    @State private var cardOffset: CGFloat = 0
    @State private var scrimOpacity = 1.0
    @State private var hasRequestedDismissal = false

    init(
        items: [BadgeDefinition],
        copy: BookclubCopy,
        animatesEntrance: Bool = true,
        onPageAppeared: ((String) -> Void)? = nil,
        onDone: (([String]) -> Void)? = nil,
        onViewAll: (([String]) -> Void)? = nil
    ) {
        self.items = items
        self.copy = copy
        self.animatesEntrance = animatesEntrance
        self.onPageAppeared = onPageAppeared
        self.onDone = onDone
        self.onViewAll = onViewAll
    }

    /// Compatibility initializer for one-page previews and existing golden fixtures.
    init(item: BadgeDefinition, copy: BookclubCopy, animatesEntrance: Bool = true) {
        self.init(items: [item], copy: copy, animatesEntrance: animatesEntrance)
    }

    private var boundedIndex: Int {
        guard !displayedItems.isEmpty else { return 0 }
        return min(max(selectedIndex, 0), displayedItems.count - 1)
    }

    private var displayedItems: [BadgeDefinition] {
        guard !presentedAwardIDs.isEmpty else { return items }
        return items.filter { presentedAwardIDs.contains($0.id) }
    }

    private var initialPagerHeight: CGFloat {
        BookclubBadgeMetric.expandedArt
            + BookclubSpace.pageSection * 2
            + BookclubSpace.stackMd * 2
            + BookclubSpace.stackLg
    }

    var body: some View {
        ZStack {
            Button(action: { requestDismissal(.done) }) {
                BookclubColor.sheetScrim
                    .ignoresSafeArea()
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(copy.badgeClose)
            .opacity(scrimOpacity)
            .accessibilityHidden(hasRequestedDismissal)

            GeometryReader { proxy in
                ScrollView {
                    VStack(spacing: BookclubSpace.zero) {
                        Spacer(minLength: BookclubSpace.pageSection)
                        BookclubCard(fill: BookclubColor.surfaceContainerLowest) {
                            VStack(spacing: BookclubSpace.stackMd) {
                                TabView(selection: $selectedIndex) {
                                    ForEach(Array(displayedItems.enumerated()), id: \.element.id) { index, item in
                                        BadgeAwardPage(
                                            item: item,
                                            copy: copy,
                                            animatesEntrance: animatesEntrance && index == boundedIndex
                                        )
                                        .tag(index)
                                        .padding(.horizontal, BookclubSpace.pageHorizontalInset)
                                        .background {
                                            GeometryReader { pageProxy in
                                                Color.clear.preference(
                                                    key: BadgeAwardPageHeightKey.self,
                                                    value: [item.id: pageProxy.size.height]
                                                )
                                            }
                                        }
                                    }
                                }
                                .tabViewStyle(.page(indexDisplayMode: .never))
                                // TabView has no useful intrinsic height. Page preferences
                                // measure the full coin-plus-copy stack, then the surrounding
                                // scroll view handles any overflow at large Dynamic Type.
                                .frame(height: max(pagerHeight, initialPagerHeight))
                                .onPreferenceChange(BadgeAwardPageHeightKey.self) { heights in
                                    pagerHeight = heights.values.max() ?? pagerHeight
                                }

                                if displayedItems.count > 1 {
                                    HStack(spacing: BookclubSpace.stackSm) {
                                        Button {
                                            move(to: boundedIndex - 1)
                                        } label: {
                                            Image(systemName: "chevron.left")
                                                .bookclubIcon(BookclubIcon.sm)
                                                .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                                        }
                                        .buttonStyle(BookclubPressStyle())
                                        .accessibilityLabel(copy.badgeAwardPrevious)
                                        .disabled(boundedIndex == 0)

                                        Text(copy.badgeAwardPage(boundedIndex + 1, displayedItems.count))
                                            .bookclubText(.labelBold)
                                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                                            .accessibilityLabel(copy.badgeAwardPage(boundedIndex + 1, displayedItems.count))

                                        Button {
                                            move(to: boundedIndex + 1)
                                        } label: {
                                            Image(systemName: "chevron.right")
                                                .bookclubIcon(BookclubIcon.sm)
                                                .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                                        }
                                        .buttonStyle(BookclubPressStyle())
                                        .accessibilityLabel(copy.badgeAwardNext)
                                        .disabled(boundedIndex == displayedItems.count - 1)
                                    }
                                }

                                VStack(spacing: BookclubSpace.stackSm) {
                                    Button(copy.badgeAwardViewAll) {
                                        requestDismissal(.viewAll)
                                    }
                                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md, fullWidth: true))

                                    Button(copy.badgeAwardDone) {
                                        requestDismissal(.done)
                                    }
                                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md, fullWidth: true))
                                }
                            }
                            .padding(.horizontal, BookclubSpace.pageHorizontalInset)
                            .padding(.vertical, BookclubSpace.pageSection)
                        }
                        .padding(.horizontal, BookclubSpace.pageHorizontalInset)

                        Spacer(minLength: BookclubSpace.pageSection)
                    }
                    .frame(minHeight: proxy.size.height)
                }
                .scrollIndicators(.hidden)
            }
            .frame(maxWidth: BookclubBadgeMetric.awardMaxWidth)
            .opacity(cardOpacity)
            .offset(y: cardOffset)
        }
        .ignoresSafeArea()
        .presentationBackground(.clear)
        .accessibilityElement(children: .contain)
        .accessibilityAddTraits(.isModal)
        .onAppear {
            if presentedAwardIDs.isEmpty {
                presentedAwardIDs = Set(items.map(\.id))
            }
            announceCurrentPage()
            present()
        }
        .onChange(of: selectedIndex) { _, _ in announceCurrentPage() }
        .onChange(of: items.map(\.id)) { _, newIDs in
            let newIDSet = Set(newIDs)
            if presentedAwardIDs.isEmpty || presentedAwardIDs.isDisjoint(with: newIDSet) {
                presentedAwardIDs = newIDSet
                selectedIndex = 0
                hasRequestedDismissal = false
                present()
            } else {
                selectedIndex = boundedIndex
            }
            announceCurrentPage()
        }
        .onChange(of: reduceMotion) { _, reduced in
            if reduced { settlePresentation() }
        }
    }

    private enum Dismissal {
        case done
        case viewAll
    }

    private func announceCurrentPage() {
        guard displayedItems.indices.contains(boundedIndex) else { return }
        onPageAppeared?(displayedItems[boundedIndex].id)
    }

    private func move(to index: Int) {
        guard displayedItems.indices.contains(index), index != boundedIndex else { return }
        withAnimation(BookclubMotion.standard) {
            selectedIndex = index
        }
    }

    private func present() {
        guard animatesEntrance, !reduceMotion else {
            settlePresentation()
            return
        }

        cardOpacity = 0
        cardOffset = BookclubSpace.s2
        scrimOpacity = 0
        withAnimation(BookclubMotion.standard) {
            scrimOpacity = 1
        }
        withAnimation(BookclubMotion.exit) {
            cardOpacity = 1
            cardOffset = 0
        }
    }

    private func requestDismissal(_ dismissal: Dismissal) {
        guard !hasRequestedDismissal else { return }
        hasRequestedDismissal = true

        guard !reduceMotion else {
            settlePresentation()
            finishDismissal(dismissal, ids: presentedAwardIDs.isEmpty ? items.map(\.id) : Array(presentedAwardIDs))
            return
        }

        // The scrim is deliberately animated in its own transaction. It never inherits
        // the card's offset, so an exit frame cannot drag the dimmed window with it.
        withAnimation(BookclubMotion.exit) {
            cardOpacity = 0
            cardOffset = BookclubSpace.s2
        }
        withAnimation(BookclubMotion.standard) {
            scrimOpacity = 0
        }
        Task { @MainActor in
            try? await Task.sleep(for: .seconds(BookclubMotion.durationBase))
            guard !Task.isCancelled else { return }
            finishDismissal(dismissal, ids: presentedAwardIDs.isEmpty ? items.map(\.id) : Array(presentedAwardIDs))
        }
    }

    private func finishDismissal(_ dismissal: Dismissal, ids: [String]) {
        switch dismissal {
        case .done:
            if let onDone {
                onDone(ids)
            } else {
                dismiss()
            }
        case .viewAll:
            if let onViewAll {
                onViewAll(ids)
            } else {
                dismiss()
            }
        }
    }

    private func settlePresentation() {
        var transaction = Transaction()
        transaction.disablesAnimations = true
        withTransaction(transaction) {
            cardOpacity = 1
            cardOffset = 0
            scrimOpacity = 1
        }
    }
}

private struct BadgeAwardPage: View {
    let item: BadgeDefinition
    let copy: BookclubCopy
    let animatesEntrance: Bool

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var sparklesVisible = false

    var body: some View {
        VStack(spacing: BookclubSpace.stackMd) {
            BadgeEntrance(itemID: item.id, animatesEntrance: animatesEntrance) { isVisible in
                sparklesVisible = isVisible
            } content: {
                ZStack {
                    if !reduceMotion {
                        BadgeAwardSparkles(isVisible: sparklesVisible)
                    }
                    BookclubAchievementMedallion(
                        item: item,
                        copy: copy,
                        size: BookclubBadgeMetric.expandedArt,
                        animatesOnAppear: false,
                        isInteractive: true
                    )
                }
            }

            VStack(spacing: BookclubSpace.relatedSiblings) {
                Text(copy.badgeAwardTitle)
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.primary)
                    .multilineTextAlignment(.center)
                Text(copy.badgeTitle(id: item.id, fallback: item.title))
                    .bookclubText(.headlineSm)
                    .foregroundStyle(BookclubColor.onSurface)
                    .multilineTextAlignment(.center)
                Text(copy.badgeAwardBody)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .multilineTextAlignment(.center)
            }
            .fixedSize(horizontal: false, vertical: true)
        }
        .frame(maxWidth: .infinity)
        .fixedSize(horizontal: false, vertical: true)
    }
}

private struct BadgeAwardPageHeightKey: PreferenceKey {
    static let defaultValue: [String: CGFloat] = [:]

    static func reduce(value: inout [String: CGFloat], nextValue: () -> [String: CGFloat]) {
        value.merge(nextValue(), uniquingKeysWith: { _, next in next })
    }
}

/// Reusable, cancellable entrance for the 200pt badge coin. It owns the outer
/// rise/scale/turn so the medallion can keep its own touch-spin state without
/// replaying a second entrance turn.
private struct BadgeEntrance<Content: View>: View {
    let itemID: String
    let animatesEntrance: Bool
    let onSparklesChanged: (Bool) -> Void
    let content: () -> Content

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.scenePhase) private var scenePhase
    @State private var entranceProgress = 1.0
    @State private var badgeScale = 1.0

    init(
        itemID: String,
        animatesEntrance: Bool = true,
        onSparklesChanged: @escaping (Bool) -> Void = { _ in },
        @ViewBuilder content: @escaping () -> Content
    ) {
        self.itemID = itemID
        self.animatesEntrance = animatesEntrance
        self.onSparklesChanged = onSparklesChanged
        self.content = content
    }

    var body: some View {
        content()
            .offset(
                y: reduceMotion
                    ? 0
                    : BookclubMotion.badgeAwardRiseDistance * (1 - entranceProgress)
            )
            .scaleEffect(reduceMotion ? 1 : badgeScale)
            .rotation3DEffect(
                .degrees(reduceMotion ? 0 : 360 * entranceProgress),
                axis: (x: 0, y: 1, z: 0),
                perspective: BookclubMotion.badgePerspective
            )
            .task(id: "\(itemID)-\(animatesEntrance)-\(reduceMotion)-\(scenePhase)") {
                guard animatesEntrance else {
                    settle()
                    return
                }
                guard scenePhase == .active else {
                    settle()
                    return
                }

                entranceProgress = reduceMotion ? 1 : 0
                badgeScale = reduceMotion ? 1 : BookclubMotion.badgeAwardInitialScale
                onSparklesChanged(false)
                guard !reduceMotion else { return }

                withAnimation(BookclubMotion.badgeAwardEntrance) {
                    entranceProgress = 1
                    badgeScale = 1 + BookclubMotion.badgeAwardZoomOvershoot
                }

                try? await Task.sleep(
                    for: .milliseconds(Int64(BookclubMotion.badgeAwardSparklesDelay * 1_000))
                )
                guard !Task.isCancelled, scenePhase == .active else {
                    settle()
                    return
                }
                withAnimation(BookclubMotion.badgeAwardSparkles) {
                    onSparklesChanged(true)
                }

                let remainingEntrance = max(
                    0,
                    BookclubMotion.durationBurst - BookclubMotion.badgeAwardSparklesDelay
                )
                try? await Task.sleep(for: .seconds(remainingEntrance))
                guard !Task.isCancelled, scenePhase == .active else {
                    settle()
                    return
                }
                withAnimation(BookclubMotion.standard) {
                    badgeScale = 1
                }
            }
            .onChange(of: reduceMotion) { _, reduced in
                if reduced { settle() }
            }
            .onChange(of: scenePhase) { _, phase in
                if phase != .active { settle() }
            }
    }

    private func settle() {
        var transaction = Transaction()
        transaction.disablesAnimations = true
        withTransaction(transaction) {
            entranceProgress = 1
            badgeScale = 1
        }
        onSparklesChanged(false)
    }
}

struct BadgeAwardSparkles: View {
    let isVisible: Bool

    var body: some View {
        ForEach(0..<BookclubSelection.sparkCount, id: \.self) { index in
            let angle = Double(index) * .pi * 2 / Double(BookclubSelection.sparkCount)
            Image(systemName: index.isMultiple(of: 2) ? "sparkle" : "diamond.fill")
                .font(.system(size: BookclubSelection.sparkSize, weight: .semibold))
                .foregroundStyle([BookclubColor.primary, BookclubColor.secondary, BookclubColor.tertiary][index % 3])
                .rotationEffect(.degrees(isVisible ? Double(index) * BookclubSelection.sparkRotation : 0))
                .offset(
                    x: isVisible ? cos(angle) * BookclubSelection.sparkRadius : 0,
                    y: isVisible ? sin(angle) * BookclubSelection.sparkRadius : 0
                )
                .opacity(isVisible ? 1 : 0)
                .scaleEffect(isVisible ? 1 : 0.2)
                .accessibilityHidden(true)
                .allowsHitTesting(false)
        }
    }
}

private struct BadgeCollection: View {
    let store: BadgesStore
    let copy: BookclubCopy
    let dynamicTypeSize: DynamicTypeSize
    @State private var availableWidth: CGFloat = .infinity
    @State private var focusReturnID: String?

    private var isAccessibilitySize: Bool { dynamicTypeSize.isBookclubAccessibilitySize }

    private var columnCount: Int {
        if isAccessibilitySize { return BookclubBadgeMetric.accessibilityColumnCount }
        if availableWidth.isFinite && availableWidth > 0 && availableWidth <
            BookclubBadgeMetric.narrowWidthThreshold - BookclubSpace.containerMargin * 2 {
            return BookclubBadgeMetric.narrowColumnCount
        }
        return BookclubBadgeMetric.standardColumnCount
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.pageSection) {
            if case .failed = store.state, !store.items.isEmpty {
                BookclubNotice(text: copy.badgesFailedBody, tone: .error)
                Button(copy.clubRetry) { Task { await store.refresh() } }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
            }
            collectionSummary

            ForEach(store.items.groupedByFamily, id: \.family) { group in
                VStack(alignment: .leading, spacing: BookclubSpace.sectionContent) {
                    Text(copy.badgeFamilyTitle(group.family))
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)

                    LazyVGrid(
                        columns: Array(
                            repeating: GridItem(.flexible(minimum: BookclubSpace.tapTarget), spacing: BookclubBadgeMetric.gridGap),
                            count: columnCount
                        ),
                        spacing: BookclubBadgeMetric.gridGap
                    ) {
                        ForEach(group.items) { item in
                            BookclubAchievementTile(
                                item: item,
                                familyProgress: store.families.first(where: { $0.family == item.family }),
                                copy: copy,
                                focusOnAppear: focusReturnID == item.id,
                                onTap: { store.select(item.id) }
                            )
                        }
                    }
                }
            }
        }
        .background {
            GeometryReader { proxy in
                Color.clear.preference(key: BadgeWidthPreferenceKey.self, value: proxy.size.width)
            }
        }
        .onPreferenceChange(BadgeWidthPreferenceKey.self) { availableWidth = $0 }
        .onChange(of: store.selectedID) { oldValue, newValue in
            if newValue == nil, let oldValue {
                focusReturnID = oldValue
            } else {
                focusReturnID = nil
            }
        }
    }

    private var collectionSummary: some View {
        let earned = store.earnedItems.count
        return HStack(alignment: .firstTextBaseline) {
            BadgeCollectionCounter(
                earned: earned,
                total: store.items.count,
                accessibilityLabel: copy.badgeEarnedSummary(earned, store.items.count)
            )
            Spacer(minLength: BookclubSpace.s1)
            if store.isRefreshing {
                ProgressView().tint(BookclubColor.primary)
            }
        }
    }
}

private struct BadgeCollectionCounter: View {
    let earned: Int
    let total: Int
    let accessibilityLabel: String

    private func padded(_ value: Int) -> String {
        let text = String(value)
        return text.count >= 2 ? text : "0\(text)"
    }

    var body: some View {
        HStack(spacing: BookclubSpace.zero) {
            Text(padded(earned))
                .foregroundStyle(BookclubColor.primary)
            Text("/")
                .foregroundStyle(BookclubColor.onSurfaceVariant)
            Text(padded(total))
                .foregroundStyle(BookclubColor.onSurfaceVariant)
        }
        .bookclubText(.headlineSm)
        .monospacedDigit()
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(accessibilityLabel)
    }
}

private struct BadgeWidthPreferenceKey: PreferenceKey {
    static let defaultValue: CGFloat = 0

    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) {
        value = nextValue()
    }
}

private struct BookclubAchievementTile: View {
    let item: BadgeDefinition
    let familyProgress: BadgeFamilyProgress?
    let copy: BookclubCopy
    let focusOnAppear: Bool
    let onTap: () -> Void

    @AccessibilityFocusState private var accessibilityFocused: Bool

    private var displayState: BadgeDisplayState {
        item.displayState(familyProgress: familyProgress)
    }

    private var label: String {
        copy.badgeAccessibilityLabel(
            id: item.id,
            fallbackTitle: item.title,
            description: item.description,
            earned: displayState == .earned,
            threshold: item.threshold,
            earnedAt: item.earnedAt,
            displayState: displayState
        )
    }

    var body: some View {
        Button(action: onTap) {
            BookclubAchievementMedallion(
                item: item,
                copy: copy,
                size: BookclubBadgeMetric.art,
                familyProgress: familyProgress
            )
            .frame(maxWidth: .infinity, minHeight: BookclubSpace.tapTarget)
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(label)
        .accessibilityFocused($accessibilityFocused)
        .task(id: focusOnAppear) {
            guard focusOnAppear else { return }
            await Task.yield()
            accessibilityFocused = true
        }
    }
}

struct BookclubAchievementMedallion: View {
    let item: BadgeDefinition
    let copy: BookclubCopy
    let size: CGFloat
    var familyProgress: BadgeFamilyProgress? = nil
    var animatesOnAppear = false
    var continuouslyRotates = false
    var isInteractive = false

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.scenePhase) private var scenePhase
    @State private var turn = 0.0
    @State private var dragTurn = 0.0
    @State private var spinTrigger = 0

    private var displayState: BadgeDisplayState {
        item.displayState(familyProgress: familyProgress)
    }

    private var artSaturation: Double {
        switch displayState {
        case .earned: 1
        case .inProgress: BookclubMotion.badgeInProgressSaturation
        case .locked: 0
        }
    }

    private var artOpacity: Double {
        switch displayState {
        case .earned: 1
        case .inProgress: BookclubMotion.badgeInProgressOpacity
        case .locked: BookclubMotion.badgeLockedOpacity
        }
    }

    var body: some View {
        Group {
            if isInteractive {
                coinArt
                    .gesture(dragGesture)
                    .onTapGesture {
                        spinOnce()
                    }
            } else {
                coinArt
            }
        }
        .onChange(of: item.id) { _, _ in
            guard animatesOnAppear else { return }
            replayTurn()
        }
        .onAppear {
            if continuouslyRotates {
                startContinuousTurn()
            } else if animatesOnAppear {
                replayTurn()
            }
        }
        .onDisappear {
            stopAnimations()
        }
        .onChange(of: scenePhase) { _, phase in
            guard continuouslyRotates else { return }
            if phase == .active {
                startContinuousTurn()
            } else {
                stopAnimations()
            }
        }
        .onChange(of: reduceMotion) { _, reduced in
            if reduced {
                stopAnimations()
            } else if continuouslyRotates {
                startContinuousTurn()
            }
        }
        .sensoryFeedback(.selection, trigger: spinTrigger)
        .accessibilityHidden(!isInteractive)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(copy.badgeAccessibilityLabel(
            id: item.id,
            fallbackTitle: item.title,
            description: item.description,
            earned: displayState == .earned,
            threshold: item.threshold,
            earnedAt: item.earnedAt,
            displayState: displayState
        ))
        .accessibilityAddTraits(isInteractive ? .isButton : [])
        .accessibilityAction {
            guard isInteractive else { return }
            spinOnce()
        }
        .accessibilityAction(named: Text(copy.badgeSpin)) {
            guard isInteractive else { return }
            spinOnce()
        }
    }

    private var coinArt: some View {
        ZStack {
            if BadgeAssetCatalog.ids.contains(item.id) {
                Image(item.id)
                    .resizable()
                    .scaledToFit()
                    .saturation(artSaturation)
                    .opacity(artOpacity)
            } else if StreakBadgeArt.handles(item.id) {
                StreakBadgeArt(id: item.id)
                    .saturation(artSaturation)
                    .opacity(artOpacity)
            } else {
                Circle()
                    .fill(BookclubColor.primaryFixed)
                    .opacity(artOpacity)
            }

            if displayState == .earned {
                Circle()
                    .fill(
                        LinearGradient(
                            colors: [
                                BookclubColor.onGradient.opacity(BookclubMotion.badgeLightOpacity),
                                .clear,
                                BookclubColor.primary.opacity(BookclubMotion.badgeSecondaryLightOpacity)
                            ],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        )
                    )
                    .blendMode(.screen)
                    .opacity(artOpacity)
                    .allowsHitTesting(false)
            }
        }
        .frame(width: size, height: size)
        .rotation3DEffect(.degrees(turn + dragTurn), axis: (x: 0, y: 1, z: 0), perspective: BookclubMotion.badgePerspective)
    }

    private var dragGesture: some Gesture {
        DragGesture(minimumDistance: BookclubSpace.micro)
            .onChanged { value in
                guard isInteractive, !reduceMotion else { return }
                dragTurn = value.translation.width / BookclubMotion.badgeDragSensitivity
            }
            .onEnded { value in
                guard isInteractive, !reduceMotion else { return }
                let predictedDelta = value.predictedEndTranslation.width / BookclubMotion.badgeDragSensitivity
                let currentTurn = turn + dragTurn
                let projectedTurn = currentTurn + predictedDelta
                let direction = predictedDelta == 0 ? (dragTurn >= 0 ? 1.0 : -1.0) : (predictedDelta > 0 ? 1.0 : -1.0)
                let turns = direction > 0
                    ? ceil(projectedTurn / 360)
                    : floor(projectedTurn / 360)
                let targetTurn = turns * 360
                let settledTarget = targetTurn == currentTurn ? currentTurn + direction * 360 : targetTurn
                withAnimation(BookclubMotion.badgeTurn) {
                    turn = settledTarget
                    dragTurn = 0
                }
                if abs(settledTarget - currentTurn) > BookclubMotion.badgeHapticThreshold {
                    spinTrigger += 1
                }
            }
    }

    private func spinOnce() {
        guard isInteractive else { return }
        spinTrigger += 1
        withAnimation(reduceMotion ? nil : BookclubMotion.badgeTurn) { turn += 360 }
    }

    private func replayTurn() {
        turn = 0
        guard !reduceMotion else { return }
        withAnimation(BookclubMotion.badgeTurn) { turn = 360 }
    }

    private func startContinuousTurn() {
        stopAnimations()
        guard !reduceMotion, scenePhase == .active else { return }
        withAnimation(BookclubMotion.badgeContinuousTurn.repeatForever(autoreverses: false)) { turn = 360 }
    }

    private func stopAnimations() {
        var transaction = Transaction()
        transaction.disablesAnimations = true
        withTransaction(transaction) {
            turn = 0
            dragTurn = 0
        }
    }
}

struct BadgeDetailSheet: View {
    let item: BadgeDefinition
    let familyProgress: BadgeFamilyProgress?
    let copy: BookclubCopy

    @Environment(\.dismiss) private var dismiss
    @State private var contentHeight: CGFloat = 0
    private var displayState: BadgeDisplayState {
        item.displayState(familyProgress: familyProgress)
    }

    @ViewBuilder
    private var detailCopy: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.relatedSiblings) {
            Text(copy.badgeTitle(id: item.id, fallback: item.title))
                .bookclubText(.headlineSm)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)
            Text(copy.badgeState(displayState))
                .bookclubText(.labelBold)
                .foregroundStyle(displayState == .earned ? displayState.color : BookclubColor.onSurfaceVariant)
            Text(copy.badgeDescription(id: item.id, fallback: item.description))
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)
            if item.family == .duration,
               let criterion = copy.badgeCriterion(id: item.id, threshold: item.threshold) {
                Text(criterion)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .fixedSize(horizontal: false, vertical: true)
            }
            if let earnedAt = item.earnedAt, let date = APITimestamp.parse(earnedAt) {
                Text(copy.badgeEarnedDate(date))
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            } else if displayState == .inProgress,
                      let familyProgress, let current = familyProgress.current,
                      let threshold = item.threshold {
                Text(copy.badgeProgress(current, threshold))
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    var body: some View {
        ZStack(alignment: .topTrailing) {
            ScrollView {
                VStack(alignment: .leading, spacing: BookclubSpace.relatedSiblings) {
                    HStack {
                        Spacer(minLength: 0)
                        BadgeEntrance(itemID: item.id) {
                            BookclubAchievementMedallion(
                                item: item,
                                copy: copy,
                                size: BookclubBadgeMetric.expandedArt,
                                familyProgress: familyProgress,
                                animatesOnAppear: false,
                                isInteractive: true
                            )
                        }
                        Spacer(minLength: 0)
                    }
                    detailCopy
                }
                .padding(.horizontal, BookclubSpace.pageHorizontalInset)
                .padding(.top, BookclubSpace.tapTarget + BookclubSpace.s1)
                .padding(.bottom, BookclubSpace.pageSection)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background {
                    GeometryReader { proxy in
                        Color.clear.preference(
                            key: BadgeDetailContentHeightKey.self,
                            value: proxy.size.height
                        )
                    }
                }
            }
            .scrollIndicators(.hidden)
            .background(BookclubColor.surface.ignoresSafeArea())

            Button { dismiss() } label: {
                Image(systemName: "xmark")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(BookclubColor.onSurface)
                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    .background(BookclubColor.primaryFixed, in: Circle())
                }
            .accessibilityLabel(copy.badgeClose)
            .padding(.top, BookclubSpace.s2)
            .padding(.trailing, BookclubSpace.pageHorizontalInset)
        }
        .onPreferenceChange(BadgeDetailContentHeightKey.self) { height in
            contentHeight = height
        }
        .bookclubContentSizedSheet(contentHeight: contentHeight)
    }
}

private struct BadgeDetailContentHeightKey: PreferenceKey {
    static let defaultValue: CGFloat = 0

    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) {
        value = max(value, nextValue())
    }
}

private struct BadgesLoadingState: View {
    let label: String
    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            BookclubSkeletonLine(.headlineSm)
            BookclubSkeletonLine(.bodyMd, width: 180)
            HStack(spacing: BookclubSpace.s1) {
                ForEach(0..<5, id: \.self) { _ in
                    Circle().fill(BookclubColor.surfaceContainerHigh).frame(maxWidth: .infinity).aspectRatio(1, contentMode: .fit)
                }
            }
        }
        .bookclubSkeleton(label: label)
    }
}

private struct BadgesFailureState: View {
    let copy: BookclubCopy
    let retry: () -> Void
    var body: some View {
        BookclubEmptyState(title: copy.badgesFailedTitle, message: copy.badgesFailedBody, glyph: "arrow.clockwise", accent: .cobalt) {
            Button(copy.clubRetry, action: retry)
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md, fullWidth: false))
        }
    }
}

private struct BadgesEmptyState: View {
    let copy: BookclubCopy
    var body: some View {
        // intentionally no CTA: badges are a session-owned read-only catalogue; an empty catalogue has no action to perform.
        BookclubEmptyState(title: copy.badgesEmptyTitle, message: copy.badgesEmptyBody, glyph: "seal", accent: .cobalt) {
            EmptyView()
        }
    }
}

private struct BadgesSessionLostState: View {
    let copy: BookclubCopy

    var body: some View {
        // intentionally no CTA: session loss is handled by the authenticated shell; this state has no local recovery action.
        BookclubEmptyState(
            title: copy.badgesFailedTitle,
            message: copy.badgesFailedBody,
            glyph: "person.crop.circle.badge.xmark",
            accent: .cobalt
        ) {
            EmptyView()
        }
    }
}

private extension Array where Element == BadgeDefinition {
    var groupedByFamily: [(family: BadgeFamily, items: [BadgeDefinition])] {
        var groups: [(BadgeFamily, [BadgeDefinition])] = []
        for item in self {
            let family = item.family.canonicalized
            if let index = groups.firstIndex(where: { $0.0 == family }) {
                groups[index].1.append(item)
            } else {
                groups.append((family, [item]))
            }
        }
        return groups.enumerated()
            .sorted {
                if $0.element.0.displayOrder != $1.element.0.displayOrder {
                    return $0.element.0.displayOrder < $1.element.0.displayOrder
                }
                return $0.offset < $1.offset
            }
            .map { (family: $0.element.0, items: $0.element.1) }
    }
}

private extension Array {
    func chunked(into size: Int) -> [[Element]] {
        guard size > 0 else { return [] }
        return stride(from: 0, to: count, by: size).map { Array(self[$0..<Swift.min($0 + size, count)]) }
    }
}

enum BadgeAssetCatalog {
    static let ids: Set<String> = [
        "alpha_tester",
        "first_book_added", "first_club_created", "first_club_joined", "first_book_completed", "first_club_book_completed", "first_reaction", "first_annotation",
        "library_books_2", "library_books_5", "library_books_10", "library_books_15", "library_books_25", "library_books_50", "library_books_100", "library_books_150", "library_books_200", "library_books_250", "library_books_500", "library_books_1000",
        "reading_books_2", "reading_books_5", "reading_books_10", "reading_books_15", "reading_books_25", "reading_books_50", "reading_books_100", "reading_books_150", "reading_books_200", "reading_books_250", "reading_books_500", "reading_books_1000",
        "duration_under_1_day", "duration_under_2_days", "duration_under_7_days", "duration_under_30_days", "duration_over_100_through_200_days", "duration_over_200_through_365_days", "duration_over_365_days"
    ]
}

private extension BadgeDisplayState {
    var icon: String {
        switch self {
        case .earned: "checkmark.circle.fill"
        case .inProgress: "chart.bar.fill"
        case .locked: "lock.fill"
        }
    }

    var color: Color {
        switch self {
        case .earned: BookclubColor.tertiary
        case .inProgress: BookclubColor.primary
        case .locked: BookclubColor.onSurfaceVariant
        }
    }
}
