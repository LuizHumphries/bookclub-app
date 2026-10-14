import SwiftUI

/// The viewer's progress stays at the top of the vault, before the club's verdicts.
/// It is the same control as the personal book screen: a mint dial, one page readout,
/// and a single tap target that opens the page sheet. The vault still owns the notes and
/// rating below, so adding this does not move or duplicate any of that club data.
struct ClubVaultProgress: View {
    let entry: LibraryBook
    let copy: BookclubCopy
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            BookclubCard(
                padding: BookclubSpace.cardPadding,
                fill: BookclubColor.tertiaryTint10
            ) {
                HStack(spacing: BookclubSpace.gutter) {
                    BookclubReadingDial(
                        page: entry.hasStarted ? entry.currentPage : nil,
                        pageCount: entry.pageCount,
                        label: copy.bookUpdatePrompt,
                        showsPercent: true
                    )

                    VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                        Text(entry.hasStarted ? copy.bookUpdatePrompt : copy.bookStartPrompt)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .multilineTextAlignment(.leading)
                            .fixedSize(horizontal: false, vertical: true)

                        if entry.hasStarted {
                            Text(copy.homePageOf(entry.currentPage, entry.pageCount))
                                .bookclubText(.bodyMd)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                                .monospacedDigit()
                                .contentTransition(.numericText(value: Double(entry.currentPage)))
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)

                    Image(systemName: "chevron.right")
                        .bookclubIcon(BookclubIcon.xs)
                        .foregroundStyle(BookclubColor.tertiary)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityHint(copy.bookUpdatePrompt)
    }
}
