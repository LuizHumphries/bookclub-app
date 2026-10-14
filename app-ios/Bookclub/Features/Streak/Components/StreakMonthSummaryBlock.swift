import SwiftUI

/// Streak, reading days and pages as three big numerals on a soft reading-progress wash. The streak
/// carries its tier-coloured flame. While the month loads the two month numerals are replaced in place
/// by spinners of the same size, so the block never changes height; zeros are dimmed, not hidden.
struct StreakMonthSummaryBlock: View {
    let copy: BookclubCopy
    let streakDays: Int
    let tier: FlameTier
    let readingDays: Int
    let pages: Int
    let isLoading: Bool
    let isHidden: Bool

    var body: some View {
        let labels = copy.streakMonthStatLabels(readingDays: isLoading ? 2 : readingDays, pages: isLoading ? 2 : pages)
        let streakLabel = copy.streakStatLabel(days: streakDays)
        HStack(spacing: 0) {
            streakStat(label: streakLabel)
            divider
            stat(value: readingDays, label: labels.readingDays)
            divider
            stat(value: pages, label: labels.pages)
        }
        .frame(maxWidth: .infinity, minHeight: 64)
        .background(BookclubColor.tertiaryTint10, in: RoundedRectangle(cornerRadius: BookclubRadius.reactionMessage, style: .continuous))
        .opacity(isHidden ? 0 : 1)
        .accessibilityHidden(isHidden)
        .animation(.easeOut(duration: 0.18), value: isLoading)
    }

    private var divider: some View {
        Rectangle()
            .fill(BookclubColor.tertiary.opacity(0.24))
            .frame(width: 1, height: 28)
            .accessibilityHidden(true)
    }

    private func streakStat(label: String) -> some View {
        let flame = tier == .none ? FlameTier.ember.color : tier.color
        return VStack(spacing: BookclubSpace.tightGap) {
            HStack(spacing: BookclubSpace.tightGap) {
                Image(systemName: "flame.fill")
                    .bookclubIcon(BookclubIcon.md)
                    .foregroundStyle(streakDays > 0 ? flame : BookclubColor.outlineVariant)
                    .accessibilityHidden(true)
                Text(streakDays.formatted())
                    .bookclubText(.headlineMd)
                    .foregroundStyle(streakDays > 0 ? flame : BookclubColor.onSurfaceVariant.opacity(0.6))
                    .monospacedDigit()
                    .lineLimit(1)
                    .minimumScaleFactor(0.7)
                    .contentTransition(.numericText(value: Double(streakDays)))
            }
            Text(label)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .lineLimit(1)
                .minimumScaleFactor(0.8)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, BookclubSpace.micro)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(copy.streakHeaderAccessibility(days: streakDays, tier: tier))
        .accessibilityIdentifier("home.streak.flame")
    }

    private func stat(value: Int, label: String) -> some View {
        VStack(spacing: BookclubSpace.tightGap) {
            ZStack {
                Text(value.formatted())
                    .bookclubText(.headlineMd)
                    .foregroundStyle(value > 0 ? BookclubColor.tertiary : BookclubColor.onSurfaceVariant.opacity(0.6))
                    .monospacedDigit()
                    .lineLimit(1)
                    .minimumScaleFactor(0.7)
                    .contentTransition(.numericText(value: Double(value)))
                    .opacity(isLoading ? 0 : 1)
                if isLoading {
                    ProgressView().tint(BookclubColor.tertiary)
                }
            }
            Text(label)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .lineLimit(1)
                .minimumScaleFactor(0.8)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, BookclubSpace.micro)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(isLoading ? label : "\(value.formatted()) \(label)")
        .accessibilityIdentifier(isLoading ? "home.streak.summary.loading" : "home.streak.summary")
    }
}
