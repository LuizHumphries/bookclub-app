import SwiftUI
import UIKit

struct SharedReadingChoiceButton: View {
    let title: String
    let detail: String
    let systemImage: String
    let tone: SharedReadingChoiceTone
    let isLoading: Bool
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                Image(systemName: systemImage)
                    .bookclubIcon(BookclubIcon.lg)
                    .foregroundStyle(tone.title)
                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)

                VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                    Text(title)
                        .bookclubText(.labelBold)
                        .foregroundStyle(tone.title)
                        .fixedSize(horizontal: false, vertical: true)
                    Text(detail)
                        .bookclubText(.labelSm)
                        .foregroundStyle(tone.detail)
                        .fixedSize(horizontal: false, vertical: true)
                }
                .frame(maxWidth: .infinity, alignment: .leading)

                Image(systemName: "chevron.forward")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(tone.title)
                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    .accessibilityHidden(true)
            }
        }
        .buttonStyle(SharedReadingChoiceButtonStyle(tone: tone, isLoading: isLoading))
        .accessibilityElement(children: .combine)
    }
}
