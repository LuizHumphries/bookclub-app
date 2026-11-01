package com.bookclub.app.feature.readinggoal

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.security.InMemoryCredentialStore
import com.bookclub.app.feature.readinggoal.models.*
import com.bookclub.app.feature.readinggoal.services.ReadingGoalFetching
import com.bookclub.app.feature.readinggoal.services.ReadingGoalService
import com.bookclub.app.feature.readinggoal.store.ReadingGoalList
import com.bookclub.app.feature.readinggoal.store.ReadingGoalStore
import com.bookclub.app.feature.streak.models.CalendarDay
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.*
import kotlinx.serialization.json.*
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/** Exercises actual owner calls; no whole-app state fixture or production test seam. */
class ReadingGoalStoreTests {
    private lateinit var server: MockWebServer
    private lateinit var http: ReadingGoalService
    private val today = { CalendarDay(2026, 10, 25) }
    @Before fun setUp() {
        server = MockWebServer(); server.start()
        val credentials = InMemoryCredentialStore().also { it.write(CredentialKey.SessionToken, "synthetic-session") }
        http = ReadingGoalService(ApiClient(server.url("/"), OkHttpClient(), credentials))
    }
    @After fun tearDown() = server.close()

    @Test fun draftSelectionAllowsReplacementButNotA501stBook() {
        val draft = (0 until 500).map(Int::toString).toMutableSet()
        assertNull(ReadingGoalSelection.adding("new", draft))
        assertEquals(500, ReadingGoalSelection.adding("0", draft)?.size)
        draft.remove("0")
        val replacement = requireNotNull(ReadingGoalSelection.adding("new", draft))
        assertEquals(500, replacement.size)
        assertTrue("new" in replacement)
        assertFalse("0" in replacement)
    }

    @Test fun addingBookPreservesLatestSelectionAndDoesNotDuplicate(): Unit = runBlocking {
        var ids = listOf("existing")
        var puts = 0
        val service = object : ReadingGoalFetching {
            fun snapshot(year: Int) = ReadingGoalSnapshot(year, ids.size,
                goalBooks = ids.map { ReadingGoalBook(it, it, it, finishedInGoalYear = false) })
            override suspend fun getGoal(year: Int, page: Int) = snapshot(year)
            override suspend fun putGoal(year: Int, targetBooks: Int, selectedBookIds: List<String>?): ReadingGoalSnapshot {
                puts++; ids = selectedBookIds.orEmpty(); return snapshot(year)
            }
        }
        val store = ReadingGoalStore(service, today)
        assertTrue(store.addBook("new", 2026))
        assertEquals(listOf("existing", "new"), ids)
        assertTrue(store.addBook("new", 2026))
        assertEquals(1, puts)
        assertEquals(2, store.currentView?.goalBooks?.size)
    }

    @Test fun addingBookDoesNotOverwriteWhenLatestGoalCannotBeLoaded(): Unit = runBlocking {
        var puts = 0
        val service = object : ReadingGoalFetching {
            override suspend fun getGoal(year: Int, page: Int): ReadingGoalSnapshot = error("offline")
            override suspend fun putGoal(year: Int, targetBooks: Int, selectedBookIds: List<String>?): ReadingGoalSnapshot {
                puts++; return ReadingGoalSnapshot(year)
            }
        }
        val store = ReadingGoalStore(service, today)
        assertFalse(store.addBook("new", 2026))
        assertTrue(store.saveFailed)
        assertEquals(0, puts)
    }

    @Test fun addingBookDoesNotOverwriteAnUnrecognisedExistingSelection(): Unit = runBlocking {
        var puts = 0
        val service = object : ReadingGoalFetching {
            override suspend fun getGoal(year: Int, page: Int) = ReadingGoalSnapshot(year, targetBooks = 2)
            override suspend fun putGoal(year: Int, targetBooks: Int, selectedBookIds: List<String>?): ReadingGoalSnapshot {
                puts++; return ReadingGoalSnapshot(year)
            }
        }
        val store = ReadingGoalStore(service, today)
        assertFalse(store.addBook("new", 2026))
        assertTrue(store.saveFailed)
        assertEquals(0, puts)
    }

    @Test fun refreshFollowsCurrentYearUntilReaderChoosesAnotherYear(): Unit = runBlocking {
        var day = CalendarDay(2026, 12, 31)
        val years = mutableListOf<Int>()
        val service = object : ReadingGoalFetching {
            override suspend fun getGoal(year: Int, page: Int): ReadingGoalSnapshot { years += year; return ReadingGoalSnapshot(year) }
            override suspend fun putGoal(year: Int, targetBooks: Int, selectedBookIds: List<String>?): ReadingGoalSnapshot = error("must not save")
        }
        val store = ReadingGoalStore(service, today = { day })
        day = CalendarDay(2027, 1, 2); store.refresh()
        assertEquals(2027, store.selectedYear)
        store.select(2026)
        day = CalendarDay(2028, 1, 1); store.refresh()
        assertEquals(2026, store.selectedYear)
        assertEquals(listOf(2027, 2026, 2028, 2026), years)
        assertFalse(store.isEditable(2027)); assertTrue(store.isEditable(2038)); assertFalse(store.isEditable(2039))
    }

