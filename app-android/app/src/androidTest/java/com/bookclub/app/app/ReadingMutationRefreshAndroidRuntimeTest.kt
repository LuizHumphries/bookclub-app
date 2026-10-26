package com.bookclub.app.app

import android.os.Bundle
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bookclub.app.MainActivity
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.feature.clubs.services.fetchSnapshot
import com.bookclub.app.feature.clubs.services.snapshot
import com.bookclub.app.feature.clubs.services.store
import com.bookclub.app.feature.clubs.settings.ClubSettingsView
import com.bookclub.app.feature.clubs.vault.ClubVaultView
import com.bookclub.app.feature.library.store.book
import com.bookclub.app.feature.library.store.clubDataRefreshFailed
import com.bookclub.app.feature.sharedreading.SharedReadingView
import com.bookclub.app.feature.userbook.models.ReadingStatus
import com.bookclub.app.feature.userbook.state.UserBookModel
import com.bookclub.app.ui.*
import com.bookclub.app.ui.theme.AccessibilityAnnouncing
import com.bookclub.app.ui.theme.BookclubTheme
import com.bookclub.app.ui.theme.BookclubToastCenter
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** Real Android session, typed presentation owners and stateful authenticated HTTP responses. */
@RunWith(AndroidJUnit4::class)
class ReadingMutationRefreshAndroidRuntimeTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Test
    fun acceptedPageUpdatesPersonalBookAndRefreshesTheVisibleVault() = runBlocking {
        val fixture = ReadingFixture(context, existingRecord = true, failCompletion = false)
        val handle = newViewModel(fixture)
        val vm = handle.viewModel
        var activity: ActivityScenario<MainActivity>? = null
        try {
            awaitInitialLibrary(vm)
            withContext(Dispatchers.Main) { vm.clubService.store(vm.clubService.fetchSnapshot(CLUB_ID)) }
            activity = render(vm) { ClubVaultView(CLUB_ID, CLUB_BOOK_ID, vm.libraryStore, vm.clubService, vm.bookSearchService) }
            val sharedPath = "/v1/clubs/$CLUB_ID/club-books/$CLUB_BOOK_ID/shared"
            val annotationsPath = "/v1/clubs/$CLUB_ID/club-books/$CLUB_BOOK_ID/annotations"
            await("initial vault reads") { fixture.requestCount("GET", sharedPath) > 0 && fixture.requestCount("GET", annotationsPath) > 0 }
            val summaryReads = fixture.requestCount("GET", "/v1/clubs")
            val detailReads = fixture.requestCount("GET", "/v1/clubs/$CLUB_ID")
            val sharedReads = fixture.requestCount("GET", sharedPath)
            val annotationReads = fixture.requestCount("GET", annotationsPath)
            val model = userBookModel(vm)
            val saved = withContext(Dispatchers.Main) { model.save(EXPECTED_PAGE.toLong(), null, finishing = false) }
            assertTrue(saved)
            await("accepted canonical page and native vault refresh") {
                vm.libraryStore.book(USER_BOOK_ID)?.currentPage == EXPECTED_PAGE.toLong() &&
                    vm.libraryStore.clubs.firstOrNull { it.id == CLUB_ID }?.reading?.readerPage?.toLong() == EXPECTED_PAGE.toLong() &&
                    vm.clubService.snapshot(CLUB_ID)?.readings?.firstOrNull { it.id == "club-reading-1" }?.trackedPages?.toLong() == EXPECTED_PAGE.toLong() &&
                    fixture.requestCount("GET", sharedPath) > sharedReads &&
                    fixture.requestCount("GET", annotationsPath) > annotationReads
            }
            assertTrue(fixture.requestCount("GET", "/v1/clubs") > summaryReads)
            assertTrue(fixture.requestCount("GET", "/v1/clubs/$CLUB_ID") > detailReads)
            assertEquals(0, fixture.requestCount("POST", "/v1/user-books/$USER_BOOK_ID/reading-records"))
            assertEquals(1, fixture.requestCount("POST", "/v1/reading-records/$RECORD_ID/progress"))
            assertEquals(EXPECTED_PAGE, fixture.progressRequestPage())
            // The shared row has its own server projection; this cannot pass from the personal
            // Library entry alone, and catches a stale Vault observer after a successful mutation.
            val expectedSharedPages = localizedCopy(vm).text("clubPages", parameters = mapOf("pages" to EXPECTED_PAGE.toString()))
            awaitNode("refreshed shared row", { it.text?.toString() == expectedSharedPages }, scroll = AccessibilityNodeInfo.ACTION_SCROLL_FORWARD).recycle()
        } finally { activity?.close(); runOnMain { handle.store.clear() }; fixture.close() }
    }

    @Test
    fun acceptedPageRefreshesTheVisibleSharedReadingRound() = runBlocking {
        val fixture = ReadingFixture(context, existingRecord = true, failCompletion = false)
        val handle = newViewModel(fixture)
        val vm = handle.viewModel
        var activity: ActivityScenario<MainActivity>? = null
        try {
            awaitInitialLibrary(vm)
            val snapshot = withContext(Dispatchers.Main) { vm.clubService.store(vm.clubService.fetchSnapshot(CLUB_ID)) }
            activity = render(vm) { SharedReadingView(CLUB_ID, snapshot.club, snapshot.books, vm.libraryStore, vm.clubService) }
            val roundsPath = "/v1/clubs/$CLUB_ID/shared-reading-rounds"
            await("initial native round") { fixture.requestCount("GET", roundsPath) > 0 }
            awaitNode("current round", { it.text?.toString() == localizedCopy(vm).text("sharedReadingNow") }).recycle()
            val readsBefore = fixture.requestCount("GET", roundsPath)
            assertTrue(withContext(Dispatchers.Main) { userBookModel(vm).save(EXPECTED_PAGE.toLong(), null, false) })
            await("visible round responds to canonical Club revision") {
                fixture.requestCount("GET", roundsPath) > readsBefore &&
                    vm.libraryStore.book(USER_BOOK_ID)?.currentPage == EXPECTED_PAGE.toLong()
            }
            assertEquals(1, fixture.requestCount("POST", "/v1/reading-records/$RECORD_ID/progress"))
            assertFalse("a failed native round load must not be hidden", nativeContains(localizedCopy(vm).text("sharedReadingLoadFailed")))
        } finally { activity?.close(); runOnMain { handle.store.clear() }; fixture.close() }
    }

    @Test
    fun acceptedProgressSurvivesSeparateCompleteFailureWithoutRepostingProgress() = runBlocking {
        val fixture = ReadingFixture(context, existingRecord = true, failCompletion = true, failClubRefreshAfterMutation = true)
        val handle = newViewModel(fixture)
        val vm = handle.viewModel
        try {
            awaitInitialLibrary(vm)
            withContext(Dispatchers.Main) { vm.clubService.store(vm.clubService.fetchSnapshot(CLUB_ID)) }
            val model = userBookModel(vm)
            assertFalse(withContext(Dispatchers.Main) { model.save(EXPECTED_PAGE.toLong(), null, finishing = true) })
            await("accepted progress survives the independent completion failure") {
                vm.libraryStore.book(USER_BOOK_ID)?.currentPage == EXPECTED_PAGE.toLong() &&
                    vm.libraryStore.book(USER_BOOK_ID)?.status == ReadingStatus.reading &&
                    model.errorMessage != null && vm.libraryStore.clubDataRefreshFailed(CLUB_ID)
            }
            delay(200)
            assertEquals(EXPECTED_PAGE.toLong(), vm.libraryStore.book(USER_BOOK_ID)?.currentPage)
            assertEquals(0, fixture.requestCount("POST", "/v1/user-books/$USER_BOOK_ID/reading-records"))
            assertEquals(1, fixture.requestCount("POST", "/v1/reading-records/$RECORD_ID/progress"))
            assertEquals(1, fixture.requestCount("POST", "/v1/reading-records/$RECORD_ID/complete"))
            assertEquals(EXPECTED_PAGE, fixture.progressRequestPage())
            assertEquals(1, fixture.completeAttempts)
        } finally { runOnMain { handle.store.clear() }; fixture.close() }
    }

    @Test
    fun clubSettingsDraftSurvivesRulesAndDeleteCancelUntilExplicitCancel() = runBlocking {
        val fixture = ReadingFixture(context, existingRecord = true, failCompletion = false)
        val handle = newViewModel(fixture)
        val vm = handle.viewModel
        var activity: ActivityScenario<MainActivity>? = null
        try {
            awaitInitialLibrary(vm)
            val club = withContext(Dispatchers.Main) { vm.clubService.store(vm.clubService.fetchSnapshot(CLUB_ID)).club }
            val presented = mutableStateOf(true)
            activity = render(vm, dismiss = { presented.value = false }) {
                if (presented.value) ClubSettingsView(club, vm.clubService, onSaved = {}, onInvitationsClubUpdated = {}, onDeleted = {})
            }
            val copy = localizedCopy(vm)
            awaitNode("original Club name", { it.viewIdResourceName == "club.settings.name" && it.text?.toString() == club.name }).recycle()
            replaceText("club.settings.name", "Edited Reading Room")
            tap("Rules information", { it.contentDescription?.toString() == copy.text("clubRulesInfoTitle") }, scroll = AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
            awaitNode("Rules sheet", { it.text?.toString() == copy.text("clubRulesInfoIntro") }).recycle()
            tap("close Rules", { it.contentDescription?.toString() == copy.text("closeAction") })
            awaitNode("draft after Rules", { it.viewIdResourceName == "club.settings.name" && it.text?.toString() == "Edited Reading Room" }, scroll = AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD).recycle()
            tap("delete confirmation", { it.text?.toString() == copy.text("clubDeleteAction") }, scroll = AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
            awaitNode("delete confirmation body", { it.text?.toString() == copy.text("clubDeleteBody") }).recycle()
            tap("cancel delete", { it.text?.toString() == copy.cancelAction })
            awaitNode("draft after delete cancel", { it.viewIdResourceName == "club.settings.name" && it.text?.toString() == "Edited Reading Room" }, scroll = AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD).recycle()
            assertEquals(0, fixture.requestCount("PATCH", "/v1/clubs/$CLUB_ID"))
            assertEquals(0, fixture.requestCount("DELETE", "/v1/clubs/$CLUB_ID"))
            tap("explicit Settings Cancel", { it.text?.toString() == copy.cancelAction })
            await("Settings dismissed") { !presented.value }
            awaitNodeAbsent("dismissed Settings field") { it.viewIdResourceName == "club.settings.name" }
            runOnMain { presented.value = true }
            awaitNode("reopened original name", { it.viewIdResourceName == "club.settings.name" && it.text?.toString() == club.name }).recycle()
            assertEquals(0, fixture.requestCount("PATCH", "/v1/clubs/$CLUB_ID"))
        } finally { activity?.close(); runOnMain { handle.store.clear() }; fixture.close() }
    }

    private fun localizedCopy(vm: SessionViewModel) = ProductCopy.load(context).bookclubCopy(vm.appSettings.language)
    private fun userBookModel(vm: SessionViewModel): UserBookModel = UserBookModel(USER_BOOK_ID, vm.libraryStore).also {
        it.bind(localizedCopy(vm), BookclubToastCenter(AccessibilityAnnouncing {}, vm.taskScope), {})
    }
    private fun render(vm: SessionViewModel, dismiss: () -> Unit = {}, content: @Composable () -> Unit): ActivityScenario<MainActivity> {
        val activity = ActivityScenario.launch(MainActivity::class.java)
        activity.onActivity { host -> host.setContent {
            CompositionLocalProvider(LocalProductCopy provides ProductCopy.load(context), LocalAppSettings provides vm.appSettings,
                LocalAuthService provides vm.authService, LocalBookclubTaskScope provides vm.taskScope,
                LocalBookclubToasts provides BookclubToastCenter(AccessibilityAnnouncing {}, vm.taskScope),
                LocalDismiss provides dismiss, LocalNavigation provides {}) {
                Box(Modifier.fillMaxSize().semantics { testTagsAsResourceId = true }) { BookclubTheme(darkTheme = false) { content() } }
            }
        } }
        return activity
    }
    private fun newViewModel(fixture: ReadingFixture): ViewModelHandle {
        val store = ViewModelStore(); lateinit var vm: SessionViewModel
        runOnMain { vm = fixture.newViewModel(); store.put("reading-mutation-test", vm) }
        return ViewModelHandle(store, vm)
    }
    private suspend fun awaitInitialLibrary(vm: SessionViewModel) = await("authenticated initial Library") {
        vm.state.value.session is SessionState.Authenticated && vm.libraryStore.books.any { it.id == USER_BOOK_ID } &&
            vm.libraryStore.clubs.any { it.id == CLUB_ID } && !vm.libraryStore.isLoading && !vm.libraryStore.isInitialLoad
    }
    private suspend fun await(description: String, predicate: () -> Boolean) {
        try { withTimeout(20_000) { while (!predicate()) delay(25) } }
        catch (error: TimeoutCancellationException) { throw AssertionError("$description timed out", error) }
    }
    private fun runOnMain(block: () -> Unit) { instrumentation.runOnMainSync(block); instrumentation.waitForIdleSync() }
    private fun nativeContains(text: String): Boolean {
        val root = instrumentation.uiAutomation.rootInActiveWindow ?: return false
        val match = try { find(root) { it.text?.toString() == text } } finally { root.recycle() }
        return (match != null).also { match?.recycle() }
    }
    private fun replaceText(id: String, value: String) {
        val node = awaitNode(id, { it.viewIdResourceName == id })
        try {
            node.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
            assertTrue("native text replacement", node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,
                Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, value) }))
        } finally { node.recycle() }
    }
    private fun tap(description: String, predicate: (AccessibilityNodeInfo) -> Boolean, scroll: Int? = null) {
        var node = awaitNode(description, predicate, scroll)
        while (!node.isClickable) {
            val parent = node.parent ?: break
            node.recycle(); node = parent
        }
        try { assertTrue(description, node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) } finally { node.recycle() }
    }
    private fun awaitNode(description: String, predicate: (AccessibilityNodeInfo) -> Boolean, scroll: Int? = null): AccessibilityNodeInfo {
        val deadline = SystemClock.uptimeMillis() + 10_000
        while (SystemClock.uptimeMillis() < deadline) {
            instrumentation.waitForIdleSync(); instrumentation.uiAutomation.clearCache()
            val root = instrumentation.uiAutomation.rootInActiveWindow
            val node = root?.let { find(it, predicate) }
            if (node != null) { root?.recycle(); return node }
            if (scroll != null) root?.let { find(it) { item -> item.isScrollable } }?.let {
                it.performAction(scroll); it.recycle()
            }
            root?.recycle(); SystemClock.sleep(100)
        }
        throw AssertionError("Timed out waiting for native $description")
    }
    private fun awaitNodeAbsent(description: String, predicate: (AccessibilityNodeInfo) -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + 10_000
        while (SystemClock.uptimeMillis() < deadline) {
            instrumentation.waitForIdleSync(); instrumentation.uiAutomation.clearCache()
            val root = instrumentation.uiAutomation.rootInActiveWindow
            if (root == null) { SystemClock.sleep(100); continue }
            val node = try { find(root, predicate) } finally { root.recycle() }
            if (node == null) return
            node.recycle(); SystemClock.sleep(100)
        }
        throw AssertionError("Timed out waiting for native $description to disappear")
    }
    private fun find(node: AccessibilityNodeInfo, predicate: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo? {
        if (node.isVisibleToUser && predicate(node)) return AccessibilityNodeInfo.obtain(node)
        repeat(node.childCount) { index ->
            val child = node.getChild(index) ?: return@repeat
            val found = try { find(child, predicate) } finally { child.recycle() }
            if (found != null) return found
        }
        return null
    }
    private data class ViewModelHandle(val store: ViewModelStore, val viewModel: SessionViewModel)
}
