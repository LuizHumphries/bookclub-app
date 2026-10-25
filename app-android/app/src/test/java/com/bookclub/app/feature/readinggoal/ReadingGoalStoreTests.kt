package com.bookclub.app.feature.readinggoal

import android.content.ContextWrapper
import android.content.SharedPreferences
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductUiState
import com.bookclub.app.app.SessionState
import com.bookclub.app.app.SessionStore
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.product.ProductRepositoryTestBase
import com.bookclub.app.feature.readinggoal.services.ReadingGoalService
import com.bookclub.app.feature.readinggoal.services.ReadingGoalFetching
import com.bookclub.app.feature.readinggoal.models.ReadingGoalBookPage
import com.bookclub.app.feature.readinggoal.models.ReadingGoalFinishedBook
import com.bookclub.app.feature.readinggoal.models.ReadingGoalList
import com.bookclub.app.feature.readinggoal.models.ReadingGoalSnapshot
import com.bookclub.app.core.product.streak.ReadingStats
import com.bookclub.app.core.settings.AppPreferences
import com.bookclub.app.feature.readinggoal.store.ReadingGoalStore
import com.bookclub.app.feature.readinggoal.store.ReadingGoalUiState
import java.util.TimeZone
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import mockwebserver3.Dispatcher as MockDispatcher
import mockwebserver3.MockResponse
import mockwebserver3.RecordedRequest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingGoalStoreTests : ProductRepositoryTestBase() {
    @Test
    fun refreshFollowsCurrentYearUntilReaderChoosesAnotherYear() = runBlocking {
        val originalZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        val requestedYears = CopyOnWriteArrayList<Int>()
        val service = object : ReadingGoalFetching {
            override suspend fun getGoal(year: Int, page: Int): ReadingGoalSnapshot {
                requestedYears += year
                return ReadingGoalSnapshot(year = year)
            }

            override suspend fun putGoal(year: Int, targetBooks: Int): ReadingGoalSnapshot =
                error("refresh must not save a goal")
        }
        server.dispatcher = fixtureDispatcher { request ->
            if (request.method == "GET" && request.url.encodedPath == "/v1/engagement-settings") {
                settingsResponse()
            } else {
                MockResponse.Builder().code(404).build()
            }
        }
        val fixture = createStore(service)
        try {
            fixture.state.value = fixture.state.value.copy(
                product = fixture.state.value.product.copy(
                    streak = com.bookclub.app.app.StreakUiState(
                        stats = ReadingStats(asOfDate = "2027-01-02"),
                    ),
                    readingGoal = ReadingGoalUiState(selectedYear = 2026),
                ),
            )

            fixture.readingGoal.refreshIfIdle()
            withTimeout(5_000) {
                fixture.state.first {
                    2027 in it.product.readingGoal.viewsByYear &&
                        2027 !in it.product.readingGoal.loadingYears
                }
            }

            assertEquals(2027, fixture.state.value.product.readingGoal.selectedYear)
            assertFalse(fixture.state.value.product.readingGoal.hasChosenYear)
            assertTrue(requestedYears.contains(2027))

            fixture.state.value = fixture.state.value.copy(
                product = fixture.state.value.product.copy(
                    readingGoal = fixture.state.value.product.readingGoal.copy(
                        selectedYear = 2026,
                        hasChosenYear = true,
                    ),
                ),
            )
            fixture.readingGoal.refreshIfIdle()
            withTimeout(5_000) {
                fixture.state.first {
                    2026 in it.product.readingGoal.viewsByYear &&
                        2026 !in it.product.readingGoal.loadingYears &&
                        2027 !in it.product.readingGoal.loadingYears
                }
            }

            assertEquals(2026, fixture.state.value.product.readingGoal.selectedYear)
            assertTrue(fixture.state.value.product.readingGoal.hasChosenYear)
            assertTrue(requestedYears.contains(2026))
        } finally {
            fixture.scope.cancel()
            TimeZone.setDefault(originalZone)
        }
    }

    @Test
    fun saveCompletingAfterSessionLossCannotRepublishOrClearTheNewSessionSave() = runBlocking {
        val originalZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        val firstPutStarted = CountDownLatch(1)
        val releaseFirstPut = CountDownLatch(1)
        val secondPutStarted = CountDownLatch(1)
        val releaseSecondPut = CountDownLatch(1)
        val putCount = AtomicInteger()
        server.dispatcher = fixtureDispatcher { request ->
            when (request.method to request.url.encodedPath) {
                "GET" to "/v1/engagement-settings" -> settingsResponse()
                "PUT" to "/v1/reading-goals/2026" -> {
                    val target = Json.parseToJsonElement(requireNotNull(request.body).utf8())
                        .jsonObject.getValue("targetBooks").jsonPrimitive.content.toInt()
                    when (putCount.incrementAndGet()) {
                        1 -> {
                            firstPutStarted.countDown()
                            check(releaseFirstPut.await(5, TimeUnit.SECONDS))
                        }
                        2 -> {
                            secondPutStarted.countDown()
                            check(releaseSecondPut.await(5, TimeUnit.SECONDS))
                        }
                    }
                    goalResponse(targetBooks = target)
                }
                else -> MockResponse.Builder().code(404).build()
            }
        }
        val fixture = createStore()
        try {
            val oldSave = async { fixture.readingGoal.save(targetBooks = 17, year = 2026) }
            await(firstPutStarted)

            fixture.sessionStore.sessionGeneration += 1L
            fixture.readingGoal.clearForSessionLoss()
            fixture.state.value = fixture.state.value.copy(
                session = SessionState.Authenticated(AuthUser(id = "second-reader")),
            )
            val newSave = async { fixture.readingGoal.save(targetBooks = 22, year = 2026) }
            await(secondPutStarted)

            releaseFirstPut.countDown()
            assertFalse(oldSave.await())
            assertNull(fixture.state.value.product.readingGoal.viewsByYear[2026])
            assertTrue(fixture.state.value.product.readingGoal.isSaving)
            assertFalse(fixture.state.value.product.readingGoal.saveFailed)

            releaseSecondPut.countDown()
            assertTrue(newSave.await())
            assertEquals(22, fixture.state.value.product.readingGoal.viewsByYear[2026]?.targetBooks)
            assertFalse(fixture.state.value.product.readingGoal.isSaving)
        } finally {
            releaseFirstPut.countDown()
            releaseSecondPut.countDown()
            fixture.scope.cancel()
            TimeZone.setDefault(originalZone)
        }
    }

    @Test
    fun loadInvalidatedBySaveStillClearsItsLoadingMarker() = runBlocking {
        val originalZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        val goalLoadStarted = CountDownLatch(1)
        val releaseGoalLoad = CountDownLatch(1)
        server.dispatcher = fixtureDispatcher { request ->
            when (request.method to request.url.encodedPath) {
                "GET" to "/v1/engagement-settings" -> settingsResponse()
                "GET" to "/v1/reading-goals/2026" -> {
                    goalLoadStarted.countDown()
                    check(releaseGoalLoad.await(5, TimeUnit.SECONDS))
                    goalResponse(targetBooks = null)
                }
                "PUT" to "/v1/reading-goals/2026" -> goalResponse(targetBooks = 33)
                else -> MockResponse.Builder().code(404).build()
            }
        }
        val fixture = createStore()
        try {
            val parentJob = fixture.scope.coroutineContext[Job]!!
            val childrenBeforeLoad = parentJob.children.toSet()
            fixture.readingGoal.load(2026)
            await(goalLoadStarted)
            val loadJob = parentJob.children.single { it.isActive && it !in childrenBeforeLoad }

            assertTrue(fixture.readingGoal.save(targetBooks = 33, year = 2026))
            assertTrue(fixture.state.value.product.readingGoal.loadingYears.contains(2026))

            releaseGoalLoad.countDown()
            loadJob.join()

            assertFalse(fixture.state.value.product.readingGoal.loadingYears.contains(2026))
            assertEquals(33, fixture.state.value.product.readingGoal.viewsByYear[2026]?.targetBooks)
        } finally {
            releaseGoalLoad.countDown()
            fixture.scope.cancel()
            TimeZone.setDefault(originalZone)
        }
    }

    @Test
    fun loadMoreInvalidatedBySaveStillClearsItsLoadingMarker() = runBlocking {
        val originalZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        val pageStarted = CountDownLatch(1)
        val releasePage = CountDownLatch(1)
        val service = object : ReadingGoalFetching {
            override suspend fun getGoal(year: Int, page: Int): ReadingGoalSnapshot {
                if (page > 1) {
                    pageStarted.countDown()
                    withContext(Dispatchers.IO) { check(releasePage.await(5, TimeUnit.SECONDS)) }
                }
                return ReadingGoalSnapshot(
                    year = year,
                    targetBooks = 20,
                    finishedBooks = ReadingGoalBookPage(page = page, limit = 20, hasNextPage = page == 1),
                )
            }

            override suspend fun putGoal(year: Int, targetBooks: Int): ReadingGoalSnapshot =
                ReadingGoalSnapshot(year = year, targetBooks = targetBooks)
        }
        server.dispatcher = fixtureDispatcher { request ->
            if (request.method == "GET" && request.url.encodedPath == "/v1/engagement-settings") {
                settingsResponse()
            } else {
                MockResponse.Builder().code(404).build()
            }
        }
        val fixture = createStore(service)
        try {
            fixture.readingGoal.load(2026)
            awaitGoalLoad(fixture)
            fixture.readingGoal.loadMore(2026, ReadingGoalList.Finished)
            await(pageStarted)
            assertTrue(fixture.state.value.product.readingGoal.loadingMoreYears.contains(2026))

            assertTrue(fixture.readingGoal.save(targetBooks = 33, year = 2026))
            assertTrue(fixture.state.value.product.readingGoal.loadingMoreYears.contains(2026))

            releasePage.countDown()
            withTimeout(1_000) {
                fixture.state.first { 2026 !in it.product.readingGoal.loadingMoreYears }
            }
            assertEquals(33, fixture.state.value.product.readingGoal.viewsByYear[2026]?.targetBooks)
        } finally {
            releasePage.countDown()
            fixture.scope.cancel()
            TimeZone.setDefault(originalZone)
        }
    }

    @Test
    fun staleLoadMoreCleanupCannotClearTheNewSessionsLoadingMarker() = runBlocking {
        val originalZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        val firstPageStarted = CountDownLatch(1)
        val releaseFirstPage = CountDownLatch(1)
        val secondPageStarted = CountDownLatch(1)
        val releaseSecondPage = CountDownLatch(1)
        val pageCount = AtomicInteger()
        val service = object : ReadingGoalFetching {
            override suspend fun getGoal(year: Int, page: Int): ReadingGoalSnapshot {
                if (page > 1) {
                    when (pageCount.incrementAndGet()) {
                        1 -> {
                            firstPageStarted.countDown()
                            withContext(Dispatchers.IO) { check(releaseFirstPage.await(5, TimeUnit.SECONDS)) }
                        }
                        2 -> {
                            secondPageStarted.countDown()
                            withContext(Dispatchers.IO) { check(releaseSecondPage.await(5, TimeUnit.SECONDS)) }
                        }
                    }
                }
                return ReadingGoalSnapshot(
                    year = year,
                    targetBooks = 20,
                    finishedBooks = ReadingGoalBookPage(page = page, limit = 20, hasNextPage = page == 1),
                )
            }

            override suspend fun putGoal(year: Int, targetBooks: Int): ReadingGoalSnapshot =
                error("loadMore must not save a goal")
        }
        server.dispatcher = fixtureDispatcher { request ->
            when {
                request.method == "GET" && request.url.encodedPath == "/v1/engagement-settings" -> settingsResponse()
                else -> MockResponse.Builder().code(404).build()
            }
        }
        val fixture = createStore(service)
        try {
            fixture.readingGoal.load(2026)
            awaitGoalLoad(fixture)
            val parentJob = fixture.scope.coroutineContext[Job]!!
            val childrenBeforeLoad = parentJob.children.toSet()
            fixture.readingGoal.loadMore(2026, ReadingGoalList.Finished)
            val firstStarted = withContext(Dispatchers.IO) { firstPageStarted.await(1, TimeUnit.SECONDS) }
            assertTrue("pageCount=${pageCount.get()} requests=${server.requestCount} state=${fixture.state.value.product.readingGoal}", firstStarted)
            val oldPageJob = parentJob.children.single { it.isActive && it !in childrenBeforeLoad }

            fixture.sessionStore.sessionGeneration += 1L
            fixture.readingGoal.clearForSessionLoss()
            fixture.state.value = fixture.state.value.copy(
                session = SessionState.Authenticated(AuthUser(id = "second-reader")),
            )
            fixture.readingGoal.load(2026)
            awaitGoalLoad(fixture)
            val childrenBeforeNewLoad = parentJob.children.toSet()
            fixture.readingGoal.loadMore(2026, ReadingGoalList.Finished)
            await(secondPageStarted)
            val newPageJob = parentJob.children.single { it.isActive && it !in childrenBeforeNewLoad }

            releaseFirstPage.countDown()
            oldPageJob.join()
            assertTrue(fixture.state.value.product.readingGoal.loadingMoreYears.contains(2026))

            releaseSecondPage.countDown()
            newPageJob.join()
            assertFalse(fixture.state.value.product.readingGoal.loadingMoreYears.contains(2026))
        } finally {
            releaseFirstPage.countDown()
            releaseSecondPage.countDown()
            fixture.scope.cancel()
            TimeZone.setDefault(originalZone)
        }
    }

    private fun createStore(service: ReadingGoalFetching? = null): Fixture {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val state = MutableStateFlow(
            BookclubUiState(
                session = SessionState.Authenticated(AuthUser(id = "first-reader")),
                product = ProductUiState(
                    streak = com.bookclub.app.app.StreakUiState(
                        stats = ReadingStats(asOfDate = "2026-10-25"),
                    ),
                ),
            ),
        )
        val sessionStore = SessionStore(
            mutableState = state,
            scope = scope,
            productRepository = repository,
            preferences = AppPreferences(PreferencesContext()),
        )
        val goalService = service ?: ReadingGoalService(ApiClient(server.url("/"), OkHttpClient(), credentials))
        return Fixture(state, scope, sessionStore, ReadingGoalStore(sessionStore, goalService))
    }

    private fun withGoalPage(state: BookclubUiState, year: Int): BookclubUiState {
        val snapshot = ReadingGoalSnapshot(
            year = year,
            targetBooks = 20,
            finishedBooks = ReadingGoalBookPage<ReadingGoalFinishedBook>(page = 1, limit = 20, hasNextPage = true),
        )
        return state.copy(product = state.product.copy(readingGoal = ReadingGoalUiState(
            viewsByYear = mapOf(year to snapshot),
            selectedYear = year,
        )))
    }

    private fun fixtureDispatcher(handle: (RecordedRequest) -> MockResponse) = object : MockDispatcher() {
        override fun dispatch(request: RecordedRequest): MockResponse = handle(request)
    }

    private fun settingsResponse() = MockResponse.Builder().code(200).body(
        """{"timeZone":"UTC","streakReminderEnabled":true,"streakReminderLocalHour":20,"newClubBookNotificationsEnabled":true,"milestoneNotificationEnabled":true,"lastPresentedChangelogSequence":0}""",
    ).build()

    private fun goalResponse(targetBooks: Int?, page: Int = 1) = MockResponse.Builder().code(200).body(
        """{"year":2026,"targetBooks":${targetBooks ?: "null"},"finishedCount":0,"pace":null,"reachedAt":null,"plannedAndFinished":0,"finishedBooks":{"items":[],"page":$page,"limit":20,"hasNextPage":${page == 1}},"plannedBooks":{"items":[],"page":1,"limit":20,"hasNextPage":false}}""",
    ).build()

    private suspend fun await(latch: CountDownLatch) {
        withContext(Dispatchers.IO) { assertTrue(latch.await(5, TimeUnit.SECONDS)) }
    }

    private suspend fun awaitGoalLoad(fixture: Fixture, year: Int = 2026) {
        withTimeout(5_000) {
            fixture.state.first {
                it.product.readingGoal.viewsByYear[year] != null && year !in it.product.readingGoal.loadingYears
            }
        }
    }

    private data class Fixture(
        val state: MutableStateFlow<BookclubUiState>,
        val scope: CoroutineScope,
        val sessionStore: SessionStore,
        val readingGoal: ReadingGoalStore,
    )

    private class PreferencesContext : ContextWrapper(null) {
        private val preferences = InMemorySharedPreferences()
        override fun getSharedPreferences(name: String, mode: Int): SharedPreferences = preferences
    }

    private class InMemorySharedPreferences : SharedPreferences {
        private val values = mutableMapOf<String, Any>()
        override fun contains(key: String) = key in values
        override fun getAll(): Map<String, *> = values.toMap()
        override fun getBoolean(key: String, defValue: Boolean) = values[key] as? Boolean ?: defValue
        override fun getFloat(key: String, defValue: Float) = values[key] as? Float ?: defValue
        override fun getInt(key: String, defValue: Int) = values[key] as? Int ?: defValue
        override fun getLong(key: String, defValue: Long) = values[key] as? Long ?: defValue
        override fun getString(key: String, defValue: String?) = values[key] as? String ?: defValue
        override fun getStringSet(key: String, defValues: MutableSet<String>?) =
            (values[key] as? Set<*>)?.filterIsInstance<String>()?.toMutableSet() ?: defValues
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) = Unit
        override fun edit(): SharedPreferences.Editor = Editor()

        private inner class Editor : SharedPreferences.Editor {
            private val changes = mutableMapOf<String, Any?>()
            private var clear = false
            override fun clear() = apply { clear = true }
            override fun remove(key: String) = apply { changes[key] = null }
            override fun putBoolean(key: String, value: Boolean) = put(key, value)
            override fun putFloat(key: String, value: Float) = put(key, value)
            override fun putInt(key: String, value: Int) = put(key, value)
            override fun putLong(key: String, value: Long) = put(key, value)
            override fun putString(key: String, value: String?) = put(key, value)
            override fun putStringSet(key: String, values: MutableSet<String>?) = put(key, values?.toSet())
            override fun apply() { commit() }
            override fun commit(): Boolean {
                if (clear) values.clear()
                changes.forEach { (key, value) -> if (value == null) values.remove(key) else values[key] = value }
                return true
            }
            private fun put(key: String, value: Any?) = apply { changes[key] = value }
        }
    }
}
