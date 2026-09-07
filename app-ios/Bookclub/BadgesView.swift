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
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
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
                        dynamicTypeSize: dynamicTypeSize,
                        reduceMotion: reduceMotion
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
    }

    private var header: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            Button { dismiss() } label: {
                Image(systemName: "chevron.left")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(BookclubColor.onSurface)
                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
            }
            .accessibilityLabel(copy.backAction)

            VStack(alignment: .leading, spacing: BookclubSpace.inlineIconLabel) {
                Text(copy.badgesTitle)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.onSurface)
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
    let reduceMotion: Bool
    @State private var availableWidth: CGFloat = .infinity
    @State private var focusReturnID: String?

    private var isAccessibilitySize: Bool { dynamicTypeSize.isBookclubAccessibilitySize }

    private var columnCount: Int {
        if isAccessibilitySize { return BookclubBadgeMetric.accessibilityColumnCount }
        if availableWidth.isFinite && availableWidth > 0 && availableWidth < BookclubBadgeMetric.narrowWidthThreshold {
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
                    HStack(alignment: .firstTextBaseline) {
                        Text(copy.badgeFamilyTitle(group.family))
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)
                        Spacer(minLength: 0)
                        if let progress = store.families.first(where: { $0.family == group.family }) {
                            Text(
                                copy.badgeFamilyProgress(
                                    group.family,
                                    progress.current,
                                    progress.nextThreshold,
                                    total: group.items.count
                                )
                            )
                                .bookclubText(.labelSm)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                        }
                    }

                    ForEach(group.items.chunked(into: columnCount), id: \.self) { row in
                        VStack(spacing: BookclubSpace.sectionContent) {
                            LazyVGrid(
                                columns: Array(
                                    repeating: GridItem(.flexible(minimum: BookclubSpace.tapTarget), spacing: BookclubBadgeMetric.gridGap),
                                    count: columnCount
                                ),
                                spacing: BookclubBadgeMetric.gridGap
                            ) {
                                ForEach(row) { item in
                                    BookclubAchievementTile(
                                        item: item,
                                        familyProgress: store.families.first(where: { $0.family == item.family }),
                                        copy: copy,
                                        isSelected: store.selectedID == item.id,
                                        focusOnAppear: focusReturnID == item.id,
                                        onTap: {
                                            focusReturnID = store.selectedID == item.id ? item.id : nil
                                            store.select(item.id)
                                        }
                                    )
                                }
                            }

                            if let selected = row.first(where: { $0.id == store.selectedID }) {
                                BookclubAchievementDetail(
                                    item: selected,
                                    familyProgress: store.families.first(where: { $0.family == selected.family }),
                                    copy: copy,
                                    stackedLayout: columnCount <= BookclubBadgeMetric.narrowColumnCount,
                                    onClose: {
                                        focusReturnID = selected.id
                                        store.select(selected.id)
                                    }
                                )
                                .id("expanded-\(selected.id)")
                                .transition(reduceMotion ? .identity : .opacity.combined(with: .move(edge: .top)))
                            }
                        }
                        .animation(
                            reduceMotion ? nil : BookclubMotion.badgeExpansion,
                            value: store.selectedID
                        )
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
    }

    private var collectionSummary: some View {
        let earned = store.earnedItems.count
        return HStack(alignment: .firstTextBaseline) {
            Text(copy.badgeEarnedSummary(earned, store.items.count))
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
            Spacer(minLength: BookclubSpace.s1)
            if store.isRefreshing {
                ProgressView().tint(BookclubColor.primary)
            }
        }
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
    let isSelected: Bool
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
            VStack(spacing: BookclubSpace.micro) {
                BookclubAchievementMedallion(
                    item: item,
                    copy: copy,
                    size: BookclubMotion.badgeArt,
                    familyProgress: familyProgress
                )
                Text(copy.badgeTitle(id: item.id, fallback: item.title))
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onSurface)
                    .multilineTextAlignment(.center)
                    .fixedSize(horizontal: false, vertical: true)
                    .frame(maxWidth: .infinity)
                HStack(spacing: BookclubSpace.micro) {
                    Image(systemName: displayState.icon)
                        .bookclubIcon(BookclubIcon.xs)
                    Text(copy.badgeState(displayState))
                        .bookclubText(.labelSm)
                }
                .foregroundStyle(displayState.color)
                .accessibilityHidden(true)
            }
            .padding(.vertical, BookclubSpace.micro)
            .frame(minHeight: BookclubSpace.tapTarget)
            .frame(maxWidth: .infinity)
            .background(
                RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                    .fill(isSelected ? BookclubColor.primaryTint10 : BookclubColor.surfaceContainerLowest)
            )
            .overlay {
                if isSelected {
                    RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                        .stroke(BookclubColor.primary, lineWidth: BookclubRadius.hairline)
                }
            }
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(label)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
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

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var turn = 0.0

    private var displayState: BadgeDisplayState {
        item.displayState(familyProgress: familyProgress)
    }

    var body: some View {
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
                    .overlay {
                        Image(systemName: "seal.fill")
                            .bookclubIcon(BookclubIcon.lg)
                            .foregroundStyle(BookclubColor.primary)
                    }
            }

            if displayState == .locked {
                Image(systemName: "lock.fill")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(BookclubColor.onSurface)
                    .padding(BookclubSpace.micro)
                    .background(Circle().fill(BookclubColor.surfaceContainerLowest))
                    .offset(x: size * 0.32, y: size * 0.32)
            }
        }
        .frame(width: size, height: size)
        .rotation3DEffect(.degrees(turn), axis: (x: 0, y: 1, z: 0), perspective: 0.24)
        .onChange(of: item.id) { _, _ in
            guard animatesOnAppear else { return }
            replayTurn()
        }
        .onAppear {
            guard animatesOnAppear else { return }
            replayTurn()
        }
        .accessibilityHidden(true)
    }

    private func replayTurn() {
        turn = 0
        guard !reduceMotion else { return }
        withAnimation(BookclubMotion.badgeTurn) { turn = 360 }
    }
}

