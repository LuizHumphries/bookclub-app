import SwiftUI

struct BadgeCollection: View {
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
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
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

struct BadgeWidthPreferenceKey: PreferenceKey {
    static let defaultValue: CGFloat = 0

    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) {
        value = nextValue()
    }
}
