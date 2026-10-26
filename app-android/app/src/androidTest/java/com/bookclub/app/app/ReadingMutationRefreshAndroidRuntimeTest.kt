package com.bookclub.app.app

import android.view.KeyEvent
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bookclub.app.MainActivity
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.ui.theme.BookclubTheme
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.userbook.ReadingStatus



/**
 * Exercises the real Android session wiring against a deterministic in-process HTTP seam.
 * The seam keeps the response projections stateful so the assertions observe convergence
 * after the accepted mutation, rather than only checking that a command was dispatched.
 */
@RunWith(AndroidJUnit4::class)
class ReadingMutationRefreshAndroidRuntimeTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Test
    fun acceptedPageUpdatesPersonalBookAndRefreshesLoadedClubProjections() = runBlocking {
        val fixture = ReadingFixture(context, existingRecord = true, failCompletion = false)
        val viewModelHandle = newViewModel(fixture)
        val viewModel = viewModelHandle.viewModel
        try {
            awaitInitialProduct(viewModel)
            awaitState(viewModel, "past-read reviews request settled") { state ->
                state.product.clubs.pastReadReviewStates[CLUB_ID] in setOf(
                    PastReadReviewsLoadState.Loaded,
                    PastReadReviewsLoadState.Failed,
                )
            }
            assertEquals(1, fixture.requestCount("GET", PAST_READ_REVIEWS_PATH))
            assertEquals(
                EMPTY_PAST_READ_REVIEWS_RESPONSE,
                fixture.lastResponseBody("GET", PAST_READ_REVIEWS_PATH),
            )

            runOnMain { viewModel.openDetail(AppRoute.ClubBook(CLUB_ID, CLUB_BOOK_ID)) }
            awaitState(viewModel, "Club detail and shared vault") { state ->
                state.product.clubs.snapshots[CLUB_ID]?.books?.any { it.id == CLUB_BOOK_ID } == true &&
                    SHARED_KEY in state.product.clubs.sharedEntries &&
                    CLUB_ID !in state.product.clubs.loadingClubIds &&
                    SHARED_KEY !in state.product.clubs.sharedLoadingKeys &&
                    state.product.clubs.pastReadReviewStates[CLUB_ID] == PastReadReviewsLoadState.Loaded &&
                    state.product.clubs.pastReadReviews[CLUB_ID].orEmpty().none { it.pendingReview }
            }

            val summaryRequestsBefore = fixture.requestCount("GET", "/v1/clubs")
            val snapshotRequestsBefore = fixture.requestCount("GET", "/v1/clubs/$CLUB_ID")
            val sharedRequestsBefore = fixture.requestCount(
                "GET",
                "/v1/clubs/$CLUB_ID/club-books/$CLUB_BOOK_ID/shared",
            )
            val annotationRequestsBefore = fixture.requestCount(
                "GET",
                "/v1/clubs/$CLUB_ID/club-books/$CLUB_BOOK_ID/annotations",
            )
            val roundRequestsBefore = fixture.requestCount(
                "GET",
                "/v1/clubs/$CLUB_ID/shared-reading-rounds",
            )

            runOnMain { viewModel.updateBookPage(USER_BOOK_ID, EXPECTED_PAGE, finish = false) }

            val refreshed = awaitState(viewModel, "accepted page and Club refresh") { state ->
                val entry = state.product.library.entries.firstOrNull { it.id == USER_BOOK_ID }
                val summary = state.product.clubs.summaries[CLUB_ID]
                val snapshot = state.product.clubs.snapshots[CLUB_ID]
                val round = state.product.clubs.sharedReadingRounds[CLUB_ID]
                    ?.firstOrNull { it.id == "round-1" }
                val sharedEntry = state.product.clubs.sharedEntries[SHARED_KEY]
                    ?.firstOrNull { it.membershipId == "other-membership" }
                entry?.currentPage == EXPECTED_PAGE &&
                    summary?.viewerReading?.trackedPages == EXPECTED_PAGE &&
                    snapshot?.readings?.firstOrNull { it.id == "club-reading-1" }?.trackedPages == EXPECTED_PAGE &&
                    round?.readings?.firstOrNull { it.id == "club-reading-1" }?.trackedPages == EXPECTED_PAGE &&
                    sharedEntry?.trackedPages == EXPECTED_PAGE &&
                    state.product.library.mutatingIds.isEmpty() &&
                    state.product.library.operationErrors.isEmpty() &&
                    !state.product.library.isLoading &&
                    !state.product.clubs.isLoadingList &&
                    CLUB_ID !in state.product.clubs.loadingClubIds &&
                    SHARED_KEY !in state.product.clubs.sharedLoadingKeys &&
                    CLUB_ID !in state.product.clubs.sharedReadingLoadingClubIds &&
                    state.product.clubs.pastReadReviewStates[CLUB_ID] == PastReadReviewsLoadState.Loaded &&
                    state.product.clubs.pastReadReviews[CLUB_ID].orEmpty().none { it.pendingReview }
            }

            val entry = requireNotNull(refreshed.product.library.entries.first { it.id == USER_BOOK_ID })
            assertEquals(EXPECTED_PAGE, entry.currentPage)
            assertEquals(0, fixture.requestCount("POST", "/v1/user-books/$USER_BOOK_ID/reading-records"))
            assertEquals(1, fixture.requestCount("POST", "/v1/reading-records/$RECORD_ID/progress"))
            assertEquals(
                EXPECTED_PAGE,
                fixture.progressRequestPage(),
            )

            // The state became current through the mutation's automatic refresh fan-out.
            assertTrue(fixture.requestCount("GET", "/v1/clubs") > summaryRequestsBefore)
            assertTrue(fixture.requestCount("GET", "/v1/clubs/$CLUB_ID") > snapshotRequestsBefore)
            assertTrue(
                fixture.requestCount(
                    "GET",
                    "/v1/clubs/$CLUB_ID/club-books/$CLUB_BOOK_ID/shared",
                ) > sharedRequestsBefore,
            )
            assertTrue(
                fixture.requestCount(
                    "GET",
                    "/v1/clubs/$CLUB_ID/club-books/$CLUB_BOOK_ID/annotations",
                ) > annotationRequestsBefore,
            )
            assertTrue(
                fixture.requestCount("GET", "/v1/clubs/$CLUB_ID/shared-reading-rounds") > roundRequestsBefore,
            )
        } finally {
            runOnMain { viewModelHandle.store.clear() }
            fixture.close()
        }
    }

    @Test
    fun acceptedProgressSurvivesSeparateCompleteFailureWithoutRepostingProgress() = runBlocking {
        val fixture = ReadingFixture(
            context,
            existingRecord = true,
            failCompletion = true,
            failClubRefreshAfterMutation = true,
        )
        val viewModelHandle = newViewModel(fixture)
        val viewModel = viewModelHandle.viewModel
        try {
            awaitInitialProduct(viewModel)

            runOnMain { viewModel.updateBookPage(USER_BOOK_ID, EXPECTED_PAGE, finish = true) }

            val failed = awaitState(viewModel, "accepted progress and failed completion") { state ->
                val entry = state.product.library.entries.firstOrNull { it.id == USER_BOOK_ID }
                entry?.currentPage == EXPECTED_PAGE &&
                    entry.status == com.bookclub.app.core.product.userbook.ReadingStatus.Reading &&
                    USER_BOOK_ID in state.product.library.operationErrors &&
                    USER_BOOK_ID !in state.product.library.mutatingIds &&
                    !state.product.library.isLoading &&
                    !state.product.clubs.isLoadingList &&
                    state.product.clubs.detailErrors[CLUB_ID] != null
            }

            // Let any concurrent refresh callbacks settle before checking for an accidental
            // second progress write.
            delay(200)
            val entry = requireNotNull(failed.product.library.entries.first { it.id == USER_BOOK_ID })
            assertEquals(EXPECTED_PAGE, entry.currentPage)
            assertEquals(com.bookclub.app.core.product.userbook.ReadingStatus.Reading, entry.status)
            assertEquals(0, fixture.requestCount("POST", "/v1/user-books/$USER_BOOK_ID/reading-records"))
            assertEquals(1, fixture.requestCount("POST", "/v1/reading-records/$RECORD_ID/progress"))
            assertEquals(1, fixture.requestCount("POST", "/v1/reading-records/$RECORD_ID/complete"))
            assertEquals(EXPECTED_PAGE, fixture.progressRequestPage())
            assertEquals(1, fixture.completeAttempts)
        } finally {
            runOnMain { viewModelHandle.store.clear() }
            fixture.close()
        }
    }

    @Test
    fun clubSettingsDraftSurvivesRulesAndDeleteCancelUntilExplicitCancel() = runBlocking {
        val fixture = ReadingFixture(context, existingRecord = true, failCompletion = false)
        val viewModelHandle = newViewModel(fixture)
        val viewModel = viewModelHandle.viewModel
        val clubPatchPath = "/v1/clubs/$CLUB_ID"
        try {
            awaitInitialProduct(viewModel)
            runOnMain { viewModel.loadClub(CLUB_ID) }
            awaitState(viewModel, "Club settings projection") { state ->
                state.product.clubs.snapshots.containsKey(CLUB_ID) &&
                    CLUB_ID !in state.product.clubs.loadingClubIds
            }

            val copy = ProductCopy.load(context)
            val actions = BookclubActions(
                showSheet = viewModel::showSheet,
                dismissSheet = viewModel::dismissSheet,
                updateClubSettingsDraft = viewModel::updateClubSettingsDraft,
                updateClubSettings = viewModel::updateClubSettings,
                deleteClub = viewModel::deleteClub,
            )
            val activityScenario = ActivityScenario.launch(MainActivity::class.java)
            try {
                activityScenario.onActivity { activity ->
                    activity.setContent {
                        val state by viewModel.state.collectAsState()
                        BookclubTheme {
                            BookclubApp(
                                state = state,
                                copy = copy,
                                actions = actions,
                                readingGoalStore = viewModel.readingGoalStore,
                                entitlementStore = viewModel.entitlementStore,
                                readingInsightsStore = viewModel.readingInsightsStore,
                                libraryImportStore = viewModel.libraryImportStore,
                                accountModel = viewModel.accountTabViewModel,
                                pushSettingsModel = viewModel.pushSettingsModel,
                                appSettings = viewModel.appSettings,
                                authService = viewModel.authService,
                                taskScope = viewModel.taskScope,
                                badgesStore = viewModel.badgesStore,
                                onSignOut = viewModel::signOutAccount,
                            )
                        }
                    }
                }
                runOnMain { actions.showSheet(ProductSheet.ClubSettings(CLUB_ID)) }
                val opened = awaitState(viewModel, "Club settings sheet and draft") { state ->
                    state.product.sheet == ProductSheet.ClubSettings(CLUB_ID) &&
                        state.product.clubs.settingsDraft?.clubId == CLUB_ID &&
                        state.age.age != null
                }
                awaitResourceId("club.settings.name")
                val originalDraft = requireNotNull(opened.product.clubs.settingsDraft)
                val editedDraft = originalDraft.copy(
                    name = "Edited Reading Room",
                    description = "Updated draft description",
                    nameWasEdited = true,
                    descriptionWasEdited = true,
                    allowsReadingImport = false,
                    readingMode = "free_choice",
                    sharedReadingDurationDays = 31,
                    lateJoinPolicy = "wait_for_next",
                    avatarPreset = "book-04",
                    avatarPresetWasEdited = true,
                )
                runOnMain {
                    var draft = originalDraft.copy(name = editedDraft.name, nameWasEdited = true)
                    actions.updateClubSettingsDraft(draft)
                    draft = draft.copy(
                        description = editedDraft.description,
                        descriptionWasEdited = true,
                    )
                    actions.updateClubSettingsDraft(draft)
                    draft = draft.copy(allowsReadingImport = editedDraft.allowsReadingImport)
                    actions.updateClubSettingsDraft(draft)
                    draft = draft.copy(readingMode = editedDraft.readingMode)
                    actions.updateClubSettingsDraft(draft)
                    draft = draft.copy(
                        sharedReadingDurationDays = editedDraft.sharedReadingDurationDays,
                    )
                    actions.updateClubSettingsDraft(draft)
                    draft = draft.copy(lateJoinPolicy = editedDraft.lateJoinPolicy)
                    actions.updateClubSettingsDraft(draft)
                    draft = draft.copy(avatarPreset = "book-04", avatarPresetWasEdited = true)
                    actions.updateClubSettingsDraft(draft)
                }
                val edited = awaitState(viewModel, "edited Club settings and staged image") { state ->
                    state.product.clubs.settingsDraft == editedDraft
                }
                val stagedDraft = requireNotNull(edited.product.clubs.settingsDraft)

                runOnMain { actions.showSheet(ProductSheet.ClubRulesInfo) }
                awaitState(viewModel, "Rules sheet over Club settings") { state ->
                    state.product.sheet == ProductSheet.ClubRulesInfo &&
                        state.product.clubs.settingsDraft == editedDraft
                }
                pressBackUntilSheet(viewModel, ProductSheet.ClubSettings(CLUB_ID))
                val returnedFromRules = awaitState(viewModel, "Back to Club settings") { state ->
                    state.product.sheet == ProductSheet.ClubSettings(CLUB_ID) &&
                        state.product.clubs.settingsDraft == stagedDraft
                }
                assertEquals(editedDraft, returnedFromRules.product.clubs.settingsDraft)
                assertEquals(0, fixture.requestCount("PATCH", clubPatchPath))

                runOnMain { actions.showSheet(ProductSheet.ClubDelete(CLUB_ID)) }
                awaitState(viewModel, "nested Club delete confirmation") { state ->
                    state.product.sheet == ProductSheet.ClubDelete(CLUB_ID) &&
                        state.product.clubs.settingsDraft == editedDraft
                }
                runOnMain { actions.dismissSheet() }
                val returnedFromDeleteCancel = awaitState(viewModel, "delete cancel returns to settings") { state ->
                    state.product.sheet == ProductSheet.ClubSettings(CLUB_ID) &&
                        state.product.clubs.settingsDraft == stagedDraft
                }
                assertEquals(editedDraft, returnedFromDeleteCancel.product.clubs.settingsDraft)
                assertEquals(0, fixture.requestCount("PATCH", clubPatchPath))
                assertEquals(0, fixture.requestCount("DELETE", clubPatchPath))

                runOnMain { actions.dismissSheet() }
                val canceled = awaitState(viewModel, "explicit settings Cancel retires its draft") { state ->
                    state.product.sheet == null &&
                        state.product.clubs.settingsDraft == null
                }
                assertTrue(canceled.product.clubs.snapshots.containsKey(CLUB_ID))
                assertTrue(canceled.product.clubs.summaries.containsKey(CLUB_ID))
                assertEquals(0, fixture.requestCount("PATCH", clubPatchPath))

                runOnMain { actions.showSheet(ProductSheet.ClubSettings(CLUB_ID)) }
                val reopened = awaitState(viewModel, "reopened settings use the unchanged Club projection") { state ->
                    state.product.sheet == ProductSheet.ClubSettings(CLUB_ID) &&
                        state.product.clubs.settingsDraft?.clubId == CLUB_ID
                }
                assertEquals(originalDraft, reopened.product.clubs.settingsDraft)
                assertEquals(0, fixture.requestCount("PATCH", clubPatchPath))
            } finally {
                activityScenario.close()
            }
        } finally {
            runOnMain { viewModelHandle.store.clear() }
            fixture.close()
        }
    }

    private fun runOnMain(block: () -> Unit) {
        instrumentation.runOnMainSync(block)
        instrumentation.waitForIdleSync()
    }

    private fun newViewModel(fixture: ReadingFixture): ViewModelHandle {
        val store = ViewModelStore()
        lateinit var viewModel: SessionViewModel
        runOnMain {
            viewModel = fixture.newViewModel()
            store.put("reading-mutation-test", viewModel)
        }
        return ViewModelHandle(store, viewModel)
    }

    private suspend fun awaitInitialProduct(viewModel: SessionViewModel) {
        awaitState(viewModel, "authenticated initial product") { state ->
            state.session is SessionState.Authenticated &&
                state.product.library.entries.any { it.id == USER_BOOK_ID } &&
                state.product.clubs.summaries.containsKey(CLUB_ID) &&
                !state.product.library.isInitialLoad &&
                !state.product.library.isLoading &&
                !state.product.clubs.isLoadingList
        }
    }

    private suspend fun awaitState(
        viewModel: SessionViewModel,
        description: String,
        predicate: (BookclubUiState) -> Boolean,
    ): BookclubUiState = try {
        withTimeout(20_000) { viewModel.state.first(predicate) }
    } catch (error: TimeoutCancellationException) {
        throw AssertionError("$description timed out; state=${viewModel.state.value}", error)
    }

    private suspend fun pressBackUntilSheet(viewModel: SessionViewModel, target: ProductSheet) {
        repeat(3) {
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            try {
                withTimeout(2_000) { viewModel.state.first { it.product.sheet == target } }
                return
            } catch (_: TimeoutCancellationException) {
                // A first Back may dismiss the keyboard before the modal's Back handler.
            }
        }
        throw AssertionError("Back did not return to $target; state=${viewModel.state.value}")
    }

    private fun awaitResourceId(resourceId: String) {
        val deadline = SystemClock.uptimeMillis() + 10_000
        while (SystemClock.uptimeMillis() < deadline) {
            instrumentation.waitForIdleSync()
            val root = instrumentation.uiAutomation.rootInActiveWindow
            val visible = root?.let { hasResourceId(it, resourceId) } == true
            root?.recycle()
            if (visible) return
            SystemClock.sleep(100)
        }
        throw AssertionError("Timed out waiting for visible native UI resource id $resourceId")
    }

    private fun hasResourceId(node: AccessibilityNodeInfo, resourceId: String): Boolean {
        if (node.viewIdResourceName == resourceId) return true
        repeat(node.childCount) { index ->
            val child = node.getChild(index) ?: return@repeat
            val found = try {
                hasResourceId(child, resourceId)
            } finally {
                child.recycle()
            }
            if (found) return true
        }
        return false
    }

    private data class ViewModelHandle(
        val store: ViewModelStore,
        val viewModel: SessionViewModel,
    )
}
