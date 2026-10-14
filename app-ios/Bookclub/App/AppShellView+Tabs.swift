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
                streak: streak
            )
        case .library:
            LibraryView(
                store: store,
                namespace: covers,
                filter: $navigation.libraryFilter,
                isFilterRequested: navigation.isLibraryFilterRequested,
                onNavigate: navigate,
                onOpenBook: open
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
                onSignOut: {
                    defer { pushSettingsModel.finishSignOutAttempt() }
                    await accountModel.signOut(language: settings.language) { accountID, generation in
                        guard await pushSettingsModel.disableBeforeSignOut(
                            accountID: accountID,
                            expectedGeneration: generation
                        ) else { return false }
                        appLinkCoordinator.explicitSignOut()
                        return true
                    }
                },
                model: accountModel,
                pushSettingsModel: pushSettingsModel,
                badges: badges,
                onOpenBadges: {
                    navigation.path = [.badges]
                }
            )
        }
    }
}
