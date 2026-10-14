package com.bookclub.app.app

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bookclub.app.core.auth.AuthFailure
import com.bookclub.app.core.auth.AuthRepository
import com.bookclub.app.core.auth.AuthResult
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.network.ApiResult
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.product.streak.ActivityDayReason
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.core.product.catalog.CatalogBook
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.ClubBookMutation
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.MembershipMutation
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.product.ProgressHistory
import com.bookclub.app.core.product.ReadingTransition
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.sharedreading.SharedReadingRound
import com.bookclub.app.core.push.PushDestination
import com.bookclub.app.core.push.PushPayload
import com.bookclub.app.core.push.PushTokenSynchronizer
import com.bookclub.app.core.settings.AppIconManager
import com.bookclub.app.core.settings.AppPreferences
import com.bookclub.app.core.settings.BookclubAppIcon
import com.bookclub.app.core.settings.BookclubAppearance
import com.bookclub.app.core.settings.ProfileImageException
import com.bookclub.app.core.settings.ProfileImageStore
import com.bookclub.app.core.settings.ProgressHistorySort
import com.bookclub.app.feature.account.AccountControllers
import com.bookclub.app.feature.account.AccountHost
import com.bookclub.app.feature.clubs.ClubBooksControllers
import com.bookclub.app.feature.clubs.ClubBooksHost
import com.bookclub.app.feature.clubs.ClubMembersController
import com.bookclub.app.feature.clubs.ClubMembersHost
import com.bookclub.app.feature.clubs.ClubReadingsController
import com.bookclub.app.feature.clubs.ClubReadingsHost
import com.bookclub.app.feature.clubs.InvitationsController
import com.bookclub.app.feature.clubs.InvitationsHost
import com.bookclub.app.feature.sharedreading.SharedReadingController
import com.bookclub.app.feature.sharedreading.SharedReadingHost
import com.bookclub.app.feature.clubs.ClubsControllers
import com.bookclub.app.feature.clubs.ClubsHost
import com.bookclub.app.feature.library.LibraryController
import com.bookclub.app.feature.library.LibraryHost
import com.bookclub.app.feature.userbook.UserBookControllers
import com.bookclub.app.feature.badges.BadgesController
import com.bookclub.app.feature.communitynotes.CommunityNotesController
import com.bookclub.app.feature.push.PushController
import com.bookclub.app.feature.reactions.PageReactionsControllers
import com.bookclub.app.feature.reactions.ReactionsController
import com.bookclub.app.feature.search.SearchController
import com.bookclub.app.feature.streak.StreakController
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext

