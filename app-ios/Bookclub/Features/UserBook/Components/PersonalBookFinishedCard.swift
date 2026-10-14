import SwiftUI

/// A completed record has two intentionally separate exits: a new pass that belongs in
/// history, or correction of an accidental completion that does not.
struct PersonalBookFinishedCard: View {
    let title: String
    /// "Finished in 19 days"; nil when the record has no usable duration.
    let durationText: String?
    let editableHint: String
    let readAgainLabel: String
    let didNotFinishLabel: String
    let isWorking: Bool
    let onReadAgain: () -> Void
    let onDidNotFinish: () -> Void

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding, fill: BookclubColor.tertiaryTint10) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                    Image(systemName: "checkmark.circle.fill")
                        .bookclubIcon(BookclubIcon.xl)
                        .foregroundStyle(BookclubColor.tertiary)

                    VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                        Text(title)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .fixedSize(horizontal: false, vertical: true)

                        if let durationText {
                            Text(durationText)
                                .bookclubText(.bodyMd)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }

                Text(editableHint)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)

                VStack(spacing: BookclubSpace.stackSm) {
                    Button(action: onReadAgain) {
                        HStack(spacing: BookclubSpace.s1) {
                            Image(systemName: "book.closed")
                            Text(readAgainLabel)
                        }
                    }
                    .buttonStyle(
                        BookclubButtonStyle(variant: .solid, size: .md)
                    )

                    Button(action: onDidNotFinish) {
                        HStack(spacing: BookclubSpace.s1) {
                            Image(systemName: "arrow.counterclockwise")
                            Text(didNotFinishLabel)
                        }
                    }
                    .buttonStyle(
                        BookclubButtonStyle(variant: .ghost, size: .md)
                    )
                }
                .disabled(isWorking)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}