    @Test fun currentGoalFollowsAccountYearWhenItChangesDuringLoading(): Unit = runBlocking {
        for (refresh in listOf(false, true)) {
            var day = CalendarDay(2026, 12, 31)
            val service = object : ReadingGoalFetching {
                override suspend fun getGoal(year: Int, page: Int): ReadingGoalSnapshot {
                    day = CalendarDay(2027, 1, 1)
                    return ReadingGoalSnapshot(year)
                }
                override suspend fun putGoal(year: Int, targetBooks: Int, selectedBookIds: List<String>?): ReadingGoalSnapshot = error("must not save")
            }
            val store = ReadingGoalStore(service, today = { day })

            if (refresh) store.refresh() else store.loadIfNeeded()

            assertEquals(2027, store.selectedYear)
            assertEquals(2027, store.currentView?.year)
            assertFalse(store.isInitialLoading)
        }
    }

    @Test fun yearChangeKeepsAChosenYearAndLoadsTheNewCurrentGoal(): Unit = runBlocking {
        var day = CalendarDay(2026, 12, 31)
        var advanceOnGet = false
        val service = object : ReadingGoalFetching {
            override suspend fun getGoal(year: Int, page: Int): ReadingGoalSnapshot {
                if (advanceOnGet) day = CalendarDay(2027, 1, 1)
                return ReadingGoalSnapshot(year)
            }
            override suspend fun putGoal(year: Int, targetBooks: Int, selectedBookIds: List<String>?): ReadingGoalSnapshot = error("must not save")
        }
        val store = ReadingGoalStore(service, today = { day })
        store.select(2028)
        advanceOnGet = true

        store.refresh()

        assertEquals(2028, store.selectedYear)
        assertEquals(2028, store.selectedView?.year)
        assertEquals(2027, store.currentView?.year)
    }

    @Test fun newCurrentYearShowsFailureWhenItsGoalCannotLoad(): Unit = runBlocking {
        var day = CalendarDay(2026, 12, 31)
        val service = object : ReadingGoalFetching {
            override suspend fun getGoal(year: Int, page: Int): ReadingGoalSnapshot {
                if (year == 2027) error("offline")
                day = CalendarDay(2027, 1, 1)
                return ReadingGoalSnapshot(year)
            }
            override suspend fun putGoal(year: Int, targetBooks: Int, selectedBookIds: List<String>?): ReadingGoalSnapshot = error("must not save")
        }
        val store = ReadingGoalStore(service, today = { day })

        store.refresh()

        assertTrue(store.hasHomeLoadFailure)
        assertFalse(store.isInitialLoading)
    }

    @Test fun saveCompletingAfterSessionLossCannotRepublishOrClearTheNewSessionSave(): Unit = runBlocking {
        val firstStarted = CountDownLatch(1); val releaseFirst = CountDownLatch(1)
        val secondStarted = CountDownLatch(1); val releaseSecond = CountDownLatch(1)
        val puts = AtomicInteger()
        dispatch { request ->
            check(request.method == "PUT")
            val target = Json.parseToJsonElement(requireNotNull(request.body).utf8()).jsonObject.getValue("targetBooks").jsonPrimitive.int
            if (puts.incrementAndGet() == 1) { firstStarted.countDown(); check(releaseFirst.await(5, TimeUnit.SECONDS)) }
            else { secondStarted.countDown(); check(releaseSecond.await(5, TimeUnit.SECONDS)) }
            response(target)
        }
        val store = ReadingGoalStore(http, today)
        try {
            val old = async { store.save(17, 2026) }; await(firstStarted)
            store.clearForSessionLoss()
            val fresh = async { store.save(22, 2026) }; await(secondStarted)
            releaseFirst.countDown(); assertFalse(old.await())
            assertNull(store.viewsByYear[2026]); assertTrue(store.isSaving); assertFalse(store.saveFailed)
            releaseSecond.countDown(); assertTrue(fresh.await())
            assertEquals(22, store.viewsByYear[2026]?.targetBooks); assertFalse(store.isSaving)
        } finally { releaseFirst.countDown(); releaseSecond.countDown() }
    }

