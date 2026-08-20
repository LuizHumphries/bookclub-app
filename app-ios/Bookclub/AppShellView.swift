import SwiftUI

enum AppTab: Hashable {
    case home
    case library
    case clubs
    case search
    case account
}

enum AppRoute: Hashable {
    case book(String)
    case createClub
    case club(String)
    /// A club book's vault: what the club said about one of its books. Carries the club
    /// id as well as the club book's, because the shared read is scoped to the club and a
    /// club book id alone cannot address it.
    case clubBook(club: String, book: String)
}

/// The authenticated shell. The tab bar is a safe-area inset rather than an overlay,
/// so scrolling content ends above it instead of underneath.
///
/// Five destinations, and no sixth: clubs are started here or joined through an invite
/// link, so there is nothing to browse, and search covers books only.
struct AppShellView: View {
    let authService: AuthService
    let clubService: ClubService
    let bookSearchService: BookSearchService

    @Environment(AppSettings.self) private var settings
    @State private var tab: AppTab = .home
    @State private var accountModel: AccountTabViewModel
    @State private var searchModel: SearchViewModel
    @State private var store: LibraryStore
    @State private var libraryFilter: LibraryFilter = .reading
    /// Shallow: a club, a club book's vault, a book. A book is still the floor — there
    /// is nothing below one — and the vault is the only screen that sits between.
    @State private var path: [AppRoute] = []
    /// A Home action can change tabs and push in the same event. Hold the push until the
    /// tab transition has cleared the old stack.
    @State private var pendingRouteAfterTabChange: AppRoute?
    /// A safe-area inset applied outside a `NavigationStack` never reaches the screens
    /// inside it, so the bar's height is measured here and reserved again within.
    @State private var tabBarHeight: CGFloat = 0
    /// One place for every "that worked" in the app. Screens ask for a line; the shell
    /// is the only thing wide enough to draw it over the tab bar.
    @State private var toasts = BookclubToastCenter()
    @Namespace private var covers

    init(authService: AuthService) {
        self.authService = authService
        let clubService = ClubService(client: authService.apiClient)
        self.clubService = clubService
        self.bookSearchService = BookSearchService(client: authService.apiClient)
        _accountModel = State(initialValue: AccountTabViewModel(authService: authService))
        // Built from the service's own client so search sends the same session token the
        // sign-in wrote — a second client would carry its own, empty, store.
        _searchModel = State(
            initialValue: SearchViewModel(
                service: BookSearchService(client: authService.apiClient)
            )
        )
        // Same client again, so the shelf is loaded with the session the sign-in wrote.
        let library = LibraryStore(
            service: UserBookService(client: authService.apiClient),
            clubService: clubService
        )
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
                    ClubsView(store: store)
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
            .navigationDestination(for: AppRoute.self) { route in
                switch route {
                case let .book(id):
                    UserBookView(bookID: id, store: store, namespace: covers)
                        .bookclubZoomDestination(id: id, in: covers)
                        .bookclubTabBarInset(tabBarHeight)
                case .createClub:
                    CreateClubView(store: store) { id in
                        path = [.club(id)]
                    }
                    .bookclubTabBarInset(tabBarHeight)
                case let .club(id):
                    ClubDetailView(
                        clubID: id,
                        store: store,
                        service: clubService,
                        bookSearchService: bookSearchService
                    )
                        .bookclubTabBarInset(tabBarHeight)
                case let .clubBook(clubID, bookID):
                    ClubVaultView(
                        clubID: clubID,
                        clubBookID: bookID,
                        store: store,
                        service: clubService
                    )
                        .bookclubTabBarInset(tabBarHeight)
                }
            }
        }
        // A tab is a change of subject; leaving a book behind is part of that.
        .onChange(of: tab) { _, _ in
            path.removeAll()
            if let pendingRouteAfterTabChange {
                path = [pendingRouteAfterTabChange]
                self.pendingRouteAfterTabChange = nil
            }
        }
        // Adding a book is a decision about that book, so open its edit screen directly;
        // the search tab remains underneath instead of sending the reader through Library.
        .onChange(of: searchModel.addedBook) { _, added in
            guard let added else { return }
            let entry = store.insert(added)
            searchModel.addedBook = nil
            if tab == .search {
                path = [.book(entry.id)]
            } else {
                pendingRouteAfterTabChange = .book(entry.id)
                tab = .search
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
            .onPreferenceChange(BookclubTabBarHeightKey.self) { tabBarHeight = $0 }
        }
        .environment(toasts)
        .bookclubToast(toasts, bottomInset: tabBarHeight)
    }

    private func navigate(_ route: HomeRoute) {
        switch route {
        case .search:
            tab = .search
        case let .library(filter):
            libraryFilter = filter
            tab = .library
        case .createClub:
            if tab == .clubs {
                path = [.createClub]
            } else {
                pendingRouteAfterTabChange = .createClub
                tab = .clubs
            }
        case let .club(id):
            // A club lives in the Clubs tab, so that tab is lit while one is open and
            // back lands on the clubs list. Pushing onto Home instead left the Home tab
            // selected under a club screen — and `createClub`, directly above, already
            // switched tabs, so starting a club and opening one disagreed about where a
            // club belongs.
            //
            // This is not the usual "a push stays in the tab it started from": a book has
            // no tab of its own, but a club does, and a tab bar pointing at Home while
            // the screen is a club is the bar telling the reader they are somewhere they
            // are not.
            //
            // The clubs list does not flash past on the way: `onChange(of: tab)` clears
            // the stack and pushes in the same event, so the list is the root the detail
            // sits on rather than a screen the reader travels through.
            if tab == .clubs {
                path = [.club(id)]
            } else {
                pendingRouteAfterTabChange = .club(id)
                tab = .clubs
            }
        }
    }

    private func open(bookID: String) {
        guard path.last != .book(bookID) else { return }
        path = [.book(bookID)]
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
