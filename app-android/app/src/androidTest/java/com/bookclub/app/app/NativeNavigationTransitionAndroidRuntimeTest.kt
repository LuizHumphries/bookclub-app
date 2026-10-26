package com.bookclub.app.app

import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelStore
import com.bookclub.app.bookclubActions
import com.bookclub.app.MainActivity
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.copy.plannedYearAction
import com.bookclub.app.core.copy.plannedYearFailed
import com.bookclub.app.core.copy.plannedYearOption
import com.bookclub.app.feature.library.store.book
import com.bookclub.app.ui.theme.BookclubTheme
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
        compose.onNodeWithText(title).assertIsDisplayed()
        assertEquals(expectedAddCount, fixture.requestCount("POST", "/v1/user-books"))
    }

    private fun selectListAndTitleSort() {
        compose.onNodeWithContentDescription(copy.text("libraryListView", language)).performClick()
        compose.onNodeWithContentDescription(copy.text("librarySortLabel", language)).performClick()
        compose.onNodeWithText(copy.text("librarySortTitleZA", language)).performClick()
    }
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
        block: (ReadingFixture, SessionViewModel) -> Unit,
    ) {
        val fixture = ReadingFixture(
            compose.activity,
            existingRecord = false,
            failCompletion = false,
            includeSearchAddResponses = includeSearchAddResponses,
        )
        val owner = ViewModelStore()
        lateinit var vm: SessionViewModel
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
                else -> error("Unsupported runtime test tab: $initialTab")
            }
            block(fixture, vm)
        } finally {
            fixture.releasePlannedYearResponse()
            compose.runOnUiThread { owner.clear() }
            fixture.close()
        }
    }
}
