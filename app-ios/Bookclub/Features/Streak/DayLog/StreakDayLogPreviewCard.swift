import SwiftUI

/// "Page 10 → page 145" as two large numerals joined by an arrow.
struct StreakDayLogPreviewCard: View {
    let copy: BookclubCopy
    let from: Int
    let to: Int

    var body: some View {
        HStack(spacing: BookclubSpace.stackMd) {
            column(label: copy.streakDayLogPreviewNow, value: from, emphasized: false)
            Image(systemName: "arrow.right")
                .bookclubIcon(BookclubIcon.md)
                .foregroundStyle(BookclubColor.tertiary)
                .accessibilityHidden(true)
            column(label: copy.streakDayLogModePage, value: to, emphasized: true)
        }
        .frame(maxWidth: .infinity)
        .padding(BookclubSpace.containerMargin)
        .background(BookclubColor.tertiaryTint10, in: RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(copy.streakDayLogPreview(from: from, to: to))
        .accessibilityIdentifier("home.streak.daylog.preview")
    }

    private func column(label: String, value: Int, emphasized: Bool) -> some View {
        VStack(spacing: BookclubSpace.metadataOptical) {
            Text(label)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
            Text(value.formatted())
                .bookclubText(.headlineSm)
                .monospacedDigit()
                .foregroundStyle(emphasized ? BookclubColor.tertiary : BookclubColor.onSurface)
        }
        .frame(maxWidth: .infinity)
    }
}