    @Test fun loadInvalidatedBySaveStillClearsItsLoadingMarker(): Unit = runBlocking {
        val started = CountDownLatch(1); val release = CountDownLatch(1)
        dispatch { request -> if (request.method == "GET") { started.countDown(); check(release.await(5, TimeUnit.SECONDS)); response(null) } else response(33) }
        val store = ReadingGoalStore(http, today)
        try {
            val load = async { store.load(2026) }; await(started)
            assertTrue(store.save(33, 2026)); assertTrue(2026 in store.loadingYears)
            release.countDown(); load.await()
            assertFalse(2026 in store.loadingYears); assertEquals(33, store.viewsByYear[2026]?.targetBooks)
        } finally { release.countDown() }
    }

    @Test fun loadMoreInvalidatedBySaveStillClearsItsLoadingMarker(): Unit = runBlocking {
        val gate = CompletableDeferred<Unit>()
        val service = object : ReadingGoalFetching {
            override suspend fun getGoal(year: Int, page: Int): ReadingGoalSnapshot {
                if (page > 1) gate.await()
                return snapshotPage(year, page)
            }
            override suspend fun putGoal(year: Int, targetBooks: Int, selectedBookIds: List<String>?) = ReadingGoalSnapshot(year, targetBooks)
        }
        val store = ReadingGoalStore(service, today)
        store.load(2026)
        val more = async(start = CoroutineStart.UNDISPATCHED) { store.loadMore(2026, ReadingGoalList.Finished) }
        assertTrue(2026 in store.loadingMoreYears); assertTrue(store.save(33, 2026))
        gate.complete(Unit); more.await()
        assertFalse(2026 in store.loadingMoreYears); assertEquals(33, store.viewsByYear[2026]?.targetBooks)
        assertTrue(store.viewsByYear[2026]?.finishedBooks?.items?.isEmpty() == true)
    }

    @Test fun staleLoadMoreCleanupCannotClearTheNewSessionsLoadingMarker(): Unit = runBlocking {
        val first = CompletableDeferred<Unit>(); val second = CompletableDeferred<Unit>(); var pages = 0
        val service = object : ReadingGoalFetching {
            override suspend fun getGoal(year: Int, page: Int): ReadingGoalSnapshot {
                if (page > 1) { if (++pages == 1) first.await() else second.await() }
                return snapshotPage(year, page)
            }
            override suspend fun putGoal(year: Int, targetBooks: Int, selectedBookIds: List<String>?): ReadingGoalSnapshot = error("must not save")
        }
        val store = ReadingGoalStore(service, today)
        store.load(2026)
        val old = async(start = CoroutineStart.UNDISPATCHED) { store.loadMore(2026, ReadingGoalList.Finished) }
        store.clearForSessionLoss(); store.load(2026)
        val fresh = async(start = CoroutineStart.UNDISPATCHED) { store.loadMore(2026, ReadingGoalList.Finished) }
        first.complete(Unit); old.await(); assertTrue(2026 in store.loadingMoreYears)
        second.complete(Unit); fresh.await(); assertFalse(2026 in store.loadingMoreYears)
        assertEquals(2, store.viewsByYear[2026]?.finishedBooks?.page)
    }

    @Test fun authoritative404IsFailureOnlyBeforeAValidSnapshotExists(): Unit = runBlocking {
        val store = ReadingGoalStore(http, today)
        server.enqueue(MockResponse.Builder().code(404).body("""{"error":{"code":"NOT_FOUND"}}""").build())
        store.load(2026)
        assertTrue(store.selectedFailed); assertNull(store.selectedView)
        server.enqueue(response(12)); store.retry()
        assertFalse(store.selectedFailed); assertEquals(12, store.selectedView?.targetBooks)
        server.enqueue(MockResponse.Builder().code(404).body("""{"error":{"code":"NOT_FOUND"}}""").build())
        store.refresh()
        assertFalse(store.selectedFailed); assertEquals(12, store.selectedView?.targetBooks)
    }

    private fun snapshotPage(year: Int, page: Int) = ReadingGoalSnapshot(year, targetBooks = 20,
        finishedBooks = ReadingGoalBookPage(items = if (page == 1) emptyList() else listOf(ReadingGoalFinishedBook("record-2", "book-2", "catalog-2", "Second")), page = page, hasNextPage = page == 1))
    private fun dispatch(block: (RecordedRequest) -> MockResponse) {
        server.dispatcher = object : mockwebserver3.Dispatcher() { override fun dispatch(request: RecordedRequest) = block(request) }
    }
    private fun response(target: Int?) = MockResponse.Builder().code(200).body(
        """{"year":2026,"targetBooks":${target ?: "null"},"finishedCount":0,"pace":null,"reachedAt":null,"plannedAndFinished":0,"finishedBooks":{"items":[],"page":1,"limit":20,"hasNextPage":true},"plannedBooks":{"items":[],"page":1,"limit":20,"hasNextPage":false}}""").build()
    private suspend fun await(latch: CountDownLatch) { withContext(Dispatchers.IO) { assertTrue(latch.await(5, TimeUnit.SECONDS)) } }
}
