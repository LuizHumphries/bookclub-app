package com.bookclub.app.app

import androidx.lifecycle.ViewModelStore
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
import java.util.concurrent.CopyOnWriteArrayList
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
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Counts the real HTTP requests the Home streak makes while the reader pages months: paging must
 * never ask for reading stats again (the frame tier is already known), must fetch a month once,
 * and a reading mutation must invalidate the cached months.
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
                val year = path.substringAfterLast('/').toInt()
                """{"year":$year,"targetBooks":null,"finishedCount":0,"pace":null,"reachedAt":null,"plannedAndFinished":0,"finishedBooks":{"items":[],"page":1,"limit":20,"hasNextPage":false},"plannedBooks":{"items":[],"page":1,"limit":20,"hasNextPage":false}}"""
            }
            path == "/v1/reading-calendar" -> {
                calendarGate?.await(15, java.util.concurrent.TimeUnit.SECONDS)
                """{"days":[{"date":"${request.url.queryParameter("from")}","books":[],"moreCount":0,"pagesAdvanced":5}]}"""
            }
            path == "/v1/user-books" || path == "/v1/reading-records" ->
                """{"items":[],"page":1,"limit":100,"hasNextPage":false}"""
            path == "/v1/clubs" -> "[]"
            path == "/v1/badges" -> """{"items":[],"families":[]}"""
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

    private fun fixture(block: suspend (SessionViewModel) -> Unit) = runBlocking {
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
                copy = ProductCopy.load(context),
                preferences = AppPreferences(context),
                appIconManager = AppIconManager(context),
            )
            store.put("streak-paging-test", vm)
        }
        try {
            await(vm, "initial streak loaded") { s ->
                s.session is SessionState.Authenticated && s.product.streak.stats != null &&
                    s.product.streak.visibleMonth != null && !s.product.streak.isLoadingCalendar
            }
            block(vm)
        } finally {
            instrumentation.runOnMainSync { store.clear() }
            httpClient.dispatcher.cancelAll()
            httpClient.dispatcher.executorService.shutdown()
        }
    }

    private val october = LocalDate.of(2026, 10, 1)

    @Test
    fun pagingNeverRefetchesStatsOrACachedMonthAndMutationInvalidates() = fixture { vm ->
            assertEquals(october, vm.state.value.product.streak.visibleMonth)
            assertEquals(1, count("/v1/reading-stats"))
            assertEquals(1, count("/v1/reading-calendar"))
            val tierBefore = vm.state.value.product.streak.stats?.flameTier

            // Page to September: one calendar fetch, no stats.
            main { vm.showStreakMonth(-1) }
            await(vm, "september loaded") { it.product.streak.visibleMonth == october.minusMonths(1) && !it.product.streak.isLoadingCalendar }
            assertEquals(1, count("/v1/reading-stats"))
            assertEquals(2, count("/v1/reading-calendar"))

            // Back to October then September again: both cached, zero requests, no loading flag.
            main { vm.showStreakMonth(+1) }
            assertEquals(october, vm.state.value.product.streak.visibleMonth)
            assertFalse(vm.state.value.product.streak.isLoadingCalendar)
            main { vm.showStreakMonth(-1) }
            assertEquals(october.minusMonths(1), vm.state.value.product.streak.visibleMonth)
            assertFalse(vm.state.value.product.streak.isLoadingCalendar)
            assertEquals(1, count("/v1/reading-stats"))
            assertEquals("cached months must not be refetched: ${calendarFroms()}", 2, count("/v1/reading-calendar"))
            assertEquals(tierBefore, vm.state.value.product.streak.stats?.flameTier)

            // A reading mutation invalidates the cache and revalidates stats + the visible month once.
            main { vm.onAuthenticatedMutationSucceeded(OperationId.COMPLETE_READING_RECORD) }
            await(vm, "revalidated") { count("/v1/reading-stats") == 2 && count("/v1/reading-calendar") == 3 && !it.product.streak.isLoadingCalendar }
            main { vm.showStreakMonth(-1) }
            await(vm, "previous month refetched after invalidation") { count("/v1/reading-calendar") >= 4 && !it.product.streak.isLoadingCalendar }
            assertEquals(2, count("/v1/reading-stats"))
            assertNotNull(vm.state.value.product.streak.stats)
    }

    @Test
    fun pagingToACachedMonthWhileARefreshAwaitsItsCalendarKeepsTheReadersMonth() = fixture { vm ->
        main { vm.showStreakMonth(-1) }
        await(vm, "september loaded") { it.product.streak.visibleMonth == october.minusMonths(1) && !it.product.streak.isLoadingCalendar }
        main { vm.showStreakMonth(+1) } // cached: back on October, which the refresh below will target
        assertEquals(october, vm.state.value.product.streak.visibleMonth)
        val gate = java.util.concurrent.CountDownLatch(1)
        calendarGate = gate
        try {
            main { vm.loadStreak() } // refresh with months still cached (no foreground boundary): stats return, October calendar parks
            await(vm, "refresh parked on its calendar") { count("/v1/reading-stats") == 2 && count("/v1/reading-calendar") == 3 }
            main { vm.showStreakMonth(-1) } // September is cached: synchronous page
            assertEquals(october.minusMonths(1), vm.state.value.product.streak.visibleMonth)
            gate.countDown()
            await(vm, "refresh settled") { it.product.streak.stats?.currentStreak == 3 && !it.product.streak.isLoadingCalendar }
            delay(400)
            assertEquals("refresh must not snap the reader back", october.minusMonths(1), vm.state.value.product.streak.visibleMonth)
            assertEquals(true, vm.state.value.product.streak.paged)
            assertEquals(2, count("/v1/reading-stats"))
        } finally {
            gate.countDown()
            calendarGate = null
        }
    }

    @Test
    fun foregroundRefreshDropsNonVisibleCachedMonths() = fixture { vm ->
        main { vm.showStreakMonth(-1) }
        await(vm, "september loaded") { it.product.streak.visibleMonth == october.minusMonths(1) && !it.product.streak.isLoadingCalendar }
        assertEquals(2, count("/v1/reading-calendar"))
        main { vm.onAppResume(false) } // October is cached but not visible: dropped; September revalidates
        await(vm, "revalidated") { count("/v1/reading-calendar") == 3 && !it.product.streak.isLoadingCalendar }
        main { vm.showStreakMonth(+1) }
        await(vm, "october refetched") { count("/v1/reading-calendar") == 4 && it.product.streak.visibleMonth == october && !it.product.streak.isLoadingCalendar }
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
                it.product.streak.today.year == 2027 &&
                    2027 in it.product.readingGoal.viewsByYear &&
                    2027 !in it.product.readingGoal.loadingYears
            }

            assertEquals(2027, vm.state.value.product.readingGoal.selectedYear)
            assertFalse(vm.state.value.product.readingGoal.hasChosenYear)
            assertEquals(initialNextYearGoals + 1, count("/v1/reading-goals/2027"))
        } finally {
            gate.countDown()
            statsGate = null
            statsAsOfDate = "2026-10-08"
        }
    }

    @Test
    fun failedForegroundRevalidationLeavesNoStaleCachedMonth() = fixture { vm ->
        main { vm.showStreakMonth(-1) }
        await(vm, "september loaded") { it.product.streak.visibleMonth == october.minusMonths(1) && !it.product.streak.isLoadingCalendar }
        failCalendar = true
        try {
            main { vm.onAppResume(false) } // September revalidation fails
            await(vm, "failed revalidation") { count("/v1/reading-calendar") == 3 && it.product.streak.monthFailed }
        } finally {
            failCalendar = false
        }
        main { vm.showStreakMonth(+1) }
        await(vm, "october fetched") { count("/v1/reading-calendar") == 4 && it.product.streak.visibleMonth == october && !it.product.streak.isLoadingCalendar }
        main { vm.showStreakMonth(-1) }
        // September's failed revalidation must not have left a cache entry: it is fetched, not served stale.
        await(vm, "september fetched again") { count("/v1/reading-calendar") == 5 && it.product.streak.visibleMonth == october.minusMonths(1) && !it.product.streak.isLoadingCalendar }
        assertFalse(vm.state.value.product.streak.monthFailed)
    }

    @Test
    fun resumeDuringAnActiveLoadStillInvalidatesOlderCachedMonths() = fixture { vm ->
        main { vm.showStreakMonth(-1) }
        await(vm, "september loaded") { it.product.streak.visibleMonth == october.minusMonths(1) && !it.product.streak.isLoadingCalendar }
        main { vm.showStreakMonth(+1) } // both months cached, October visible
        val gate = java.util.concurrent.CountDownLatch(1)
        calendarGate = gate
        try {
            main { vm.loadStreak() } // active request, parked on its calendar
            await(vm, "request parked") { count("/v1/reading-calendar") == 3 }
            main { vm.onAppResume(false) } // refresh is skipped (active) but the cache must still be invalidated
            gate.countDown()
            delay(400)
        } finally {
            gate.countDown()
            calendarGate = null
        }
        val before = count("/v1/reading-calendar")
        main { vm.showStreakMonth(-1) }
        await(vm, "september refetched, not served stale") { count("/v1/reading-calendar") == before + 1 && !it.product.streak.isLoadingCalendar }
        assertEquals(october.minusMonths(1), vm.state.value.product.streak.visibleMonth)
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
        throw AssertionError("$what timed out; calls=$calls state=${vm.state.value.product.streak}", e)
    }
}
