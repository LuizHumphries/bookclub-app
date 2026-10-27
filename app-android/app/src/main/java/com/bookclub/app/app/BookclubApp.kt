package com.bookclub.app.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.key
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalView
import com.bookclub.app.AppSettings
import com.bookclub.app.core.auth.AuthService
import com.bookclub.app.ui.*
import com.bookclub.app.ui.theme.BookclubToastCenter
import com.bookclub.app.ui.theme.BookclubAccessibilityAnnouncer
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.SessionState
import com.bookclub.app.feature.account.AccountTabViewModel
import com.bookclub.app.feature.push.state.PushSettingsModel
import com.bookclub.app.feature.badges.state.BadgesStore
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.age.AgeConfirmationScreen
import com.bookclub.app.feature.age.AgeLoadFailedScreen
import com.bookclub.app.core.legal.LegalAccessConfiguration
import com.bookclub.app.feature.readinggoal.store.ReadingGoalStore
import com.bookclub.app.core.entitlements.store.EntitlementStore
import com.bookclub.app.feature.readinginsights.store.ReadingInsightsStore
import com.bookclub.app.feature.libraryimport.store.LibraryImportStore
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.LocalProductLanguage

@Composable
internal fun BookclubApp(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
    readingGoalStore: ReadingGoalStore,
    entitlementStore: EntitlementStore,
    readingInsightsStore: ReadingInsightsStore,
    libraryImportStore: LibraryImportStore,
    streakStore: com.bookclub.app.feature.streak.store.StreakStore,
    libraryStore: com.bookclub.app.feature.library.store.LibraryStore,
    clubService: com.bookclub.app.feature.clubs.services.ClubService,
    bookSearchService: com.bookclub.app.feature.search.services.BookSearchService,
    searchModel: com.bookclub.app.feature.search.store.SearchViewModel,
    invitationCoordinator: com.bookclub.app.app.links.AppLinkCoordinator,
    navigation: com.bookclub.app.app.navigation.AppShellNavigationState,
    bookCommunityServices: com.bookclub.app.feature.communitynotes.models.BookCommunityServices,
    accountModel: AccountTabViewModel,
    pushSettingsModel: PushSettingsModel,
    appSettings: AppSettings,
    authService: AuthService,
    taskScope: kotlinx.coroutines.CoroutineScope,
    routeStates: NativeRouteStateRegistry,
    badgesStore: BadgesStore,
    sessionIsMemoryOnly: Boolean = false,
    onSignOut: suspend () -> Unit,
    legalAccess: LegalAccessConfiguration = LegalAccessConfiguration.fromBuildConfig,
) {
    val nativeView = LocalView.current
    val toastScope = rememberCoroutineScope()
    val toasts = remember(nativeView, toastScope) { BookclubToastCenter(BookclubAccessibilityAnnouncer(nativeView), toastScope) }
    val entitlementState by entitlementStore.state.collectAsState()
    val libraryState by libraryStore.state.collectAsState()
    val currentState by rememberUpdatedState(state)
    val expectedRoute = navigation.path.lastOrNull()
    val expectedTab = navigation.selectedTab
    val expectedSession = authService.sessionGeneration
    val routeOwner = if (state.session is SessionState.Authenticated) routeStates.owner(expectedTab, expectedRoute) else null
    SideEffect {
        if (state.session is SessionState.Authenticated) {
            // Animated navigation retains outgoing entry state until its transition completes.
        } else routeStates.clear()
    }
    val isExternalAuthRoute = state.authRoute is AppRoute.VerifyEmail ||
        state.authRoute is AppRoute.ResetPassword
    CompositionLocalProvider(
        LocalProductCopy provides copy,
        LocalNativeSheetPresentations provides remember { NativeSheetPresentations() },
        LocalBookCommunityServices provides bookCommunityServices,
        LocalProductLanguage provides state.language,
        LocalAppSettings provides appSettings,
        LocalAuthService provides authService,
        LocalBookclubToasts provides toasts,
        LocalNavigation provides actions.openDetail,
        LocalDismiss provides {
            if (authService.sessionGeneration == expectedSession &&
                navigation.path.lastOrNull() === expectedRoute && navigation.selectedTab == expectedTab) actions.closeDetail()
        },
        LocalBookclubTaskScope provides taskScope,
        LocalBookclubRouteStateOwner provides routeOwner,
        LocalAccountCapacityLimits provides entitlementState.snapshot?.account?.limits,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .semantics { testTagsAsResourceId = true },
        ) {
            when {
                isExternalAuthRoute -> SignedOutFlow(state, copy, actions, legalAccess)
                state.session is SessionState.Restoring -> LaunchScreen(state, copy)
                state.session is SessionState.Authenticated && state.age.age?.requiresBirthDate == true ->
                    AgeConfirmationScreen(state, copy, actions)
                state.session is SessionState.Authenticated && state.age.age == null ->
                    AgeLoadFailedScreen(state, copy, actions)
                state.session is SessionState.Authenticated -> key(authService.sessionGeneration) { SignedInApp(
                    state = state.copy(selectedTab = navigation.selectedTab, detailRoute = navigation.path.lastOrNull(), detailBackStack = navigation.path.dropLast(1)),
                    user = state.session.user,
                    copy = copy,
                    actions = actions,
                    readingGoalStore = readingGoalStore,
                    entitlementStore = entitlementStore,
                    readingInsightsStore = readingInsightsStore,
                    libraryImportStore = libraryImportStore,
                    streakStore = streakStore,
                    routeStates = routeStates,
                    libraryStore = libraryStore, clubService = clubService, bookSearchService = bookSearchService,
                    searchModel = searchModel, invitationCoordinator = invitationCoordinator, navigation = navigation,
                    accountModel = accountModel,
                    pushSettingsModel = pushSettingsModel,
                    badgesStore = badgesStore,
                    sessionIsMemoryOnly = sessionIsMemoryOnly,
                    onSignOut = onSignOut,
                    legalAccess = legalAccess,
                ) }
                else -> SignedOutFlow(state, copy, actions, legalAccess)
            }
            if (libraryState.mutationReconciliationRequired) {
                com.bookclub.app.ui.NativeSheetPresentationEffect()
                AlertDialog(
                    onDismissRequest = actions.dismissMutationReconciliation,
                    title = { Text(copy.text("mutationReconciliationTitle", state.language)) },
                    text = { Text(copy.text("mutationReconciliationMessage", state.language)) },
                    confirmButton = {
                        TextButton(onClick = actions.reconcileExpiredMutation) {
                            Text(copy.text("mutationReconciliationAction", state.language))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = actions.dismissMutationReconciliation) {
                            Text(copy.text("mutationReconciliationCancel", state.language))
                        }
                    }
                )
            }
        }
    }
}
