import SwiftUI

/// Page hero: back button, then a left-aligned title, book title and optional Club
/// name, and an optional scope selector slot.
struct ReactionsHeader<ScopeSelector: View>: View {
    let title: String
    let bookTitle: String
    let clubName: String?
    let backLabel: String
    let onBack: () -> Void
    @ViewBuilder let scopeSelector: () -> ScopeSelector

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.zero) {
            Button { onBack() } label: {
                Image(systemName: "chevron.left")
                    .bookclubIcon(BookclubIcon.md)
                    .foregroundStyle(BookclubColor.onSurface)
                    .frame(width: BookclubReactionsPageMetric.rowActionBox, height: BookclubReactionsPageMetric.rowActionBox)
            }
            .buttonStyle(BookclubPressStyle(scale: 0.9))
            .accessibilityLabel(backLabel)

            VStack(alignment: .leading, spacing: BookclubSpace.labelControl) {
                Text(title)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.onSurface)
                    .accessibilityAddTraits(.isHeader)
                    .allowsTightening(false)

                VStack(alignment: .leading, spacing: BookclubSpace.tightGap) {
                    Text(bookTitle)
                        .bookclubText(.bodyLg)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)

                    if let clubName {
                        Text(clubName)
                            .bookclubText(.labelBold)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.top, BookclubSpace.s1)

            scopeSelector()
        }
    }
}
