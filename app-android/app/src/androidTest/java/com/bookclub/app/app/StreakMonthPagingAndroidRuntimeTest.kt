package com.bookclub.app.app

import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import com.bookclub.app.feature.library.store.setPlannedYear
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bookclub.app.core.auth.AuthRepository
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.security.InMemoryCredentialStore
import com.bookclub.app.core.settings.AppIconManager
import com.bookclub.app.core.settings.AppPreferences
import com.bookclub.app.feature.readinggoal.services.ReadingGoalService
import java.time.LocalDate
import java.util.concurrent.CountDownLatch
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Counts the real HTTP requests the Home streak makes while the reader pages months: paging must
 * never ask for reading stats again (the frame tier is already known), must refetch each visited
 * month as on iOS, and accepted mutations/foreground refreshes must supersede older requests.
 */
@RunWith(AndroidJUnit4::class)
class StreakMonthPagingAndroidRuntimeTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val calls = CopyOnWriteArrayList<String>()

    /** When set, reading-calendar responses wait on it, so a test can park a refresh mid-flight. */
    @Volatile private var failCalendar = false

    @Volatile private var calendarGate: java.util.concurrent.CountDownLatch? = null
    @Volatile private var statsGate: java.util.concurrent.CountDownLatch? = null
    @Volatile private var statsAsOfDate = "2026-10-08"
    @Volatile private var nextGoalReadGate: GoalReadGate? = null
    @Volatile private var includePlannedBook = false
    @Volatile private var plannedYearOnServer: Int? = null
    @Volatile private var goalTargetOnServer: Int? = null

    private val interceptor = Interceptor { chain ->
        val request = chain.request()
        val path = request.url.encodedPath
        calls += "${request.method} $path ${request.url.query.orEmpty()}".trim()
        val body = when {
            request.method == "GET" && path == "/v1/auth/me" ->
                """{"user":{"id":"reader-1","name":"Test Reader","email":"reader@example.test","emailVerified":true}}"""
            path == "/v1/engagement-settings" ->
                """{"timeZone":"UTC","streakReminderEnabled":true,"streakReminderLocalHour":20,"newClubBookNotificationsEnabled":true,"milestoneNotificationEnabled":true,"lastPresentedChangelogSequence":0}"""
            path == "/v1/reading-stats" -> {
                statsGate?.await(15, java.util.concurrent.TimeUnit.SECONDS)
                """{"timeZone":"UTC","asOfDate":"$statsAsOfDate","pagesAdvanced":10,"activeDays":3,"currentStreak":3,"longestStreak":3,"flameTier":"ember","completedBooks":0,"currentClubs":0}"""
            }
            path.startsWith("/v1/reading-goals/") -> {
                val plannedYearAtRequest = plannedYearOnServer
                val targetAtRequest = goalTargetOnServer
                val gate = synchronized(this@StreakMonthPagingAndroidRuntimeTest) {
                    nextGoalReadGate.also { nextGoalReadGate = null }
                }
                if (gate != null) {
                    gate.started.countDown()
                    gate.release.await(30, TimeUnit.SECONDS)
                }
                val year = path.substringAfterLast('/').toInt()
                val plannedItems = if (plannedYearAtRequest == year) {
                    """[{"userBookId":"user-book-1","bookId":"book-1","title":"The Planned Book"}]"""
                } else "[]"
                val plannedCount = if (plannedYearAtRequest == year) 1 else 0
                """{"year":$year,"targetBooks":${targetAtRequest ?: "null"},"finishedCount":0,"pace":null,"reachedAt":null,"plannedAndFinished":$plannedCount,"finishedBooks":{"items":[],"page":1,"limit":20,"hasNextPage":false},"plannedBooks":{"items":$plannedItems,"page":1,"limit":20,"hasNextPage":false}}"""
            }
            path == "/v1/reading-calendar" -> {
                calendarGate?.await(15, java.util.concurrent.TimeUnit.SECONDS)
                """{"days":[{"date":"${request.url.queryParameter("from")}","books":[],"moreCount":0,"pagesAdvanced":5}]}"""
            }
            request.method == "GET" && path == "/v1/user-books" ->
                if (includePlannedBook) {
                    """{"items":[${userBookJson(plannedYear = plannedYearOnServer)}],"page":1,"limit":100,"hasNextPage":false}"""
                } else {
                    """{"items":[],"page":1,"limit":100,"hasNextPage":false}"""
                }
            request.method == "GET" && path == "/v1/reading-records" ->
                """{"items":[],"page":1,"limit":100,"hasNextPage":false}"""
            path == "/v1/clubs" -> "[]"
            path == "/v1/retrospectiva/years" -> """{"years":[]}"""
            path == "/v1/badges" -> """{"items":[],"families":[]}"""
            request.method == "PATCH" && path == "/v1/user-books/user-book-1" -> {
                plannedYearOnServer = 2026
                userBookJson(plannedYear = 2026)
            }
            else -> null
        }
        val failed = failCalendar && path == "/v1/reading-calendar"
        Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
            .code(if (body != null && !failed) 200 else if (failed) 503 else 404)
            .message(if (body != null) "OK" else "Error")
            .body((body ?: """{"code":"NOT_FOUND","message":"unhandled"}""").toResponseBody("application/json".toMediaType()))
            .build()
    }

    private fun count(path: String) = calls.count { it.startsWith("GET $path") }
    private fun calendarFroms() = calls.filter { it.startsWith("GET /v1/reading-calendar") }

    private fun userBookJson(plannedYear: Int? = null) =
        """{"id":"user-book-1","origin":"personal","rating":null,"plannedYear":${plannedYear ?: "null"},"notes":[],"createdAt":"2026-10-01T00:00:00Z","updatedAt":"2026-10-01T00:00:00Z","book":{"id":"book-1","source":"google_books","externalId":"google-book-1","title":"The Planned Book","authors":["Test Author"],"pageCount":120}}"""

    private fun fixture(
        includePlannedBook: Boolean = false,
        block: suspend (SessionViewModel) -> Unit,
    ) = runBlocking {
        this@StreakMonthPagingAndroidRuntimeTest.includePlannedBook = includePlannedBook
        plannedYearOnServer = null
        goalTargetOnServer = null
        val credentials = InMemoryCredentialStore().also { it.write(CredentialKey.SessionToken, "instrumented-test-session") }
        val httpClient = OkHttpClient.Builder().addInterceptor(interceptor).build()
        val api = ApiClient("http://bookclub.instrumented/".toHttpUrl(), httpClient, credentials)
        val store = ViewModelStore()
        lateinit var vm: SessionViewModel
        instrumentation.runOnMainSync {
            vm = SessionViewModel(
                repository = AuthRepository(api, credentials),
                productRepository = ProductRepository(api),
                readingGoalService = ReadingGoalService(api),
                entitlementService = com.bookclub.app.core.entitlements.services.EntitlementService(api),
                readingInsightsService = com.bookclub.app.feature.readinginsights.services.ReadingInsightsService(api),
                libraryImportService = com.bookclub.app.feature.libraryimport.services.LibraryImportService(api),
                copy = ProductCopy.load(context),
                preferences = AppPreferences(context),
                appIconManager = AppIconManager(context),
        notificationRuntime = com.bookclub.app.feature.push.services.AndroidNotificationPermissionRuntime(context),
            )
            store.put("streak-paging-test", vm)
        }
        api.onMutationSucceeded = vm::onAuthenticatedMutationSucceeded
        try {
            await(vm, "initial streak loaded") { s ->
                s.session is SessionState.Authenticated && vm.streakStore.stats != null &&
                    vm.streakStore.isVisibleMonthLoaded && !vm.streakStore.isLoadingMonth
            }
            block(vm)
        } finally {
            nextGoalReadGate?.release?.countDown()
            nextGoalReadGate = null
            this@StreakMonthPagingAndroidRuntimeTest.includePlannedBook = false
            plannedYearOnServer = null
            goalTargetOnServer = null
            instrumentation.runOnMainSync { store.clear() }
            httpClient.dispatcher.cancelAll()
            httpClient.dispatcher.executorService.shutdown()
        }
    }

    private val october = com.bookclub.app.feature.streak.models.CalendarMonth(2026, 10)

    @Test
    fun pagingRefetchesEachVisitedMonthWithoutRefetchingStatsAndMutationRefreshes() = fixture { vm ->
        assertEquals(october, vm.streakStore.visibleMonth)
        val statsBefore = count("/v1/reading-stats")
        val calendarsBefore = count("/v1/reading-calendar")
        val tier = vm.streakStore.flameTier
        main { vm.streakStore.showPreviousMonth() }
        await(vm, "september loaded") { vm.streakStore.visibleMonth == october.adding(-1) && !vm.streakStore.isLoadingMonth && count("/v1/reading-calendar") == calendarsBefore + 1 }
        main { vm.streakStore.showNextMonth() }
        await(vm, "october reloaded") { vm.streakStore.visibleMonth == october && !vm.streakStore.isLoadingMonth && count("/v1/reading-calendar") == calendarsBefore + 2 }
        main { vm.streakStore.showPreviousMonth() }
        await(vm, "september reloaded") { !vm.streakStore.isLoadingMonth && count("/v1/reading-calendar") == calendarsBefore + 3 }
        assertEquals(statsBefore, count("/v1/reading-stats"))
        assertEquals(tier, vm.streakStore.flameTier)
        main { vm.onAuthenticatedMutationSucceeded(OperationId.COMPLETE_READING_RECORD) }
        await(vm, "mutation refresh") { count("/v1/reading-stats") == statsBefore + 1 && count("/v1/reading-calendar") == calendarsBefore + 4 && !vm.streakStore.isLoadingMonth }
        assertEquals(october.adding(-1), vm.streakStore.visibleMonth)
    }

    @Test
    fun pagingWhileARefreshAwaitsItsCalendarKeepsTheReadersMonth() = fixture { vm ->
        main { vm.streakStore.showPreviousMonth() }
        await(vm, "september loaded") { vm.streakStore.visibleMonth == october.adding(-1) && !vm.streakStore.isLoadingMonth }
        main { vm.streakStore.showNextMonth() }
        await(vm, "october reloaded") { vm.streakStore.visibleMonth == october && !vm.streakStore.isLoadingMonth && count("/v1/reading-calendar") == 3 }
        assertEquals(october, vm.streakStore.visibleMonth)
        val gate = java.util.concurrent.CountDownLatch(1)
        calendarGate = gate
        try {
            main { vm.loadStreak() } // Stats return while the October calendar is held.
            await(vm, "refresh parked on its calendar") { count("/v1/reading-stats") == 2 && count("/v1/reading-calendar") == 4 }
            main { vm.streakStore.showPreviousMonth() }
            assertEquals(october.adding(-1), vm.streakStore.visibleMonth)
            gate.countDown()
            await(vm, "refresh settled") { vm.streakStore.stats?.currentStreak == 3 && !vm.streakStore.isLoadingMonth }
            delay(400)
            assertEquals("refresh must not snap the reader back", october.adding(-1), vm.streakStore.visibleMonth)
            assertEquals(2, count("/v1/reading-stats"))
        } finally {
            gate.countDown()
            calendarGate = null
        }
    }

    @Test
    fun foregroundRefreshRetainsSelectedMonthAndPagingFetchesFreshData() = fixture { vm ->
        main { vm.streakStore.showPreviousMonth() }
        await(vm, "september loaded") { vm.streakStore.visibleMonth == october.adding(-1) && !vm.streakStore.isLoadingMonth }
        assertEquals(2, count("/v1/reading-calendar"))
        main { vm.onAppResume(false) } // The selected September month revalidates.
        await(vm, "revalidated") { count("/v1/reading-calendar") == 3 && !vm.streakStore.isLoadingMonth }
        main { vm.streakStore.showNextMonth() }
        await(vm, "october refetched") { count("/v1/reading-calendar") == 4 && vm.streakStore.visibleMonth == october && !vm.streakStore.isLoadingMonth }
        assertEquals(2, count("/v1/reading-stats"))
    }

    @Test
    fun appResumeRefreshesGoalAfterTheAccountYearRefresh() = fixture { vm ->
        val initialStatsRequests = count("/v1/reading-stats")
        val initialNextYearGoals = count("/v1/reading-goals/2027")
        val gate = java.util.concurrent.CountDownLatch(1)
        statsAsOfDate = "2027-01-02"
        statsGate = gate
        try {
            main { vm.onAppResume(false) }
            await(vm, "resume stats request started") {
                count("/v1/reading-stats") == initialStatsRequests + 1
            }

            gate.countDown()
            await(vm, "goal for the refreshed account year loaded") {
                vm.streakStore.today.year == 2027 &&
                    2027 in vm.readingGoalStore.uiState.value.viewsByYear &&
                    2027 !in vm.readingGoalStore.uiState.value.loadingYears
            }

            assertEquals(2027, vm.readingGoalStore.uiState.value.selectedYear)
            assertEquals(initialNextYearGoals + 1, count("/v1/reading-goals/2027"))
        } finally {
            gate.countDown()
            statsGate = null
            statsAsOfDate = "2026-10-08"
        }
    }

    @Test
    fun acceptedPlannedYearMutationSupersedesAnInFlightGoalRead() = fixture(includePlannedBook = true) { vm ->
        await(vm, "initial goal loaded") {
            2026 in vm.readingGoalStore.uiState.value.viewsByYear && 2026 !in vm.readingGoalStore.uiState.value.loadingYears
        }
        await(vm, "planned book loaded") {
            vm.libraryStore.books.any { entry -> entry.id == "user-book-1" && entry.userBook.plannedYear == null }
        }
        assertTrue(vm.readingGoalStore.uiState.value.viewsByYear.getValue(2026).plannedBooks.items.isEmpty())

        val initialGoalReads = count("/v1/reading-goals/2026")
        val gate = GoalReadGate(CountDownLatch(1), CountDownLatch(1))
        nextGoalReadGate = gate
        try {
            main { vm.refreshReadingGoal() }
            assertTrue("goal GET did not reach the controlled delay", gate.started.await(5, TimeUnit.SECONDS))

            main { vm.viewModelScope.launch { vm.libraryStore.setPlannedYear(2026, "user-book-1") } }
            await(vm, "planned-year PATCH accepted") {
                vm.libraryStore.books.any { entry -> entry.id == "user-book-1" && entry.userBook.plannedYear == 2026 }
            }

            gate.release.countDown()
            await(vm, "goal request settled") {
                2026 in vm.readingGoalStore.uiState.value.viewsByYear && 2026 !in vm.readingGoalStore.uiState.value.loadingYears
            }
            assertEquals(
                "accepted planned-year mutation must trigger a new reading-goal GET",
                initialGoalReads + 2,
                count("/v1/reading-goals/2026"),
            )
            assertEquals(
                listOf("user-book-1"),
                vm.readingGoalStore.uiState.value.viewsByYear.getValue(2026).plannedBooks.items.map { it.userBookId },
            )
        } finally {
            gate.release.countDown()
            nextGoalReadGate = null
        }
    }

    @Test
    fun foregroundRefreshSupersedesAnInFlightSameYearGoalRead() = fixture { vm ->
        await(vm, "initial goal loaded") {
            2026 in vm.readingGoalStore.uiState.value.viewsByYear && 2026 !in vm.readingGoalStore.uiState.value.loadingYears
        }
        val initialGoalReads = count("/v1/reading-goals/2026")
        val initialStatsReads = count("/v1/reading-stats")
        val gate = GoalReadGate(CountDownLatch(1), CountDownLatch(1))
        nextGoalReadGate = gate
        val statsRefreshGate = CountDownLatch(1)
        statsAsOfDate = "2026-10-09"
        statsGate = statsRefreshGate
        try {
            main { vm.refreshReadingGoal() }
            assertTrue("goal GET did not reach the controlled delay", gate.started.await(5, TimeUnit.SECONDS))
            goalTargetOnServer = 24

            main { vm.onAppResume(false) }
            await(vm, "foreground stats refresh started") {
                count("/v1/reading-stats") == initialStatsReads + 1
            }
            statsRefreshGate.countDown()

            await(vm, "foreground refresh superseded the old goal read") {
                count("/v1/reading-goals/2026") == initialGoalReads + 2
            }
            await(vm, "fresh same-year goal snapshot loaded") {
                vm.readingGoalStore.uiState.value.viewsByYear[2026]?.targetBooks == 24 &&
                    2026 !in vm.readingGoalStore.uiState.value.loadingYears
            }
            assertEquals(24, vm.readingGoalStore.uiState.value.viewsByYear.getValue(2026).targetBooks)
        } finally {
            statsRefreshGate.countDown()
            gate.release.countDown()
            nextGoalReadGate = null
            statsGate = null
            statsAsOfDate = "2026-10-08"
        }
    }

    @Test
    fun failedForegroundRevalidationCannotPopulateAFuturePageFromStaleMarks() = fixture { vm ->
        main { vm.streakStore.showPreviousMonth() }
        await(vm, "september loaded") { vm.streakStore.visibleMonth == october.adding(-1) && !vm.streakStore.isLoadingMonth }
        failCalendar = true
        try {
            main { vm.onAppResume(false) } // September revalidation fails
            await(vm, "failed revalidation") { count("/v1/reading-calendar") == 3 && vm.streakStore.monthFailed }
        } finally {
            failCalendar = false
        }
        main { vm.streakStore.showNextMonth() }
        await(vm, "october fetched") { count("/v1/reading-calendar") == 4 && vm.streakStore.visibleMonth == october && !vm.streakStore.isLoadingMonth }
        main { vm.streakStore.showPreviousMonth() }
        // A failed month must be fetched on the next visit.
        await(vm, "september fetched again") { count("/v1/reading-calendar") == 5 && vm.streakStore.visibleMonth == october.adding(-1) && !vm.streakStore.isLoadingMonth }
        assertFalse(vm.streakStore.monthFailed)
    }

    @Test
    fun resumeDuringAnActiveLoadSupersedesItAndLaterPagingFetchesFreshData() = fixture { vm ->
        main { vm.streakStore.showPreviousMonth() }
        await(vm, "september loaded") { vm.streakStore.visibleMonth == october.adding(-1) && !vm.streakStore.isLoadingMonth }
        main { vm.streakStore.showNextMonth() }
        await(vm, "october reloaded") { vm.streakStore.visibleMonth == october && !vm.streakStore.isLoadingMonth && count("/v1/reading-calendar") == 3 }
        val gate = java.util.concurrent.CountDownLatch(1)
        calendarGate = gate
        try {
            main { vm.loadStreak() } // active request, parked on its calendar
            await(vm, "request parked") { count("/v1/reading-calendar") == 4 }
            main { vm.onAppResume(false) }
            gate.countDown()
            delay(400)
        } finally {
            gate.countDown()
            calendarGate = null
        }
        val before = count("/v1/reading-calendar")
        main { vm.streakStore.showPreviousMonth() }
        await(vm, "september refetched, not served stale") { count("/v1/reading-calendar") == before + 1 && !vm.streakStore.isLoadingMonth }
        assertEquals(october.adding(-1), vm.streakStore.visibleMonth)
    }

    private fun main(block: () -> Unit) {
        instrumentation.runOnMainSync(block)
        instrumentation.waitForIdleSync()
    }

    private suspend fun await(vm: SessionViewModel, what: String, predicate: (BookclubUiState) -> Boolean) = try {
        // Poll: a revalidation that returns identical data emits no new state, so a flow collector would hang.
        withTimeout(20_000) {
            while (!predicate(vm.state.value)) delay(25)
            vm.state.value
        }
    } catch (e: TimeoutCancellationException) {
        throw AssertionError("$what timed out; calls=$calls goal=${vm.readingGoalStore.uiState.value} library=${vm.libraryStore.state.value} month=${vm.streakStore.visibleMonth}", e)
    }

    private data class GoalReadGate(val started: CountDownLatch, val release: CountDownLatch)
}
