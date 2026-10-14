import SwiftUI
import UIKit

struct SharedReadingChoiceButtonStyle: ButtonStyle {
    let tone: SharedReadingChoiceTone
    let isLoading: Bool

    @Environment(\.isEnabled) private var isEnabled

    func makeBody(configuration: Configuration) -> some View {
        ZStack {
            configuration.label
                .opacity(isLoading ? 0 : 1)

            if isLoading {
                ProgressView()
                    .tint(tone.title)
                    .accessibilityHidden(true)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal, BookclubSpace.cardPadding)
        .padding(.vertical, BookclubSpace.cardPadding)
        .background(tone.fill)
        .overlay {
            if tone.hasOutline {
                RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous)
                    .stroke(BookclubColor.primary, lineWidth: BookclubRadius.ghostBorder)
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
        .contentShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
        .opacity(isEnabled ? 1 : BookclubEmphasis.disabledOpacity)
        .scaleEffect(
            configuration.isPressed && isEnabled && !isLoading
                ? BookclubMotion.pressScale
                : 1
        )
        .animation(BookclubMotion.press, value: configuration.isPressed)
    }
}
