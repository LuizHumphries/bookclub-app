import SwiftUI

/// Page hero: back button, centred title, book title, optional Club name and an
/// optional scope selector slot.
struct ReactionsHeroStage<ScopeSelector: View>: View {
    let title: String
    let bookTitle: String
    let clubName: String?
    let backLabel: String
    let onBack: () -> Void
    @ViewBuilder let scopeSelector: () -> ScopeSelector

    var body: some View {
        VStack(spacing: BookclubSpace.zero) {
            ZStack {
                HStack {
                    Button { onBack() } label: {
                        Image(systemName: "chevron.left")
                            .bookclubIcon(BookclubIcon.md)
                            .foregroundStyle(BookclubColor.onSurface)
                            .frame(width: BookclubReactionsPageMetric.rowActionBox, height: BookclubReactionsPageMetric.rowActionBox)
                    }
                    .buttonStyle(BookclubPressStyle(scale: 0.9))
                    .accessibilityLabel(backLabel)

                    Spacer(minLength: BookclubSpace.zero)

                }

                Text(title)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.onSurface)
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: .infinity)
                    .allowsTightening(false)
            }
            .frame(minHeight: BookclubReactionsPageMetric.rowActionBox)

            VStack(spacing: BookclubSpace.tightGap) {
                Text(bookTitle)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .multilineTextAlignment(.center)
                    .fixedSize(horizontal: false, vertical: true)

                if let clubName {
                    Text(clubName)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .multilineTextAlignment(.center)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
            .padding(.top, BookclubSpace.s1)

            scopeSelector()
        }
    }
}
