import SwiftUI
import UIKit

/// The authenticated shell. The tab bar is a safe-area inset rather than an overlay,
/// so scrolling content ends above it instead of underneath.
///
/// Five destinations, and no sixth: clubs are started here or joined through an invite
/// link, so there is nothing to browse, and search covers books only.
struct AppShellView: View {
    let authService: AuthService
    let clubService: ClubService
    let bookSearchService: BookSearchService
    let pendingMutationAccountScope: PendingMutationAccountScope

    @Environment(AppSettings.self) var settings
    @Bindable var appLinkCoordinator: AppLinkCoordinator
    @Environment(\.scenePhase) var scenePhase
    @Environment(\.accessibilityReduceMotion) var reduceMotion
    @State var navigation = AppShellNavigationState()
    @State var accountModel: AccountTabViewModel
    @State var pushSettingsModel: PushSettingsModel
    @State var searchModel: SearchViewModel
    @State var store: LibraryStore
    @State var badges: BadgesStore
    @State var streak: StreakStore
    @State var readingGoal: ReadingGoalStore
    @State var entitlements: EntitlementStore
    @State var readingInsights: ReadingInsightsStore
    @State var libraryImport: LibraryImportStore
    /// Shallow: a club, a club book's vault, a book. A book is still the floor — there
    /// is nothing below one — and the vault is the only screen that sits between.
    /// A safe-area inset applied outside a `NavigationStack` never reaches the screens
    /// inside it, so the bar's height is measured here and reserved again within.
    @State var tabBarHeight: CGFloat = 0
    /// The intent that the currently presented sheet originally displayed. It must not
    /// be replaced when a newer link arrives, otherwise dismissing the old sheet could
    /// clear the newer pending secret.
    @State var presentedInvitationIntentID: UUID?
    /// One place for every "that worked" in the app. Screens ask for a line; the shell
    /// is the only thing wide enough to draw it over the tab bar.
    @State var toasts = BookclubToastCenter()
    @State var awardPresentationReady = false
    @State var changelogStep = 0
    @Namespace var covers

    init(authService: AuthService, appLinkCoordinator: AppLinkCoordinator) {
        self.authService = authService
        authService.onAccountDeleted = { accountID in LibraryImportStore.removeRecoveryID(accountID: accountID) }
        _appLinkCoordinator = Bindable(appLinkCoordinator)
        let scope: @MainActor () -> String? = { [weak authService] in
            guard let authService, authService.isAuthenticated, let id = authService.currentUser?.id else { return nil }
            return "\(id):\(authService.sessionGeneration)"
        }
        let entitlements = EntitlementStore(service: EntitlementService(client: authService.apiClient), session: scope)
        _entitlements = State(initialValue: entitlements)
        let clubService = ClubService(client: authService.apiClient, onAcceptedMutation: {
            entitlements.refreshAfterMutation()
        })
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
        let engagementService = EngagementSettingsService(client: authService.apiClient)
        let readingTimeZoneSynchronizer = ReadingTimeZoneSynchronizer(
            settingsService: engagementService,
            isCurrent: { [weak authService] accountID, generation in
                authService?.currentUser?.id == accountID && authService?.sessionGeneration == generation
            }
        )
        _pushSettingsModel = State(
            initialValue: PushSettingsModel(
                authService: authService,
                pushSynchronizer: pushSynchronizer,
                engagementService: engagementService,
                readingTimeZoneSynchronizer: readingTimeZoneSynchronizer,
                runtime: pushRuntime
            )
        )
        let pendingMutationJournal = KeychainPendingMutationJournal()
        let pendingMutationAccountScope = PendingMutationAccountScope(journal: pendingMutationJournal)
        pendingMutationAccountScope.bind(authService.currentUser?.id)
        self.pendingMutationAccountScope = pendingMutationAccountScope
        let prepareReadingTimeZone: @MainActor () async throws -> Void = { [weak authService] in
            guard let authService, let accountID = authService.currentUser?.id else {
                throw CancellationError()
            }
            _ = try await readingTimeZoneSynchronizer.synchronize(
                accountID: accountID,
                generation: authService.sessionGeneration
            )
        }
        // Same client again, so the shelf is loaded with the session the sign-in wrote.
        let library = LibraryStore(
            service: UserBookService(
                client: authService.apiClient,
                prepareReadingTimeZone: prepareReadingTimeZone
            ),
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
        let streakStore = StreakStore(
            service: StreakService(client: authService.apiClient),
            prepareReadingTimeZone: prepareReadingTimeZone
        )
        _streak = State(initialValue: streakStore)
        let readingGoalStore = ReadingGoalStore(
                service: ReadingGoalService(client: authService.apiClient),
                // The goal year is the account-local year, which the streak store learns from the API.
                today: { streakStore.today },
                prepareReadingTimeZone: prepareReadingTimeZone
            )
        _readingGoal = State(initialValue: readingGoalStore)
        let insights = ReadingInsightsStore(
            service: ReadingInsightsService(client: authService.apiClient), session: scope,
            today: { streakStore.today }, canOpenNewYears: { entitlements.snapshot?.perks.retrospectiva == true },
            prepareReadingTimeZone: prepareReadingTimeZone, onPerkRejected: { perk in entitlements.reject(perk); await entitlements.refresh(force: true) }
        )
        _readingInsights = State(initialValue: insights)
        let importSearch = BookSearchService(client: authService.apiClient)
        _libraryImport = State(initialValue: LibraryImportStore(
            service: LibraryImportService(client: authService.apiClient), session: scope,
            accountID: { [weak authService] in authService?.currentUser?.id },
            search: { query in try await importSearch.search(query: query, page: 1).items },
            onLibraryChanged: {
                let acceptedScope = scope()
                let refreshed = await initialStore.reload()
                guard acceptedScope != nil, scope() == acceptedScope else { return false }
                await readingGoalStore.refresh()
                if insights.stats != nil { await insights.refreshStats() }
                if insights.retrospectiva != nil { await insights.openRetrospectiva() }
                return refreshed
            }, onPerkRejected: { entitlements.reject(.libraryImport); await entitlements.refresh(force: true) }
        ))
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

    var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var canPresentChangelog: Bool {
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

}
