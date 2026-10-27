package com.bookclub.app.app

import android.app.Activity
import android.app.Instrumentation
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
import androidx.test.platform.app.InstrumentationRegistry
import com.bookclub.app.bookclubActions
import com.bookclub.app.MainActivity
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.reactions.ReactionsRoute
import com.bookclub.app.core.product.reactions.ReactionsScope
import com.bookclub.app.core.copy.plannedYearAction
import com.bookclub.app.core.copy.plannedYearFailed
import com.bookclub.app.core.copy.plannedYearOption
import com.bookclub.app.feature.library.store.book
import com.bookclub.app.feature.clubs.services.reopenClub
import com.bookclub.app.feature.clubs.services.club
import com.bookclub.app.ui.theme.BookclubTheme
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonArray
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** Actual shell/Library callbacks, retained view state, and held authenticated HTTP responses. */
class NativeNavigationTransitionAndroidRuntimeTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val copy get() = ProductCopy.load(compose.activity)
    private val language = ProductLanguage.EnglishUS
    private val RESTRICTED_CLUB_NAME = "Private Club Identity Sentinel"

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

    @Test fun clubCreationCompletesAfterLeavingForm() {
        withRootApp(AppTab.Clubs) { fixture, vm ->
            val path = "/v1/clubs"
            val newID = "created-club-1"
            val club = JsonObject(Json.parseToJsonElement(clubResponse(fixture, vm)).jsonObject +
                mapOf("id" to JsonPrimitive(newID), "name" to JsonPrimitive("New Reading Room")))
            fixture.respond("POST", path, code = 201, body = club.toString())
            fixture.holdResponse("POST", path)
            try {
                compose.runOnIdle { vm.openDetail(AppRoute.CreateClub) }
                compose.onNodeWithTag("club.create.name").performScrollTo().performTextInput("New Reading Room")
                compose.onNodeWithTag("club.create.submit").performScrollTo().performClick()
                compose.waitUntil(10_000) { fixture.requestCount("POST", path) == 1 }
                compose.runOnIdle { vm.closeDetail() }
                compose.waitUntil(10_000) { vm.shellNavigation.path.isEmpty() }
                compose.waitForIdle()
                compose.onNodeWithTag("club.create.name").assertDoesNotExist()
                fixture.releaseResponse("POST", path)
                compose.waitUntil(10_000) { vm.libraryStore.clubs.any { it.id == newID } }
                assertTrue("A late creation must not redirect a reader who left the form", vm.shellNavigation.path.isEmpty())
                assertEquals(1, fixture.requestCount("POST", path))
            } finally {
                fixture.releaseResponse("POST", path)
            }
        }
    }

    @Test fun pastReadDecisionCompletesAfterDismissingSheet() {
        withRootApp(AppTab.Clubs) { fixture, vm ->
            val path = "$PAST_READ_REVIEWS_PATH/$CLUB_BOOK_ID"
            fun review(pending: Boolean) = """{"clubBookId":"$CLUB_BOOK_ID","membershipId":"membership-1","outcome":"${if (pending) "read" else "not_read"}","pendingReview":$pending,"readingRecordId":null,"readOn":null,"pastReadAt":"2026-08-16T00:00:00Z","book":{"id":"$BOOK_ID","title":"Past reading"}}"""
            fixture.respond("GET", PAST_READ_REVIEWS_PATH, body = """{"page":1,"limit":100,"hasNextPage":false,"reviews":[${review(true)}]}""")
            fixture.respond("POST", path, body = review(false))
            fixture.holdResponse("POST", path)
            try {
                compose.runOnIdle { vm.openDetail(AppRoute.Club(CLUB_ID)) }
                compose.waitUntil(10_000) { compose.onAllNodesWithText(copy.text("clubPastReadReviewAction", language)).fetchSemanticsNodes().isNotEmpty() }
                compose.onNode(hasText(copy.text("clubPastReadReviewAction", language)) and hasClickAction()).performScrollTo().performClick()
                compose.onNodeWithText(copy.text("clubPastReadReviewNotRead", language)).performScrollTo().performClick()
                compose.waitUntil(10_000) { fixture.requestCount("POST", path) == 1 }
                compose.onNodeWithText(copy.text("cancelAction", language)).performClick()
                compose.waitForIdle()
                compose.onNodeWithText(copy.text("clubPastReadReviewNotRead", language)).assertDoesNotExist()
                val beforeReload = fixture.requestCount("GET", "/v1/user-books")
                fixture.respond("GET", PAST_READ_REVIEWS_PATH, body = EMPTY_PAST_READ_REVIEWS_RESPONSE)
                fixture.releaseResponse("POST", path)
                compose.waitUntil(10_000) { fixture.requestCount("GET", "/v1/user-books") > beforeReload }
                assertEquals(1, fixture.requestCount("POST", path))
            } finally {
                fixture.releaseResponse("POST", path)
            }
        }
    }

    @Test fun reactionDeleteCompletesAfterLeavingReactions() {
        withRootApp(AppTab.Library, existingRecord = true) { fixture, vm ->
            val listPath = "/v1/user-books/$USER_BOOK_ID/reactions"
            val deletePath = "/v1/user-books/$USER_BOOK_ID/pages/12/reactions/reaction-1"
            val reaction = """{"reactionId":"reaction-1","ownerUserBookId":"$USER_BOOK_ID","bookPage":12,"content":{"kind":"emoji","emoji":"📚"},"visibility":"private","clubBookIds":[],"createdAt":"2026-10-26T12:00:00Z","updatedAt":"2026-10-26T12:00:00Z"}"""
            fixture.respond("GET", listPath, body = """{"items":[$reaction],"page":1,"limit":100,"hasNextPage":false}""")
            fixture.respond("DELETE", deletePath, code = 204, body = "")
            fixture.holdResponse("DELETE", deletePath)
            try {
                compose.runOnIdle { vm.openDetail(AppRoute.Reactions(ReactionsRoute(userBookId = USER_BOOK_ID, initialScope = ReactionsScope.Yours))) }
                compose.waitUntil(10_000) { fixture.requestCount("GET", listPath) > 0 }
                val page = copy.text("reactionsPage", language, parameters = mapOf("page" to "12"))
                compose.onNodeWithText(page).performScrollTo().performClick()
                compose.onNodeWithContentDescription("${copy.text("reactionsYou", language)}, $page").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
                compose.onNodeWithText(copy.text("reactionsDeleteAction", language)).performClick()
                compose.onNodeWithText(copy.text("reactionsDeleteTitle", language)).assertIsDisplayed()
                compose.onNodeWithText(copy.text("reactionsDeleteAction", language)).performClick()
                compose.waitUntil(10_000) { fixture.requestCount("DELETE", deletePath) == 1 }
                val beforeRefresh = fixture.requestCount("GET", listPath)
                fixture.respond("GET", listPath, body = """{"items":[],"page":1,"limit":100,"hasNextPage":false}""")
                compose.runOnIdle { vm.closeDetail() }
                compose.waitUntil(10_000) { vm.shellNavigation.path.isEmpty() }
                compose.waitForIdle()
                compose.onNodeWithText(page).assertDoesNotExist()
                fixture.releaseResponse("DELETE", deletePath)
                compose.waitUntil(10_000) { fixture.requestCount("GET", listPath) > beforeRefresh }
                compose.runOnIdle { vm.openDetail(AppRoute.Reactions(ReactionsRoute(userBookId = USER_BOOK_ID, initialScope = ReactionsScope.Yours))) }
                compose.waitUntil(10_000) { compose.onAllNodesWithText(copy.text("reactionsEmptyTitle", language)).fetchSemanticsNodes().isNotEmpty() }
                compose.onNodeWithText(page).assertDoesNotExist()
                assertEquals(1, fixture.requestCount("DELETE", deletePath))
            } finally {
                fixture.releaseResponse("DELETE", deletePath)
            }
        }
    }

    @Test fun ratingSaveCompletesAfterLeavingPersonalBook() {
        withRootApp(AppTab.Library, existingRecord = true) { fixture, vm ->
            val path = "/v1/user-books/$USER_BOOK_ID"
            val initialBook = Json.parseToJsonElement(requireNotNull(fixture.lastResponseBody("GET", "/v1/user-books")))
                .jsonObject.getValue("items").jsonArray.first().toString()
            fixture.respond("PATCH", path, body = initialBook.replace("\"rating\":null", "\"rating\":4.0"))
            fixture.holdResponse("PATCH", path)
            try {
                compose.runOnIdle { vm.openDetail(AppRoute.PersonalBook(USER_BOOK_ID)) }
                compose.onNodeWithContentDescription(copy.text("bookRatingTitle", language))
                    .performScrollTo().performSemanticsAction(SemanticsActions.SetProgress) { it(4f) }
                compose.waitUntil(10_000) { fixture.requestCount("PATCH", path) == 1 }
                compose.runOnIdle { vm.closeDetail() }
                compose.waitUntil(10_000) { vm.shellNavigation.path.isEmpty() }
                compose.waitForIdle()
                compose.onNodeWithTag("book.details.open").assertDoesNotExist()
                assertNull(vm.libraryStore.book(USER_BOOK_ID)?.userBook?.rating)
                fixture.releaseResponse("PATCH", path)
                compose.waitUntil(10_000) { vm.libraryStore.book(USER_BOOK_ID)?.userBook?.rating == 4.0 }
                assertEquals(1, fixture.requestCount("PATCH", path))
            } finally {
                fixture.releaseResponse("PATCH", path)
            }
        }
    }

    @Test fun progressSaveCompletesAfterThePageSheetIsDismissed() {
        withRootApp(AppTab.Library, existingRecord = true) { fixture, vm ->
            val path = "/v1/reading-records/$RECORD_ID/progress"
            fixture.holdResponse("POST", path)
            try {
                compose.runOnIdle { vm.openDetail(AppRoute.PersonalBook(USER_BOOK_ID)) }
                compose.onNodeWithTag("reading.progress.open").performScrollTo().performClick()
                compose.onNodeWithText("+10").performClick()
                compose.onNodeWithTag("reading.progress.save").performScrollTo().performClick()
                compose.waitUntil(10_000) { fixture.requestCount("POST", path) == 1 }

                compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
                compose.waitUntil(10_000) {
                    compose.onAllNodesWithTag("reading.progress.sheet").fetchSemanticsNodes().isEmpty()
                }
                assertEquals(11L, vm.libraryStore.book(USER_BOOK_ID)?.currentPage)
                fixture.releaseResponse("POST", path)

                compose.waitUntil(10_000) { vm.libraryStore.book(USER_BOOK_ID)?.currentPage == 21L }
                assertEquals(21, fixture.progressRequestPage())
                assertEquals(1, fixture.requestCount("POST", path))
            } finally {
                fixture.releaseResponse("POST", path)
            }
        }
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

    @Test fun awardWaitsUntilTheRemoveBookConfirmationCloses() {
        withLibrary { fixture, vm ->
            openBookAndWaitForExit(vm)
            compose.onNodeWithContentDescription(copy.text("bookMoreActions", language)).performClick()
            compose.onNodeWithText(copy.text("bookRemove", language)).performClick()
            compose.onNodeWithText(copy.text("bookRemoveTitle", language)).assertIsDisplayed()

            fixture.respond("GET", "/v1/badges", body = """{"items":[{"id":"first_book_added","family":"first_events","title":"First book added","description":"Add your first book to your library.","threshold":null,"earnedAt":"2026-10-08T12:00:00Z","seenAt":null}],"families":[]}""")
            fixture.respond("POST", "/v1/badges/first_book_added/seen", body = """{"id":"first_book_added","seenAt":"2026-10-08T12:01:00Z"}""")
            compose.runOnUiThread { vm.loadBadges(force = true) }
            compose.waitUntil(10_000) { vm.badgesStore.isAwardPresented }
            compose.mainClock.advanceTimeBy(500)
            compose.waitForIdle()

            compose.onNodeWithText(copy.text("bookRemoveTitle", language)).assertIsDisplayed()
            compose.onNode(hasText(copy.text("badgeAwardViewAll", language)) and hasClickAction()).assertDoesNotExist()
            assertEquals(0, fixture.requestCount("POST", "/v1/badges/first_book_added/seen"))

            compose.onNodeWithText(copy.text("bookCancel", language)).performClick()
            compose.waitUntil(10_000) {
                compose.onAllNodes(hasText(copy.text("badgeAwardViewAll", language)) and hasClickAction())
                    .fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNode(hasText(copy.text("badgeAwardViewAll", language)) and hasClickAction()).assertIsDisplayed()
            compose.waitUntil(10_000) { fixture.requestCount("POST", "/v1/badges/first_book_added/seen") == 1 }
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

    @Test fun restrictedClubReactionsRenderNeutralIdentityInsteadOfRawTransportName() {
        withRootApp(AppTab.Clubs) { fixture, vm ->
            fixture.respond("GET", "/v1/clubs/$CLUB_ID", body = restrictedClubResponse(fixture, vm))
            val reactionsPath = "/v1/clubs/$CLUB_ID/club-books/$CLUB_BOOK_ID/reactions"
            fixture.respond("GET", reactionsPath, body = """{"items":[],"page":1,"limit":100,"hasNextPage":false}""")
            compose.runOnIdle {
                vm.openDetail(AppRoute.Reactions(ReactionsRoute(clubId = CLUB_ID, clubBookId = CLUB_BOOK_ID, initialScope = ReactionsScope.Club)))
            }
            compose.waitUntil(10_000) { fixture.requestCount("GET", reactionsPath) > 0 }
            compose.waitUntil(10_000) {
                compose.onAllNodesWithText("Club unavailable", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Club unavailable", useUnmergedTree = true).assertIsDisplayed()
            compose.onAllNodesWithText(RESTRICTED_CLUB_NAME, useUnmergedTree = true).assertCountEquals(0)
            assertTrue("The display guard must not redact the transport/editing projection",
                requireNotNull(fixture.lastResponseBody("GET", "/v1/clubs/$CLUB_ID")).contains(RESTRICTED_CLUB_NAME))
        }
    }

    @Test fun restrictedClubInvitationSharesNeutralIdentityThroughActualNativeIntent() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val shared = AtomicReference<Intent?>()
        val monitor = object : Instrumentation.ActivityMonitor() {
            override fun onStartActivity(intent: Intent): Instrumentation.ActivityResult? {
                if (intent.action != Intent.ACTION_CHOOSER) return null
                @Suppress("DEPRECATION")
                val send = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                if (send?.action != Intent.ACTION_SEND) return null
                shared.set(Intent(send))
                // Observe the production chooser payload without sending to an external recipient.
                return Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null)
            }
        }
        instrumentation.addMonitor(monitor)
        try {
            withRootApp(AppTab.Clubs) { fixture, vm ->
                fixture.respond("GET", "/v1/clubs/$CLUB_ID", body = restrictedClubResponse(fixture, vm))
                val invitationPath = "/v1/clubs/$CLUB_ID/invitations"
                val shareURL = "https://bookclub.example/invite/restricted-identity-proof"
                fixture.respond("POST", invitationPath, code = 201, body = """{"invitation":{"id":"invite-restricted-1","clubId":"$CLUB_ID","creatorMembershipId":"membership-1","acceptedMembershipId":null,"expiresAt":"2026-11-01T12:00:00Z","closedAt":null,"closeReason":null,"createdAt":"2026-10-26T12:00:00Z","status":"open"},"token":"restricted-identity-proof-token","shareUrl":"$shareURL"}""")
                compose.runOnIdle { vm.openDetail(AppRoute.Club(CLUB_ID)) }
                compose.waitUntil(10_000) {
                    compose.onAllNodesWithTag("club.invite.open").fetchSemanticsNodes().isNotEmpty()
                }
                compose.onNodeWithTag("club.invite.open").performClick()
                compose.onNodeWithText(copy.text("clubInviteCreate", language)).performScrollTo().performClick()
                compose.waitUntil(10_000) { fixture.requestCount("POST", invitationPath) == 1 }
                compose.waitUntil(10_000) {
                    compose.onAllNodesWithText(copy.text("clubInviteShare", language)).fetchSemanticsNodes().isNotEmpty()
                }
                compose.onNodeWithText(copy.text("clubInviteShare", language)).performScrollTo().performClick()
                compose.waitUntil(10_000) { shared.get() != null }
                val send = requireNotNull(shared.get())
                assertEquals("text/plain", send.type)
                assertEquals("Bookclub invite for Club unavailable", send.getStringExtra(Intent.EXTRA_SUBJECT))
                assertEquals("Join Club unavailable on Bookclub.\n$shareURL", send.getStringExtra(Intent.EXTRA_TEXT))
                assertEquals(1, fixture.requestCount("POST", invitationPath))
            }
        } finally {
            instrumentation.removeMonitor(monitor)
        }
    }

    private fun restrictedClubResponse(fixture: ReadingFixture, vm: SessionViewModel): String {
        val fields = Json.parseToJsonElement(clubResponse(fixture, vm)).jsonObject.toMutableMap()
        fields["name"] = JsonPrimitive(RESTRICTED_CLUB_NAME)
        fields["isRestricted"] = JsonPrimitive(true)
        return JsonObject(fields).toString()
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
        existingRecord: Boolean = false,
        configure: (ReadingFixture) -> Unit = {},
        block: (ReadingFixture, SessionViewModel) -> Unit,
    ) {
        val fixture = ReadingFixture(
            compose.activity,
            existingRecord = existingRecord,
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
