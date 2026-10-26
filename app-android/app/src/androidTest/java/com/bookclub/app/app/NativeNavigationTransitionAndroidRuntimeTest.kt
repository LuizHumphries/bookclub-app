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

    @Test fun outgoingLibraryClickCannotRedirectTheNewRouteDuringAnimation() {
        withLibrary { _, vm ->
            val oldClick = book().fetchSemanticsNode().config[SemanticsActions.OnClick].action
            assertNotNull(oldClick)
            compose.mainClock.autoAdvance = false
            try {
                compose.runOnIdle { vm.openDetail(AppRoute.PersonalBook(USER_BOOK_ID)) }
                compose.mainClock.advanceTimeByFrame()
                compose.runOnIdle { vm.openDetail(AppRoute.BookDetails(USER_BOOK_ID)) }
                compose.mainClock.advanceTimeByFrame()
                compose.runOnIdle {
                    oldClick!!.invoke()
                    assertEquals(AppRoute.BookDetails(USER_BOOK_ID), vm.shellNavigation.path.last())
                }
            } finally {
                compose.mainClock.autoAdvance = true
            }
        }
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
        val fixture = ReadingFixture(compose.activity, existingRecord = false, failCompletion = false)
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
                vm.selectTab(AppTab.Library)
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
            compose.onNodeWithTag("tab.library.content").assertIsDisplayed()
            block(fixture, vm)
        } finally {
            fixture.releasePlannedYearResponse()
            compose.runOnUiThread { owner.clear() }
            fixture.close()
        }
    }
}
