import SwiftUI

/// The shared pushed Badges destination. Home passes a selected id for its preview;
/// Account and View all pass nil and start collapsed.
struct BadgesView: View {
    let store: BadgesStore
    let initialSelectedID: String?
    let initiallyExpanded: Bool

    @Environment(AppSettings.self) private var settings
    @Environment(\.dismiss) private var dismiss
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @State private var hasAppliedInitialSelection = false

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }

    init(
        store: BadgesStore,
        initialSelectedID: String? = nil,
        initiallyExpanded: Bool = false
    ) {
        self.store = store
        self.initialSelectedID = initialSelectedID
        self.initiallyExpanded = initiallyExpanded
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
            applyInitialSelectionIfNeeded()
        }
        .onAppear { applyInitialSelectionIfNeeded() }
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
            .bookclubSheet([.large])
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

    private func applyInitialSelectionIfNeeded() {
        guard !hasAppliedInitialSelection, initiallyExpanded, let initialSelectedID else { return }
        guard store.items.contains(where: { $0.id == initialSelectedID }) else { return }
        store.selectInitial(initialSelectedID)
        hasAppliedInitialSelection = true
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
                    .saturation(displayState == .locked ? 0 : 1)
                    .opacity(displayState == .locked ? 0.64 : 1)
            } else {
                Circle()
                    .fill(BookclubColor.primaryFixed)
            }

            if displayState != .locked {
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
                    .allowsHitTesting(false)
            }
        }
        .frame(width: size, height: size)
        .rotation3DEffect(.degrees(turn + dragTurn), axis: (x: 0, y: 1, z: 0), perspective: 0.24)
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
    private var displayState: BadgeDisplayState {
        item.displayState(familyProgress: familyProgress)
    }

    @ViewBuilder
    private var detailCopy: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.relatedSiblings) {
            Text(copy.badgeTitle(id: item.id, fallback: item.title))
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.primary)
                .fixedSize(horizontal: false, vertical: true)
            Text(copy.badgeState(displayState))
                .bookclubText(.labelBold)
                .foregroundStyle(displayState.color)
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
            BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2, showsTopScrim: false) {
                VStack(alignment: .leading, spacing: BookclubSpace.relatedSiblings) {
                HStack {
                    Spacer(minLength: 0)
                    BookclubAchievementMedallion(
                        item: item,
                        copy: copy,
                        size: BookclubBadgeMetric.expandedArt,
                        familyProgress: familyProgress,
                        animatesOnAppear: true,
                        isInteractive: true
                    )
                    Spacer(minLength: 0)
                }
                detailCopy
                }
                .padding(.top, BookclubSpace.tapTarget + BookclubSpace.s1)
            }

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
        BookclubEmptyState(title: copy.badgesEmptyTitle, message: copy.badgesEmptyBody, glyph: "seal", accent: .cobalt) {
            EmptyView()
        }
    }
}

private struct BadgesSessionLostState: View {
    let copy: BookclubCopy

    var body: some View {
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
            if let index = groups.firstIndex(where: { $0.0 == item.family }) {
                groups[index].1.append(item)
            } else {
                groups.append((item.family, [item]))
            }
        }
        return groups.map { (family: $0.0, items: $0.1) }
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
        "first_book_added", "first_club_created", "first_club_joined", "first_book_completed", "first_club_book_completed",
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
