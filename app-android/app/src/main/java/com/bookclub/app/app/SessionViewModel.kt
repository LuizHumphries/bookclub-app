package com.bookclub.app.app

import android.content.Intent
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bookclub.app.AppSettings
import com.bookclub.app.app.links.*
import com.bookclub.app.core.auth.*
import com.bookclub.app.core.copy.*
import com.bookclub.app.core.entitlements.models.EntitlementPerk
import com.bookclub.app.core.entitlements.services.EntitlementFetching
import com.bookclub.app.core.entitlements.store.EntitlementStore
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.affectsBadges
import com.bookclub.app.core.network.affectsStreak
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.settings.*
import com.bookclub.app.feature.account.*
import com.bookclub.app.feature.age.*
import com.bookclub.app.feature.age.state.*
import com.bookclub.app.feature.badges.services.BadgeService
import com.bookclub.app.feature.badges.state.BadgesStore
import com.bookclub.app.feature.clubs.services.ClubService
import com.bookclub.app.feature.communitynotes.models.BookCommunityServices
import com.bookclub.app.feature.library.store.*
import com.bookclub.app.feature.library.models.LibraryFilter
import com.bookclub.app.feature.libraryimport.services.LibraryImportServing
import com.bookclub.app.feature.libraryimport.store.LibraryImportStore
import com.bookclub.app.feature.push.models.*
import com.bookclub.app.feature.push.services.*
import com.bookclub.app.feature.push.state.PushSettingsModel
import com.bookclub.app.feature.readinggoal.services.ReadingGoalFetching
import com.bookclub.app.feature.readinggoal.store.ReadingGoalStore
import com.bookclub.app.feature.readinginsights.services.ReadingInsightsFetching
import com.bookclub.app.feature.readinginsights.store.ReadingInsightsStore
import com.bookclub.app.feature.search.services.BookSearchService
import com.bookclub.app.feature.search.store.SearchViewModel
import com.bookclub.app.feature.streak.store.StreakStore
import com.bookclub.app.feature.streak.services.StreakService
import com.bookclub.app.feature.userbook.services.UserBookService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class SessionViewModel(
    private val repository: AuthRepository,
    private val productRepository: ProductRepository,
    private val readingGoalService: ReadingGoalFetching,
    private val entitlementService: EntitlementFetching,
    private val readingInsightsService: ReadingInsightsFetching,
    private val libraryImportService: LibraryImportServing,
    private val copy: ProductCopy,
    private val preferences: AppPreferences,
    private val appIconManager: AppIconManager,
    private val mutationIntents: MutationIntentStore = MutationIntentStore(),
    private val pushTokenSynchronizer: PushInstallationSynchronizer? = null,
    ageSignalProvider: AgeSignalProviding = NoAgeSignalProvider,
    notificationRuntime: NotificationPermissionRuntime,
) : ViewModel() {
    internal val taskScope: kotlinx.coroutines.CoroutineScope get() = viewModelScope
    internal val routeStates = NativeRouteStateRegistry()
    internal val appSettings = AppSettings(preferences, appIconManager)
    private val mutableState = MutableStateFlow(
        BookclubUiState(
            language = appSettings.language,
            appearance = appSettings.theme,
            appIcon = appIconManager.current(),
        )
    )

    private val store = SessionStore(mutableState, viewModelScope, productRepository, preferences)

    internal val clubService = ClubService(repository.apiClient)
    internal val userBookService = UserBookService(repository.apiClient)
    internal val libraryStore = LibraryStore(service = userBookService, clubService = clubService,
        pendingMutationJournal = mutationIntents.pendingMutationJournal,
        pendingMutationAccountScope = mutationIntents.pendingMutationAccountScope, scope = viewModelScope)
    internal val bookSearchService = BookSearchService(repository.apiClient)
    internal val searchModel = SearchViewModel(bookSearchService, libraryStore,
        mutationIntents.pendingMutationJournal, pendingMutationAccountScope = mutationIntents.pendingMutationAccountScope,
        scope = viewModelScope, productCopy = copy)
    internal val invitationCoordinator = com.bookclub.app.app.links.AppLinkCoordinator()
    internal val bookCommunityServices = BookCommunityServices(bookSearchService, clubService.contractService)
    internal val shellNavigation = com.bookclub.app.app.navigation.AppShellNavigationState()
    private val badges = BadgesStore(
        service = BadgeService(repository.apiClient),
        pendingMutationJournal = mutationIntents.pendingMutationJournal,
        pendingMutationAccountScope = mutationIntents.pendingMutationAccountScope,
        scope = viewModelScope,
    )
    internal val badgesStore: BadgesStore get() = badges
    val state: StateFlow<BookclubUiState> = mutableState.asStateFlow()
    internal val streakStore = StreakStore(StreakService(repository.apiClient),
        prepareReadingTimeZone = { prepareFeatureReadingTimeZone() }, scope = viewModelScope)
    private val streak get() = streakStore
    private val readingGoal = ReadingGoalStore(readingGoalService, today = { streak.today }, prepareReadingTimeZone = { prepareFeatureReadingTimeZone() })
    internal val readingGoalStore: ReadingGoalStore get() = readingGoal
    private val entitlements = EntitlementStore(entitlementService, ::currentSessionScope, viewModelScope)
    internal val entitlementStore: EntitlementStore get() = entitlements
    private val readingInsights = ReadingInsightsStore(
        service = readingInsightsService,
        session = ::currentSessionScope,
        today = { streak.today.localDate() },
        canOpenNewYears = { entitlements.snapshot?.perks?.retrospectiva == true },
        prepareReadingTimeZone = { prepareFeatureReadingTimeZone() },
        onPerkRejected = { perk ->
            entitlements.reject(perk)
            entitlements.refresh(force = true)
        },
    )
    internal val readingInsightsStore: ReadingInsightsStore get() = readingInsights
    private val libraryImport = LibraryImportStore(
        service = libraryImportService,
        session = ::currentSessionScope,
        accountID = ::currentAccountID,
        preferences = preferences,
        scope = viewModelScope,
        search = { query -> bookSearchService.search(query, page = 1, limit = 20).items },
        onLibraryChanged = ::refreshLibraryAfterImport,
        onPerkRejected = {
            entitlements.reject(EntitlementPerk.LibraryImport)
            entitlements.refresh(force = true)
        },
    )
    internal val libraryImportStore: LibraryImportStore get() = libraryImport
    internal val authService: AuthService = AuthService(repository,
        session = { (mutableState.value.session as? SessionState.Authenticated)?.let { AuthSessionSnapshot(it.user, store.sessionGeneration) } },
        onUserUpdated = { authSession.installAuthenticatedUser(it) },
        onSignedOut = { authSession.applyAuthResult(AuthResult.SignedOut) },
        onAccountDeleted = { libraryImport.removeRecoveryID(it) })
    internal val accountTabViewModel: AccountTabViewModel = AccountTabViewModel(authService, copy = copy, scope = viewModelScope)
    internal val pushSettingsModel: PushSettingsModel = PushSettingsModel(authService, pushTokenSynchronizer,
        EngagementSettingsService(authService.apiClient), store.readingTimeZoneSynchronizer,
        notificationRuntime, copy, viewModelScope)
    private val age: AgeController = AgeController(
        store,
        repository,
        AgeSignalCoordinator(ageSignalProvider),
        object : AgeHost {
            override fun installAuthenticatedUser(user: AuthUser): Unit = authSession.installAuthenticatedUser(user)
            override fun loadEngagementSettings(force: Boolean) = this@SessionViewModel.loadEngagementSettings(force)
        },
    )
    private val accountHost = object : AccountHost {
        override fun applyAuthResult(result: AuthResult, signedOutRoute: AppRoute, signedOutForm: AuthFormState): Unit =
            authSession.applyAuthResult(result, signedOutRoute, signedOutForm)

        override fun installAuthenticatedUser(user: AuthUser): Unit =
            authSession.installAuthenticatedUser(user)

    }
    private val account: AccountControllers = AccountControllers(store, repository, copy, accountHost)
    private val navigation = NavigationController(store, copy, badges, shellNavigation,
        onRouteOpened = { route ->
            when (route) {
                is AppRoute.Badges -> loadBadges()
                AppRoute.ReadingGoal -> loadReadingGoal(true)
                else -> Unit
            }
        }, onLeavingAuth = {
            account.authScreenGeneration++
            account.passwordResetRequestInFlight.also { account.passwordResetRequestInFlight = false }
        })
    private val appLinkState = AppLinkState()
    private val appLinks = NativeAppLinkAdapter(store, invitationCoordinator, appLinkState, shellNavigation, object : AppLinkHost {
        override fun confirmEmail(token: String) = this@SessionViewModel.confirmEmail(token)
        override fun openPasswordReset(token: String) = this@SessionViewModel.openPasswordReset(token)
        override fun backToLanding() = this@SessionViewModel.backToLanding()
        override fun openDetail(route: AppRoute) = this@SessionViewModel.openDetail(route)
        override fun selectTab(tab: AppTab) = this@SessionViewModel.selectTab(tab)
    })
    private val authSessionHost = object : AuthSessionHost {
        override fun loadProduct(force: Boolean) = this@SessionViewModel.loadProduct(force)
        override fun loadBadges(force: Boolean) = this@SessionViewModel.loadBadges(force)
        override fun loadStreak() = this@SessionViewModel.loadStreak()
        override fun loadReadingGoal(force: Boolean) = this@SessionViewModel.loadReadingGoal(force)
        override fun loadEntitlements(force: Boolean) = this@SessionViewModel.loadEntitlements(force)
        override fun loadUnlockedRetrospectivaYears() = this@SessionViewModel.loadUnlockedRetrospectivaYears()
        override fun clearPerkStores() = this@SessionViewModel.clearPerkStores()
        override fun loadEngagementSettings(force: Boolean) = this@SessionViewModel.loadEngagementSettings(force)
        override fun loadAge() = age.loadAge()
        override fun synchronizePush(permissionGranted: Boolean) = this@SessionViewModel.synchronizePush(permissionGranted)
        override fun pushSessionBinding(accountID: String, generation: Long) = this@SessionViewModel.pushSessionBinding(accountID, generation)
        override fun isCurrentPushSession(accountID: String, generation: Long) = this@SessionViewModel.isCurrentPushSession(accountID, generation)
        override fun setSubmitting(value: Boolean) = this@SessionViewModel.setSubmitting(value)
        override fun clearPendingCompletionCorrections() = libraryStore.clearPendingCompletionCorrections()
        override fun invalidateSessionScopedCaches() = clearSessionOwners()
        override fun openInvitation(token: String) = this@SessionViewModel.openInvitation(token)
        override fun openPush(destination: PushDestination) = this@SessionViewModel.openPush(destination)
    }
    private val authSession = AuthSessionLifecycle(store, repository, copy, mutationIntents,
        pushTokenSynchronizer, account.authMessages, appLinkState, invitationCoordinator, authSessionHost)
    private val sessionGeneration get() = store.sessionGeneration

    init {
        viewModelScope.launch {
            mutableState.map { Triple(it.session, store.sessionGeneration, repository.sessionIsMemoryOnly) }
                .distinctUntilChanged().collect { (session, _, _) ->
                    authService.sessionDidChange()
                    val accountID = (session as? SessionState.Authenticated)?.user?.id
                    libraryStore.bindPendingMutationAccount(accountID)
                    searchModel.bindPendingMutationAccount(accountID)
                    badges.bindPendingMutationAccount(accountID)
                }
        }
        viewModelScope.launch {
            snapshotFlow { Triple(appSettings.language, appSettings.theme, appSettings.icon) }.collect { preferences ->
                mutableState.update { it.copy(language = preferences.first, appearance = preferences.second, appIcon = preferences.third) }
            }
        }
        viewModelScope.launch {
            snapshotFlow { Triple(shellNavigation.selectedTab, shellNavigation.path, shellNavigation.libraryFilter.value) }
                .collect { (tab, path, _) -> mutableState.update { it.copy(selectedTab = tab,
                    detailRoute = path.lastOrNull(), detailBackStack = path.dropLast(1)) } }
        }
        viewModelScope.launch { libraryStore.state.collect { shellNavigation.reconcilePublishedClubs(it.clubs) } }
        authSession.restoreSession()
    }

    private fun clearSessionOwners() {
        routeStates.clear()
        shellNavigation.selectTab(AppTab.Home)
        libraryStore.bindPendingMutationAccount(null)
        clubService.clearForSessionLoss()
        searchModel.resetForSignOut()
        badges.clearForSessionLoss()
        accountTabViewModel.clearForSessionLoss()
        pushSettingsModel.clearForSessionLoss()
        account.resendCooldownJob?.cancel()
        account.resendCooldownJob = null
        streak.clearForSessionLoss()
        readingGoal.clearForSessionLoss()
        clearPerkStores()
    }

    override fun onCleared() {
        routeStates.clear()
        clubService.clearForSessionLoss()
        super.onCleared()
    }

    fun navigate(route: AppRoute) = navigation.navigate(route)
    fun openDetail(route: AppRoute) = navigation.openDetail(route)
    fun closeDetail() = navigation.closeDetail()
    fun selectTab(tab: AppTab) {
        shellNavigation.selectTab(tab)
        if (tab == AppTab.Home) { refreshStreakIfIdle(); loadReadingGoal() }
    }
    fun loadProduct(force: Boolean = false) {
        if (currentAccountID() == null) return
        libraryStore.bindPendingMutationAccount(currentAccountID())
        searchModel.bindPendingMutationAccount(currentAccountID())
        viewModelScope.launch { if (force) libraryStore.reload() else libraryStore.loadIfNeeded() }
    }
    fun loadBadges(force: Boolean = false) {
        val accountID = currentAccountID() ?: return
        badges.bindPendingMutationAccount(accountID)
        viewModelScope.launch { if (force) badges.refresh() else badges.loadIfNeeded() }
    }
    fun dismissBadgeAward() = badges.dismissAwardPresentation()
    fun dismissBadgeAward(ids: List<String>?) = badges.dismissAwardPresentation(ids)
    fun advanceBadgeAward() = badges.advanceAwardQueue()
    fun badgeAwardDidAppear(id: String) = badges.awardDidAppear(id)

    fun onAuthenticatedMutationSucceeded(operation: OperationId) {
        if (currentAccountID() == null) return
        if (operation.pathTemplate.startsWith("/v1/clubs") || operation == OperationId.ACCEPT_CLUB_INVITATION) loadEntitlements(force = true)
        if (operation.affectsBadges) { loadBadges(force = true); refreshReadingGoal() }
        if (operation.affectsStreak) loadStreak()
    }
    private suspend fun refreshLibraryAfterImport(): Boolean {
        val scopeID = currentSessionScope() ?: return false
        val refreshed = libraryStore.reload()
        if (currentSessionScope() != scopeID) return false
        readingGoal.refresh()
        if (readingInsights.uiState.stats != null) readingInsights.refreshStats()
        if (readingInsights.uiState.retrospectiva != null) readingInsights.openRetrospectiva()
        return refreshed && currentSessionScope() == scopeID
    }
    fun dismissMutationReconciliation() = libraryStore.markMutationReconciliationComplete()
    fun reconcileExpiredMutation() {
        val expected = currentSessionScope() ?: return
        viewModelScope.launch {
            if (libraryStore.reconcileExpiredMutations() && currentSessionScope() == expected) {
                searchModel.clearPendingMutationMemoryAfterReconciliation()
            } else if (currentSessionScope() == expected) libraryStore.markMutationReconciliationRequired()
        }
    }

    fun retryEmailVerification() = account.verification.retryEmailVerification()


    fun backToLanding() = account.auth.backToLanding()


    fun updateName(value: String) = account.auth.updateName(value)

    fun updateEmail(value: String) = account.auth.updateEmail(value)

    fun updatePassword(value: String) = account.auth.updatePassword(value)

    fun updateConfirmPassword(value: String) = account.auth.updateConfirmPassword(value)


    fun togglePasswordVisibility() = account.auth.togglePasswordVisibility()


    fun setLanguage(language: ProductLanguage) {
        appSettings.setLanguage(language)
        mutableState.update { it.copy(language = appSettings.language) }
    }


    fun setAppearance(appearance: BookclubAppearance) {
        appSettings.theme = appearance
        mutableState.update { it.copy(appearance = appSettings.theme) }
    }


    fun setAppIcon(icon: BookclubAppIcon) {
        viewModelScope.launch { appSettings.setIcon(icon) }
    }


    fun loadStreak() { viewModelScope.launch { streak.refresh() } }


    fun loadReadingGoal(force: Boolean = false) {
        viewModelScope.launch { if (force) readingGoal.refresh() else readingGoal.loadIfNeeded() }
    }


    fun refreshReadingGoal(forceTimeZoneRefresh: Boolean = false) {
        viewModelScope.launch {
            if (forceTimeZoneRefresh) prepareFeatureReadingTimeZone(forceRefresh = true)
            readingGoal.refresh()
        }
    }


    fun loadEntitlements(force: Boolean = false) {
        viewModelScope.launch { entitlements.refresh(force) }
    }


    fun loadUnlockedRetrospectivaYears() {
        viewModelScope.launch { readingInsights.refreshUnlockedYears() }
    }


    private fun clearPerkStores() {
        entitlements.clearForSessionLoss()
        readingInsights.clearForSessionLoss()
        libraryImport.clearForSessionLoss()
    }


    private fun currentAccountID(): String? =
        (mutableState.value.session as? SessionState.Authenticated)?.user?.id


    private fun currentSessionScope(): String? = currentAccountID()?.let { "$it:$sessionGeneration" }


    private suspend fun prepareFeatureReadingTimeZone(forceRefresh: Boolean = false) {
        val accountID = currentAccountID() ?: throw CancellationException()
        val generation = sessionGeneration
        store.synchronizeReadingTimeZone(accountID, generation, forceRefresh = forceRefresh)
        if (currentAccountID() != accountID || sessionGeneration != generation) throw CancellationException()
    }






    internal fun refreshStreakIfIdle() { viewModelScope.launch { streak.loadIfNeeded() } }


    fun selectBadge(id: String) = badges.select(id)


    fun closeBadgesDetail() {
        badges.clearSelection()
    }


    fun resendEmailVerification() = account.verification.resendEmailVerification()


    fun signIn() = account.auth.signIn()


    fun createAccount() = account.auth.createAccount()


    fun selectSignUpBirthMonth(month: Int?) = account.auth.selectBirthMonth(month)


    fun selectSignUpBirthYear(year: Int?) = account.auth.selectBirthYear(year)


    fun completeBirthStep() = account.auth.completeBirthStep()


    fun loadCurrentTermsPolicy(language: ProductLanguage, force: Boolean = false) =
        account.auth.loadCurrentTermsPolicy(language, force)


    fun setTermsAcceptance(accepted: Boolean) = account.auth.setTermsAcceptance(accepted)


    fun requestPasswordReset() = account.auth.requestPasswordReset()


    fun resetPassword() = account.auth.resetPassword()

    /** Refreshes notification permission and the daily FID registration on foreground. */

    fun onAppResume(notificationPermissionGranted: Boolean) {
        viewModelScope.launch { pushSettingsModel.synchronizeIfPossible() }
        loadEngagementSettings(force = true)
        viewModelScope.launch {
            val entitlementsRefresh = launch { entitlements.refresh(force = true) }
            val yearsRefresh = launch { readingInsights.refreshUnlockedYears() }
            prepareFeatureReadingTimeZone(forceRefresh = true)
            streak.refresh()
            readingGoal.refresh()
            entitlementsRefresh.join()
            yearsRefresh.join()
        }
    }

    /** Refreshes date-based reads immediately when Android reports a device-zone change. */

    fun onDeviceTimeZoneChanged() {
        loadEngagementSettings(force = true)
        viewModelScope.launch {
            val entitlementsRefresh = launch { entitlements.refresh(force = true) }
            val yearsRefresh = launch { readingInsights.refreshUnlockedYears() }
            prepareFeatureReadingTimeZone(forceRefresh = true)
            streak.refresh()
            readingGoal.refresh()
            entitlementsRefresh.join()
            yearsRefresh.join()
        }
    }


    private fun synchronizePush(permissionGranted: Boolean) { viewModelScope.launch { pushSettingsModel.synchronizeIfPossible() } }

    private fun pushSessionBinding(accountID: String, generation: Long) = com.bookclub.app.feature.push.models.PushSessionBinding(accountID, generation) { pushSettingsModel.sessionMatches(accountID, generation) }

    private fun isCurrentPushSession(accountID: String, generation: Long) = pushSettingsModel.sessionMatches(accountID, generation)

    private fun loadEngagementSettings(force: Boolean = false) { viewModelScope.launch { pushSettingsModel.load(itLanguage()) } }

    private fun itLanguage(): ProductLanguage = store.itLanguage()

    suspend fun signOutAccount() {
        authSession.prepareSignOut()
        try { accountTabViewModel.signOut(itLanguage(), pushSettingsModel::disableBeforeSignOut) }
        finally { pushSettingsModel.finishSignOutAttempt() }
    }

    fun signOut() { viewModelScope.launch { signOutAccount() } }


    fun retryAgeLoad() = age.loadAge()


    fun selectBirthMonth(month: Int?) = age.selectBirthMonth(month)


    fun selectBirthYear(year: Int?) = age.selectBirthYear(year)


    fun submitBirthDate() = age.submitBirth()


    fun invalidateSession(requestToken: String) = authSession.invalidateSession(requestToken)


    fun handleIntent(intent: Intent?) = appLinks.handleIntent(intent)


    private fun openInvitation(token: String): Unit = appLinks.openInvitation(token)


    private fun openPush(destination: PushDestination): Unit = appLinks.openPush(destination)


    private fun confirmEmail(token: String) = account.verification.confirmEmail(token)


    private fun openPasswordReset(token: String) = account.auth.openPasswordReset(token)



    private fun setSubmitting(value: Boolean) = account.authForm.setSubmitting(value)

    class Factory(
        private val repository: AuthRepository,
        private val productRepository: ProductRepository,
        private val readingGoalService: ReadingGoalFetching,
        private val entitlementService: EntitlementFetching,
        private val readingInsightsService: ReadingInsightsFetching,
        private val libraryImportService: LibraryImportServing,
        private val copy: ProductCopy,
        private val preferences: AppPreferences,
        private val appIconManager: AppIconManager,
            private val mutationIntents: MutationIntentStore,
        private val pushTokenSynchronizer: PushInstallationSynchronizer? = null,
        private val ageSignalProvider: AgeSignalProviding = NoAgeSignalProvider,
        private val notificationRuntime: NotificationPermissionRuntime,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(SessionViewModel::class.java))
            return SessionViewModel(
                repository,
                productRepository,
                readingGoalService,
                entitlementService,
                readingInsightsService,
                libraryImportService,
                copy,
                preferences,
                appIconManager,
                mutationIntents,
                pushTokenSynchronizer,
                ageSignalProvider,
                notificationRuntime,
            ) as T
        }
    }
}

internal fun popDetail(state: BookclubUiState): BookclubUiState {
    val previous = state.detailBackStack.lastOrNull()
    return state.copy(
        detailRoute = previous,
        detailBackStack = if (previous == null) emptyList() else state.detailBackStack.dropLast(1),
    )
}
