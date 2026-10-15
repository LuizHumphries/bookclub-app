import SwiftUI

/// The first thing anyone sees. The artwork is the screen — it fills the top and
/// dissolves into the page, with the copy and the two actions weighted to the bottom
/// where a thumb already is.
struct AccountLandingView: View {
    @Bindable var model: AccountViewModel
    let onNavigate: (AccountRoute) -> Void
    var sessionNotice: String? = nil
    var legalAccess = LegalAccessConfiguration()

    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        ZStack(alignment: .bottom) {
            BookclubColor.surface
                .ignoresSafeArea()

            BookclubHeroArtwork(heightFraction: 0.58)

            VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Text(copy.landingTitle)
                        .bookclubText(.displayLg)
                        .foregroundStyle(BookclubColor.onSurface)
                        .fixedSize(horizontal: false, vertical: true)
                        .accessibilityIdentifier("auth.landing")

                    Text(copy.landingSubtitle)
                        .bookclubText(.bodyLg)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                    if let sessionNotice {
                        BookclubNotice(text: sessionNotice, isError: false)
                    }
                }

                VStack(spacing: BookclubSpace.inlineIconLabel) {
                    Button(copy.createAccountAction) {
                        onNavigate(.createAccount)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
                    .accessibilityIdentifier("auth.create-account.open")

                    Button(copy.signInAction) {
                        onNavigate(.signIn)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .lg))
                    .accessibilityIdentifier("auth.sign-in.open")
                }

                LegalAccessLinks(legalAccess: legalAccess, copy: copy, centered: true, showsSupport: true)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.horizontal, BookclubSpace.containerMargin)
            .padding(.bottom, BookclubSpace.s1)
        }
        .toolbar(.hidden, for: .navigationBar)
    }
}
