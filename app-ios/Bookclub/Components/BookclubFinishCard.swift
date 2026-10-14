import SwiftUI

struct BookclubFinishCard: View {
    let copy: BookclubCopy
    let stats: BookclubCompletionStats?
    let onDismiss: () -> Void

    init(
        copy: BookclubCopy,
        stats: BookclubCompletionStats? = nil,
        onDismiss: @escaping () -> Void
    ) {
        self.copy = copy
        self.stats = stats
        self.onDismiss = onDismiss
    }

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            VStack(spacing: BookclubSpace.stackSm) {
                Image(systemName: "checkmark.circle.fill")
                    .bookclubIcon(BookclubSpace.s5)
                    .foregroundStyle(BookclubColor.tertiary)
                    .accessibilityHidden(true)

                Text(copy.bookCelebrationTitle)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .multilineTextAlignment(.center)

                Text(copy.bookCelebrationBody)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .multilineTextAlignment(.center)

                if let stats {
                    BookclubCompletionStatsRow(stats: stats, copy: copy)
                }

                Button(copy.bookCelebrationDone, action: onDismiss)
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                    .padding(.top, BookclubSpace.s1)
            }
            .frame(maxWidth: .infinity)
        }
    }
}
