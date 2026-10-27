package com.bookclub.app.app

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.Lifecycle
import com.bookclub.app.bookclubActions
import com.bookclub.app.MainActivity
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.copy.plannedYearAction
import com.bookclub.app.core.copy.plannedYearFailed
import com.bookclub.app.core.copy.plannedYearOption
import com.bookclub.app.feature.library.store.book
import com.bookclub.app.feature.clubs.services.reopenClub
import com.bookclub.app.feature.clubs.services.club
import com.bookclub.app.ui.theme.BookclubTheme
import kotlinx.coroutines.launch
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** Actual shell/Library callbacks, retained view state, and held authenticated HTTP responses. */
class NativeNavigationTransitionAndroidRuntimeTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val copy get() = ProductCopy.load(compose.activity)
    private val language = ProductLanguage.EnglishUS

    @Test fun plannedYearAcceptanceSurvivesPushAndLibraryKeepsModeAndQueryOnReturn() {
        withLibrary { fixture, vm ->
            selectListAndTitleSort()
            fixture.holdPlannedYearResponse()
            val year = vm.readingGoalStore.currentYear + 1
            chooseYear(year)
            compose.waitUntil(10_000) { fixture.requestCount("PATCH", "/v1/user-books/$USER_BOOK_ID") == 1 }
            openBookAndWaitForExit(vm)
            fixture.releasePlannedYearResponse()
            compose.waitUntil(10_000) { vm.libraryStore.book(USER_BOOK_ID)?.userBook?.plannedYear == year }
            compose.runOnIdle { vm.closeDetail() }
            compose.waitForIdle()
            compose.onNodeWithContentDescription(copy.text("libraryListView", language)).assertIsSelected()
            compose.onNodeWithContentDescription(copy.text("librarySortLabel", language)).performClick()
            compose.onNodeWithText(copy.text("librarySortTitleZA", language)).assert(
                SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, copy.text("selectedOption", language)))
            assertEquals(1, fixture.requestCount("PATCH", "/v1/user-books/$USER_BOOK_ID"))
        }
    }

    @Test fun plannedYearFailureArrivingAfterExitRemainsVisibleWhenReturningToLibrary() {
        withLibrary { fixture, vm ->
            fixture.holdPlannedYearResponse(failing = true)
            chooseYear(vm.readingGoalStore.currentYear + 1)
            compose.waitUntil(10_000) { fixture.requestCount("PATCH", "/v1/user-books/$USER_BOOK_ID") == 1 }
            openBookAndWaitForExit(vm)
            fixture.releasePlannedYearResponse()
            // The response is processed by the session-owned Task while Library is absent.
            compose.waitUntil(10_000) { fixture.plannedYearResponseDelivered }
            compose.waitForIdle()
            compose.runOnIdle { vm.closeDetail() }
            compose.waitUntil(10_000) { compose.onAllNodesWithText(copy.plannedYearFailed(language)).fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithText(copy.plannedYearFailed(language)).assertIsDisplayed()
            assertNull(vm.libraryStore.book(USER_BOOK_ID)?.userBook?.plannedYear)
            assertEquals(1, fixture.requestCount("PATCH", "/v1/user-books/$USER_BOOK_ID"))
        }
    }

    @Test fun attachedLibraryCallbackCannotRedirectAfterNavigationStateHasChanged() {
        withLibrary { _, vm ->
            val oldClick = book().fetchSemanticsNode().config[SemanticsActions.OnClick].action
            assertNotNull(oldClick)
            // This is the real still-attached click node: change the owner before the next frame,
            // then invoke its actual callback. A rendered-state snapshot is already stale here.
            compose.runOnIdle {
                vm.openDetail(AppRoute.BookDetails(USER_BOOK_ID))
                oldClick!!.invoke()
                assertEquals(AppRoute.BookDetails(USER_BOOK_ID), vm.shellNavigation.path.last())
            }
        }
    }

    @Test fun successfulSearchAddsAreConsumedAndOpenEachInsertedPersonalBook() {
        withRootApp(AppTab.Search, includeSearchAddResponses = true) { fixture, vm ->
            compose.runOnIdle { vm.searchModel.searchImmediately("fixture books", language) }
            compose.waitUntil(10_000) { vm.searchModel.state.value.results.size == 2 }

            addSearchResultAndAssertRoute(
                itemID = "search-book-1",
                userBookID = "added-user-book-1",
                title = "Added Search Book One",
                fixture = fixture,
                vm = vm,
                expectedAddCount = 1,
            )

            compose.runOnIdle { vm.closeDetail() }
            compose.waitUntil(10_000) {
                vm.shellNavigation.selectedTab == AppTab.Search && vm.shellNavigation.path.isEmpty()
            }
            compose.onNodeWithTag("tab.search.content").assertIsDisplayed()

            addSearchResultAndAssertRoute(
                itemID = "search-book-2",
                userBookID = "added-user-book-2",
                title = "Added Search Book Two",
                fixture = fixture,
                vm = vm,
                expectedAddCount = 2,
            )
            assertTrue(vm.searchModel.state.value.addedBook == null)
            assertEquals(2, fixture.requestCount("POST", "/v1/user-books"))
        }
    }

    private fun addSearchResultAndAssertRoute(
        itemID: String,
        userBookID: String,
        title: String,
        fixture: ReadingFixture,
        vm: SessionViewModel,
        expectedAddCount: Int,
    ) {
        compose.onNodeWithTag("search.add.$itemID").performScrollTo().performClick()
        compose.waitUntil(10_000) {
            vm.libraryStore.book(userBookID)?.title == title &&
                vm.searchModel.state.value.addedBook == null &&
                vm.shellNavigation.selectedTab == AppTab.Search &&
                vm.shellNavigation.path.lastOrNull() == AppRoute.PersonalBook(userBookID)
        }
        compose.onNodeWithTag("book.details.open").assertIsDisplayed()
        compose.onNode(hasText(title) and hasAnySibling(hasTestTag("book.details.open"))).assertIsDisplayed()
        assertEquals(expectedAddCount, fixture.requestCount("POST", "/v1/user-books"))
    }

    private fun selectListAndTitleSort() {
        compose.onNodeWithContentDescription(copy.text("libraryListView", language)).performClick()
        compose.onNodeWithContentDescription(copy.text("librarySortLabel", language)).performClick()
        compose.onNodeWithText(copy.text("librarySortTitleZA", language)).performClick()
    }
    @Test fun acceptedAccountDeletionCompletesAfterTheActualSheetIsCancelled() {
        withRootApp(AppTab.Account) { fixture, vm ->
            val path = "/v1/auth/account"
            fixture.respond("DELETE", path, code = 204, body = "")
            fixture.holdResponse("DELETE", path)
            try {
                compose.onNodeWithTag("account.delete.open").performScrollTo().performClick()
                compose.onNodeWithTag("account.delete.password").performTextInput("fixture-password-123")
                compose.onNodeWithTag("account.delete.confirm").performScrollTo().performClick()
                compose.waitUntil(10_000) { fixture.requestCount("DELETE", path) == 1 && vm.accountTabViewModel.isDeleting }
                compose.onNodeWithTag("account.delete.cancel").performScrollTo().performClick()
                compose.onNodeWithTag("account.delete.sheet").assertDoesNotExist()
                assertTrue("The accepted response is still held after actual sheet disposal", vm.state.value.session is SessionState.Authenticated)

                fixture.releaseResponse("DELETE", path)

                assertSignedOutAndCannotRestore(fixture, vm)
                assertFalse(vm.accountTabViewModel.isDeleting)
                assertEquals(1, fixture.requestCount("DELETE", path))
            } finally {
                fixture.releaseResponse("DELETE", path)
            }
        }
    }

    @Test fun acceptedSignOutCompletesAfterLeavingTheAccountTab() {
        withRootApp(AppTab.Account) { fixture, vm ->
            val path = "/v1/auth/sign-out"
            fixture.respond("POST", path, body = "")
            fixture.holdResponse("POST", path)
            try {
                compose.onNodeWithTag("account.sign-out").performScrollTo().performClick()
                compose.waitUntil(10_000) { fixture.requestCount("POST", path) == 1 && vm.accountTabViewModel.isSigningOut }
                compose.onNodeWithTag("tab.library").performClick()
                compose.onNodeWithTag("tab.library.content").assertIsDisplayed()
                compose.onNodeWithTag("account.sign-out").assertDoesNotExist()
                assertTrue("The accepted response is still held after leaving Account", vm.state.value.session is SessionState.Authenticated)

                fixture.releaseResponse("POST", path)

                assertSignedOutAndCannotRestore(fixture, vm)
                assertFalse(vm.accountTabViewModel.isSigningOut)
                assertEquals(1, fixture.requestCount("POST", path))
            } finally {
                fixture.releaseResponse("POST", path)
            }
        }
    }

    @Test fun rootInvitationAcceptanceShowsItsToastAndOpensTheAcceptedClub() {
        withRootApp(AppTab.Search) { fixture, vm ->
            val token = "root-invitation-fixture-token-0001"
            fixture.respond("POST", "/v1/club-invitations/$token/accept", body = clubResponse(fixture, vm))
            compose.runOnUiThread {
                vm.handleIntent(Intent(Intent.ACTION_VIEW, Uri.parse("bookclub://invite?token=$token")))
            }
            compose.onNode(hasText(copy.text("clubInviteJoinAction", language)) and hasClickAction()).performClick()
            compose.waitUntil(10_000) { vm.shellNavigation.path == listOf(AppRoute.Club(CLUB_ID)) }
            compose.onNode(hasText(copy.text("clubInviteJoinAction", language)) and hasClickAction()).assertDoesNotExist()
            compose.onNodeWithText(copy.text("clubJoinedToast", language, parameters = mapOf("clubName" to "Shared Readers")),
                useUnmergedTree = true)
                .assertIsDisplayed()
            assertEquals(1, fixture.requestCount("POST", "/v1/club-invitations/$token/accept"))
            assertNull(vm.invitationCoordinator.pendingInvitation)
        }
    }

    @Test fun awardViewAllReplacesTheBookPathAndBackReturnsToItsTab() {
        withLibrary { fixture, vm ->
            openBookAndWaitForExit(vm)
            showAward(fixture, vm)
            compose.onNode(hasText(copy.text("badgeAwardViewAll", language)) and hasClickAction()).performClick()
            compose.waitUntil(10_000) { vm.shellNavigation.path.lastOrNull() is AppRoute.Badges }
            assertEquals(listOf(AppRoute.Badges()), vm.shellNavigation.path)
            compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
            compose.onNodeWithTag("tab.library.content").assertIsDisplayed()
            assertTrue(vm.shellNavigation.path.isEmpty())
            assertEquals(1, fixture.requestCount("POST", "/v1/badges/first_book_added/seen"))
        }
    }

    @Test fun awardDismissalCompletingWhilePausedAdvancesOnResume() {
        withLibrary { fixture, vm ->
            showAward(fixture, vm)
            val click = compose.onNode(hasText(copy.text("badgeAwardViewAll", language)) and hasClickAction())
                .fetchSemanticsNode().config[SemanticsActions.OnClick].action
                ?: error("The actual award action must be clickable")
            compose.runOnUiThread { assertTrue(click()) }
            compose.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
            try {
                assertTrue("The real exit must still be pending when the Activity pauses", vm.badgesStore.isAwardPresented)
                compose.waitUntil(10_000) { !vm.badgesStore.isAwardPresented }
                // Commit the completed exit while inactive before changing the lifecycle again.
                compose.mainClock.advanceTimeByFrame()
                compose.waitForIdle()
                assertEquals("The exit callback completed while the Activity was paused", Lifecycle.State.STARTED,
                    compose.activity.lifecycle.currentState)
                assertEquals("The completed batch stays queued until the scene resumes", listOf("first_book_added"),
                    vm.badgesStore.awardQueue.map { it.id })
                assertTrue("View all remains deferred while the scene is inactive", vm.shellNavigation.path.isEmpty())
            } finally {
                compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
            }
            compose.waitUntil(10_000) {
                vm.badgesStore.awardQueue.isEmpty() && vm.shellNavigation.path == listOf(AppRoute.Badges())
            }
            assertEquals(1, fixture.requestCount("POST", "/v1/badges/first_book_added/seen"))
        }
    }

    @Test fun perkRevocationPrunesBuriedRoutesButRetainsAnUnlockedRetrospectiva() {
        withRootApp(AppTab.Library, configure = { fixture ->
            fixture.respond("GET", "/v1/entitlements", body = perksResponse(true))
            fixture.respond("GET", "/v1/retrospectiva/years", body = """{"years":[2025]}""")
        }) { fixture, vm ->
            compose.waitUntil(10_000) {
                vm.entitlementStore.snapshot?.perks?.advancedStats == true && vm.readingInsightsStore.canOpenRetrospectiva
            }
            compose.runOnUiThread {
                vm.openDetail(AppRoute.AdvancedStats)
                vm.openDetail(AppRoute.Retrospectiva)
                vm.openDetail(AppRoute.LibraryImport)
                vm.openDetail(AppRoute.Badges())
            }
            compose.waitForIdle()
            assertEquals(4, vm.shellNavigation.path.size)
            fixture.respond("GET", "/v1/entitlements", body = perksResponse(false))
            compose.runOnUiThread { vm.loadEntitlements(force = true) }
            compose.waitUntil(10_000) { vm.entitlementStore.snapshot?.perks?.advancedStats == false }
            compose.waitForIdle()
            assertEquals(listOf(AppRoute.Retrospectiva, AppRoute.Badges()), vm.shellNavigation.path)
            assertTrue(vm.readingInsightsStore.canOpenRetrospectiva)
            fixture.respond("GET", "/v1/retrospectiva/years", body = """{"years":[]}""")
            compose.runOnUiThread { vm.loadUnlockedRetrospectivaYears() }
            compose.waitUntil(10_000) { !vm.readingInsightsStore.canOpenRetrospectiva }
            compose.waitForIdle()
            assertEquals(listOf(AppRoute.Badges()), vm.shellNavigation.path)
        }
    }

    @Test fun clubOnlyMutationRefreshesStreakForTheMountedHomeRootOnly() {
        withRootApp(AppTab.Library, includeReadingGoalResponses = true) { fixture, vm ->
            compose.waitUntil(10_000) { vm.streakStore.isVisibleMonthLoaded }
            val club = clubResponse(fixture, vm)
            fixture.respond("POST", "/v1/clubs/$CLUB_ID/reopen", body = club)
            val libraryStatsReads = fixture.requestCount("GET", "/v1/reading-stats")
            val goalPath = "/v1/reading-goals/${vm.streakStore.today.year}"
            val libraryGoalReads = fixture.requestCount("GET", goalPath)
            lateinit var first: kotlinx.coroutines.Job
            compose.runOnUiThread { first = vm.taskScope.launch { vm.clubService.reopenClub(CLUB_ID, "library-reopen-fixture") } }
            compose.waitUntil(10_000) {
                first.isCompleted && fixture.requestCount("GET", goalPath) > libraryGoalReads && vm.readingGoalStore.loadingYears.isEmpty()
            }
            compose.waitForIdle()
            assertFalse(first.isCancelled)
            assertEquals("A badge-only Club command has no Home observer on Library", libraryStatsReads,
                fixture.requestCount("GET", "/v1/reading-stats"))
            compose.runOnUiThread { vm.selectTab(AppTab.Home) }
            compose.waitUntil(10_000) {
                fixture.requestCount("GET", "/v1/reading-stats") > libraryStatsReads && vm.streakStore.isVisibleMonthLoaded
            }
            compose.waitForIdle()
            val homeStatsReads = fixture.requestCount("GET", "/v1/reading-stats")
            val secondClub = "club-2"
            fixture.respond("POST", "/v1/clubs/$secondClub/reopen", body = club.replace(CLUB_ID, secondClub))
            lateinit var second: kotlinx.coroutines.Job
            compose.runOnUiThread { second = vm.taskScope.launch { vm.clubService.reopenClub(secondClub, "home-reopen-fixture") } }
            compose.waitUntil(10_000) {
                second.isCompleted && fixture.requestCount("GET", "/v1/reading-stats") > homeStatsReads
            }
            assertFalse(second.isCancelled)
            assertEquals(1, fixture.requestCount("POST", "/v1/clubs/$CLUB_ID/reopen"))
            assertEquals(1, fixture.requestCount("POST", "/v1/clubs/$secondClub/reopen"))
        }
    }

    private fun assertSignedOutAndCannotRestore(fixture: ReadingFixture, vm: SessionViewModel) {
        compose.waitUntil(10_000) { vm.state.value.session is SessionState.SignedOut }
        compose.onNodeWithTag("auth.landing").assertIsDisplayed()
        assertNull(vm.authService.currentUser)
        assertNull(vm.libraryStore.activeAccountID)
        val sessionReads = fixture.requestCount("GET", "/v1/auth/me")
        val restoredOwner = ViewModelStore()
        lateinit var restored: SessionViewModel
        try {
            compose.runOnUiThread {
                restored = fixture.newViewModel()
                restoredOwner.put("signed-out-restore", restored)
            }
            compose.waitUntil(10_000) { restored.state.value.session !is SessionState.Restoring }
            assertTrue("A new real session owner cannot restore cleared local credentials", restored.state.value.session is SessionState.SignedOut)
            assertEquals(sessionReads, fixture.requestCount("GET", "/v1/auth/me"))
        } finally {
            compose.runOnUiThread { restoredOwner.clear() }
        }
    }

    private fun clubResponse(fixture: ReadingFixture, vm: SessionViewModel): String {
        lateinit var request: kotlinx.coroutines.Job
        compose.runOnUiThread { request = vm.taskScope.launch { vm.clubService.club(CLUB_ID) } }
        compose.waitUntil(10_000) { request.isCompleted }
        assertFalse("The full Club fixture must pass its real strict transport decoder", request.isCancelled)
        return requireNotNull(fixture.lastResponseBody("GET", "/v1/clubs/$CLUB_ID"))
    }

    private fun showAward(fixture: ReadingFixture, vm: SessionViewModel) {
        fixture.respond("GET", "/v1/badges", body = """{"items":[{"id":"first_book_added","family":"first_events","title":"First book added","description":"Add your first book to your library.","threshold":null,"earnedAt":"2026-10-08T12:00:00Z","seenAt":null}],"families":[]}""")
        fixture.respond("POST", "/v1/badges/first_book_added/seen", body = """{"id":"first_book_added","seenAt":"2026-10-08T12:01:00Z"}""")
        compose.runOnUiThread { vm.loadBadges(force = true) }
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasText(copy.text("badgeAwardViewAll", language)) and hasClickAction())
                .fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNode(hasText(copy.text("badgeAwardViewAll", language)) and hasClickAction()).assertIsDisplayed()
    }

    private fun perksResponse(enabled: Boolean) = """{"perks":{"advancedStats":$enabled,"retrospectiva":$enabled,"libraryImport":$enabled},"account":{"limits":{"maxOpenOwnedClubs":7,"maxTotalMemberships":11}},"clubs":[]}"""

    private fun chooseYear(year: Int) {
        book().performScrollTo().performTouchInput { longClick() }
        compose.onNodeWithText(copy.plannedYearAction(language)).performClick()
        compose.onNodeWithText(copy.plannedYearOption(year)).performScrollTo().performClick()
    }
    private fun openBookAndWaitForExit(vm: SessionViewModel) {
        compose.runOnIdle { vm.openDetail(AppRoute.PersonalBook(USER_BOOK_ID)) }
        compose.onNodeWithTag("book.details.open").assertExists()
        compose.waitForIdle()
        compose.onNodeWithTag("tab.library.content").assertDoesNotExist()
    }
    private fun book() = compose.onNode(hasText("The Shared Book") and hasClickAction())

    private fun withLibrary(block: (ReadingFixture, SessionViewModel) -> Unit) {
        withRootApp(AppTab.Library, block = block)
    }

    private fun withRootApp(
        initialTab: AppTab,
        includeSearchAddResponses: Boolean = false,
        includeReadingGoalResponses: Boolean = false,
        configure: (ReadingFixture) -> Unit = {},
        block: (ReadingFixture, SessionViewModel) -> Unit,
    ) {
        val fixture = ReadingFixture(
            compose.activity,
            existingRecord = false,
            failCompletion = false,
            includeSearchAddResponses = includeSearchAddResponses,
            includeReadingGoalResponses = includeReadingGoalResponses,
        )
        val owner = ViewModelStore()
        lateinit var vm: SessionViewModel
        configure(fixture)
        compose.runOnUiThread {
            vm = fixture.newViewModel()
            owner.put("navigation-runtime", vm)
            vm.setLanguage(language)
        }
        try {
            compose.waitUntil(20_000) { vm.libraryStore.book(USER_BOOK_ID) != null && vm.state.value.session is SessionState.Authenticated }
            compose.runOnUiThread {
                vm.selectTab(initialTab)
                compose.activity.setContent {
                    val state by vm.state.collectAsState()
                    val actions = remember { vm.bookclubActions() }
                    BookclubTheme {
                        BookclubApp(state = state, copy = copy, actions = actions,
                            readingGoalStore = vm.readingGoalStore, entitlementStore = vm.entitlementStore,
                            readingInsightsStore = vm.readingInsightsStore, libraryImportStore = vm.libraryImportStore,
                            streakStore = vm.streakStore, libraryStore = vm.libraryStore, clubService = vm.clubService,
                            bookSearchService = vm.bookSearchService, searchModel = vm.searchModel,
                            invitationCoordinator = vm.invitationCoordinator, navigation = vm.shellNavigation,
                            bookCommunityServices = vm.bookCommunityServices, accountModel = vm.accountTabViewModel,
                            appSettings = vm.appSettings, authService = vm.authService, taskScope = vm.taskScope,
                            routeStates = vm.routeStates, badgesStore = vm.badgesStore, pushSettingsModel = vm.pushSettingsModel,
                            onSignOut = vm::signOutAccount)
                    }
                }
            }
            when (initialTab) {
                AppTab.Library -> compose.onNodeWithTag("tab.library.content").assertIsDisplayed()
                AppTab.Search -> compose.onNodeWithTag("tab.search.content").assertIsDisplayed()
                else -> compose.onNodeWithTag("shell").assertIsDisplayed()
            }
            block(fixture, vm)
        } finally {
            fixture.releasePlannedYearResponse()
            compose.runOnUiThread { owner.clear() }
            fixture.close()
        }
    }
}
