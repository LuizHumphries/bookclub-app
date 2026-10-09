import SwiftUI
import UIKit

enum AppTab: Hashable {
    case home
    case library
    case clubs
    case search
    case account
}

enum AppRoute: Hashable {
    case book(String)
    case searchBook(String)
    /// The shared book-details page for a library book (its user-book id).
    case bookDetails(String)
    case createClub
    case club(String)
    /// A club book's vault: what the club said about one of its books. Carries the club
    /// id as well as the club book's, because the shared read is scoped to the club and a
    /// club book id alone cannot address it.
    case clubBook(club: String, book: String)
    case reactions(ReactionsRoute)
    case clubInvitations(String)
    case sharedReading(String)
    case badges
    case clubMembers(String)
}

/// Owns the tab/path transition rules used by the authenticated shell. Keeping this
/// stateful router separate from SwiftUI lets acceptance callbacks exercise the exact
/// route that production uses instead of recreating the expected path in a test.
struct AppShellNavigationState: Equatable {
    var selectedTab: AppTab = .home
    var path: [AppRoute] = []
    /// The Library's status filter lives with the route that sets it, so a Home stat can
    /// choose it in the same transition that selects the tab. `isLibraryFilterRequested`
    /// marks the choice as the reader's, which keeps an empty result from being swapped
    /// for a more populated filter.
    var libraryFilter: LibraryFilter = .reading
    private(set) var isLibraryFilterRequested = false
    /// A successful departure invalidates every pending route for that Club. The set is
    /// cleared by a fresh invitation acceptance or by a later ClubStore projection that
    /// authoritatively publishes the membership again, so an old Home card or delayed
    /// deep-link callback cannot reopen the private detail with its stale snapshot.
    private(set) var departedClubIDs: Set<String> = []

    mutating func selectTab(_ tab: AppTab) {
        selectedTab = tab
        path.removeAll()
    }

    mutating func navigate(_ route: HomeRoute) {
        switch route {
        case .search:
            selectedTab = .search
            path.removeAll()
        case let .library(filter):
            selectedTab = .library
            path.removeAll()
            libraryFilter = filter
            isLibraryFilterRequested = true
        case .createClub:
            selectedTab = .clubs
            path = [.createClub]
        case let .club(id):
            guard !departedClubIDs.contains(id) else { return }
            selectedTab = .clubs
            path = [.club(id)]
        }
    }

    /// Removes the current detail, vault and invitation routes for a departed Club and
    /// remembers the invalidation for any event already queued by SwiftUI.
    mutating func markClubDeparted(_ id: String) {
        departedClubIDs.insert(id)
        path.removeAll { route in
            switch route {
            case let .club(clubID), let .clubInvitations(clubID), let .clubMembers(clubID):
                return clubID == id
            case let .clubBook(clubID, _):
                return clubID == id
            case let .sharedReading(clubID):
                return clubID == id
            case let .reactions(route):
                return route.clubID == id
            case .book, .searchBook, .bookDetails, .createClub, .badges:
                return false
            }
        }
    }

    /// An invitation acceptance is a new intent. It may re-open a Club that an earlier
    /// membership removed, but never restores the old detail snapshot.
    mutating func allowClubInvitation(_ id: String) {
        departedClubIDs.remove(id)
    }

    /// Reconcile only against the LibraryStore's filtered projection. Stale list
    /// responses remain hidden by its removal tombstone; a Club that is actually
    /// published again (for example, a rejoin on another device) retires the route
    /// invalidation and can be navigated to normally.
    mutating func reconcilePublishedClubs(_ clubs: [ClubSummary]) {
        departedClubIDs.subtract(clubs.map(\.id))
    }

    mutating func open(bookID: String) {
        guard path.last != .book(bookID) else { return }
        path = [.book(bookID)]
    }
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
    private let pendingMutationAccountScope: PendingMutationAccountScope

