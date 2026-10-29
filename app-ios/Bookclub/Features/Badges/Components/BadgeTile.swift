import SwiftUI

struct BookclubAchievementTile: View {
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
        .accessibilityIdentifier("badges.tile.\(item.id)")
        .accessibilityFocused($accessibilityFocused)
        .task(id: focusOnAppear) {
            guard focusOnAppear else { return }
            await Task.yield()
            accessibilityFocused = true
        }
    }
}
