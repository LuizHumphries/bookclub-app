import SwiftUI

/// Routing lives in the shell, so this view stays presentational.
enum HomeRoute: Hashable {
    case addBook
    case clubs
}

/// The first screen after signing in. For a new reader it *is* an empty state, so it
/// names one thing to do instead of touring the app.
struct HomeView: View {
    let userName: String
    let onNavigate: (HomeRoute) -> Void

    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        BookclubAuthScrollView(topPadding: BookclubSpace.stackMd) {
            Text(copy.homeGreeting(userName))
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                Text(copy.homeWelcomeTitle)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.onSurface)
                    .fixedSize(horizontal: false, vertical: true)

                Text(copy.homeWelcomeSubtitle)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
            }

            // The one gradient surface this viewport gets.
            Button(copy.addFirstBook) {
                onNavigate(.addBook)
            }
            .buttonStyle(BookclubButtonStyle(variant: .primary, size: .lg))

            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                Text(copy.clubsSection)
                    .bookclubText(.labelSm)
                    .fontWeight(.bold)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .textCase(.uppercase)

                BookclubCard(padding: BookclubSpace.cardPaddingLg) {
                    VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                        Text(copy.noClubsTitle)
                            .bookclubText(.headlineMd)
                            .foregroundStyle(BookclubColor.onSurface)

                        Text(copy.noClubsBody)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .fixedSize(horizontal: false, vertical: true)

                        Button(copy.browseClubs) {
                            onNavigate(.clubs)
                        }
                        .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md, fullWidth: false))
                        .padding(.top, 4)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
            }
            .padding(.top, BookclubSpace.s1)
        }
        .toolbar(.hidden, for: .navigationBar)
    }
}
