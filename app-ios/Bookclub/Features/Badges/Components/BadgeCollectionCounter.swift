import SwiftUI

struct BadgeCollectionCounter: View {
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
