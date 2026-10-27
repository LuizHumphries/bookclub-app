package com.bookclub.app.app

import com.bookclub.app.ui.theme.BookclubSpace

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.LocalPerkScreenDismiss
import com.bookclub.app.app.AppTab
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.core.legal.LegalAccessConfiguration
import com.bookclub.app.core.product.userbook.AnnotationKind
import com.bookclub.app.feature.account.AccountTabView
import com.bookclub.app.feature.account.AccountTabViewModel
import com.bookclub.app.feature.push.state.PushSettingsModel
import com.bookclub.app.feature.badges.state.BadgesStore
import com.bookclub.app.feature.badges.views.BadgeAwardModal
import com.bookclub.app.feature.badges.views.BadgesView
import com.bookclub.app.feature.readinggoal.views.ReadingGoalView
import com.bookclub.app.feature.readinggoal.views.LocalReadingGoalDismiss
import com.bookclub.app.feature.readinggoal.store.ReadingGoalStore
import com.bookclub.app.core.entitlements.store.EntitlementStore
import com.bookclub.app.feature.readinginsights.store.ReadingInsightsStore
import com.bookclub.app.feature.readinginsights.views.AdvancedStatsView
import com.bookclub.app.feature.readinginsights.views.RetrospectivaView
import com.bookclub.app.feature.libraryimport.store.LibraryImportStore
import com.bookclub.app.feature.libraryimport.views.LibraryImportView
import com.bookclub.app.feature.clubs.create.CreateClubView
import com.bookclub.app.feature.clubs.create.EnterClubView
import com.bookclub.app.feature.clubs.detail.ClubDetailView
import com.bookclub.app.feature.clubs.invitations.ClubInvitationsView
import com.bookclub.app.feature.clubs.list.ClubsView
import com.bookclub.app.feature.clubs.members.ClubMembersView
import com.bookclub.app.feature.clubs.vault.ClubVaultView
import com.bookclub.app.feature.home.HomeView
import com.bookclub.app.feature.search.BookSearchDetailView
import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.ui.components.BookclubDetailScaffold
import com.bookclub.app.feature.library.LibraryView
import com.bookclub.app.feature.reactions.ReactionsView
import com.bookclub.app.feature.search.AuthorBooksSheet
import com.bookclub.app.feature.search.BookSearchDetailRouteView
import com.bookclub.app.feature.search.SearchView
import com.bookclub.app.feature.sharedreading.SharedReadingView
import com.bookclub.app.feature.userbook.UserBookView
import com.bookclub.app.feature.userbook.models.finishStatsFor
import com.bookclub.app.feature.whatsnew.WhatIsNewModalScreen
import com.bookclub.app.ui.components.BookclubFinishCelebration
import com.bookclub.app.ui.components.BookclubTabBar
import com.bookclub.app.ui.components.BookclubTabItem
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.app.links.*
import com.bookclub.app.app.navigation.AppShellNavigationState
import com.bookclub.app.feature.library.store.*
import com.bookclub.app.feature.clubs.services.*
import com.bookclub.app.feature.search.services.BookSearchService
import com.bookclub.app.feature.search.store.SearchViewModel
import com.bookclub.app.ui.*
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SignedInApp(
    state: BookclubUiState,
    user: AuthUser,
    copy: ProductCopy,
    actions: BookclubActions,
    readingGoalStore: ReadingGoalStore,
    entitlementStore: EntitlementStore,
    readingInsightsStore: ReadingInsightsStore,
    libraryImportStore: LibraryImportStore,
    streakStore: com.bookclub.app.feature.streak.store.StreakStore,
    routeStates: NativeRouteStateRegistry,
    libraryStore: LibraryStore,
    clubService: ClubService,
    bookSearchService: BookSearchService,
    searchModel: SearchViewModel,
    invitationCoordinator: AppLinkCoordinator,
    navigation: AppShellNavigationState,
    accountModel: AccountTabViewModel,
    pushSettingsModel: PushSettingsModel,
    badgesStore: BadgesStore,
    sessionIsMemoryOnly: Boolean = false,
    onSignOut: suspend () -> Unit,
    legalAccess: LegalAccessConfiguration = LegalAccessConfiguration.fromBuildConfig,
) {
    val language = state.language
    val badgeState by badgesStore.snapshots.collectAsState()
    val entitlementState by entitlementStore.state.collectAsState()
    val entitlementSnapshot = entitlementState.snapshot
    val insightsState by readingInsightsStore.state.collectAsState()
    val canOpenRetrospectiva = remember(
        readingInsightsStore, entitlementSnapshot?.perks?.retrospectiva, insightsState.unlockedYears,
    ) { readingInsightsStore.canOpenRetrospectiva }
    val libraryState by libraryStore.state.collectAsState()
    val searchState by searchModel.state.collectAsState()
    val auth = LocalAuthService.current
    val toasts = com.bookclub.app.ui.LocalBookclubToasts.current
    var awardPresentationReady by remember { mutableStateOf(false) }
    val lifecycleState by androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val sceneIsActive = lifecycleState == androidx.lifecycle.Lifecycle.State.RESUMED
    com.bookclub.app.app.components.BadgeAwardPresentationProbe(
        isWaiting = sceneIsActive && badgeState.isAwardPresented && !awardPresentationReady,
        onReady = { awardPresentationReady = true })
    @Composable fun HomeContent() {
        val isCurrentRoute = LocalBookclubRouteIsCurrent.current
        HomeView(userName = user.displayName, store = libraryStore, namespace = com.bookclub.app.ui.components.LocalBookclubZoomScope.current, onNavigate = { if (isCurrentRoute()) navigation.navigate(it) },
            onOpenBook = { if (isCurrentRoute()) navigation.open(it) }, onReopenClub = { clubID, mutationID ->
                val expectedAccount = auth.currentUser?.id
                val expectedSession = auth.sessionGeneration
                fun ensureSession() {
                    if (auth.currentUser?.id != expectedAccount || auth.sessionGeneration != expectedSession)
                        throw kotlinx.coroutines.CancellationException()
                }
                val updated = clubService.reopenClub(clubID, mutationID)
                ensureSession()
                libraryStore.updateClubProjection(updated)
                libraryStore.reload()
                ensureSession()
                toasts.show(copy.text("clubReopenSuccess", language))
            }, badges = badgesStore, onOpenBadges = { if (isCurrentRoute()) navigation.path = listOf(AppRoute.Badges()) },
            streak = streakStore, readingGoal = readingGoalStore,
            onOpenReadingGoal = { if (isCurrentRoute()) actions.openDetail(AppRoute.ReadingGoal) })
    }
    val tabs = listOf(
        BookclubTabItem(AppTab.Home, copy.text("tabHome", language), Icons.Outlined.Home, Icons.Filled.Home),
        BookclubTabItem(
            AppTab.Library,
            copy.text("tabLibrary", language),
            Icons.AutoMirrored.Outlined.MenuBook,
            Icons.AutoMirrored.Filled.MenuBook,
        ),
        BookclubTabItem(AppTab.Clubs, copy.text("tabClubs", language), Icons.Outlined.Groups, Icons.Filled.Groups),
        BookclubTabItem(AppTab.Search, copy.text("tabSearch", language), Icons.Outlined.Search, Icons.Filled.Search),
        BookclubTabItem(
            AppTab.Account,
            copy.text("tabAccount", language),
            Icons.Outlined.AccountCircle,
            Icons.Filled.AccountCircle,
        ),
    )

    LaunchedEffect(Unit) { actions.loadProduct(false) }
    LaunchedEffect(searchState.addedBook) {
        val addedBook = searchState.addedBook ?: return@LaunchedEffect
        val entry = libraryStore.insert(addedBook)
        if (searchModel.consumeAddedBook() == null) return@LaunchedEffect
        if (navigation.selectedTab != AppTab.Search) navigation.selectTab(AppTab.Search)
        navigation.open(entry.id)
    }
    BackHandler(enabled = state.detailRoute != null) { actions.closeDetail() }

    LaunchedEffect(
        navigation.path,
        entitlementSnapshot?.perks?.advancedStats,
        entitlementSnapshot?.perks?.retrospectiva,
        entitlementSnapshot?.perks?.libraryImport,
        canOpenRetrospectiva,
    ) {
        navigation.path = navigation.path.filterNot { route ->
            when (route) {
                AppRoute.AdvancedStats -> entitlementSnapshot?.perks?.advancedStats != true
                AppRoute.Retrospectiva -> !canOpenRetrospectiva
                AppRoute.LibraryImport -> entitlementSnapshot?.perks?.libraryImport != true
                else -> false
            }
        }
    }

    Scaffold(
        modifier = Modifier.testTag("shell"),
        containerColor = BookclubThemeValues.colors.surface,
        snackbarHost = {
            toasts.message?.let { message ->
                Box(Modifier.padding(horizontal = BookclubSpace.containerMargin, vertical = BookclubSpace.stackMd)) {
                    com.bookclub.app.ui.components.BookclubToast(message, toasts.isError)
                }
            }
        },
        bottomBar = { BookclubTabBar(tabs, state.selectedTab, actions.selectTab) },
    ) { padding ->
        Box(Modifier.padding(padding).consumeWindowInsets(padding)) {
            NativeNavigationTransition(navigation, routeStates, actions.closeDetail) { tab, route ->
            val isCurrentRoute = LocalBookclubRouteIsCurrent.current
            when (route) {
                null -> when (tab) {
                    AppTab.Home -> HomeContent()
                    AppTab.Library -> LibraryView(store = libraryStore, namespace = com.bookclub.app.ui.components.LocalBookclubZoomScope.current, filter = navigation.libraryFilter,
                        isFilterRequested = navigation.isLibraryFilterRequested, onNavigate = { if (isCurrentRoute()) navigation.navigate(it) },
                        onOpenBook = { if (isCurrentRoute()) navigation.open(it) }, plannedYearBase = streakStore.today.year,
                        canOpenStats = entitlementSnapshot?.perks?.advancedStats == true,
                        onOpenStats = { if (isCurrentRoute()) actions.openDetail(AppRoute.AdvancedStats) })
                    AppTab.Clubs -> ClubsView(libraryStore, invitationCoordinator,
                        onRequiresAuthentication = { invitationCoordinator.preserveInvitationForAuthentication(); auth.expireSessionForAuthentication() },
                        onEntered = { club -> if (isCurrentRoute()) { navigation.allowClubInvitation(club.id); navigation.navigate(com.bookclub.app.feature.home.HomeRoute.Club(club.id)) } })
                    AppTab.Search -> SearchView(searchModel, onOpenDetail = { if (isCurrentRoute()) actions.openDetail(AppRoute.SearchBookDetail(it)) })
                    AppTab.Account -> AccountTabView(
                        user = user, sessionIsMemoryOnly = sessionIsMemoryOnly, onSignOut = onSignOut,
                        model = accountModel, pushSettingsModel = pushSettingsModel, badges = badgesStore,
                        onOpenBadges = { if (isCurrentRoute()) actions.openDetail(AppRoute.Badges()) },
                        legalAccess = legalAccess,
                        canOpenRetrospectiva = canOpenRetrospectiva,
                        canImportLibrary = entitlementSnapshot?.perks?.libraryImport == true,
                        onOpenRetrospectiva = { if (isCurrentRoute()) actions.openDetail(AppRoute.Retrospectiva) },
                        onOpenLibraryImport = { if (isCurrentRoute()) actions.openDetail(AppRoute.LibraryImport) },
                    )
                }
                is AppRoute.PersonalBook -> UserBookView(route.userBookId, libraryStore, namespace = com.bookclub.app.ui.components.LocalBookclubZoomScope.current, plannedYearBase = streakStore.today.year)
                is AppRoute.Reactions -> ReactionsView(route.route, libraryStore, clubService, viewerName = user.displayName, viewerPreset = user.avatarPreset)
                is AppRoute.SearchBookDetail -> BookSearchDetailRouteView(route.searchBookId, searchModel, actions.closeDetail)
                is AppRoute.BookDetails -> {
                    libraryStore.book(route.userBookId)?.let { entry ->
                        BookclubDetailScaffold(copy.text("searchDetailsTitle", language), copy.text("backAction", language), actions.closeDetail) {
                            BookSearchDetailView(BookSearchItem(entry.book), searchModel)
                        }
                    }
                }
                AppRoute.CreateClub -> CreateClubView(libraryStore, onCreated = { if (isCurrentRoute()) navigation.navigate(com.bookclub.app.feature.home.HomeRoute.Club(it)) })
                is AppRoute.Club -> ClubDetailView(route.clubId, libraryStore, clubService, bookSearchService,
                    onOpenClubBook = { if (isCurrentRoute()) actions.openDetail(AppRoute.ClubBook(route.clubId, it)) },
                    onOpenMembers = { if (isCurrentRoute()) actions.openDetail(AppRoute.ClubMembers(route.clubId)) },
                    onDeparted = { navigation.markClubDeparted(route.clubId) })
                is AppRoute.SharedReading -> SharedReadingView(route.clubId, clubService.snapshot(route.clubId)?.club, clubService.snapshot(route.clubId)?.books.orEmpty(), libraryStore, clubService)
                is AppRoute.ClubBook -> ClubVaultView(route.clubId, route.clubBookId, libraryStore, clubService, bookSearchService)
                is AppRoute.ClubMembers -> ClubMembersView(route.clubId, clubService, onDeparted = { libraryStore.removeClub(route.clubId); navigation.markClubDeparted(route.clubId) }, onMemberCountChanged = { libraryStore.updateClubMemberCount(route.clubId, it) })
                is AppRoute.ClubInvitations -> ClubInvitationsView(route.clubId, clubService, onClubUpdated = { libraryStore.applyUpdatedClub(it) })
                is AppRoute.EnterClub -> EnterClubView(libraryStore, initialToken = route.invitationToken, invitationCoordinator = invitationCoordinator, onEntered = { if (isCurrentRoute()) navigation.navigate(com.bookclub.app.feature.home.HomeRoute.Club(it.id)) })
                is AppRoute.Badges -> BadgesView(badgesStore)
                AppRoute.ReadingGoal -> CompositionLocalProvider(LocalReadingGoalDismiss provides actions.closeDetail) {
                    ReadingGoalView(
                        store = readingGoalStore,
                        onOpenBook = { bookId -> if (isCurrentRoute()) actions.openDetail(AppRoute.PersonalBook(bookId)) },
                    )
                }
                AppRoute.AdvancedStats -> CompositionLocalProvider(LocalPerkScreenDismiss provides actions.closeDetail) {
                    AdvancedStatsView(readingInsightsStore)
                }
                AppRoute.Retrospectiva -> CompositionLocalProvider(LocalPerkScreenDismiss provides actions.closeDetail) {
                    RetrospectivaView(readingInsightsStore, user.name)
                }
                AppRoute.LibraryImport -> CompositionLocalProvider(LocalPerkScreenDismiss provides actions.closeDetail) {
                    LibraryImportView(libraryImportStore)
                }
                else -> HomeContent()
            }
            }
        }
    }

    val awards = badgeState.awardQueue
    val canPresentAward = awardPresentationReady && sceneIsActive

    // Dismissal is a two-phase state transition: the award worker acknowledges the
    // complete visible batch, then the UI advances it only after the native Dialog has
    // finished its independent card/scrim exit. Keeping this gate local prevents a
    // blocked sheet or finish celebration from consuming queued awards.
    var dismissalRequested by remember { mutableStateOf(false) }
    var viewAllAfterDismiss by remember { mutableStateOf(false) }
    var dismissalBatchIDs by remember { mutableStateOf<List<String>>(emptyList()) }
    var changelogStep by remember { mutableStateOf(0) }
    LaunchedEffect(user.id) { changelogStep = 0 }
    val changelog = pushSettingsModel
    val canPresentChangelog = com.bookclub.app.feature.whatsnew.state.ChangelogPresentationGate(
        sceneIsActive, changelog.changelogPresentationPending, badgeState.isAwardPresented,
        awardPresentationReady, libraryState.mutationReconciliationRequired,
        invitationCoordinator.shouldPresentRootInvitation).canPresent && LocalNativeSheetPresentations.current?.isPresenting != true
    val intent = invitationCoordinator.pendingInvitation
    if (intent != null && invitationCoordinator.shouldPresentRootInvitation && !canPresentChangelog &&
        !badgeState.isAwardPresented && !libraryState.mutationReconciliationRequired) {
        key(intent.id) {
            val invitationAccountID = auth.currentUser?.id
            val invitationSession = auth.sessionGeneration
            val dismissalAllowed = remember { mutableStateOf(true) }
            val latestIntent by rememberUpdatedState(invitationCoordinator.pendingInvitationIntentID)
            val dismiss = {
                if (latestIntent == intent.id && dismissalAllowed.value)
                    invitationCoordinator.handleInvitationSheetDismiss(intent.id)
                Unit
            }
            ModalBottomSheet(onDismissRequest = dismiss,
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false,
                    confirmValueChange = { dismissalAllowed.value && !invitationCoordinator.isAccepting })) {
                CompositionLocalProvider(LocalDismiss provides dismiss, LocalBookclubSheetDismissAllowed provides dismissalAllowed) {
                    EnterClubView(libraryStore, initialToken = intent.token, expectedIntentID = intent.id,
                        invitationCoordinator = invitationCoordinator, onCancelled = dismiss,
                        onRequiresAuthentication = { invitationCoordinator.preserveInvitationForAuthentication(); auth.expireSessionForAuthentication() },
                        onEntered = { club -> if (auth.currentUser?.id == invitationAccountID && auth.sessionGeneration == invitationSession) {
                            toasts.show(copy.text("clubJoinedToast", language, parameters = mapOf("clubName" to club.visibleName(copy.text("clubRestrictedFallback", language)))))
                            navigation.allowClubInvitation(club.id)
                            navigation.navigate(com.bookclub.app.feature.home.HomeRoute.Club(club.id))
                        } })
                }
            }
        }
    }
    BackHandler(enabled = canPresentChangelog) { }

    if (canPresentChangelog) {
        Dialog(
            onDismissRequest = { },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = false,
                dismissOnClickOutside = false,
                decorFitsSystemWindows = false,
            ),
        ) {
            val window = (LocalView.current.parent as? DialogWindowProvider)?.window
            SideEffect { window?.setDimAmount(0f) }
            // The scrim is the first beat of the modal's staged arrival, so the modal paints it
            // rather than the shell: it darkens while the card is still rising underneath.
            Box(modifier = Modifier.fillMaxSize()) {
                WhatIsNewModalScreen(
                    copy = copy,
                    language = language,
                    step = changelogStep,
                    isAcknowledging = changelog.isChangelogAcknowledging,
                    errorMessage = changelog.changelogErrorMessage,
                    onStepChanged = { next -> changelogStep = next.coerceIn(0, 5) },
                    onAcknowledge = { pushSettingsModel.acknowledgeChangelog(language) },
                )
            }
        }
    }
    LaunchedEffect(
        badgeState.isAwardPresented,
        canPresentAward,
        dismissalRequested,
        dismissalBatchIDs,
        sceneIsActive,
    ) {
        if (
            dismissalRequested &&
            dismissalBatchIDs.isNotEmpty() &&
            !badgeState.isAwardPresented &&
            sceneIsActive
        ) {
            actions.advanceBadgeAward()
            dismissalRequested = false
            dismissalBatchIDs = emptyList()
            if (viewAllAfterDismiss) {
                viewAllAfterDismiss = false
                navigation.path = listOf(AppRoute.Badges())
            }
        }
    }

    if (canPresentAward && awards.isNotEmpty() && badgeState.isAwardPresented) {
        BadgeAwardModal(
            items = awards,
            copy = copy.bookclubCopy(language),
            onPageAppeared = actions.badgeAwardDidAppear,
            onDone = { batchIDs ->
                awardPresentationReady = false
                dismissalBatchIDs = batchIDs
                dismissalRequested = true
                actions.dismissBadgeAwardBatch(batchIDs)
            },
            onViewAll = { batchIDs ->
                awardPresentationReady = false
                dismissalBatchIDs = batchIDs
                viewAllAfterDismiss = true
                dismissalRequested = true
                actions.dismissBadgeAwardBatch(batchIDs)
            },
        )
    }
}
