import SwiftUI

struct BadgeAwardPage: View {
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

struct BadgeAwardPageHeightKey: PreferenceKey {
    static let defaultValue: [String: CGFloat] = [:]

    static func reduce(value: inout [String: CGFloat], nextValue: () -> [String: CGFloat]) {
        value.merge(nextValue(), uniquingKeysWith: { _, next in next })
    }
}