class SessionViewModel(
    private val repository: AuthRepository,
    private val productRepository: ProductRepository,
    private val copy: ProductCopy,
    private val preferences: AppPreferences,
    private val appIconManager: AppIconManager,
    private val profileImages: ProfileImageStore,
    private val mutationIntents: MutationIntentStore = MutationIntentStore(),
    private val pushTokenSynchronizer: PushTokenSynchronizer? = null,
) : ViewModel() {
    private val initialPreferences = preferences.load()
    private val mutableState = MutableStateFlow(
        BookclubUiState(
            language = initialPreferences.language,
            appearance = initialPreferences.appearance,
            appIcon = appIconManager.current(),
        )
    )
    val state: StateFlow<BookclubUiState> = mutableState.asStateFlow()

    private val store = SessionStore(mutableState, viewModelScope)

    private val helpers = object : SessionHelpers {
        override fun showToast(key: String) = this@SessionViewModel.showToast(key)

        override fun setLibraryMutation(id: String, active: Boolean) =
            this@SessionViewModel.setLibraryMutation(id, active)

        override fun setLibraryError(id: String, error: Throwable, fallbackKey: String) =
            this@SessionViewModel.setLibraryError(id, error, fallbackKey)

        override fun setLibraryError(id: String, message: String) =
            this@SessionViewModel.setLibraryError(id, message)

        override fun finishLibraryMutation(id: String, toast: String?) =
            this@SessionViewModel.finishLibraryMutation(id, toast)

        override fun clubError(error: Throwable?, language: ProductLanguage, fallbackKey: String): String =
            this@SessionViewModel.clubError(error, language, fallbackKey)

        override fun mutationIdOrNull(intent: MutationIntent): String? =
            this@SessionViewModel.mutationIdOrNull(intent)
    }
    private val feedHelpers = object : ReactionFeedHelpers {
        override fun loadUserBookReactions(userBookId: String, force: Boolean) =
            reactions.loadUserBookReactions(userBookId, force)

        override fun loadClubBookReactions(clubId: String, clubBookId: String, force: Boolean) =
            reactions.loadClubBookReactions(clubId, clubBookId, force)

        override fun invalidateCachedClubPageReactionFeeds(reactionId: String?) =
            reactions.invalidateCachedClubPageReactionFeeds(reactionId)
    }
    private val badges = BadgesController(store, productRepository, copy, mutationIntents)
    private val streak = StreakController(store, productRepository)
    private val communityNotes = CommunityNotesController(store, productRepository)
    private val push = PushController(store, productRepository, copy, pushTokenSynchronizer)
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
    private val accountHost = object : AccountHost {
        override fun applyAuthResult(result: AuthResult, signedOutRoute: AppRoute, signedOutForm: AuthFormState): Unit =
            authSession.applyAuthResult(result, signedOutRoute, signedOutForm)

        override fun installAuthenticatedUser(user: AuthUser): Unit =
            authSession.installAuthenticatedUser(user)
    }
    private val account: AccountControllers = AccountControllers(store, repository, copy, profileImages, accountHost)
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
    private val clubs = ClubsControllers(store, productRepository, copy, profileImages, mutationIntents, helpers, clubsHost)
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

        override fun insertUserBook(userBook: UserBook): Unit =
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
    private val navigation = NavigationController(store, productRepository, copy, mutationIntents, navigationHost)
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

        override fun joinLibrary(userBooks: List<UserBook>, records: List<ReadingRecord>): List<LibraryEntry> =
            this@SessionViewModel.joinLibrary(userBooks, records)

        override fun pendingCompletionCorrectionBookIds(): Set<String> =
            this@SessionViewModel.pendingCompletionCorrectionBookIds()

        override fun preserveHydratedNotes(fresh: List<LibraryEntry>, previous: List<LibraryEntry>): List<LibraryEntry> =
            this@SessionViewModel.preserveHydratedNotes(fresh, previous)

        override val clubRemovalGenerations: MutableMap<String, Long> get() = this@SessionViewModel.clubRemovalGenerations

        override fun hydrateUserBook(userBookId: String, allowWhenNotVisible: Boolean): Unit =
            this@SessionViewModel.hydrateUserBook(userBookId, allowWhenNotVisible)

        override fun loadStreak(month: java.time.LocalDate?): Unit =
            this@SessionViewModel.loadStreak(month)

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

        override fun loadEngagementSettings(force: Boolean) = this@SessionViewModel.loadEngagementSettings(force)

        override fun synchronizePush(permissionGranted: Boolean) =
            this@SessionViewModel.synchronizePush(permissionGranted)

        override fun pushSessionBinding(accountID: String, generation: Long) =
            this@SessionViewModel.pushSessionBinding(accountID, generation)

        override fun isCurrentPushSession(accountID: String, generation: Long) =
            this@SessionViewModel.isCurrentPushSession(accountID, generation)

        override fun setSubmitting(value: Boolean) = this@SessionViewModel.setSubmitting(value)

        override fun clearPendingCompletionCorrections() = this@SessionViewModel.pendingCompletionCorrections.clear()

        override fun invalidateSessionScopedCaches() {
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
        profileImages,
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
        mutationIntents.onExpired = { intent ->
            requestMutationReconciliation(intent)
        }
        authSession.restoreSession()
    }

    private fun requestMutationReconciliation(
        intent: MutationIntent,
    ) = productSync.requestMutationReconciliation(intent)

    private fun mutationIdOrNull(intent: MutationIntent): String? = try {
        mutationIntents.idFor(intent)
    } catch (_: MutationIntentExpiredException) {
        requestMutationReconciliation(intent)
        null
    }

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
        if (tab == AppTab.Home) refreshStreakIfIdle()
    }

    fun setLanguage(language: ProductLanguage) {
        preferences.setLanguage(language)
        mutableState.update { it.copy(language = language) }
    }

    suspend fun loadProgressHistory(
        recordId: String,
        order: ProgressHistorySort,
        page: Int,
    ): ProgressHistory = userBookControllers.reading.loadProgressHistory(recordId, order, page)

    fun setAppearance(appearance: BookclubAppearance) {
        preferences.setAppearance(appearance)
        mutableState.update { it.copy(appearance = appearance) }
    }

    fun setAppIcon(icon: BookclubAppIcon) {
        appIconManager.set(icon)
        mutableState.update { it.copy(appIcon = appIconManager.current()) }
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

    fun setNoteEditorDraftDirty(dirty: Boolean) = userBookControllers.userBook.setNoteEditorDraftDirty(dirty)

    fun loadAnnotationAudienceOptions(
        userBookId: String,
        force: Boolean = false,
    ) = userBookControllers.userBook.loadAnnotationAudienceOptions(userBookId, force)

    fun closeDetail() = navigation.closeDetail()

    fun loadBadges(force: Boolean = false): Unit = badges.loadBadges(force)

    fun dismissBadgeAward() = badges.dismissBadgeAward()

    fun dismissBadgeAward(ids: List<String>?) = badges.dismissBadgeAward(ids)

    fun advanceBadgeAward() = badges.advanceBadgeAward()

    fun badgeAwardDidAppear(id: String) = badges.badgeAwardDidAppear(id)

    fun onAuthenticatedMutationSucceeded(operation: OperationId): Unit = productSync.onAuthenticatedMutationSucceeded(operation)

    fun loadStreak(month: java.time.LocalDate? = null): Unit = streak.loadStreak(month)

    fun retryStreak() = streak.retryStreak()

    fun showStreakMonth(offset: Int) = streak.showStreakMonth(offset)

    internal fun refreshStreakIfIdle() = streak.refreshStreakIfIdle()

    fun selectBadge(id: String) = navigation.selectBadge(id)

    fun closeBadgesDetail() {
        mutableState.update { current -> current.copy(product = current.product.copy(badges = current.product.badges.copy(selectedId = null))) }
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

    fun startNameEdit() = account.profile.startNameEdit()

    fun updateDraftName(value: String) = account.profile.updateDraftName(value)

    fun saveName() = account.profile.saveName()

    fun selectProfileImage(data: ByteArray) = account.profile.selectProfileImage(data)

    fun removeProfileImage() = account.profile.removeProfileImage()

    fun sendVerificationEmail() = account.verification.sendVerificationEmail()

    fun resendEmailVerification() = account.verification.resendEmailVerification()

    fun startPasswordChange() = account.profile.startPasswordChange()

    fun sendAccountPasswordReset() = account.profile.sendAccountPasswordReset()

    fun startDeleteAccount() = account.profile.startDeleteAccount()

    fun updateDeletePassword(value: String) = account.profile.updateDeletePassword(value)

    fun toggleDeletePasswordVisibility() = account.profile.toggleDeletePasswordVisibility()

    fun confirmDeleteAccount() = account.profile.confirmDeleteAccount()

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

    fun setBookNotes(userBookId: String, notes: List<String>) = userBookControllers.notes.setBookNotes(userBookId, notes)

    fun setBookNotesAudience(
        userBookId: String,
        notes: List<String>,
        audience: UserBookAnnotationAudience,
        sharedWithCommunity: Boolean = false,
    ) = userBookControllers.notes.setBookNotesAudience(userBookId, notes, audience, sharedWithCommunity)

    fun addBookReview(
        userBookId: String,
        text: String,
        audience: UserBookAnnotationAudience = UserBookAnnotationAudience.AllClubs,
        sharedWithCommunity: Boolean = false,
    ) = userBookControllers.notes.addBookReview(userBookId, text, audience, sharedWithCommunity)

    fun updateBookReviewText(
        userBookId: String,
        annotationId: String,
        text: String,
    ) = userBookControllers.notes.updateBookReviewText(userBookId, annotationId, text)

    fun updateBookNoteAudience(
        userBookId: String,
        annotationId: String,
        audience: UserBookAnnotationAudience,
    ) = userBookControllers.notes.updateBookNoteAudience(userBookId, annotationId, audience)

    fun updateBookNoteAudienceAndSharing(
        userBookId: String,
        annotationId: String,
        audience: UserBookAnnotationAudience?,
        sharedWithCommunity: Boolean?,
    ) = userBookControllers.notes.updateBookNoteAudienceAndSharing(userBookId, annotationId, audience, sharedWithCommunity)

    fun setBookNoteSharedWithCommunity(
        userBookId: String,
        annotationId: String,
        shared: Boolean,
    ) = userBookControllers.notes.setBookNoteSharedWithCommunity(userBookId, annotationId, shared)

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

    fun deleteBookNote(userBookId: String, deletion: BookNoteDeletion) = userBookControllers.notes.deleteBookNote(userBookId, deletion)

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

    fun selectCreateClubImage(data: ByteArray) = clubs.drafts.selectCreateClubImage(data)

    fun removeCreateClubImage() = clubs.drafts.removeCreateClubImage()

    fun selectClubSettingsImage(clubId: String, data: ByteArray) = clubs.drafts.selectClubSettingsImage(clubId, data)

    fun removeClubSettingsImage(clubId: String) = clubs.drafts.removeClubSettingsImage(clubId)

    fun updateClubSettingsDraft(draft: ClubSettingsDraft) = clubs.drafts.updateClubSettingsDraft(draft)

    fun createClub() = clubs.drafts.createClub()

    fun updateInvitationToken(value: String) = invitations.updateInvitationToken(value)

    fun acceptInvitation(tokenOverride: String? = null) = invitations.acceptInvitation(tokenOverride)

    fun issueInvitation(clubId: String) = invitations.issueInvitation(clubId)

    fun loadInvitations(clubId: String) = invitations.loadInvitations(clubId)

    fun revokeInvitation(clubId: String, invitationId: String) = invitations.revokeInvitation(clubId, invitationId)

    fun loadUserBookReactions(userBookId: String, force: Boolean = false) = reactions.loadUserBookReactions(userBookId, force)

    fun loadClubBookReactions(clubId: String, clubBookId: String, force: Boolean = false) = reactions.loadClubBookReactions(clubId, clubBookId, force)

    suspend fun loadPageReactionMedia(request: PageReactionMediaRequest): ByteArray? = reactions.loadPageReactionMedia(request)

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
        image: String?,
        allowsReadingImport: Boolean?,
        readingMode: String = "free_choice",
        sharedReadingDurationDays: Int = 30,
        lateJoinPolicy: String = "wait_for_next",
        includeName: Boolean = true,
        includeDescription: Boolean = true,
        includeImage: Boolean = true,
    ) = clubs.lifecycle.updateClubSettings(clubId, name, description, image, allowsReadingImport, readingMode, sharedReadingDurationDays, lateJoinPolicy, includeName, includeDescription, includeImage)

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

    fun requestPasswordReset() = account.auth.requestPasswordReset()

    fun resetPassword() = account.auth.resetPassword()

    /** Refreshes notification permission and the daily FID registration on foreground. */
    fun onAppResume(notificationPermissionGranted: Boolean) {
        mutableState.update { current ->
            current.copy(product = current.product.copy(account = current.product.account.copy(
                notificationsPermissionGranted = notificationPermissionGranted,
                notificationsAvailable = pushTokenSynchronizer?.isConfigured == true,
            )))
        }
        synchronizePush(notificationPermissionGranted)
        refreshStreakIfIdle()
    }

    fun enableNotifications(notificationPermissionGranted: Boolean) = push.enableNotifications(notificationPermissionGranted)

    fun disableNotifications() = push.disableNotifications()

    fun setStreakReminder(enabled: Boolean) = push.setStreakReminder(enabled)

    fun setNewClubBookNotifications(enabled: Boolean) = push.setNewClubBookNotifications(enabled)

    fun setMilestoneNotifications(enabled: Boolean) = push.setMilestoneNotifications(enabled)

    fun setStreakReminderHour(hour: Int) = push.setStreakReminderHour(hour)

    private fun synchronizePush(permissionGranted: Boolean) = push.synchronizePush(permissionGranted)

    private fun pushSessionBinding(accountID: String, generation: Long) = push.pushSessionBinding(accountID, generation)

    private fun isCurrentPushSession(accountID: String, generation: Long) = push.isCurrentPushSession(accountID, generation)

    private fun loadEngagementSettings(force: Boolean = false) = push.loadEngagementSettings(force)

    private fun updateEngagementSettings(settings: com.bookclub.app.core.product.changelog.EngagementSettings) = push.updateEngagementSettings(settings)

    fun acknowledgeChangelog() = push.acknowledgeChangelog()

    private fun itLanguage(): ProductLanguage = store.itLanguage()

    fun signOut() = authSession.signOut()

    fun invalidateSession(requestToken: String) = authSession.invalidateSession(requestToken)

    fun handleIntent(intent: Intent?) = appLinks.handleIntent(intent)

    private fun openInvitation(token: String): Unit = appLinks.openInvitation(token)

    private fun presentQueuedInvitationIfPossible(): Unit = appLinks.presentQueuedInvitationIfPossible()

    private fun openPush(destination: PushDestination): Unit = appLinks.openPush(destination)

    private fun confirmEmail(token: String) = account.verification.confirmEmail(token)

    private fun openPasswordReset(token: String) = account.auth.openPasswordReset(token)

    private fun updateAccountState(transform: (AccountUiState) -> AccountUiState) = store.updateAccountState(transform)

    private fun joinLibrary(
        userBooks: List<UserBook>,
        records: List<ReadingRecord>,
    ): List<LibraryEntry> = library.joinLibrary(userBooks, records)

    private fun setLibraryMutation(id: String, active: Boolean) {
        mutableState.update { current ->
            val library = current.product.library
            current.copy(
                product = current.product.copy(
                    library = library.copy(
                        mutatingIds = if (active) library.mutatingIds + id else library.mutatingIds - id,
                        operationErrors = library.operationErrors - id,
                        pendingCompletionCorrectionIds = pendingCompletionCorrectionBookIds(),
                    )
                )
            )
        }
    }

    private fun setLibraryError(id: String, error: Throwable, fallbackKey: String) {
        val language = mutableState.value.language
        val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
            ?.code
            ?.rawValue
        setLibraryError(
            id = id,
            message = copy.apiErrorMessage(
                code = code,
                language = language,
                fallback = copy.text(fallbackKey, language),
            ),
        )
    }

    private fun setLibraryError(id: String, message: String) {
        mutableState.update { current ->
            val library = current.product.library
            current.copy(
                product = current.product.copy(
                    library = library.copy(
                        mutatingIds = library.mutatingIds - id,
                        operationErrors = library.operationErrors + (id to message),
                        reviewConflictIds = library.reviewConflictIds - id,
                        pendingCompletionCorrectionIds = pendingCompletionCorrectionBookIds(),
                    )
                )
            )
        }
    }

    private fun finishLibraryMutation(id: String, toast: String?) {
        mutableState.update { current ->
            val library = current.product.library
            current.copy(
                product = current.product.copy(
                    library = library.copy(
                        mutatingIds = library.mutatingIds - id,
                        operationErrors = library.operationErrors - id,
                        reviewConflictIds = library.reviewConflictIds - id,
                        pendingCompletionCorrectionIds = pendingCompletionCorrectionBookIds(),
                    ),
                    toast = toast ?: current.product.toast,
                )
            )
        }
        refreshClubProjectionsAfterLibraryMutation(id)
    }

    private fun refreshClubProjectionsAfterLibraryMutation(
        userBookId: String,
    ): Unit = clubs.loaders.refreshClubProjectionsAfterLibraryMutation(userBookId)

    private fun pendingCompletionCorrectionBookIds(): Set<String> = userBookControllers.corrections.pendingCompletionCorrectionBookIds()

    private fun preserveHydratedNotes(
        fresh: List<LibraryEntry>,
        previous: List<LibraryEntry>,
    ): List<LibraryEntry> = library.preserveHydratedNotes(fresh, previous)

    private fun insertUserBook(userBook: UserBook): Unit = library.insertUserBook(userBook)

    private fun updateClubsState(transform: (ClubsUiState) -> ClubsUiState): Unit = clubs.projection.updateClubsState(transform)

    private fun setClubMutation(active: Boolean): Unit = clubs.projection.setClubMutation(active)

    private fun setClubFailure(error: Throwable?, fallbackKey: String): Unit = clubs.projection.setClubFailure(error, fallbackKey)

    private fun clubError(
        error: Throwable?,
        language: ProductLanguage,
        fallbackKey: String,
    ): String {
        val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
            ?.code
            ?.rawValue
        return copy.apiErrorMessage(
            code = code,
            language = language,
            fallback = copy.text(fallbackKey, language),
        )
    }

    private fun showToast(key: String) {
        mutableState.update { current ->
            current.copy(product = current.product.copy(toast = copy.text(key, current.language)))
        }
    }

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
        private val copy: ProductCopy,
        private val preferences: AppPreferences,
        private val appIconManager: AppIconManager,
        private val profileImages: ProfileImageStore,
        private val mutationIntents: MutationIntentStore,
        private val pushTokenSynchronizer: PushTokenSynchronizer? = null,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(SessionViewModel::class.java))
            return SessionViewModel(
                repository,
                productRepository,
                copy,
                preferences,
                appIconManager,
                profileImages,
                mutationIntents,
                pushTokenSynchronizer,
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
