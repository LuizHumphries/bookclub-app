import SwiftUI

struct BadgesHomePreview: View {
    let store: BadgesStore
    let copy: BookclubCopy
    let onOpen: () -> Void
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    private var usesStackedFeature: Bool {
        dynamicTypeSize.isBookclubAccessibilitySize
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            HStack(alignment: .firstTextBaseline) {
                BookclubSectionHeader(title: copy.badgesTitle)
                Spacer(minLength: BookclubSpace.s1)
                if store.hasLoaded && !store.items.isEmpty {
                    Button(copy.badgeViewAll) { onOpen() }
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.primary)
                        .frame(minHeight: BookclubSpace.tapTarget)
                }
            }

            if store.isInitialLoading {
                BookclubCard(padding: 0) {
                    HStack(spacing: BookclubSpace.s2) {
                        Circle()
                            .fill(BookclubColor.surfaceContainerHigh)
                            .frame(width: BookclubMotion.homeBadgeArt, height: BookclubMotion.homeBadgeArt)
                        VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                            BookclubSkeletonLine(.headlineSm)
                            BookclubSkeletonLine(.labelSm, width: 150)
                        }
                    }
                    .padding(.horizontal, BookclubSpace.s2)
                    .padding(.vertical, BookclubSpace.stackSm)
                }
                .bookclubSkeleton(label: copy.badgesLoading)
            } else if case .failed = store.state, store.items.isEmpty {
                BookclubNotice(text: copy.badgesFailedBody, isError: true)
            } else if store.state == .sessionLost {
                BookclubNotice(text: copy.badgesFailedBody, isError: true)
            } else {
                if case .failed = store.state {
                    BookclubNotice(text: copy.badgesFailedBody, isError: true)
                }
                Button(action: onOpen) {
                    featureContent
                    .padding(.horizontal, BookclubSpace.s2)
                    .padding(.vertical, BookclubSpace.stackSm)
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                .buttonStyle(BookclubPressStyle())
                .accessibilityLabel(
                    store.featuredItem.map { item in
                        copy.badgeAccessibilityLabel(
                            id: item.id,
                            fallbackTitle: item.title,
                            description: item.description,
                            earned: true,
                            threshold: item.threshold,
                            earnedAt: item.earnedAt,
                            displayState: .earned
                        )
                    } ?? copy.badgeExploreInvitation
                )
                .background(BookclubColor.surfaceContainerLowest)
                .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
                .bookclubShadow(.level1)
            }
        }
    }

    @ViewBuilder
    private var featureContent: some View {
        if usesStackedFeature {
            VStack(alignment: .leading, spacing: BookclubSpace.s2) {
                HStack {
                    Spacer(minLength: 0)
                    featureCoin
                    Spacer(minLength: 0)
                }
                HStack(alignment: .center, spacing: BookclubSpace.s2) {
                    featureCopy
                    Spacer(minLength: BookclubSpace.s1)
                    featureChevron
                }
            }
        } else {
            HStack(spacing: BookclubSpace.s2) {
                featureCoin
                featureCopy
                Spacer(minLength: BookclubSpace.s1)
                featureChevron
            }
        }
    }

    @ViewBuilder
    private var featureCoin: some View {
        if let item = store.featuredItem {
            BookclubAchievementMedallion(
                item: item,
                copy: copy,
                size: BookclubMotion.homeBadgeArt,
                familyProgress: store.families.first(where: { $0.family == item.family }),
                continuouslyRotates: true
            )
            .accessibilityHidden(true)
        } else {
            BadgeDecorativePreview(size: BookclubMotion.homeBadgeArt)
                .accessibilityHidden(true)
        }
    }

    @ViewBuilder
    private var featureCopy: some View {
        if let item = store.featuredItem {
            VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                Text(copy.badgeTitle(id: item.id, fallback: item.title))
                    .bookclubText(.headlineSm)
                    .foregroundStyle(BookclubColor.primary)
                    .fixedSize(horizontal: false, vertical: true)
                Text(copy.badgeFeaturedInvitation)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
            }
        } else {
            Text(copy.badgeExploreInvitation)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)
        }
    }

    private var featureChevron: some View {
        Image(systemName: "chevron.right")
            .bookclubIcon(BookclubIcon.sm)
            .foregroundStyle(BookclubColor.onSurfaceVariant)
    }
}
