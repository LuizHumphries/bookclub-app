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
    @State private var libraryFilter: LibraryFilter = .reading
    /// One book id deep, at most. There is nothing below a book.
    @State private var path: [String] = []
    /// A safe-area inset applied outside a `NavigationStack` never reaches the screens
    /// inside it, so the bar's height is measured here and reserved again within.
    @State private var tabBarHeight: CGFloat = 0
    /// One place for every "that worked" in the app. Screens ask for a line; the shell
    /// is the only thing wide enough to draw it over the tab bar.
    @State private var toasts = BookclubToastCenter()
    @Namespace private var covers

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
        // Same client again, so the shelf is loaded with the session the sign-in wrote.
        let library = LibraryStore(service: UserBookService(client: authService.apiClient))
        #if DEBUG
        _store = State(initialValue: LibraryStore.launchOverride ?? library)
        #else
        _store = State(initialValue: library)
        #endif
    }

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        // The stack is inside the shell and the tab bar is outside it, so pushing a book
        // slides the screen while the bar stays where the reader left it.
        NavigationStack(path: $path) {
            ZStack {
                switch tab {
                case .home:
                    HomeView(
                        userName: authService.currentUser?.displayName ?? "",
                        store: store,
                        namespace: covers,
                        onNavigate: navigate,
                        onOpenBook: open
                    )
                case .library:
                    LibraryView(
                        store: store,
                        namespace: covers,
                        filter: $libraryFilter,
                        onNavigate: navigate,
                        onOpenBook: open
                    )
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
            .bookclubTabBarInset(tabBarHeight)
            .navigationDestination(for: String.self) { id in
                UserBookView(bookID: id, store: store, namespace: covers)
                    .bookclubZoomDestination(id: id, in: covers)
                    .bookclubTabBarInset(tabBarHeight)
            }
        }
        // A tab is a change of subject; leaving a book behind is part of that.
        .onChange(of: tab) { _, _ in
            path.removeAll()
        }
        // Adding a book is a decision about that book, so open its edit screen directly;
        // the search tab remains underneath instead of sending the reader through Library.
        .onChange(of: searchModel.addedBook) { _, added in
            guard let added else { return }
            let entry = store.insert(added)
            searchModel.addedBook = nil
            tab = .search
            path = [entry.id]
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
            .onPreferenceChange(BookclubTabBarHeightKey.self) { tabBarHeight = $0 }
        }
        .environment(toasts)
        .bookclubToast(toasts, bottomInset: tabBarHeight)
    }

    /// Cross-tab routes are the only ones that resolve today; club detail is a screen
    /// that does not exist yet.
    private func navigate(_ route: HomeRoute) {
        switch route {
        case .search:
            tab = .search
        case let .library(filter):
            libraryFilter = filter
            tab = .library
        case .createClub, .club:
            tab = .clubs
        }
    }

    private func open(bookID: String) {
        guard path.last != bookID else { return }
        path = [bookID]
    }
}

private extension View {
    /// Reserves room for the tab bar without letting it slide away with a push.
    func bookclubTabBarInset(_ height: CGFloat) -> some View {
        safeAreaInset(edge: .bottom, spacing: 0) {
            Color.clear.frame(height: height)
        }
    }
}