private struct BookclubAchievementDetail: View {
    let item: BadgeDefinition
    let familyProgress: BadgeFamilyProgress?
    let copy: BookclubCopy
    let stackedLayout: Bool
    let onClose: () -> Void

    @AccessibilityFocusState private var accessibilityFocused: Bool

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
                    .foregroundStyle(displayState.color)
                Text(copy.badgeDescription(id: item.id, fallback: item.description))
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
                if let criterion = copy.badgeCriterion(id: item.id, threshold: item.threshold) {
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
                Button(copy.badgeClose, action: onClose)
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    var body: some View {
        Group {
            if stackedLayout {
                VStack(alignment: .leading, spacing: BookclubSpace.relatedSiblings) {
                    detailCopy
                    HStack {
                        Spacer(minLength: 0)
                        BookclubAchievementMedallion(
                            item: item,
                            copy: copy,
                            size: BookclubBadgeMetric.expandedArt,
                            familyProgress: familyProgress,
                            animatesOnAppear: true
                        )
                    }
                }
            } else {
                HStack(alignment: .top, spacing: BookclubSpace.relatedSiblings) {
                    detailCopy
                    BookclubAchievementMedallion(
                        item: item,
                        copy: copy,
                        size: BookclubBadgeMetric.expandedArt,
                        familyProgress: familyProgress,
                        animatesOnAppear: true
                    )
                    .layoutPriority(-1)
                }
            }
        }
        .padding(BookclubSpace.cardPaddingLg)
        .background(BookclubColor.surfaceContainerLowest)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
        .bookclubShadow(.level1)
        .accessibilityElement(children: .contain)
        .accessibilityHint(copy.badgeDetailHint)
        .accessibilityFocused($accessibilityFocused)
        .task {
            await Task.yield()
            accessibilityFocused = true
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
