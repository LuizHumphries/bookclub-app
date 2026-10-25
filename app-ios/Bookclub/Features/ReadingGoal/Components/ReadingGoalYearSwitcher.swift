import SwiftUI

/// Previous and next year around the year on screen. Years outside the switchable range
/// simply have no button to press.
struct ReadingGoalYearSwitcher: View {
    let year: Int
    let isCurrent: Bool
    let canShowPrevious: Bool
    let canShowNext: Bool
    let copy: BookclubCopy
    let onPrevious: () -> Void
    let onNext: () -> Void

    var body: some View {
        HStack(spacing: BookclubSpace.s1) {
            stepButton(systemImage: "chevron.left", label: copy.readingGoalPreviousYear, isEnabled: canShowPrevious, action: onPrevious)
                .accessibilityIdentifier("reading-goal.year.previous")

            Text(String(year))
                .bookclubText(.headlineSm)
                .foregroundStyle(BookclubColor.primary)
                .frame(maxWidth: .infinity)
                .accessibilityLabel(copy.readingGoalYearAccessibility(year, isCurrent: isCurrent))
                .accessibilityAddTraits(.isHeader)
                .accessibilityIdentifier("reading-goal.year")

            stepButton(systemImage: "chevron.right", label: copy.readingGoalNextYear, isEnabled: canShowNext, action: onNext)
                .accessibilityIdentifier("reading-goal.year.next")
        }
    }

    private func stepButton(
        systemImage: String,
        label: String,
        isEnabled: Bool,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            Image(systemName: systemImage)
                .bookclubIcon(BookclubIcon.sm)
                .foregroundStyle(BookclubColor.onSurface)
                .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                .background(BookclubColor.primaryFixed, in: Circle())
        }
        .disabled(!isEnabled)
        .opacity(isEnabled ? 1 : 0.4)
        .accessibilityLabel(label)
    }
}
