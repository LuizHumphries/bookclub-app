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
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.legal.LegalAccessConfiguration
import com.bookclub.app.core.product.userbook.AnnotationKind
import com.bookclub.app.feature.account.AccountTabView
import com.bookclub.app.feature.account.AccountTabViewModel
import com.bookclub.app.feature.push.state.PushSettingsModel
import com.bookclub.app.feature.badges.state.BadgesStore
import com.bookclub.app.feature.badges.BadgeAwardDialog
import com.bookclub.app.feature.badges.BadgesScreen
import com.bookclub.app.feature.readinggoal.views.ReadingGoalView
import com.bookclub.app.feature.readinggoal.views.LocalReadingGoalDismiss
import com.bookclub.app.feature.readinggoal.store.ReadingGoalStore
import com.bookclub.app.core.entitlements.store.EntitlementStore
import com.bookclub.app.feature.readinginsights.store.ReadingInsightsStore
import com.bookclub.app.feature.readinginsights.views.AdvancedStatsView
import com.bookclub.app.feature.readinginsights.views.RetrospectivaView
import com.bookclub.app.feature.libraryimport.store.LibraryImportStore
import com.bookclub.app.feature.libraryimport.views.LibraryImportView
import com.bookclub.app.feature.clubs.create.CreateClubScreen
import com.bookclub.app.feature.clubs.create.EnterClubScreen
import com.bookclub.app.feature.clubs.detail.ClubDetailScreen
import com.bookclub.app.feature.clubs.invitations.ClubInvitationsScreen
import com.bookclub.app.feature.clubs.list.ClubsView
import com.bookclub.app.feature.clubs.members.ClubMembersScreen
import com.bookclub.app.feature.clubs.ownership.OwnershipTransferScreen
import com.bookclub.app.feature.clubs.sheets.ClubConfirmationDialog
import com.bookclub.app.feature.clubs.sheets.ClubSheet
import com.bookclub.app.feature.clubs.vault.ClubVaultScreen
import com.bookclub.app.feature.home.HomeView
import com.bookclub.app.feature.library.LibraryBookDetailScreen
import com.bookclub.app.feature.library.LibraryView
import com.bookclub.app.feature.reactions.ReactionsScreen
import com.bookclub.app.feature.search.AuthorBooksSheet
import com.bookclub.app.feature.search.BookSearchDetailRouteScreen
import com.bookclub.app.feature.search.SearchScreen
import com.bookclub.app.feature.sharedreading.SharedReadingScreen
import com.bookclub.app.feature.userbook.UserBookView
import com.bookclub.app.feature.userbook.models.finishStatsFor
import com.bookclub.app.feature.userbook.sheets.BookSheet
import com.bookclub.app.feature.whatsnew.WhatIsNewModalScreen
import com.bookclub.app.ui.components.BookclubFinishCelebration
import com.bookclub.app.ui.components.BookclubTabBar
import com.bookclub.app.ui.components.BookclubTabItem
import com.bookclub.app.ui.theme.BookclubThemeValues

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
    accountModel: AccountTabViewModel,
    pushSettingsModel: PushSettingsModel,
    badgesStore: BadgesStore? = null,
    sessionIsMemoryOnly: Boolean = false,
    onSignOut: suspend () -> Unit,
    legalAccess: LegalAccessConfiguration = LegalAccessConfiguration.fromBuildConfig,
) {
    val language = state.language
    val entitlementState by entitlementStore.state.collectAsState()
    val entitlementSnapshot = entitlementState.snapshot
    val finishStats = state.product.finishCelebrationBookId
        ?.let { bookId -> state.product.library.entries.firstOrNull { it.id == bookId } }
        ?.let(::finishStatsFor)
    val toasts = com.bookclub.app.ui.LocalBookclubToasts.current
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
    LaunchedEffect(state.product.toast) {
        state.product.toast?.let {
            toasts.show(it)
            actions.clearToast()
        }
    }
    BackHandler(enabled = state.product.finishCelebrationBookId != null) {
        actions.dismissFinishCelebration()
    }
    BackHandler(
        enabled = state.detailRoute != null && state.product.finishCelebrationBookId == null,
    ) { actions.closeDetail() }

    LaunchedEffect(
        state.detailRoute,
        entitlementSnapshot?.perks?.advancedStats,
        entitlementSnapshot?.perks?.retrospectiva,
        entitlementSnapshot?.perks?.libraryImport,
        readingInsightsStore.canOpenRetrospectiva,
    ) {
        val route = state.detailRoute
        val noLongerAvailable = when (route) {
            AppRoute.AdvancedStats -> entitlementSnapshot?.perks?.advancedStats != true
            AppRoute.Retrospectiva -> !readingInsightsStore.canOpenRetrospectiva
            AppRoute.LibraryImport -> entitlementSnapshot?.perks?.libraryImport != true
            else -> false
        }
        if (noLongerAvailable) actions.closeDetail()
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
            when (val route = state.detailRoute) {
                null -> when (state.selectedTab) {
                    AppTab.Home -> HomeView(state, user, copy, actions, readingGoalStore = readingGoalStore)
                    AppTab.Library -> LibraryView(
                        state,
                        copy,
                        actions,
                        canOpenStats = entitlementSnapshot?.perks?.advancedStats == true,
                    )
                    AppTab.Clubs -> ClubsView(state, copy, actions)
                    AppTab.Search -> SearchScreen(state, copy, actions)
                    AppTab.Account -> AccountTabView(
                        user = user, sessionIsMemoryOnly = sessionIsMemoryOnly, onSignOut = onSignOut,
                        model = accountModel, pushSettingsModel = pushSettingsModel, badges = badgesStore,
                        onOpenBadges = { actions.openDetail(AppRoute.Badges()) },
                        legalAccess = legalAccess,
                        canOpenRetrospectiva = readingInsightsStore.canOpenRetrospectiva,
                        canImportLibrary = entitlementSnapshot?.perks?.libraryImport == true,
                        onOpenRetrospectiva = { actions.openDetail(AppRoute.Retrospectiva) },
                        onOpenLibraryImport = { actions.openDetail(AppRoute.LibraryImport) },
                    )
                }
                is AppRoute.PersonalBook -> UserBookView(route.userBookId, state, copy, actions)
                is AppRoute.Reactions -> ReactionsScreen(route.route, state, copy, actions)
                is AppRoute.SearchBookDetail -> BookSearchDetailRouteScreen(route.searchBookId, state, copy, actions)
                is AppRoute.BookDetails -> LibraryBookDetailScreen(route.userBookId, state, copy, actions)
                AppRoute.CreateClub -> CreateClubScreen(state, copy, actions)
                is AppRoute.Club -> ClubDetailScreen(route.clubId, state, copy, actions)
                is AppRoute.SharedReading -> SharedReadingScreen(route.clubId, state, copy, actions)
                is AppRoute.ClubBook -> ClubVaultScreen(route.clubId, route.clubBookId, state, copy, actions)
                is AppRoute.ClubMembers -> ClubMembersScreen(route.clubId, state, copy, actions)
                is AppRoute.ClubInvitations -> ClubInvitationsScreen(route.clubId, state, copy, actions)
                is AppRoute.ClubOwnershipTransfer -> OwnershipTransferScreen(route.clubId, state, copy, actions)
                is AppRoute.EnterClub -> EnterClubScreen(route.invitationToken, state, copy, actions)
                is AppRoute.Badges -> BadgesScreen(state, copy, actions)
                AppRoute.ReadingGoal -> CompositionLocalProvider(LocalReadingGoalDismiss provides actions.closeDetail) {
                    ReadingGoalView(
                        store = readingGoalStore,
                        onOpenBook = { bookId -> actions.openDetail(AppRoute.PersonalBook(bookId)) },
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
                else -> HomeView(state, user, copy, actions, readingGoalStore = readingGoalStore)
            }
            if (state.product.finishCelebrationBookId != null) {
                BookclubFinishCelebration(
                    title = copy.text("bookCelebrationTitle", language),
                    body = copy.text("bookCelebrationBody", language),
                    doneLabel = copy.text("bookCelebrationDone", language),
                    onDismiss = actions.dismissFinishCelebration,
                    stats = finishStats,
                    pagesLabel = copy.text("bookCompletionPages", language),
                    daysLabel = copy.text("bookCompletionDays", language),
                    streakLabel = copy.text("bookCompletionStreak", language),
                )
            }
        }
    }

    state.product.sheet?.let { sheet ->
        val isClubConfirmation = sheet is ProductSheet.ClubDelete ||
            sheet is ProductSheet.ClubMemberConfirm ||
            sheet is ProductSheet.InvitationRevoke
        if (isClubConfirmation) {
            ClubConfirmationDialog(sheet, state, copy, actions)
        } else {
            // ProductSheet is the presentation identity. Recreating this subtree when it
            // changes prevents a replacement sheet from inheriting the previous sheet's
            // expanded/partial state and stale skipPartiallyExpanded policy.
            val issuedInvite = (sheet as? ProductSheet.ClubInvite)?.let {
                state.product.clubs.issuedInvitations[it.clubId]
            }
            val blocksDismissal = when (sheet) {
                is ProductSheet.RemoveBook -> state.product.library.mutatingIds.isNotEmpty()
                ProductSheet.EnterClub -> state.product.clubs.isAcceptingInvitation
                is ProductSheet.SafetyReport -> state.product.clubs.safetyReportIsSubmitting
                else -> state.product.clubs.isMutating || state.product.clubs.isCreating ||
                    state.product.clubs.bookPickerAddingId != null
            }
            ProductSheetHost(
                sheet = sheet,
                blocksDismissal = blocksDismissal,
                issuedInviteId = issuedInvite?.invitation?.id,
                onDismissRequest = {
                    if (!blocksDismissal) {
                        if (sheet == ProductSheet.EnterClub) {
                            actions.dismissInvitationSheet(state.product.clubs.invitationIntentId)
                        } else {
                            actions.dismissSheet()
                        }
                    }
                },
            ) {
                when (sheet) {
                    is ProductSheet.Page,
                        is ProductSheet.DeleteReading,
                    is ProductSheet.RemoveBook -> BookSheet(sheet, state, copy, actions)
                    is ProductSheet.AuthorBooks -> AuthorBooksSheet(sheet, state, copy, actions)
                    else -> ClubSheet(
                        sheet,
                        state,
                        copy,
                        actions,
                        entitlementSnapshot?.account?.limits,
                    )
                }
            }
        }
    }

    val awards = state.product.badges.awardQueue
    val canPresentAward = state.product.sheet == null &&
        state.product.finishCelebrationBookId == null &&
        state.product.badges.selectedId == null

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
    val canPresentChangelog = changelog.changelogPresentationPending &&
        state.product.sheet == null &&
        state.product.mutationReconciliation == null &&
        state.product.finishCelebrationBookId == null &&
        !state.product.badges.isAwardPresented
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
        state.product.badges.isAwardPresented,
        canPresentAward,
        dismissalRequested,
        dismissalBatchIDs,
    ) {
        if (
            dismissalRequested &&
            dismissalBatchIDs.isNotEmpty() &&
            !state.product.badges.isAwardPresented &&
            canPresentAward
        ) {
            actions.advanceBadgeAward()
            dismissalRequested = false
            dismissalBatchIDs = emptyList()
            if (viewAllAfterDismiss) {
                viewAllAfterDismiss = false
                actions.openDetail(AppRoute.Badges())
            }
        }
    }

    if (canPresentAward && awards.isNotEmpty() && state.product.badges.isAwardPresented) {
        BadgeAwardDialog(
            items = awards,
            familyProgress = { item ->
                state.product.badges.families.firstOrNull { it.family == item.family }
            },
            copy = copy,
            language = language,
            onPageShown = actions.badgeAwardDidAppear,
            onDone = { batchIDs ->
                dismissalBatchIDs = batchIDs
                dismissalRequested = true
                actions.dismissBadgeAwardBatch(batchIDs)
            },
            onViewAll = { batchIDs ->
                dismissalBatchIDs = batchIDs
                viewAllAfterDismiss = true
                dismissalRequested = true
                actions.dismissBadgeAwardBatch(batchIDs)
            },
        )
    }
}
