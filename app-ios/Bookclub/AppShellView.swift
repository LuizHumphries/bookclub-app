import SwiftUI

enum AppTab: Hashable {
    case home
    case library
    case clubs
    case search
    case account
}

/// The authenticated shell. The tab bar is a safe-area inset rather than an overlay,
/// so scrolling content ends above it instead of underneath.
///
/// Five destinations, and no sixth: clubs are started here or joined through an invite
/// link, so there is nothing to browse, and search covers books only.
struct AppShellView: View {
    let authService: AuthService

    @Environment(AppSettings.self) private var settings
    @State private var tab: AppTab = .home
    @State private var accountModel: AccountTabViewModel
    @State private var searchModel: SearchViewModel
    @State private var store: LibraryStore

    init(authService: AuthService) {
        self.authService = authService
        _accountModel = State(initialValue: AccountTabViewModel(authService: authService))
        // Built from the service's own client so search sends the same session token the
        // sign-in wrote — a second client would carry its own, empty, store.
        _searchModel = State(
            initialValue: SearchViewModel(
                service: BookSearchService(client: authService.apiClient)
            )
        )
        #if DEBUG
        _store = State(initialValue: LibraryStore.launchOverride ?? LibraryStore())
        #else
        _store = State(initialValue: LibraryStore())
        #endif
    }

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        ZStack {
            switch tab {
            case .home:
                HomeView(
                    userName: authService.currentUser?.displayName ?? "",
                    store: store,
                    onNavigate: navigate
                )
            case .library:
                LibraryView(store: store, onNavigate: navigate)
            case .clubs:
                ClubsView(store: store, onNavigate: navigate)
            case .search:
                SearchView(model: searchModel)
            case .account:
                AccountTabView(
                    user: authService.currentUser,
                    sessionIsMemoryOnly: authService.sessionIsMemoryOnly,
                    model: accountModel
                )
            }
        }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            BookclubTabBar(
                items: [
                    .init(tab: .home, label: copy.tabHome, icon: "house", selectedIcon: "house.fill"),
                    .init(
                        tab: .library,
                        label: copy.tabLibrary,
                        icon: "books.vertical",
                        selectedIcon: "books.vertical.fill"
                    ),
                    .init(
                        tab: .clubs,
                        label: copy.tabClubs,
                        icon: "person.2",
                        selectedIcon: "person.2.fill"
                    ),
                    .init(tab: .search, label: copy.tabSearch, icon: "magnifyingglass"),
                    .init(
                        tab: .account,
                        label: copy.tabAccount,
                        icon: "person.crop.circle",
                        selectedIcon: "person.crop.circle.fill"
                    )
                ],
                selection: $tab
            )
        }
    }

    /// Cross-tab routes are the only ones that resolve today; the club detail and the
    /// page editor are screens that do not exist yet.
    private func navigate(_ route: HomeRoute) {
        switch route {
        case .search:
            tab = .search
        case .library:
            tab = .library
        case .createClub, .club:
            tab = .clubs
        case .updatePage:
            break
        }
    }
}
