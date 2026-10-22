package com.bookclub.app.feature.userbook.state

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.LibraryUiState
import com.bookclub.app.app.MutationIntent
import com.bookclub.app.app.MutationIntentStore
import com.bookclub.app.app.ProductUiState
import com.bookclub.app.app.SessionHelpers
import com.bookclub.app.app.SessionState
import com.bookclub.app.app.SessionStore
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.product.ProductRepositoryTestBase
import com.bookclub.app.core.product.catalog.CatalogBook
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.streak.ActivityDayReason
import com.bookclub.app.core.product.userbook.ReadingRecord
import com.bookclub.app.core.product.userbook.ReadingStatus
import com.bookclub.app.core.product.userbook.UserBook
import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.settings.AppPreferences
import com.bookclub.app.core.settings.ReadingTimeZoneSynchronizer
import com.bookclub.app.core.settings.DeviceReadingTimeZoneChangedException
import com.bookclub.app.feature.library.LibraryHost
import com.bookclub.app.feature.streak.StreakController
import java.util.Collections
import java.util.TimeZone
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.RecordedRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingControllerTimeZoneTest : ProductRepositoryTestBase() {
    @Test
    fun warmCacheWaitsForFailedForcedRefreshThenBlocksAndRetriesPositiveProgress() = runBlocking {
        credentials.write(CredentialKey.SessionToken, "test-session")
        val originalTimeZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("America/Sao_Paulo"))
        val requests = Collections.synchronizedList(mutableListOf<Pair<String?, String?>>())
        val settingsReads = AtomicInteger()
        val forcedRefreshSeen = CountDownLatch(1)
        val releaseForcedRefresh = CountDownLatch(1)
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val method = request.method
                val path = request.url.encodedPath
                requests += method to path
                return when {
                    method == "GET" && path == "/v1/engagement-settings" -> when (settingsReads.incrementAndGet()) {
                        1 -> MockResponse.Builder().code(200).body(settings("America/Sao_Paulo")).build()
                        2 -> {
                            forcedRefreshSeen.countDown()
                            check(releaseForcedRefresh.await(5, TimeUnit.SECONDS))
                            MockResponse.Builder().code(503).body("forced refresh failed").build()
                        }
                        3 -> MockResponse.Builder().code(503).body("retry required").build()
                        else -> MockResponse.Builder().code(200).body(settings("America/Sao_Paulo")).build()
                    }
                    method == "POST" && path == "/v1/reading-records/$RECORD_ID/progress" ->
                        MockResponse.Builder().code(200).body(record(ReadingStatus.Reading, 30)).build()
                    else -> MockResponse.Builder().code(500).body("unexpected request").build()
                }
            }
        }
        var fakeNowMillis = 1_000L
        val preferences = AppPreferences(PreferencesContext())
        val synchronizer = ReadingTimeZoneSynchronizer(
            productRepository = repository,
            lastReportedTimeZone = preferences::lastReportedReadingTimeZone,
            saveReportedTimeZone = preferences::setLastReportedReadingTimeZone,
            nowMillis = { fakeNowMillis },
        )
        val fixture = controllerFixture(preferences = preferences, readingTimeZoneSynchronizer = synchronizer)
        try {
            val generation = fixture.store.sessionGeneration
            assertEquals(
                "America/Sao_Paulo",
                fixture.store.synchronizeReadingTimeZone(ACCOUNT_ID, generation).timeZone,
            )
            fakeNowMillis += 11_000L

            val forcedRefresh = async(Dispatchers.IO) {
                runCatching {
                    fixture.store.synchronizeReadingTimeZone(
                        ACCOUNT_ID,
                        generation,
                        forceRefresh = true,
                    )
                }
            }
            assertTrue(forcedRefreshSeen.await(5, TimeUnit.SECONDS))

            fixture.controller.updateBookPage(USER_BOOK_ID, page = 30, finish = false)
            assertTrue(USER_BOOK_ID in fixture.state.value.product.library.mutatingIds)
            assertEquals(
                listOf(
                    "GET" to "/v1/engagement-settings",
                    "GET" to "/v1/engagement-settings",
                ),
                requests.toList(),
            )

            releaseForcedRefresh.countDown()
            assertTrue(withTimeout(5_000) { forcedRefresh.await() }.isFailure)
            val blocked = withTimeout(5_000) {
                fixture.state.first { USER_BOOK_ID in it.product.library.operationErrors }
            }
            assertFalse(USER_BOOK_ID in blocked.product.library.mutatingIds)
            assertEquals(25, blocked.product.library.entries.single().currentRecord?.currentPage)
            assertEquals(
                listOf(
                    "GET" to "/v1/engagement-settings",
                    "GET" to "/v1/engagement-settings",
                    "GET" to "/v1/engagement-settings",
                ),
                requests.toList(),
            )

            fixture.controller.updateBookPage(USER_BOOK_ID, page = 30, finish = false)
            val saved = withTimeout(5_000) {
                fixture.state.first {
                    USER_BOOK_ID !in it.product.library.mutatingIds &&
                        it.product.library.entries.single().currentRecord?.currentPage == 30
                }
            }
            assertEquals(30, saved.product.library.entries.single().currentRecord?.currentPage)
            assertEquals(
                listOf(
                    "GET" to "/v1/engagement-settings",
                    "GET" to "/v1/engagement-settings",
                    "GET" to "/v1/engagement-settings",
                    "GET" to "/v1/engagement-settings",
                    "POST" to "/v1/reading-records/$RECORD_ID/progress",
                ),
                requests.toList(),
            )
        } finally {
            releaseForcedRefresh.countDown()
            fixture.scope.cancel()
            TimeZone.setDefault(originalTimeZone)
        }
    }

    @Test
    fun abandonedRecordDownwardPageUsesNewPassAtZeroAndRequiresTimezoneSync() = runBlocking {
        credentials.write(CredentialKey.SessionToken, "test-session")
        val originalTimeZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("America/Sao_Paulo"))
        val requests = Collections.synchronizedList(mutableListOf<Pair<String?, String?>>())
        val settingsReads = AtomicInteger()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val method = request.method
                val path = request.url.encodedPath
                requests += method to path
                return when {
                    method == "GET" && path == "/v1/engagement-settings" -> when (settingsReads.incrementAndGet()) {
                        1 -> MockResponse.Builder().code(503).body("settings unavailable").build()
                        else -> MockResponse.Builder().code(200).body(settings("UTC")).build()
                    }
                    method == "PATCH" && path == "/v1/engagement-settings" ->
                        MockResponse.Builder().code(200).body(settings("America/Sao_Paulo")).build()
                    method == "POST" && path == "/v1/user-books/$USER_BOOK_ID/reading-records" ->
                        MockResponse.Builder().code(201).body(record(ReadingStatus.Reading, 0, NEW_RECORD_ID)).build()
                    method == "POST" && path == "/v1/reading-records/$NEW_RECORD_ID/progress" ->
                        MockResponse.Builder().code(200).body(record(ReadingStatus.Reading, 12, NEW_RECORD_ID)).build()
                    else -> MockResponse.Builder().code(500).body("unexpected request").build()
                }
            }
        }
        val fixture = controllerFixture()
        val abandonedRecord = fixture.state.value.product.library.entries.single().currentRecord!!.copy(
            status = ReadingStatus.Abandoned.wireValue,
            currentPage = 25,
        )
        fixture.state.value = fixture.state.value.copy(
            product = fixture.state.value.product.copy(
                library = fixture.state.value.product.library.copy(
                    entries = listOf(
                        fixture.state.value.product.library.entries.single().copy(
                            currentRecord = abandonedRecord,
                            history = listOf(abandonedRecord),
                        ),
                    ),
                ),
            ),
        )
        try {
            fixture.controller.updateBookPage(USER_BOOK_ID, page = 12, finish = false)
            val failed = withTimeout(5_000) {
                fixture.state.first { USER_BOOK_ID in it.product.library.operationErrors }
            }
            assertFalse(USER_BOOK_ID in failed.product.library.mutatingIds)
            assertEquals(ReadingStatus.Abandoned, failed.product.library.entries.single().currentRecord?.readingStatus)
            assertEquals(25, failed.product.library.entries.single().currentRecord?.currentPage)
            assertEquals(listOf("GET" to "/v1/engagement-settings"), requests.toList())

            fixture.controller.updateBookPage(USER_BOOK_ID, page = 12, finish = false)
            val saved = withTimeoutOrNull(5_000) {
                fixture.state.first {
                    USER_BOOK_ID !in it.product.library.mutatingIds &&
                        it.product.library.entries.single().currentRecord?.currentPage == 12
                }
            }
            assertTrue(
                "state=${fixture.state.value.product.library} requests=${requests.toList()}",
                saved != null,
            )
            requireNotNull(saved)
            assertEquals(ReadingStatus.Reading, saved.product.library.entries.single().currentRecord?.readingStatus)
            assertEquals(
                listOf(
                    "GET" to "/v1/engagement-settings",
                    "GET" to "/v1/engagement-settings",
                    "PATCH" to "/v1/engagement-settings",
                    "POST" to "/v1/user-books/$USER_BOOK_ID/reading-records",
                    "POST" to "/v1/reading-records/$NEW_RECORD_ID/progress",
                ),
                requests.toList(),
            )
        } finally {
            fixture.scope.cancel()
            TimeZone.setDefault(originalTimeZone)
        }
    }

    @Test
    fun forcedResumeRefreshReplacesAnInFlightTimezoneRead() = runBlocking {
        credentials.write(CredentialKey.SessionToken, "test-session")
        val originalTimeZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Kiritimati"))
        val firstSettingsRequestSeen = CountDownLatch(1)
        val bothSettingsRequestsSeen = CountDownLatch(2)
        val releaseFirstSettingsResponse = CountDownLatch(1)
        val settingsReads = AtomicInteger()
        val requests = Collections.synchronizedList(mutableListOf<Pair<String?, String?>>())
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val method = request.method
                val path = request.url.encodedPath
                requests += method to path
                return when {
                    method == "GET" && path == "/v1/engagement-settings" -> {
                        val readNumber = settingsReads.incrementAndGet()
                        bothSettingsRequestsSeen.countDown()
                        if (readNumber == 1) {
                            firstSettingsRequestSeen.countDown()
                            check(releaseFirstSettingsResponse.await(5, TimeUnit.SECONDS))
                        }
                        MockResponse.Builder().code(200).body(settings("UTC")).build()
                    }
                    method == "PATCH" && path == "/v1/engagement-settings" ->
                        MockResponse.Builder().code(200).body(settings("America/Sao_Paulo")).build()
                    method == "GET" && path == "/v1/reading-stats" ->
                        MockResponse.Builder().code(200).body(
                            """{"timeZone":"America/Sao_Paulo","asOfDate":"2026-10-22","currentStreak":3}""",
                        ).build()
                    method == "GET" && path == "/v1/reading-calendar" ->
                        MockResponse.Builder().code(200).body("""{"days":[]}""").build()
                    else -> MockResponse.Builder().code(500).body("unexpected request").build()
                }
            }
        }
        val fixture = controllerFixture()
        try {
            val streak = StreakController(fixture.store, repository)
            streak.loadStreak()
            assertTrue(firstSettingsRequestSeen.await(5, TimeUnit.SECONDS))

            TimeZone.setDefault(TimeZone.getTimeZone("America/Sao_Paulo"))
            streak.refreshStreakIfIdle(forceTimeZoneRefresh = true)
            assertTrue(bothSettingsRequestsSeen.await(5, TimeUnit.SECONDS))
            releaseFirstSettingsResponse.countDown()

            val refreshed = withTimeout(5_000) {
                fixture.state.first {
                    it.product.streak.stats?.timeZone == "America/Sao_Paulo" &&
                        !it.product.streak.isLoadingCalendar
                }
            }
            assertEquals("America/Sao_Paulo", refreshed.product.streak.stats?.timeZone)
            assertEquals(2, requests.count { it == ("GET" to "/v1/engagement-settings") })
            assertEquals(1, requests.count { it == ("PATCH" to "/v1/engagement-settings") })
            assertEquals(1, requests.count { it == ("GET" to "/v1/reading-stats") })
            assertEquals(1, requests.count { it == ("GET" to "/v1/reading-calendar") })
        } finally {
            releaseFirstSettingsResponse.countDown()
            fixture.scope.cancel()
            TimeZone.setDefault(originalTimeZone)
        }
    }

    @Test
    fun equalAndDownwardPageCorrectionsDoNotNeedTimezoneSync() = runBlocking {
        credentials.write(CredentialKey.SessionToken, "test-session")
        val originalTimeZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Kiritimati"))
        val requests = Collections.synchronizedList(mutableListOf<Pair<String?, String?>>())
        val progressRequests = AtomicInteger()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val method = request.method
                val path = request.url.encodedPath
                requests += method to path
                if (method == "GET" && path == "/v1/engagement-settings") {
                    return MockResponse.Builder().code(503).body("settings unavailable").build()
                }
                if (method == "POST" && path == "/v1/reading-records/$RECORD_ID/progress") {
                    val page = if (progressRequests.incrementAndGet() == 1) 25 else 12
                    check(request.body!!.utf8().contains("\"page\":$page"))
                    return MockResponse.Builder().code(200).body(record(ReadingStatus.Reading, page)).build()
                }
                return MockResponse.Builder().code(500).body("unexpected request").build()
            }
        }
        val fixture = controllerFixture()
        try {
            for (targetPage in listOf(25, 12)) {
                fixture.controller.updateBookPage(USER_BOOK_ID, page = targetPage, finish = false)
                val saved = withTimeout(5_000) {
                    fixture.state.first {
                        USER_BOOK_ID !in it.product.library.mutatingIds &&
                            it.product.library.entries.single().currentRecord?.currentPage == targetPage
                    }
                }
                assertTrue(saved.product.library.operationErrors.isEmpty())
                assertEquals(targetPage, saved.product.library.entries.single().currentRecord?.currentPage)
            }
            assertEquals(2, progressRequests.get())
            assertEquals(
                listOf(
                    "POST" to "/v1/reading-records/$RECORD_ID/progress",
                    "POST" to "/v1/reading-records/$RECORD_ID/progress",
                ),
                requests.toList(),
            )
        } finally {
            fixture.scope.cancel()
            TimeZone.setDefault(originalTimeZone)
        }
    }

    @Test
    fun completingAtTheExistingLastPageStillRequiresTimezoneSync() = runBlocking {
        credentials.write(CredentialKey.SessionToken, "test-session")
        val requests = Collections.synchronizedList(mutableListOf<Pair<String?, String?>>())
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                requests += request.method to request.url.encodedPath
                return if (request.method == "GET" && request.url.encodedPath == "/v1/engagement-settings") {
                    MockResponse.Builder().code(503).body("settings unavailable").build()
                } else {
                    MockResponse.Builder().code(500).body("unexpected request").build()
                }
            }
        }
        val fixture = controllerFixture()
        val originalEntry = fixture.state.value.product.library.entries.single()
        val lastPageRecord = originalEntry.currentRecord!!.copy(currentPage = 100)
        fixture.state.value = fixture.state.value.copy(
            product = fixture.state.value.product.copy(
                library = fixture.state.value.product.library.copy(
                    entries = listOf(originalEntry.copy(currentRecord = lastPageRecord, history = listOf(lastPageRecord))),
                ),
            ),
        )
        try {
            fixture.controller.updateBookPage(USER_BOOK_ID, page = 100, finish = true)
            val failed = withTimeout(5_000) {
                fixture.state.first { USER_BOOK_ID in it.product.library.operationErrors }
            }

            assertFalse(USER_BOOK_ID in failed.product.library.mutatingIds)
            assertEquals(
                listOf("GET" to "/v1/engagement-settings"),
                requests.toList(),
            )
            assertEquals(ReadingStatus.Reading, failed.product.library.entries.single().currentRecord?.readingStatus)
        } finally {
            fixture.scope.cancel()
        }
    }

    @Test
    fun dayLogReportsRetryableFailureAndReleasesBusyStateWhenDeviceZoneChangesMidSync() = runBlocking {
        credentials.write(CredentialKey.SessionToken, "test-session")
        val originalTimeZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Kiritimati"))
        val settingsRequestSeen = CountDownLatch(1)
        val releaseSettingsResponse = CountDownLatch(1)
        val requests = Collections.synchronizedList(mutableListOf<Pair<String?, String?>>())
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                requests += request.method to request.url.encodedPath
                settingsRequestSeen.countDown()
                check(releaseSettingsResponse.await(5, TimeUnit.SECONDS))
                return MockResponse.Builder().code(200).body(settings("UTC")).build()
            }
        }
        val fixture = controllerFixture()
        try {
            val callback = CompletableDeferred<Result<ActivityDayReason?>>()
            fixture.controller.logStreakDay(USER_BOOK_ID, page = 30, readAt = null) {
                callback.complete(it)
            }
            assertTrue(settingsRequestSeen.await(5, TimeUnit.SECONDS))
            assertTrue(USER_BOOK_ID in fixture.state.value.product.library.mutatingIds)

            TimeZone.setDefault(TimeZone.getTimeZone("America/Sao_Paulo"))
            releaseSettingsResponse.countDown()

            val result = withTimeout(5_000) { callback.await() }
            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull() is DeviceReadingTimeZoneChangedException)
            val failedState = fixture.state.value
            assertFalse(USER_BOOK_ID in failedState.product.library.mutatingIds)
            assertFalse(USER_BOOK_ID in failedState.product.library.operationErrors)
            assertEquals(listOf("GET" to "/v1/engagement-settings"), requests.toList())
        } finally {
            releaseSettingsResponse.countDown()
            fixture.scope.cancel()
            TimeZone.setDefault(originalTimeZone)
        }
    }

    @Test
    fun pageProgressAndCompletionCanBeRetriedAfterZoneReconciliationFailure() = runBlocking {
        credentials.write(CredentialKey.SessionToken, "test-session")
        val originalTimeZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Kiritimati"))
        val settingsRequestSeen = CountDownLatch(1)
        val releaseSettingsResponse = CountDownLatch(1)
        val settingsReads = AtomicInteger()
        val requests = Collections.synchronizedList(mutableListOf<Pair<String?, String?>>())
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.url.encodedPath
                requests += request.method to path
                return when {
                    request.method == "GET" && path == "/v1/engagement-settings" -> {
                        if (settingsReads.incrementAndGet() == 1) {
                            settingsRequestSeen.countDown()
                            check(releaseSettingsResponse.await(5, TimeUnit.SECONDS))
                        }
                        MockResponse.Builder().code(200).body(settings("UTC")).build()
                    }
                    request.method == "PATCH" && path == "/v1/engagement-settings" ->
                        MockResponse.Builder().code(200).body(settings("America/Sao_Paulo")).build()
                    request.method == "POST" && path == "/v1/reading-records/$RECORD_ID/progress" ->
                        MockResponse.Builder().code(200).body(record(ReadingStatus.Reading, 100)).build()
                    request.method == "POST" && path == "/v1/reading-records/$RECORD_ID/complete" ->
                        MockResponse.Builder().code(200).body(record(ReadingStatus.Completed, 100)).build()
                    else -> MockResponse.Builder().code(500).body("unexpected request").build()
                }
            }
        }
        val fixture = controllerFixture()
        try {
            fixture.controller.updateBookPage(USER_BOOK_ID, page = 100, finish = true)
            assertTrue(settingsRequestSeen.await(5, TimeUnit.SECONDS))
            TimeZone.setDefault(TimeZone.getTimeZone("America/Sao_Paulo"))
            releaseSettingsResponse.countDown()

            val failedState = withTimeout(5_000) {
                fixture.state.first { USER_BOOK_ID in it.product.library.operationErrors }
            }
            assertFalse(USER_BOOK_ID in failedState.product.library.mutatingIds)
            assertEquals(listOf("GET" to "/v1/engagement-settings"), requests.toList())

            fixture.controller.updateBookPage(USER_BOOK_ID, page = 100, finish = true)
            val completedState = withTimeout(5_000) {
                fixture.state.first {
                    it.product.finishCelebrationBookId == USER_BOOK_ID &&
                        USER_BOOK_ID !in it.product.library.mutatingIds
                }
            }

            assertTrue(completedState.product.library.operationErrors.isEmpty())
            assertEquals(ReadingStatus.Completed, completedState.product.library.entries.single().currentRecord?.readingStatus)
            assertEquals(100, completedState.product.library.entries.single().currentRecord?.currentPage)
            assertEquals(
                listOf(
                    "GET" to "/v1/engagement-settings",
                    "GET" to "/v1/engagement-settings",
                    "PATCH" to "/v1/engagement-settings",
                    "POST" to "/v1/reading-records/$RECORD_ID/progress",
                    "POST" to "/v1/reading-records/$RECORD_ID/complete",
                ),
                requests.toList(),
            )
        } finally {
            releaseSettingsResponse.countDown()
            fixture.scope.cancel()
            TimeZone.setDefault(originalTimeZone)
        }
    }

    private fun controllerFixture(
        preferences: AppPreferences = AppPreferences(PreferencesContext()),
        readingTimeZoneSynchronizer: ReadingTimeZoneSynchronizer? = null,
    ): ControllerFixture {
        val state = MutableStateFlow(
            BookclubUiState(
                session = SessionState.Authenticated(AuthUser(id = ACCOUNT_ID)),
                product = ProductUiState(
                    library = LibraryUiState(entries = listOf(readingEntry())),
                ),
            ),
        )
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val store = SessionStore(
            mutableState = state,
            scope = scope,
            productRepository = repository,
            preferences = preferences,
            readingTimeZoneSynchronizer = readingTimeZoneSynchronizer,
        )
        var mutationCount = 0
        val intents = MutationIntentStore(idProvider = { "timezone-mutation-${++mutationCount}" })
            .also { it.setAccount(ACCOUNT_ID) }
        val helpers = TestSessionHelpers(state, intents)
        val host = TestLibraryHost()
        val ledger = CompletionCorrectionLedger(store, intents, helpers)
        return ControllerFixture(
            state = state,
            scope = scope,
            store = store,
            controller = ReadingController(
                store = store,
                productRepository = repository,
                copy = ProductCopy.forTesting(mapOf("savedToast" to ("Saved" to "Salvo"))),
                mutationIntents = intents,
                ledger = ledger,
                helpers = helpers,
                host = host,
            ),
        )
    }

    private data class ControllerFixture(
        val state: MutableStateFlow<BookclubUiState>,
        val scope: CoroutineScope,
        val store: SessionStore,
        val controller: ReadingController,
    )

    private class TestSessionHelpers(
        private val state: MutableStateFlow<BookclubUiState>,
        private val intents: MutationIntentStore,
    ) : SessionHelpers {
        override fun showToast(key: String) = Unit

        override fun setLibraryMutation(id: String, active: Boolean) {
            state.value = state.value.copy(
                product = state.value.product.copy(
                    library = state.value.product.library.copy(
                        mutatingIds = if (active) state.value.product.library.mutatingIds + id
                        else state.value.product.library.mutatingIds - id,
                        operationErrors = if (active) state.value.product.library.operationErrors - id
                        else state.value.product.library.operationErrors,
                    ),
                ),
            )
        }

        override fun setLibraryError(id: String, error: Throwable, fallbackKey: String) =
            setLibraryError(id, fallbackKey)

        override fun setLibraryError(id: String, message: String) {
            state.value = state.value.copy(
                product = state.value.product.copy(
                    library = state.value.product.library.copy(
                        mutatingIds = state.value.product.library.mutatingIds - id,
                        operationErrors = state.value.product.library.operationErrors + (id to message),
                    ),
                ),
            )
        }

        override fun finishLibraryMutation(id: String, toast: String?) {
            setLibraryMutation(id, active = false)
        }

        override fun clubError(error: Throwable?, language: ProductLanguage, fallbackKey: String) = fallbackKey

        override fun mutationIdOrNull(intent: MutationIntent): String? =
            runCatching { intents.idFor(intent) }.getOrNull()
    }

    private class TestLibraryHost : LibraryHost {
        override fun onAuthenticatedMutationSucceeded(operation: OperationId) = Unit
        override fun loadStreak(month: java.time.LocalDate?) = Unit
        override fun closeAllSheets() = Unit
        override fun loadSharedClubBook(clubId: String, clubBookId: String, force: Boolean) = Unit
        override fun refreshClubProjectionsAfterLibraryMutation(userBookId: String) = Unit
    }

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
            private var shouldClear = false

            override fun clear(): SharedPreferences.Editor = apply { shouldClear = true }
            override fun remove(key: String): SharedPreferences.Editor = apply { changes[key] = null }
            override fun putBoolean(key: String, value: Boolean): SharedPreferences.Editor = put(key, value)
            override fun putFloat(key: String, value: Float): SharedPreferences.Editor = put(key, value)
            override fun putInt(key: String, value: Int): SharedPreferences.Editor = put(key, value)
            override fun putLong(key: String, value: Long): SharedPreferences.Editor = put(key, value)
            override fun putString(key: String, value: String?): SharedPreferences.Editor = put(key, value)
            override fun putStringSet(key: String, values: MutableSet<String>?): SharedPreferences.Editor =
                put(key, values?.toSet())

            override fun apply() {
                if (shouldClear) values.clear()
                changes.forEach { (key, value) ->
                    if (value == null) values.remove(key) else values[key] = value
                }
            }

            override fun commit(): Boolean {
                apply()
                return true
            }

            private fun put(key: String, value: Any?): SharedPreferences.Editor = apply {
                changes[key] = value
            }
        }
    }

    private fun readingEntry(): LibraryEntry {
        val book = CatalogBook(id = BOOK_ID, source = "google_books", title = "A book", pageCount = 100)
        val userBook = UserBook(id = USER_BOOK_ID, book = book)
        val record = ReadingRecord(
            id = RECORD_ID,
            userBookId = USER_BOOK_ID,
            status = ReadingStatus.Reading.wireValue,
            currentPage = 25,
            totalPagesSnapshot = 100,
            book = book,
        )
        return LibraryEntry(userBook, record, listOf(record))
    }

    private fun settings(timeZone: String) =
        """{"timeZone":"$timeZone","streakReminderEnabled":true,"streakReminderLocalHour":20,"newClubBookNotificationsEnabled":true,"milestoneNotificationEnabled":true,"lastPresentedChangelogSequence":0}"""

    private fun record(status: ReadingStatus, page: Int, recordID: String = RECORD_ID) =
        """{"id":"$recordID","userBookId":"$USER_BOOK_ID","status":"${status.wireValue}","currentPage":$page,"totalPagesSnapshot":100,"confirmationPending":false,"book":{"id":"$BOOK_ID","source":"google_books","title":"A book","pageCount":100},"activityDayCounted":true,"activityDayReason":"counted"}"""

    private companion object {
        const val ACCOUNT_ID = "timezone-reader"
        const val BOOK_ID = "book-1"
        const val USER_BOOK_ID = "user-book-1"
        const val RECORD_ID = "record-1"
        const val NEW_RECORD_ID = "record-new-pass"
    }
}