    @Environment(AppSettings.self) private var settings
    @Bindable private var appLinkCoordinator: AppLinkCoordinator
    @Environment(\.scenePhase) private var scenePhase
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var navigation = AppShellNavigationState()
    @State private var accountModel: AccountTabViewModel
    @State private var pushSettingsModel: PushSettingsModel
    @State private var searchModel: SearchViewModel
    @State private var store: LibraryStore
    @State private var badges: BadgesStore
    @State private var streak: StreakStore
    /// Shallow: a club, a club book's vault, a book. A book is still the floor — there
    /// is nothing below one — and the vault is the only screen that sits between.
    /// A safe-area inset applied outside a `NavigationStack` never reaches the screens
    /// inside it, so the bar's height is measured here and reserved again within.
    @State private var tabBarHeight: CGFloat = 0
    /// The intent that the currently presented sheet originally displayed. It must not
    /// be replaced when a newer link arrives, otherwise dismissing the old sheet could
    /// clear the newer pending secret.
    @State private var presentedInvitationIntentID: UUID?
    /// One place for every "that worked" in the app. Screens ask for a line; the shell
    /// is the only thing wide enough to draw it over the tab bar.
    @State private var toasts = BookclubToastCenter()
    @State private var awardPresentationReady = false
    @State private var changelogStep = 0
    @Namespace private var covers

    init(authService: AuthService, appLinkCoordinator: AppLinkCoordinator) {
        self.authService = authService
        _appLinkCoordinator = Bindable(appLinkCoordinator)
        let clubService = ClubService(client: authService.apiClient)
        self.clubService = clubService
        self.bookSearchService = BookSearchService(client: authService.apiClient)
        _accountModel = State(initialValue: AccountTabViewModel(authService: authService))
        let pushRuntime = PushNotificationCoordinator.shared
        let pushSynchronizer = PushInstallationSynchronizer(
            client: authService.apiClient,
            installationIDProvider: {
                #if STAGING
                FirebasePushInstallationIDProvider()
                #else
                UnavailablePushInstallationIDProvider()
                #endif
            }(),
            currentAccountID: { [weak authService] in authService?.currentUser?.id },
            currentSessionGeneration: { [weak authService] in authService?.sessionGeneration }
        )
        _pushSettingsModel = State(
            initialValue: PushSettingsModel(
                authService: authService,
                pushSynchronizer: pushSynchronizer,
                engagementService: EngagementSettingsService(client: authService.apiClient),
                runtime: pushRuntime
            )
        )
        let pendingMutationJournal = KeychainPendingMutationJournal()
        let pendingMutationAccountScope = PendingMutationAccountScope(journal: pendingMutationJournal)
        pendingMutationAccountScope.bind(authService.currentUser?.id)
        self.pendingMutationAccountScope = pendingMutationAccountScope
        // Same client again, so the shelf is loaded with the session the sign-in wrote.
        let library = LibraryStore(
            service: UserBookService(client: authService.apiClient),
            clubService: clubService,
            pendingMutationJournal: pendingMutationJournal,
            pendingMutationAccountScope: pendingMutationAccountScope
        )
        #if DEBUG
        let initialStore = LibraryStore.launchOverride ?? library
        #else
        let initialStore = library
        #endif
        _store = State(initialValue: initialStore)
        _streak = State(initialValue: StreakStore(service: StreakService(client: authService.apiClient)))
        _badges = State(
            initialValue: BadgesStore(
                service: BadgeService(client: authService.apiClient),
                pendingMutationJournal: pendingMutationJournal,
                pendingMutationAccountScope: pendingMutationAccountScope
            )
        )
        // Search and Library must observe the same session-owned projection. Otherwise a
        // book added by a reload can still look addable in the search results.
        _searchModel = State(
            initialValue: SearchViewModel(
                service: BookSearchService(client: authService.apiClient),
                libraryStore: initialStore,
                pendingMutationJournal: pendingMutationJournal,
                pendingMutationAccountScope: pendingMutationAccountScope
            )
        )
    }

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    private var canPresentChangelog: Bool {
        let sceneIsActive = scenePhase == .active
        let hasPendingPresentation = pushSettingsModel.changelogPresentationPending
        let badgeAwardIsPresented = badges.isAwardPresented
        let badgeAwardPresentationIsReady = awardPresentationReady
        let mutationReconciliationIsRequired = store.mutationReconciliationRequired
        let invitationIsPresented = appLinkCoordinator.shouldPresentRootInvitation
        return ChangelogPresentationGate(
            sceneIsActive: sceneIsActive,
            hasPendingPresentation: hasPendingPresentation,
            badgeAwardIsPresented: badgeAwardIsPresented,
            badgeAwardPresentationIsReady: badgeAwardPresentationIsReady,
            mutationReconciliationIsRequired: mutationReconciliationIsRequired,
            invitationIsPresented: invitationIsPresented
        ).canPresent
    }

