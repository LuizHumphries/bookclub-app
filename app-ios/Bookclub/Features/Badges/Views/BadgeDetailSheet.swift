import SwiftUI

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
                .accessibilityIdentifier("badges.detail.title")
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
            .accessibilityIdentifier("badges.detail.close")
            .padding(.top, BookclubSpace.s2)
            .padding(.trailing, BookclubSpace.pageHorizontalInset)
        }
        .onPreferenceChange(BadgeDetailContentHeightKey.self) { height in
            contentHeight = height
        }
        .bookclubContentSizedSheet(contentHeight: contentHeight)
    }
}

struct BadgeDetailContentHeightKey: PreferenceKey {
    static let defaultValue: CGFloat = 0

    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) {
        value = max(value, nextValue())
    }
}
