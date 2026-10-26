package com.bookclub.app.app

import com.bookclub.app.feature.userbook.models.APIUserBook
import com.bookclub.app.feature.userbook.models.ReviewSaveResult
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bookclub.app.core.auth.AuthFailure
import com.bookclub.app.core.auth.AuthService
import com.bookclub.app.core.auth.AuthSessionSnapshot
import com.bookclub.app.core.auth.AuthRepository
import com.bookclub.app.core.auth.AuthResult
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.entitlements.models.EntitlementPerk
import com.bookclub.app.core.entitlements.services.EntitlementFetching
import com.bookclub.app.core.entitlements.store.EntitlementStore
import com.bookclub.app.feature.readinginsights.services.ReadingInsightsFetching
import com.bookclub.app.feature.readinginsights.store.ReadingInsightsStore
import com.bookclub.app.feature.libraryimport.services.LibraryImportServing
import com.bookclub.app.feature.libraryimport.store.LibraryImportStore
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.product.ClubBookMutation
import com.bookclub.app.core.product.MembershipMutation
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.product.ProgressHistory
import com.bookclub.app.core.product.ReadingTransition
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.streak.ActivityDayReason
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.core.settings.AppIconManager
import com.bookclub.app.core.settings.AppPreferences
import com.bookclub.app.core.settings.BookclubAppIcon
import com.bookclub.app.core.settings.BookclubAppearance
import com.bookclub.app.core.settings.ProgressHistorySort
import com.bookclub.app.feature.account.AccountControllers
import com.bookclub.app.feature.age.AgeSignalCoordinator
import com.bookclub.app.feature.age.AgeSignalProviding
import com.bookclub.app.feature.age.NoAgeSignalProvider
import com.bookclub.app.feature.age.state.AgeController
import com.bookclub.app.feature.age.state.AgeHost
import com.bookclub.app.feature.account.AccountTabViewModel
import com.bookclub.app.feature.account.AccountHost
import com.bookclub.app.AppSettings
import com.bookclub.app.feature.badges.state.BadgesStore
import com.bookclub.app.feature.badges.services.BadgeService
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import com.bookclub.app.feature.clubs.state.ClubBooksControllers
import com.bookclub.app.feature.clubs.state.ClubBooksHost
import com.bookclub.app.feature.clubs.state.ClubMembersController
import com.bookclub.app.feature.clubs.state.ClubMembersHost
import com.bookclub.app.feature.clubs.state.ClubReadingsController
import com.bookclub.app.feature.clubs.state.ClubReadingsHost
import com.bookclub.app.feature.clubs.state.ClubsControllers
import com.bookclub.app.feature.clubs.state.ClubsHost
import com.bookclub.app.feature.clubs.state.InvitationsController
import com.bookclub.app.feature.clubs.state.InvitationsHost
import com.bookclub.app.feature.communitynotes.CommunityNotesController
import com.bookclub.app.feature.library.LibraryController
import com.bookclub.app.feature.library.LibraryHost
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.feature.push.models.PushDestination
import com.bookclub.app.feature.push.services.PushInstallationSynchronizer
import com.bookclub.app.feature.push.state.PushSettingsModel
import com.bookclub.app.feature.push.services.NotificationPermissionRuntime
import com.bookclub.app.core.settings.EngagementSettingsService
import com.bookclub.app.feature.reactions.state.PageReactionsControllers
import com.bookclub.app.feature.reactions.state.ReactionsController
import com.bookclub.app.feature.search.SearchController
import com.bookclub.app.feature.sharedreading.state.SharedReadingController
import com.bookclub.app.feature.sharedreading.state.SharedReadingHost
import com.bookclub.app.feature.streak.StreakController
import com.bookclub.app.feature.readinggoal.store.ReadingGoalStore
import com.bookclub.app.feature.readinggoal.services.ReadingGoalFetching
import com.bookclub.app.feature.userbook.state.UserBookControllers
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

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
    internal val appSettings = AppSettings(preferences, appIconManager)
    private val mutableState = MutableStateFlow(
        BookclubUiState(
            language = appSettings.language,
            appearance = appSettings.theme,
            appIcon = appIconManager.current(),
        )
    )

    private val store = SessionStore(mutableState, viewModelScope, productRepository, preferences)

    private val helpers: SessionHelpers = SessionMutationWriter(
        store,
        copy,
        mutationIntents,
        pendingCompletionCorrectionBookIds = ::pendingCompletionCorrectionBookIds,
        refreshClubProjectionsAfterLibraryMutation = ::refreshClubProjectionsAfterLibraryMutation,
        requestMutationReconciliation = ::requestMutationReconciliation,
    )
    private val feedHelpers = object : ReactionFeedHelpers {
        override fun loadUserBookReactions(userBookId: String, force: Boolean) =
            reactions.loadUserBookReactions(userBookId, force)

        override fun loadClubBookReactions(clubId: String, clubBookId: String, force: Boolean) =
            reactions.loadClubBookReactions(clubId, clubBookId, force)

        override fun invalidateCachedClubPageReactionFeeds(reactionId: String?) =
            reactions.invalidateCachedClubPageReactionFeeds(reactionId)
    }
    private val badges = BadgesStore(
        service = BadgeService(repository.apiClient),
        pendingMutationJournal = mutationIntents.pendingMutationJournal,
        pendingMutationAccountScope = mutationIntents.pendingMutationAccountScope,
        scope = viewModelScope,
    )
    internal val badgesStore: BadgesStore get() = badges
    val state: StateFlow<BookclubUiState> = combine(mutableState, badges.snapshots) { current, snapshot ->
        current.copy(product = current.product.copy(badges = BadgesUiState(
            items = snapshot.items, families = snapshot.families, state = snapshot.state,
            selectedId = snapshot.selectedID,
            errorMessage = snapshot.error?.let { copy.text("badgesFailedBody", current.language) },
            awardQueue = snapshot.awardQueue, isAwardPresented = snapshot.isAwardPresented,
        )))
    }.stateIn(viewModelScope, SharingStarted.Eagerly, mutableState.value)
    private val streak = StreakController(store, productRepository)
    private val readingGoal = ReadingGoalStore(store, readingGoalService)
    internal val readingGoalStore: ReadingGoalStore get() = readingGoal
    private val entitlements = EntitlementStore(entitlementService, ::currentSessionScope, viewModelScope)
    internal val entitlementStore: EntitlementStore get() = entitlements
    private val readingInsights = ReadingInsightsStore(
        service = readingInsightsService,
        session = ::currentSessionScope,
        today = { mutableState.value.product.streak.today },
        canOpenNewYears = { entitlements.snapshot?.perks?.retrospectiva == true },
        prepareReadingTimeZone = ::prepareFeatureReadingTimeZone,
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
        search = { query -> productRepository.searchBooks(query, page = 1, limit = 20).items },
        onLibraryChanged = ::refreshLibraryAfterImport,
        onPerkRejected = {
            entitlements.reject(EntitlementPerk.LibraryImport)
            entitlements.refresh(force = true)
        },
    )
    internal val libraryImportStore: LibraryImportStore get() = libraryImport
    private val communityNotes = CommunityNotesController(store, productRepository)
    internal val authService: AuthService = AuthService(repository,
        session = { (mutableState.value.session as? SessionState.Authenticated)?.let { AuthSessionSnapshot(it.user, store.sessionGeneration) } },
        onUserUpdated = { authSession.installAuthenticatedUser(it) },
        onSignedOut = { authSession.applyAuthResult(AuthResult.SignedOut) },
        onAccountDeleted = { libraryImport.removeRecoveryID(it) })
    internal val accountTabViewModel: AccountTabViewModel = AccountTabViewModel(authService, copy = copy, scope = viewModelScope)
    internal val pushSettingsModel: PushSettingsModel = PushSettingsModel(authService, pushTokenSynchronizer,
        EngagementSettingsService(authService.apiClient), store.readingTimeZoneSynchronizer,
        notificationRuntime, copy, viewModelScope)
    private val search = SearchController(
        store,
        productRepository,
        copy,
        mutationIntents,
        mutationIdOrNull = ::mutationIdOrNull,
        insertUserBook = ::insertUserBook,
        refreshClubProjectionsAfterLibraryMutation = ::refreshClubProjectionsAfterLibraryMutation,
        openDetail = ::openDetail,
        showSheet = ::showSheet,
    )
    private val reactions = ReactionsController(store, productRepository, helpers)
    private val pageReactions = PageReactionsControllers(store, productRepository, copy, mutationIntents, helpers, feedHelpers)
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
    private val libraryHost = object : LibraryHost {
        override fun onAuthenticatedMutationSucceeded(operation: OperationId): Unit =
            this@SessionViewModel.onAuthenticatedMutationSucceeded(operation)

        override fun loadStreak(month: java.time.LocalDate?): Unit =
            this@SessionViewModel.loadStreak(month)

        override fun closeAllSheets() =
            this@SessionViewModel.closeAllSheets()

        override fun loadSharedClubBook(clubId: String, clubBookId: String, force: Boolean): Unit =
            this@SessionViewModel.loadSharedClubBook(clubId, clubBookId, force)

        override fun refreshClubProjectionsAfterLibraryMutation(userBookId: String): Unit =
            this@SessionViewModel.refreshClubProjectionsAfterLibraryMutation(userBookId)
    }
    private val library = LibraryController(store, productRepository, copy, mutationIntents, helpers, libraryHost)
    private val userBookControllers = UserBookControllers(store, productRepository, copy, mutationIntents, helpers, libraryHost)
    private val clubsHost = object : ClubsHost {
        override fun openDetail(route: AppRoute) =
            this@SessionViewModel.openDetail(route)

        override fun closeAllSheets() =
            this@SessionViewModel.closeAllSheets()

        override fun loadProduct(force: Boolean) =
            this@SessionViewModel.loadProduct(force)

        override fun loadSharedReadingRounds(clubId: String, force: Boolean): Unit =
            this@SessionViewModel.loadSharedReadingRounds(clubId, force)

        override fun refreshClubAfterAcceptedMutation(clubId: String) =
            this@SessionViewModel.refreshClubAfterAcceptedMutation(clubId)

        override var settingsReturnClubId: String?
            get() = this@SessionViewModel.settingsReturnClubId
            set(value) { this@SessionViewModel.settingsReturnClubId = value }

        override val invitationLoadGenerations: MutableMap<String, Long>
            get() = this@SessionViewModel.invitationLoadGenerations

        override var productHasLoaded: Boolean
            get() = this@SessionViewModel.productHasLoaded
            set(value) { this@SessionViewModel.productHasLoaded = value }

        override var productLoadGeneration: Long
            get() = this@SessionViewModel.productLoadGeneration
            set(value) { this@SessionViewModel.productLoadGeneration = value }
    }
    private val clubs = ClubsControllers(store, productRepository, copy, mutationIntents, helpers, clubsHost)
    private val sharedReadingHost = object : SharedReadingHost {
        override fun loadProduct(force: Boolean) =
            this@SessionViewModel.loadProduct(force)

        override fun markClubBookPastRead(clubId: String, clubBookId: String, pastReadAt: String?) =
            this@SessionViewModel.markClubBookPastRead(clubId, clubBookId, pastReadAt)

        override fun updateClubsState(transform: (ClubsUiState) -> ClubsUiState) =
            this@SessionViewModel.updateClubsState(transform)
    }
    private val sharedReading = SharedReadingController(store, productRepository, copy, mutationIntents, helpers, sharedReadingHost)
    private val invitationsHost = object : InvitationsHost {
        override fun showSheet(sheet: ProductSheet) =
            this@SessionViewModel.showSheet(sheet)

        override fun closeAllSheets() =
            this@SessionViewModel.closeAllSheets()

        override fun loadProduct(force: Boolean) =
            this@SessionViewModel.loadProduct(force)

        override fun updateClubsState(transform: (ClubsUiState) -> ClubsUiState): Unit =
            this@SessionViewModel.updateClubsState(transform)

        override fun upsertClub(clubs: List<Club>, club: Club, front: Boolean): List<Club> =
            this@SessionViewModel.upsertClub(clubs, club, front)

        override var pendingInvitationToken: String?
            get() = this@SessionViewModel.pendingInvitationToken
            set(value) { this@SessionViewModel.pendingInvitationToken = value }

        override fun loadClub(clubId: String, force: Boolean) =
            this@SessionViewModel.loadClub(clubId, force)

        override fun setClubMutation(active: Boolean) =
            this@SessionViewModel.setClubMutation(active)

        override fun setClubFailure(error: Throwable?, fallbackKey: String) =
            this@SessionViewModel.setClubFailure(error, fallbackKey)

        override val clubRemovalGenerations: MutableMap<String, Long>
            get() = this@SessionViewModel.clubRemovalGenerations

        override val invitationAuthenticationHandoffs: MutableSet<String>
            get() = this@SessionViewModel.invitationAuthenticationHandoffs
    }
    private val invitations = InvitationsController(store, productRepository, copy, mutationIntents, helpers, invitationsHost)
    private val clubReadingsHost = object : ClubReadingsHost {
        override fun closeAllSheets() =
            this@SessionViewModel.closeAllSheets()

        override fun loadProduct(force: Boolean) =
            this@SessionViewModel.loadProduct(force)

        override fun loadClub(clubId: String, force: Boolean): Unit =
            this@SessionViewModel.loadClub(clubId, force)

        override fun updateClubsState(transform: (ClubsUiState) -> ClubsUiState): Unit =
            this@SessionViewModel.updateClubsState(transform)

        override fun setClubMutation(active: Boolean): Unit =
            this@SessionViewModel.setClubMutation(active)

        override fun setClubFailure(error: Throwable?, fallbackKey: String): Unit =
            this@SessionViewModel.setClubFailure(error, fallbackKey)

        override fun loadSharedReadingRounds(clubId: String, force: Boolean): Unit =
            this@SessionViewModel.loadSharedReadingRounds(clubId, force)

        override fun refreshClubProjectionsAfterLibraryMutation(userBookId: String): Unit =
            this@SessionViewModel.refreshClubProjectionsAfterLibraryMutation(userBookId)

        override fun insertUserBook(userBook: APIUserBook): Unit =
            this@SessionViewModel.insertUserBook(userBook)

        override var productHasLoaded: Boolean
            get() = this@SessionViewModel.productHasLoaded
            set(value) { this@SessionViewModel.productHasLoaded = value }
    }
    private val clubReadings = ClubReadingsController(store, productRepository, copy, mutationIntents, helpers, clubReadingsHost)
    private val clubMembersHost = object : ClubMembersHost {
        override fun closeAllSheets() =
            this@SessionViewModel.closeAllSheets()

        override fun updateClubsState(transform: (ClubsUiState) -> ClubsUiState): Unit =
            this@SessionViewModel.updateClubsState(transform)

        override fun setClubMutation(active: Boolean): Unit =
            this@SessionViewModel.setClubMutation(active)

        override fun setClubFailure(error: Throwable?, fallbackKey: String): Unit =
            this@SessionViewModel.setClubFailure(error, fallbackKey)

        override fun installClubProjection(club: Club): Unit =
            this@SessionViewModel.installClubProjection(club)

        override fun publishMembershipChange(clubId: String, membershipId: String, updated: ClubMembership?): Unit =
            this@SessionViewModel.publishMembershipChange(clubId, membershipId, updated)

        override fun refreshClubAfterAcceptedMutation(clubId: String): Unit =
            this@SessionViewModel.refreshClubAfterAcceptedMutation(clubId)

        override fun replaceMembership(clubId: String, membership: ClubMembership): Unit =
            this@SessionViewModel.replaceMembership(clubId, membership)
    }
    private val clubMembers = ClubMembersController(store, productRepository, copy, mutationIntents, helpers, clubMembersHost)
    private val clubBooksHost = object : ClubBooksHost {
        override fun closeAllSheets() =
            this@SessionViewModel.closeAllSheets()

        override fun loadProduct(force: Boolean) =
            this@SessionViewModel.loadProduct(force)

        override fun loadClub(clubId: String, force: Boolean): Unit =
            this@SessionViewModel.loadClub(clubId, force)

        override fun refreshClubAfterAcceptedMutation(clubId: String): Unit =
            this@SessionViewModel.refreshClubAfterAcceptedMutation(clubId)

        override fun updateClubsState(transform: (ClubsUiState) -> ClubsUiState): Unit =
            this@SessionViewModel.updateClubsState(transform)

        override fun setClubMutation(active: Boolean): Unit =
            this@SessionViewModel.setClubMutation(active)

        override fun setClubFailure(error: Throwable?, fallbackKey: String): Unit =
            this@SessionViewModel.setClubFailure(error, fallbackKey)

        override fun loadBadges(force: Boolean): Unit =
            this@SessionViewModel.loadBadges(force)

        override fun loadPastReadReviews(clubId: String, force: Boolean): Unit =
            this@SessionViewModel.loadPastReadReviews(clubId, force)

        override fun replaceClubBook(clubId: String, clubBook: ClubBook, availableBookDelta: Int): Unit =
            this@SessionViewModel.replaceClubBook(clubId, clubBook, availableBookDelta)
    }
    private val clubBooks = ClubBooksControllers(store, productRepository, copy, mutationIntents, helpers, clubBooksHost)
    private val navigationHost = object : NavigationHost {
        override fun loadBadges(force: Boolean): Unit =
            this@SessionViewModel.loadBadges(force)

        override fun loadReadingGoal(force: Boolean): Unit =
            this@SessionViewModel.loadReadingGoal(force)

        override fun abandonBookPickerMutation() =
            this@SessionViewModel.abandonBookPickerMutation()

        override fun loadClub(clubId: String, force: Boolean): Unit =
            this@SessionViewModel.loadClub(clubId, force)

        override fun loadSharedReadingRounds(clubId: String, force: Boolean): Unit =
            this@SessionViewModel.loadSharedReadingRounds(clubId, force)

        override fun presentQueuedInvitationIfPossible() =
            this@SessionViewModel.presentQueuedInvitationIfPossible()

        override fun updateClubsState(transform: (ClubsUiState) -> ClubsUiState): Unit =
            this@SessionViewModel.updateClubsState(transform)

        override var authorSearchGeneration: Long
            get() = this@SessionViewModel.authorSearchGeneration
            set(value) { this@SessionViewModel.authorSearchGeneration = value }

        override fun hydrateUserBook(userBookId: String, allowWhenNotVisible: Boolean): Unit =
            this@SessionViewModel.hydrateUserBook(userBookId, allowWhenNotVisible)

        override fun loadClubBookReactions(clubId: String, clubBookId: String, force: Boolean): Unit =
            this@SessionViewModel.loadClubBookReactions(clubId, clubBookId, force)

        override fun loadUserBookReactions(userBookId: String, force: Boolean): Unit =
            this@SessionViewModel.loadUserBookReactions(userBookId, force)

        override fun loadInvitations(clubId: String): Unit =
            this@SessionViewModel.loadInvitations(clubId)

        override fun loadSharedClubBook(clubId: String, clubBookId: String, force: Boolean): Unit =
            this@SessionViewModel.loadSharedClubBook(clubId, clubBookId, force)

        override var authScreenGeneration: Int
            get() = this@SessionViewModel.authScreenGeneration
            set(value) { this@SessionViewModel.authScreenGeneration = value }

        override var passwordResetRequestInFlight: Boolean
            get() = this@SessionViewModel.passwordResetRequestInFlight
            set(value) { this@SessionViewModel.passwordResetRequestInFlight = value }

        override val authorSearchJob: Job?
            get() = this@SessionViewModel.authorSearchJob

        override var clubBookSearchJob: Job?
            get() = this@SessionViewModel.clubBookSearchJob
            set(value) { this@SessionViewModel.clubBookSearchJob = value }

        override var clubBookSearchGeneration: Long
            get() = this@SessionViewModel.clubBookSearchGeneration
            set(value) { this@SessionViewModel.clubBookSearchGeneration = value }

        override val clubBookSearchGate: ClubBookSearchRequestGate
            get() = this@SessionViewModel.clubBookSearchGate

        override val invitationAuthenticationHandoffs: MutableSet<String>
            get() = this@SessionViewModel.invitationAuthenticationHandoffs
    }
    private val navigation = NavigationController(store, productRepository, copy, mutationIntents, badges, navigationHost)
    private val safetyReport = SafetyReportController(store, productRepository, copy, navigationHost)
    private val appLinkHost = object : AppLinkHost {
        override fun confirmEmail(token: String) = this@SessionViewModel.confirmEmail(token)

        override fun openPasswordReset(token: String) = this@SessionViewModel.openPasswordReset(token)

        override fun backToLanding() = this@SessionViewModel.backToLanding()

        override fun openDetail(route: AppRoute) = this@SessionViewModel.openDetail(route)

        override fun discardSettingsReturn() = this@SessionViewModel.discardSettingsReturn()
    }
    private val appLinkState = AppLinkState()
    private val appLinks = AppLinkCoordinator(store, mutationIntents, appLinkState, appLinkHost)
    private val productSyncHost = object : ProductSyncHost {
        override fun isMissingClubSnapshot(error: Throwable): Boolean =
            this@SessionViewModel.isMissingClubSnapshot(error)

        override fun loadBadges(force: Boolean): Unit =
            this@SessionViewModel.loadBadges(force)

        override fun loadPastReadReviews(clubId: String, force: Boolean): Unit =
            this@SessionViewModel.loadPastReadReviews(clubId, force)

        override fun joinLibrary(userBooks: List<APIUserBook>, records: List<ReadingRecord>): List<LibraryBook> =
            this@SessionViewModel.joinLibrary(userBooks, records)

        override fun pendingCompletionCorrectionBookIds(): Set<String> =
            this@SessionViewModel.pendingCompletionCorrectionBookIds()

        override fun preserveHydratedNotes(fresh: List<LibraryBook>, previous: List<LibraryBook>): List<LibraryBook> =
            this@SessionViewModel.preserveHydratedNotes(fresh, previous)

        override val clubRemovalGenerations: MutableMap<String, Long> get() = this@SessionViewModel.clubRemovalGenerations

        override fun hydrateUserBook(userBookId: String, allowWhenNotVisible: Boolean): Unit =
            this@SessionViewModel.hydrateUserBook(userBookId, allowWhenNotVisible)

        override fun loadStreak(month: java.time.LocalDate?): Unit =
            this@SessionViewModel.loadStreak(month)

        override fun refreshReadingGoal() = this@SessionViewModel.refreshReadingGoal()

        override fun refreshEntitlementsAfterAcceptedMutation() = entitlements.refreshAfterMutation()

        override fun markAbsentCorrectionDeletions(): Unit =
            this@SessionViewModel.markAbsentCorrectionDeletions()

        override fun removeClubLocally(clubId: String): Unit =
            this@SessionViewModel.removeClubLocally(clubId)

        override val streakMonthCache: StreakMonthCache
            get() = this@SessionViewModel.streakMonthCache
    }
    private val productSync = ProductSyncController(store, productRepository, copy, mutationIntents, productSyncHost)
    private val signOutReset = SessionSignOutReset(
        account,
        badges,
        productSync,
        search,
        streak,
        readingGoal,
        entitlements,
        readingInsights,
        libraryImport,
        reactions,
        clubs,
        clubBooks,
        invitations,
        sharedReading,
        userBookControllers,
    )
    private val authSessionHost = object : AuthSessionHost {
        override val productHasLoaded: Boolean
            get() = this@SessionViewModel.productHasLoaded

        override fun loadProduct(force: Boolean) = this@SessionViewModel.loadProduct(force)

        override fun loadBadges(force: Boolean) = this@SessionViewModel.loadBadges(force)

        override fun loadStreak(month: java.time.LocalDate?) = this@SessionViewModel.loadStreak(month)

        override fun loadReadingGoal(force: Boolean) = this@SessionViewModel.loadReadingGoal(force)

        override fun loadEntitlements(force: Boolean) = this@SessionViewModel.loadEntitlements(force)

        override fun loadUnlockedRetrospectivaYears() = this@SessionViewModel.loadUnlockedRetrospectivaYears()

        override fun clearPerkStores() = this@SessionViewModel.clearPerkStores()

        override fun loadEngagementSettings(force: Boolean) = this@SessionViewModel.loadEngagementSettings(force)

        override fun loadAge() { age.loadAge() }

        override fun synchronizePush(permissionGranted: Boolean) =
            this@SessionViewModel.synchronizePush(permissionGranted)

        override fun pushSessionBinding(accountID: String, generation: Long) =
            this@SessionViewModel.pushSessionBinding(accountID, generation)

        override fun isCurrentPushSession(accountID: String, generation: Long) =
            this@SessionViewModel.isCurrentPushSession(accountID, generation)

        override fun setSubmitting(value: Boolean) = this@SessionViewModel.setSubmitting(value)

        override fun clearPendingCompletionCorrections() = this@SessionViewModel.pendingCompletionCorrections.clear()

        override fun invalidateSessionScopedCaches() {
            badges.clearForSessionLoss()
            accountTabViewModel.clearForSessionLoss()
            pushSettingsModel.clearForSessionLoss()
            streakMonthCache.invalidate()
            pastReadReviewLoadGenerations.clear()
            communityNotesGenerations.clear()
        }

        override fun resetFeatureStateForSignOut() = signOutReset.reset()

        override fun openInvitation(token: String) = this@SessionViewModel.openInvitation(token)

        override fun openPush(destination: PushDestination) = this@SessionViewModel.openPush(destination)
    }
    private val authSession = AuthSessionLifecycle(
        store,
        repository,
        copy,
        mutationIntents,
        pushTokenSynchronizer,
        account.authMessages,
        appLinkState,
        authSessionHost,
    )
    private val userBookReactionLoadGenerations get() = reactions.userBookReactionLoadGenerations
    private val clubBookReactionLoadGenerations get() = reactions.clubBookReactionLoadGenerations
    private val userBookReactionJobs get() = reactions.userBookReactionJobs
    private val clubBookReactionJobs get() = reactions.clubBookReactionJobs
    private val searchJob get() = search.searchJob
    private val authorSearchJob: Job? get() = search.authorSearchJob
    private var searchGeneration: Long by search::searchGeneration
    private var authorSearchGeneration: Long by search::authorSearchGeneration
    private val communityNotesGenerations get() = communityNotes.communityNotesGenerations
    private val streakLoadJob get() = streak.streakLoadJob
    private val streakMonthCache get() = streak.streakMonthCache

    private var pendingPush: PushDestination? by appLinkState::pendingPush
    private var pendingInvitationToken: String? by appLinkState::pendingInvitationToken
    private var queuedInvitationToken: String? by appLinkState::queuedInvitationToken
    private var productLoadJob: Job? by productSync::productLoadJob
    private var productHasLoaded: Boolean by productSync::productHasLoaded
    private var productLoadGeneration: Long by productSync::productLoadGeneration
    private var sessionGeneration: Long by store::sessionGeneration
    private var changelogPresentationState: ChangelogPresentationState by store::changelogPresentationState
    private val clubRemovalGenerations: MutableMap<String, Long> get() = clubs.projection.clubRemovalGenerations
    private val clubLoadGenerations get() = clubs.projection.clubLoadGenerations
    private val invitationLoadGenerations get() = invitations.invitationLoadGenerations
    private val sharedReadingLoadGenerations get() = sharedReading.sharedReadingLoadGenerations
    private val pastReadReviewLoadGenerations get() = clubs.loaders.pastReadReviewLoadGenerations
    private val sharedClubBookLoadGenerations get() = clubs.loaders.sharedClubBookLoadGenerations
    private var clubBookSearchJob by clubBooks::clubBookSearchJob
    private var settingsReturnClubId: String? by navigation::settingsReturnClubId
    private val sharedReadingJobs get() = sharedReading.sharedReadingJobs
    private val sharedClubBookJobs get() = clubs.loaders.sharedClubBookJobs
    private var clubBookSearchGeneration by clubBooks::clubBookSearchGeneration
    private var bookPickerMutationGeneration by clubBooks::bookPickerMutationGeneration
    private var bookPickerMutationIntent by clubBooks::bookPickerMutationIntent
    private val pendingCompletionCorrections get() = userBookControllers.corrections.pendingCompletionCorrections
    private val clubBookSearchGate get() = clubBooks.clubBookSearchGate
    private var resendCooldownJob: Job? by account::resendCooldownJob
    private var authScreenGeneration: Int by account::authScreenGeneration
    private var passwordResetRequestInFlight: Boolean by account::passwordResetRequestInFlight
    private val invitationAuthenticationHandoffs: MutableSet<String> get() = appLinkState.invitationAuthenticationHandoffs

    init {
        viewModelScope.launch {
            mutableState.map { Triple(it.session, store.sessionGeneration, repository.sessionIsMemoryOnly) }
                .distinctUntilChanged()
                .collect { authService.sessionDidChange() }
        }
        viewModelScope.launch {
            snapshotFlow { Triple(appSettings.language, appSettings.theme, appSettings.icon) }.collect { preferences ->
                mutableState.update { it.copy(language = preferences.first, appearance = preferences.second, appIcon = preferences.third) }
            }
        }
        mutationIntents.onExpired = { intent ->
            requestMutationReconciliation(intent)
        }
        authSession.restoreSession()
    }

    private fun mutationIdOrNull(intent: MutationIntent): String? = helpers.mutationIdOrNull(intent)

    private fun requestMutationReconciliation(
        intent: MutationIntent,
    ) = productSync.requestMutationReconciliation(intent)

    fun dismissMutationReconciliation() {
        mutableState.update { current ->
            current.copy(product = current.product.copy(mutationReconciliation = null))
        }
    }

    fun reconcileExpiredMutation() = productSync.reconcileExpiredMutation()

    private fun isMissingClubSnapshot(error: Throwable): Boolean {
        val failure = (error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus
        return failure?.status in setOf(403, 404) ||
            failure?.code?.rawValue in setOf("FORBIDDEN", "NOT_FOUND")
    }

    private fun markAbsentCorrectionDeletions() = userBookControllers.corrections.markAbsentCorrectionDeletions()

    fun navigate(route: AppRoute) = navigation.navigate(route)

    fun retryEmailVerification() = account.verification.retryEmailVerification()

    fun backToLanding() = account.auth.backToLanding()

    fun updateName(value: String) = account.auth.updateName(value)
    fun updateEmail(value: String) = account.auth.updateEmail(value)
    fun updatePassword(value: String) = account.auth.updatePassword(value)
    fun updateConfirmPassword(value: String) = account.auth.updateConfirmPassword(value)

    fun togglePasswordVisibility() = account.auth.togglePasswordVisibility()

    fun selectTab(tab: AppTab) {
        discardSettingsReturn()
        mutableState.update { current -> current.selectingTab(tab) }
        if (tab == AppTab.Home) {
            refreshStreakIfIdle()
            readingGoal.loadIfNeeded()
        }
    }

    fun setLanguage(language: ProductLanguage) {
        appSettings.setLanguage(language)
        mutableState.update { it.copy(language = appSettings.language) }
    }

    suspend fun loadProgressHistory(
        recordId: String,
        order: ProgressHistorySort,
        page: Int,
    ): ProgressHistory = userBookControllers.reading.loadProgressHistory(recordId, order, page)

    fun setAppearance(appearance: BookclubAppearance) {
        appSettings.theme = appearance
        mutableState.update { it.copy(appearance = appSettings.theme) }
    }

    fun setAppIcon(icon: BookclubAppIcon) {
        viewModelScope.launch { appSettings.setIcon(icon) }
    }

    fun openDetail(route: AppRoute): Unit = navigation.openDetail(route)

    private fun hydrateUserBook(
        userBookId: String,
        allowWhenNotVisible: Boolean = false,
    ) = userBookControllers.userBook.hydrateUserBook(userBookId, allowWhenNotVisible)

    fun loadUserBookAnnotations(
        userBookId: String,
        force: Boolean = false,
    ) = userBookControllers.userBook.loadUserBookAnnotations(userBookId, force)

    fun loadAnnotationAudienceOptions(
        userBookId: String,
        force: Boolean = false,
    ) = userBookControllers.userBook.loadAnnotationAudienceOptions(userBookId, force)

    fun closeDetail() = navigation.closeDetail()

    fun loadBadges(force: Boolean = false) {
        val accountID = (mutableState.value.session as? SessionState.Authenticated)?.user?.id ?: return
        badges.bindPendingMutationAccount(accountID)
        viewModelScope.launch { if (force) badges.refresh() else badges.loadIfNeeded() }
    }

    fun dismissBadgeAward() = badges.dismissAwardPresentation()

    fun dismissBadgeAward(ids: List<String>?) = badges.dismissAwardPresentation(ids)

    fun advanceBadgeAward() = badges.advanceAwardQueue()

    fun badgeAwardDidAppear(id: String) = badges.awardDidAppear(id)

    fun onAuthenticatedMutationSucceeded(operation: OperationId): Unit = productSync.onAuthenticatedMutationSucceeded(operation)

    fun loadStreak(month: java.time.LocalDate? = null): Unit = streak.loadStreak(month)

    fun loadReadingGoal(force: Boolean = false) {
        if (force) readingGoal.refresh() else readingGoal.loadIfNeeded()
    }

    fun refreshReadingGoal(forceTimeZoneRefresh: Boolean = false) = readingGoal.refresh(forceTimeZoneRefresh)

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

    private suspend fun prepareFeatureReadingTimeZone() {
        val accountID = currentAccountID() ?: throw CancellationException()
        val generation = sessionGeneration
        store.synchronizeReadingTimeZone(accountID, generation)
        if (currentAccountID() != accountID || sessionGeneration != generation) throw CancellationException()
    }

    private suspend fun refreshLibraryAfterImport(): Boolean {
        val scopeID = currentSessionScope() ?: return false
        val refreshed = productSync.reloadLibraryForImport(scopeID, ::currentSessionScope)
        if (currentSessionScope() != scopeID) return false
        readingGoal.refresh()
        if (readingInsights.uiState.stats != null) readingInsights.refreshStats()
        if (readingInsights.uiState.retrospectiva != null) readingInsights.openRetrospectiva()
        return refreshed && currentSessionScope() == scopeID
    }

    fun retryStreak() = streak.retryStreak()

    fun showStreakMonth(offset: Int) = streak.showStreakMonth(offset)

    internal fun refreshStreakIfIdle(forceTimeZoneRefresh: Boolean = false) =
        streak.refreshStreakIfIdle(forceTimeZoneRefresh)

    fun selectBadge(id: String) = badges.select(id)

    fun closeBadgesDetail() {
        badges.clearSelection()
    }

    fun showSheet(sheet: ProductSheet): Unit = navigation.showSheet(sheet)

    private fun discardSettingsReturn() = navigation.discardSettingsReturn()

    fun dismissSheetKeepingSettingsDraft() = navigation.dismissSheetKeepingSettingsDraft()

    fun dismissSheet() = navigation.dismissSheet()

    fun reportSafetyConcern(target: SafetyReportTarget) = safetyReport.reportSafetyConcern(target)

    fun clearSafetyReportError() = safetyReport.clearSafetyReportError()

    fun submitSafetyReport(
        target: SafetyReportTarget,
        presentationId: Long,
        reason: SafetyReportReason,
        explanation: String?,
        mutationId: String,
    ) = safetyReport.submitSafetyReport(target, presentationId, reason, explanation, mutationId)

    fun dismissInvitationSheet(expectedIntentId: Long) {
        if (mutableState.value.product.clubs.invitationIntentId != expectedIntentId) return
        dismissSheet()
    }

    private fun closeAllSheets(): Unit = navigation.closeAllSheets()

    private fun abandonBookPickerMutation() {
        bookPickerMutationGeneration += 1L
        bookPickerMutationIntent?.let(mutationIntents::abandon)
        bookPickerMutationIntent = null
    }

    fun clearToast() {
        mutableState.update { current ->
            current.copy(product = current.product.copy(toast = null))
        }
    }

    fun clearAcceptedClubFeedback() = navigation.clearAcceptedClubFeedback()

    fun dismissFinishCelebration() {
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(finishCelebrationBookId = null)
            )
        }
    }

    fun loadProduct(force: Boolean = false): Unit = productSync.loadProduct(force)

    fun selectLibraryFilter(filter: LibraryFilter) = library.selectLibraryFilter(filter)

    fun setLibraryGrid(showsGrid: Boolean) = library.setLibraryGrid(showsGrid)

    fun resendEmailVerification() = account.verification.resendEmailVerification()

    fun updateBookPage(
        userBookId: String,
        page: Int,
        finish: Boolean,
        readAt: PartialDate? = null,
    ) = userBookControllers.reading.updateBookPage(userBookId, page, finish, readAt)

    fun logStreakDay(
        userBookId: String,
        page: Int,
        readAt: PartialDate?,
        onResult: (Result<ActivityDayReason?>) -> Unit,
    ) = userBookControllers.reading.logStreakDay(userBookId, page, readAt, onResult)

    fun startOrResumeReading(userBookId: String) = userBookControllers.reading.startOrResumeReading(userBookId)

    fun transitionReading(
        userBookId: String,
        transition: ReadingTransition,
    ) = userBookControllers.reading.transitionReading(userBookId, transition)

    fun correctCompletion(userBookId: String) = userBookControllers.reading.correctCompletion(userBookId)

    fun setBookRating(userBookId: String, rating: Double?) = userBookControllers.userBook.setBookRating(userBookId, rating)

    fun setBookPlannedYear(userBookId: String, year: Int?) = userBookControllers.userBook.setBookPlannedYear(userBookId, year)

    suspend fun setPlannedYear(year: Int?, forID: String): LibraryBook? =
        userBookControllers.userBook.setPlannedYear(year, forID)

    fun updateBookNoteAudience(
        userBookId: String,
        annotationId: String,
        audience: UserBookAnnotationAudience,
    ) = userBookControllers.notes.updateBookNoteAudience(userBookId, annotationId, audience)

    fun saveBookReview(
        userBookId: String,
        annotationId: String?,
        text: String,
        sharedWithCommunity: Boolean,
        onResult: (ReviewSaveResult) -> Unit,
    ) = userBookControllers.notes.saveBookReview(userBookId, annotationId, text, sharedWithCommunity, onResult)

    fun deleteBookReview(userBookId: String, annotationId: String) =
        userBookControllers.notes.deleteBookReview(userBookId, annotationId)

    fun clearBookOperationError(userBookId: String) = userBookControllers.userBook.clearBookOperationError(userBookId)

    fun saveBookReaction(
        userBookId: String,
        reaction: ReactionKind,
        page: Int?,
        readingRecordId: String?,
        commentary: String?,
        audience: UserBookAnnotationAudience,
    ) = userBookControllers.reactions.saveBookReaction(userBookId, reaction, page, readingRecordId, commentary, audience)

    fun deleteBookReaction(
        userBookId: String,
        annotationId: String,
    ) = userBookControllers.reactions.deleteBookReaction(userBookId, annotationId)

    fun hideBookReactionFromClub(
        userBookId: String,
        annotationId: String,
        clubId: String,
        clubBookId: String,
    ) = userBookControllers.reactions.hideBookReactionFromClub(userBookId, annotationId, clubId, clubBookId)

    fun removeBook(userBookId: String) = library.removeBook(userBookId)

    fun deleteReading(userBookId: String, recordId: String) = userBookControllers.reading.deleteReading(userBookId, recordId)

    fun updateSearchTerm(value: String) = search.updateSearchTerm(value)

    fun submitSearch() = search.submitSearch()

    fun loadMoreSearch() = search.loadMoreSearch()

    fun openAuthorBooks(author: String) = search.openAuthorBooks(author)

    fun loadMoreAuthorBooks() = search.loadMoreAuthorBooks()

    fun addSearchBook(itemId: String) = search.addSearchBook(itemId)

    fun openSearchDetail(itemId: String) = search.openSearchDetail(itemId)

    fun addClubBookToLibrary(source: String, externalId: String) = library.addClubBookToLibrary(source, externalId)

    fun loadCommunityNotes(bookId: String, kind: String? = null) = communityNotes.loadCommunityNotes(bookId, kind)

    fun resetCommunityNotesSheet(bookId: String, kind: String? = null) = communityNotes.resetCommunityNotesSheet(bookId, kind)

    fun loadCommunityNotesPage(bookId: String, page: Int, kind: String? = null) = communityNotes.loadCommunityNotesPage(bookId, page, kind)

    fun loadClub(clubId: String, force: Boolean = false): Unit = clubs.loaders.loadClub(clubId, force)

    fun loadPastReadReviews(clubId: String, force: Boolean = false): Unit = clubs.loaders.loadPastReadReviews(clubId, force)

    fun loadSharedReadingRounds(
        clubId: String,
        force: Boolean = false,
    ): Unit = sharedReading.loadSharedReadingRounds(clubId, force)

    fun createSharedReadingRound(
        clubId: String,
        clubBookId: String,
        startsAt: String?,
        durationDays: Int?,
    ) = sharedReading.createSharedReadingRound(clubId, clubBookId, startsAt, durationDays)

    fun createSharedReadingPoll(
        clubId: String,
        clubBookIds: List<String>,
    ) = sharedReading.createSharedReadingPoll(clubId, clubBookIds)

    fun castSharedReadingPollVote(
        clubId: String,
        pollId: String,
        clubBookId: String,
    ) = sharedReading.castSharedReadingPollVote(clubId, pollId, clubBookId)

    fun cancelSharedReadingPoll(clubId: String, pollId: String) = sharedReading.cancelSharedReadingPoll(clubId, pollId)

    fun patchSharedReadingRound(
        clubId: String,
        roundId: String,
        startsAt: String,
        durationDays: Int,
    ) = sharedReading.patchSharedReadingRound(clubId, roundId, startsAt, durationDays)

    fun sharedReadingRoundAction(
        clubId: String,
        roundId: String,
        action: String,
        days: Int?,
    ) = sharedReading.sharedReadingRoundAction(clubId, roundId, action, days)

    private fun markClubBookPastRead(
        clubId: String,
        clubBookId: String,
        pastReadAt: String?,
    ) = clubReadings.markClubBookPastRead(clubId, clubBookId, pastReadAt)

    fun selectPendingClubReading(
        clubId: String,
        readingId: String,
        selection: String,
        readingRecordId: String?,
    ) = clubReadings.selectPendingClubReading(clubId, readingId, selection, readingRecordId)

    fun activateClubReading(clubId: String, readingId: String) = clubReadings.activateClubReading(clubId, readingId)

    private fun refreshClubAfterAcceptedMutation(clubId: String): Unit = clubReadings.refreshClubAfterAcceptedMutation(clubId)

    fun updateCreateClubName(value: String) = clubs.drafts.updateCreateClubName(value)
    fun updateCreateClubDescription(value: String) = clubs.drafts.updateCreateClubDescription(value)
    fun setCreateClubAllowsReadingImport(value: Boolean) = clubs.drafts.setCreateClubAllowsReadingImport(value)

    fun setCreateClubReadingRules(
        readingMode: String,
        durationDays: Int,
        lateJoinPolicy: String,
    ) = clubs.drafts.setCreateClubReadingRules(readingMode, durationDays, lateJoinPolicy)

    fun setCreateClubAvatarPreset(value: String?) = clubs.drafts.setCreateClubAvatarPreset(value)

    fun updateClubSettingsDraft(draft: ClubSettingsDraft) = clubs.drafts.updateClubSettingsDraft(draft)

    fun createClub() = clubs.drafts.createClub()

    fun updateInvitationToken(value: String) = invitations.updateInvitationToken(value)

    fun acceptInvitation(tokenOverride: String? = null) = invitations.acceptInvitation(tokenOverride)

    fun issueInvitation(clubId: String) = invitations.issueInvitation(clubId)

    fun loadInvitations(clubId: String) = invitations.loadInvitations(clubId)

    fun revokeInvitation(clubId: String, invitationId: String) = invitations.revokeInvitation(clubId, invitationId)

    fun loadUserBookReactions(userBookId: String, force: Boolean = false) = reactions.loadUserBookReactions(userBookId, force)

    fun loadClubBookReactions(clubId: String, clubBookId: String, force: Boolean = false) = reactions.loadClubBookReactions(clubId, clubBookId, force)


    fun savePageReaction(request: PageReactionCreateRequest) = pageReactions.reactions.savePageReaction(request)

    fun deletePageReaction(request: PageReactionMutationRequest) = pageReactions.reactions.deletePageReaction(request)

    fun hidePageReactionFromClub(request: PageReactionHideRequest) = pageReactions.audience.hidePageReactionFromClub(request)

    fun updatePageReactionAudience(request: PageReactionAudienceUpdateRequest) = pageReactions.audience.updatePageReactionAudience(request)

    fun loadSharedClubBook(
        clubId: String,
        clubBookId: String,
        force: Boolean = false,
    ): Unit = clubs.loaders.loadSharedClubBook(clubId, clubBookId, force)

    fun createClubReading(
        clubId: String,
        clubBookId: String,
        selection: String,
        readingRecordId: String?,
    ) = clubReadings.createClubReading(clubId, clubBookId, selection, readingRecordId)

    fun withdrawClubReading(clubId: String, readingId: String) = clubReadings.withdrawClubReading(clubId, readingId)

    fun changeMembership(
        clubId: String,
        membershipId: String,
        action: MembershipMutation,
    ) = clubMembers.changeMembership(clubId, membershipId, action)

    fun removeMembership(clubId: String, membershipId: String) = clubMembers.removeMembership(clubId, membershipId)

    fun updateClubSettings(
        clubId: String,
        name: String?,
        description: String?,
        avatarPreset: String?,
        allowsReadingImport: Boolean?,
        readingMode: String = "free_choice",
        sharedReadingDurationDays: Int = 30,
        lateJoinPolicy: String = "wait_for_next",
        includeName: Boolean = true,
        includeDescription: Boolean = true,
        includeAvatarPreset: Boolean = false,
    ) = clubs.lifecycle.updateClubSettings(clubId, name, description, avatarPreset, allowsReadingImport, readingMode, sharedReadingDurationDays, lateJoinPolicy, includeName, includeDescription, includeAvatarPreset)

    fun closeOrReopenClub(clubId: String, reopen: Boolean) = clubs.lifecycle.closeOrReopenClub(clubId, reopen)

    fun leaveClub(clubId: String) = clubs.lifecycle.leaveClub(clubId)

    fun deleteClub(clubId: String) = clubs.lifecycle.deleteClub(clubId)

    fun addClubBook(clubId: String, searchBookId: String) = clubBooks.books.addClubBook(clubId, searchBookId)

    fun addPastReadClubBook(clubId: String, searchBookId: String) = clubBooks.pastRead.addPastReadClubBook(clubId, searchBookId)

    fun addPastReadClubBookWithDraft(
        clubId: String,
        searchBookId: String,
        draft: PastReadImportDraft,
    ) = clubBooks.pastRead.addPastReadClubBookWithDraft(clubId, searchBookId, draft)

    fun resolvePastReadReview(
        clubId: String,
        clubBookId: String,
        outcome: String,
    ) = clubBooks.pastRead.resolvePastReadReview(clubId, clubBookId, outcome)

    fun confirmPastReadImport(
        clubId: String,
        readingRecordId: String,
    ) = clubBooks.pastRead.confirmPastReadImport(clubId, readingRecordId)

    fun confirmImportedReadingRecord(readingRecordId: String) = clubBooks.pastRead.confirmImportedReadingRecord(readingRecordId)

    fun updateClubBookSearchTerm(value: String) = clubBooks.books.updateClubBookSearchTerm(value)

    fun submitClubBookSearch() = clubBooks.books.submitClubBookSearch()

    fun mutateClubBook(
        clubId: String,
        clubBookId: String,
        mutation: ClubBookMutation,
    ) = clubBooks.books.mutateClubBook(clubId, clubBookId, mutation)

    fun finishClubBook(clubId: String, clubBookId: String) = clubBooks.books.finishClubBook(clubId, clubBookId)

    fun extendClubBookGrace(clubId: String, clubBookId: String) = clubBooks.books.extendClubBookGrace(clubId, clubBookId)

    fun deleteClubBook(clubId: String, clubBookId: String) = clubBooks.books.deleteClubBook(clubId, clubBookId)

    fun previewOwnershipTransfer(
        clubId: String,
        candidateId: String,
    ) = clubMembers.previewOwnershipTransfer(clubId, candidateId)

    fun transferOwnership(clubId: String, candidateId: String) = clubMembers.transferOwnership(clubId, candidateId)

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
            streak.refreshStreakIfIdleAndAwait(forceTimeZoneRefresh = true)
            readingGoal.refresh(forceTimeZoneRefresh = true)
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
            streak.refreshForTimeZoneChangeAndAwait()
            readingGoal.refresh(forceTimeZoneRefresh = true)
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

    private fun presentQueuedInvitationIfPossible(): Unit = appLinks.presentQueuedInvitationIfPossible()

    private fun openPush(destination: PushDestination): Unit = appLinks.openPush(destination)

    private fun confirmEmail(token: String) = account.verification.confirmEmail(token)

    private fun openPasswordReset(token: String) = account.auth.openPasswordReset(token)


    private fun joinLibrary(
        userBooks: List<APIUserBook>,
        records: List<ReadingRecord>,
    ): List<LibraryBook> = library.joinLibrary(userBooks, records)

    private fun refreshClubProjectionsAfterLibraryMutation(
        userBookId: String,
    ): Unit = clubs.loaders.refreshClubProjectionsAfterLibraryMutation(userBookId)

    private fun pendingCompletionCorrectionBookIds(): Set<String> = userBookControllers.corrections.pendingCompletionCorrectionBookIds()

    private fun preserveHydratedNotes(
        fresh: List<LibraryBook>,
        previous: List<LibraryBook>,
    ): List<LibraryBook> = library.preserveHydratedNotes(fresh, previous)

    private fun insertUserBook(userBook: APIUserBook): Unit = library.insertUserBook(userBook)

    private fun updateClubsState(transform: (ClubsUiState) -> ClubsUiState): Unit = clubs.projection.updateClubsState(transform)

    private fun setClubMutation(active: Boolean): Unit = clubs.projection.setClubMutation(active)

    private fun setClubFailure(error: Throwable?, fallbackKey: String): Unit = clubs.projection.setClubFailure(error, fallbackKey)

    private fun upsertClub(
        clubs: List<Club>,
        club: Club,
        front: Boolean = false,
    ): List<Club> = this.clubs.projection.upsertClub(clubs, club, front)

    private fun installClubProjection(club: Club): Unit = clubs.projection.installClubProjection(club)

    private fun removeClubLocally(clubId: String) = clubs.projection.removeClubLocally(clubId)

    private fun publishMembershipChange(
        clubId: String,
        membershipId: String,
        updated: ClubMembership?,
    ): Unit = clubs.projection.publishMembershipChange(clubId, membershipId, updated)

    private fun replaceMembership(
        clubId: String,
        membership: ClubMembership,
    ): Unit = clubs.projection.replaceMembership(clubId, membership)

    private fun replaceClubBook(
        clubId: String,
        clubBook: ClubBook,
        availableBookDelta: Int = 0,
    ): Unit = clubs.projection.replaceClubBook(clubId, clubBook, availableBookDelta)

    private fun authMessage(
        failure: AuthFailure,
        language: ProductLanguage,
    ): String = account.authMessages.authMessage(failure, language)

    private fun fail(field: AccountField, message: String) = account.authForm.fail(field, message)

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