    var body: some View {
        // The stack is inside the shell and the tab bar is outside it, so pushing a book
        // slides the screen while the bar stays where the reader left it.
        NavigationStack(path: $navigation.path) {
            ZStack {
                selectedTabView
            }
            .bookclubTabBarInset(tabBarHeight)
            .accessibilityIdentifier("shell")
            .navigationDestination(for: AppRoute.self) { route in
                destination(for: route)
            }
        }
        // Adding a book is a decision about that book, so open its edit screen directly;
        // the search tab remains underneath instead of sending the reader through Library.
        .onChange(of: searchModel.addedBook) { _, added in
            guard let added else { return }
            let entry = store.insert(added)
            _ = searchModel.consumeAddedBook()
            if navigation.selectedTab == .search {
                navigation.open(bookID: entry.id)
            } else {
                navigation.selectedTab = .search
                navigation.open(bookID: entry.id)
            }
        }
        .onChange(of: store.clubs) { _, clubs in
            navigation.reconcilePublishedClubs(clubs)
        }
        .onChange(of: authService.isAuthenticated) { _, isAuthenticated in
            guard !isAuthenticated else { return }
            store.clearPendingMutationJournal()
            searchModel.clearPendingMutationJournal()
            badges.clearForSessionLoss()
        }
        .onChange(of: authService.currentUser?.id) { _, accountID in
            changelogStep = 0
            badges.bindPendingMutationAccount(accountID)
            store.bindPendingMutationAccount(accountID)
            searchModel.bindPendingMutationAccount(accountID)
        }
        .onReceive(NotificationCenter.default.publisher(for: .bookclubPushDestinationTapped)) { _ in
            handlePendingPushDestination()
        }
        .onChange(of: scenePhase) { _, phase in
            guard phase == .active else { return }
            Task { await pushSettingsModel.load(language: settings.language) }
        }
        .onReceive(NotificationCenter.default.publisher(
            for: .bookclubBadgeAffectingMutationSucceeded
        )) { _ in
            Task { await badges.refresh() }
        }
        .task {
            await badges.loadIfNeeded()
            await pushSettingsModel.load(language: settings.language)
            handlePendingPushDestination()
        }
        .background {
            BadgeAwardPresentationProbe(
                isWaiting: scenePhase == .active && badges.isAwardPresented && !awardPresentationReady,
                onReady: {
                    awardPresentationReady = true
                }
            )
            .frame(width: 0, height: 0)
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
                selection: Binding(
                    get: { navigation.selectedTab },
                    set: { navigation.selectTab($0) }
                )
            )
            .onPreferenceChange(BookclubTabBarHeightKey.self) { tabBarHeight = $0 }
        }
        .accessibilityHidden(
            (badges.isAwardPresented && awardPresentationReady) || canPresentChangelog
        )
        .overlay {
            if badges.isAwardPresented, awardPresentationReady, !badges.awardQueue.isEmpty {
                BadgeAwardModal(
                    items: badges.awardQueue,
                    copy: BookclubCopy(language: settings.language),
                    onPageAppeared: { id in
                        badges.awardDidAppear(id)
                    },
                    onDone: { presentedIDs in
                        dismissBadgeAward(presentedIDs: presentedIDs)
                    },
                    onViewAll: { presentedIDs in
                        dismissBadgeAward(presentedIDs: presentedIDs, openCollection: true)
                    }
                )
                .zIndex(100)
            }
        }
        .environment(toasts)
        .environment(\.bookCommunityServices, BookCommunityServices(notes: bookSearchService, safety: clubService.contractService))
        .bookclubToast(toasts, bottomInset: tabBarHeight)
        .overlay {
            if canPresentChangelog {
                ZStack {
                    BookclubColor.sheetScrim
                        .ignoresSafeArea()
                        .contentShape(Rectangle())
                        .onTapGesture { }
                    WhatIsNewModalView(
                        copy: copy,
                        language: settings.language,
                        step: $changelogStep,
                        isAcknowledging: pushSettingsModel.isChangelogAcknowledging,
                        errorMessage: pushSettingsModel.changelogErrorMessage,
                        onAcknowledge: {
                            pushSettingsModel.acknowledgeChangelog(language: settings.language)
                        }
                    )
                }
                .accessibilityAddTraits(.isModal)
                // The scrim is the first beat of the arrival: it darkens, and the card rises
                // under it. Dismissal is deliberately faster, per the motion table.
                .transition(.asymmetric(insertion: .opacity, removal: .opacity))
                .zIndex(90)
            }
        }
        .animation(reduceMotion ? nil : BookclubMotion.standard, value: canPresentChangelog)
        .alert(
            copy.mutationReconciliationTitle,
            isPresented: Binding(
                get: { store.mutationReconciliationRequired },
                set: { store.mutationReconciliationRequired = $0 }
            )
        ) {
            Button(copy.mutationReconciliationAction) {
                Task {
                    let succeeded = await store.reconcileExpiredMutations()
                    if succeeded {
                        searchModel.clearPendingMutationMemoryAfterReconciliation()
                    } else {
                        store.mutationReconciliationRequired = true
                    }
                }
            }
            Button(copy.bookCancel, role: .cancel) {}
        } message: {
            Text(copy.mutationReconciliationMessage)
        }
        .sheet(isPresented: invitationPresentation, onDismiss: {
            if let intentID = presentedInvitationIntentID {
                _ = appLinkCoordinator.handleInvitationSheetDismiss(
                    expectedIntentID: intentID
                )
            }
            presentedInvitationIntentID = nil
        }) {
            if let token = appLinkCoordinator.pendingInvitationToken,
               let intentID = appLinkCoordinator.pendingInvitationIntentID {
                EnterClubView(
                    store: store,
                    initialToken: token,
                    expectedIntentID: intentID,
                    invitationCoordinator: appLinkCoordinator,
                    onCancelled: {
                        // This callback is an explicit tap on Cancel. Identity-check it
                        // just like a swipe so an old sheet cannot clear a replacement.
                        _ = appLinkCoordinator.handleInvitationSheetDismiss(
                            expectedIntentID: intentID
                        )
                    },
                    onRequiresAuthentication: {
                        appLinkCoordinator.preserveInvitationForAuthentication()
                        authService.expireSessionForAuthentication()
                    }
                ) { club in
                    toasts.show(copy.clubJoinedToast(club.name))
                    navigation.allowClubInvitation(club.id)
                    navigate(.club(club.id))
                }
                // A second valid link replaces the first without stacking a second
                // sheet. The identity forces the prefilled field to follow that
                // replacement instead of retaining the old State initializer value.
                .id(intentID)
                .onAppear {
                    // Keep the first intent for the lifetime of this sheet. If a second
                    // link replaces its content, the old sheet's dismissal remains
                    // scoped to the original ID and cannot clear the replacement.
                    if presentedInvitationIntentID == nil {
                        presentedInvitationIntentID = intentID
                    }
                }
            }
        }
    }

    private var invitationPresentation: Binding<Bool> {
        Binding(
            get: { appLinkCoordinator.shouldPresentRootInvitation },
            // The actual sheet lifecycle calls the identity-aware dismissal handler.
            // Do not clear the current coordinator state from this setter: SwiftUI may
            // invoke it while an older sheet is being replaced by a newer intent.
            set: { _ in }
        )
    }

    @ViewBuilder
    private var selectedTabView: some View {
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

    @ViewBuilder
    private func destination(for route: AppRoute) -> some View {
        switch route {
        case let .book(id):
            UserBookView(bookID: id, store: store, namespace: covers)
                .bookclubZoomDestination(id: id, in: covers)
                .bookclubTabBarInset(tabBarHeight)
        case let .searchBook(id):
            BookSearchDetailRouteView(itemID: id, model: searchModel)
                .bookclubTabBarInset(tabBarHeight)
        case let .bookDetails(id):
            if let book = store.book(id: id)?.book {
                BookSearchDetailView(item: BookSearchItem(book: book), model: searchModel)
                    .bookclubTabBarInset(tabBarHeight)
            }
        case .createClub:
            CreateClubView(store: store) { id in
                navigation.path = [.club(id)]
            }
            .bookclubTabBarInset(tabBarHeight)
        case let .club(id):
            ClubDetailView(
                clubID: id,
                store: store,
                service: clubService,
                bookSearchService: bookSearchService,
                onOpenClubBook: { bookID in
                    navigation.path.append(.clubBook(club: id, book: bookID))
                },
                onOpenMembers: {
                    navigation.path.append(.clubMembers(id))
                },
                onDeparted: {
                    navigation.markClubDeparted(id)
                }
            )
            .bookclubTabBarInset(tabBarHeight)
        case let .clubMembers(id):
            ClubMembersView(
                clubID: id,
                service: clubService,
                onDeparted: {
                    store.removeClub(id: id)
                    navigation.markClubDeparted(id)
                },
                onMemberCountChanged: { store.updateClubMemberCount(id: id, count: $0) }
            )
                .bookclubTabBarInset(tabBarHeight)
        case let .clubBook(clubID, bookID):
            ClubVaultView(
                clubID: clubID,
                clubBookID: bookID,
                store: store,
                service: clubService,
                bookSearchService: bookSearchService
            )
            .bookclubTabBarInset(tabBarHeight)
        case let .reactions(route):
            ReactionsView(
                route: route,
                store: store,
                service: clubService,
                viewerName: authService.currentUser?.displayName,
                viewerImage: authService.currentUser?.image
            )
                .bookclubTabBarInset(tabBarHeight)
        case let .clubInvitations(id):
            ClubInvitationsView(
                clubID: id,
                service: clubService,
                onClubUpdated: { club in
                    store.updateClubProjection(club)
                }
            )
            .bookclubTabBarInset(tabBarHeight)
        case let .sharedReading(id):
            let snapshot = clubService.snapshot(for: id)
            SharedReadingView(
                clubID: id,
                club: snapshot?.club,
                books: snapshot?.books ?? [],
                store: store,
                service: clubService
            )
            .bookclubTabBarInset(tabBarHeight)
        case .badges:
            BadgesView(store: badges)
                .bookclubTabBarInset(tabBarHeight)
        }
    }

    private func navigate(_ route: HomeRoute) {
        navigation.navigate(route)
    }

    private func open(bookID: String) {
        navigation.open(bookID: bookID)
    }

    private func handlePendingPushDestination() {
        guard let destination = PushNotificationCoordinator.shared.consumePendingDestination() else { return }
        switch destination {
        case .home:
            navigation.selectTab(.home)
        case let .club(clubID):
            navigation.navigate(.club(clubID))
        case let .clubBook(clubID, clubBookID):
            guard !navigation.departedClubIDs.contains(clubID) else { return }
            navigation.selectedTab = .clubs
            navigation.path = [
                .club(clubID),
                .clubBook(club: clubID, book: clubBookID)
            ]
        case let .userBook(userBookID):
            navigation.selectedTab = .library
            navigation.open(bookID: userBookID)
        }
    }

    /// BadgeAwardModal calls this only after its card and stationary scrim have finished
    /// exiting. Advancing here lets the store retain any awards that arrived during the
    /// celebration and prevents a new modal from racing the old frame.
    private func dismissBadgeAward(
        presentedIDs: [String],
        openCollection: Bool = false
    ) {
        awardPresentationReady = false
        badges.dismissAwardPresentation(ids: presentedIDs)
        badges.advanceAwardQueue()
        if openCollection {
            navigation.path = [.badges]
        }
    }

    private func reopenClubFromHome(
        clubID: String,
        mutationID: String
    ) async throws {
        let reopened = try await clubService.reopenClub(
            id: clubID,
            mutationID: mutationID
        )
        // The accepted command projection wins before any eventually consistent list
        // response. A failed reload must not put the lock back on this Home card.
        store.updateClubProjection(reopened)
        _ = await store.reload()
        toasts.show(copy.clubReopenSuccess)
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

/// A UIKit lifecycle probe gates the shell's award overlay until every native sheet
/// owned by a descendant has finished dismissing. It does not present or dismiss
/// anything itself; the shell keeps ownership of the award surface.
struct BadgeAwardPresentationProbe: UIViewControllerRepresentable {
    let isWaiting: Bool
    let onReady: () -> Void

    @MainActor
    func makeUIViewController(context: Context) -> BadgeAwardPresentationProbeController {
        let controller = BadgeAwardPresentationProbeController()
        controller.configure(isWaiting: isWaiting, onReady: onReady)
        return controller
    }

    @MainActor
    func updateUIViewController(
        _ controller: BadgeAwardPresentationProbeController,
        context: Context
    ) {
        controller.configure(isWaiting: isWaiting, onReady: onReady)
    }

    @MainActor
    static func dismantleUIViewController(
        _ controller: BadgeAwardPresentationProbeController,
        coordinator: ()
    ) {
        controller.stop()
    }
}

@MainActor
final class BadgeAwardPresentationProbeController: UIViewController {
    private var isWaiting = false
    private var onReady: (() -> Void)?
    private var hasSignalledReady = false
    private var checkTask: Task<Void, Never>?
    private var retryTask: Task<Void, Never>?

    override func loadView() {
        let view = UIView()
        view.backgroundColor = .clear
        view.isUserInteractionEnabled = false
        self.view = view
    }

    override func viewDidAppear(_ animated: Bool) {
        super.viewDidAppear(animated)
        checkPresentationAvailability()
    }

    func configure(isWaiting: Bool, onReady: @escaping () -> Void) {
        self.onReady = onReady
        if self.isWaiting != isWaiting {
            self.isWaiting = isWaiting
            hasSignalledReady = false
        }
        if isWaiting {
            scheduleCheck()
        } else {
            checkTask?.cancel()
            checkTask = nil
            stopRetry()
        }
    }

    func stop() {
        checkTask?.cancel()
        checkTask = nil
        stopRetry()
        onReady = nil
    }

    private func scheduleCheck() {
        guard checkTask == nil else { return }
        checkTask = Task { @MainActor [weak self] in
            await Task.yield()
            guard !Task.isCancelled else { return }
            self?.checkPresentationAvailability()
            self?.checkTask = nil
        }
    }

    private func checkPresentationAvailability() {
        guard isWaiting, !hasSignalledReady else { return }
        guard let window = viewIfLoaded?.window,
              let root = window.rootViewController,
              root.viewIfLoaded?.window != nil else {
            scheduleRetry()
            return
        }

        if root.presentedViewController == nil {
            hasSignalledReady = true
            onReady?()
        } else {
            scheduleRetry()
        }
    }

    private func scheduleRetry() {
        guard retryTask == nil, isWaiting else { return }
        retryTask = Task { @MainActor [weak self] in
            while let self, self.isWaiting, !self.hasSignalledReady {
                try? await Task.sleep(
                    for: .milliseconds(Int64(BookclubMotion.durationFast * 1_000))
                )
                guard !Task.isCancelled else { return }
                self.checkPresentationAvailability()
            }
            self?.retryTask = nil
        }
    }

    private func stopRetry() {
        retryTask?.cancel()
        retryTask = nil
    }
}
