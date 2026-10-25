import SwiftUI
import UIKit

extension AppShellView {
    var invitationPresentation: Binding<Bool> {
        Binding(
            get: { appLinkCoordinator.shouldPresentRootInvitation },
            // The actual sheet lifecycle calls the identity-aware dismissal handler.
            // Do not clear the current coordinator state from this setter: SwiftUI may
            // invoke it while an older sheet is being replaced by a newer intent.
            set: { _ in }
        )
    }

    @ViewBuilder
    var selectedTabView: some View {
        switch navigation.selectedTab {
        case .home:
            HomeView(
                userName: authService.currentUser?.displayName ?? "",
                store: store,
                namespace: covers,
                onNavigate: navigate,
                onOpenBook: open,
                onReopenClub: reopenClubFromHome,
                badges: badges,
                onOpenBadges: {
                    navigation.path = [.badges]
                },
                streak: streak,
                readingGoal: readingGoal,
                onOpenReadingGoal: {
                    navigation.path = [.readingGoal]
                }
            )
        case .library:
            LibraryView(
                store: store,
                namespace: covers,
                filter: $navigation.libraryFilter,
                isFilterRequested: navigation.isLibraryFilterRequested,
                onNavigate: navigate,
                onOpenBook: open,
                plannedYearBase: streak.today.year,
                canOpenStats: entitlements.snapshot?.perks.advancedStats == true,
                onOpenStats: { navigation.path.append(.advancedStats) }
            )
        case .clubs:
            ClubsView(
                store: store,
                invitationCoordinator: appLinkCoordinator,
                onRequiresAuthentication: {
                    appLinkCoordinator.preserveInvitationForAuthentication()
                    authService.expireSessionForAuthentication()
                },
                onEntered: { club in
                    navigation.allowClubInvitation(club.id)
                    navigate(.club(club.id))
                }
            )
        case .search:
            SearchView(model: searchModel)
        case .account:
            AccountTabView(
                user: authService.currentUser,
                sessionIsMemoryOnly: authService.sessionIsMemoryOnly,
                onSignOut: { await signOutFromShell() },
                model: accountModel,
                pushSettingsModel: pushSettingsModel,
                badges: badges,
                onOpenBadges: { navigation.path = [.badges] },
                canOpenRetrospectiva: readingInsights.canOpenRetrospectiva,
                canImportLibrary: entitlements.snapshot?.perks.libraryImport == true,
                onOpenRetrospectiva: { navigation.path.append(.retrospectiva) },
                onOpenLibraryImport: { navigation.path.append(.libraryImport) }
            )
        }
    }
}
