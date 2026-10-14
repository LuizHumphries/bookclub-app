import SwiftUI

/// Always-visible audience of one note. Tapping opens the audience editor; legacy notes
/// without a stable annotation id are read-only because the PATCH endpoints need it.
/// A quiet text control under the note: no fill or outline, so the note stays the focus.
struct PersonalBookAudienceChip: View {
    let label: String
    let symbol: String
    let accent: BookclubAccent
    let isDisabled: Bool
    let changeLabel: String
    let accessibilityValue: String
    let identifier: String
    let onTap: () -> Void

    var body: some View {
        Button(action: onTap) {
            HStack(spacing: BookclubSpace.micro) {
                Image(systemName: symbol)
                    .bookclubIcon(BookclubIcon.sm)
                Text(label)
                    .bookclubText(.labelSm)
                    .fixedSize(horizontal: false, vertical: true)
                Image(systemName: "chevron.down")
                    .bookclubIcon(BookclubIcon.sm)
            }
            .foregroundStyle(accent.ink)
            .frame(minHeight: BookclubSpace.tapTarget)
            .contentShape(Rectangle())
        }
        .buttonStyle(BookclubPressStyle())
        .disabled(isDisabled)
        .accessibilityLabel(changeLabel)
        .accessibilityValue(accessibilityValue)
        .accessibilityIdentifier(identifier)
    }
}
