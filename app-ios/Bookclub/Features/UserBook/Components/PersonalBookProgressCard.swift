import SwiftUI

/// The dial and the sentence beside it. Mint, full width, and the only thing on the
/// screen that is a call to action — so the whole panel takes the tap, not the circle.
///
/// The dial carries the progress on its own. A bar under it drew the same fraction a
/// second time, which read as two different measurements of one book.
struct PersonalBookProgressCard: View {
    let hasStarted: Bool
    let currentPage: Int
    let pageCount: Int
    let updatePrompt: String
    let startPrompt: String
    /// "Page 132 of 424"; only shown once the book has been started.
    let pageOfText: String
    let isWorking: Bool
    let onOpen: () -> Void

    var body: some View {
        Button(action: onOpen) {
            BookclubCard(padding: BookclubSpace.cardPadding, fill: BookclubColor.tertiaryTint10) {
                HStack(spacing: BookclubSpace.gutter) {
                    BookclubReadingDial(
                        page: hasStarted ? currentPage : nil,
                        pageCount: pageCount,
                        label: updatePrompt,
                        showsPercent: true
                    )

                    VStack(alignment: .leading, spacing: 2) {
                        Text(hasStarted ? updatePrompt : startPrompt)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .multilineTextAlignment(.leading)
                            .fixedSize(horizontal: false, vertical: true)

                        if hasStarted {
                            Text(pageOfText)
                                .bookclubText(.bodyMd)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                                .monospacedDigit()
                                .contentTransition(.numericText(value: Double(currentPage)))
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)

                    Image(systemName: "chevron.right")
                        .bookclubIcon(BookclubIcon.sm)
                        .foregroundStyle(BookclubColor.tertiary)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityIdentifier("reading.progress.open")
        .disabled(isWorking)
    }
}
