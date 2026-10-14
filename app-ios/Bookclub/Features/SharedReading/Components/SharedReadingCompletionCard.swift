import Foundation
import SwiftUI

struct SharedReadingCompletionCard: View {
    let completion: SharedReadingCompletion
    let copy: BookclubCopy
    let onDismiss: () -> Void

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Image(systemName: "checkmark.circle.fill")
                        .bookclubIcon(BookclubSpace.s5)
                        .foregroundStyle(BookclubColor.tertiary)
                        .accessibilityHidden(true)

                    Text(copy.sharedReadingCompletionTitle)
                        .bookclubText(.headlineMd)
                        .foregroundStyle(BookclubColor.onSurface)
                        .fixedSize(horizontal: false, vertical: true)
                }

                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    SharedReadingCompletionFact(label: copy.clubNameLabel, value: completion.clubName)
                    SharedReadingCompletionFact(label: copy.sharedReadingBookSection, value: completion.bookTitle)
                    Text(copy.sharedReadingFinished(completion.finishedDate))
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }

                Button(copy.sharedReadingCompletionDone, action: onDismiss)
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                    .frame(maxWidth: .infinity)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}
