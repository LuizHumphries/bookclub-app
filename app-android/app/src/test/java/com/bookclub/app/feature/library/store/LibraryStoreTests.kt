package com.bookclub.app.feature.library.store

import com.bookclub.app.core.auth.pendingmutations.AndroidPendingMutationJournal
import com.bookclub.app.core.auth.pendingmutations.PendingMutationAccountScope
import com.bookclub.app.core.auth.pendingmutations.PendingMutationExpiredError
import com.bookclub.app.core.auth.pendingmutations.PendingMutationIntentDescriptor
import com.bookclub.app.core.auth.pendingmutations.PendingMutationJournalDataStore
import com.bookclub.app.core.auth.pendingmutations.PendingMutationPhase
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.product.ProductRepositoryTestBase
import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.feature.clubs.models.APIClub
import com.bookclub.app.feature.clubs.models.ClubState
import com.bookclub.app.feature.clubs.services.ClubService
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.library.models.LibraryFilter
import com.bookclub.app.feature.userbook.models.APIBook
import com.bookclub.app.feature.userbook.models.APIReadingRecord
import com.bookclub.app.feature.userbook.models.APIUserBook
import com.bookclub.app.feature.userbook.models.ReadingStatus
import com.bookclub.app.feature.userbook.services.UserBookService
import java.time.Duration
import java.time.Instant
import java.util.concurrent.CountDownLatch
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Store contract tests use its real service and transport boundary. */
class LibraryStoreTests : ProductRepositoryTestBase() {
    @Test
    fun initialLibraryFilterUsesTheFirstNonemptyShelfInProductPriority() {
        assertEquals(
            LibraryFilter.Reading,
            preferredFilter(listOf(filterEntry("reading"), filterEntry("want"), filterEntry("paused"), filterEntry("completed"))),
        )
        assertEquals(LibraryFilter.WantToRead, preferredFilter(listOf(filterEntry("want"), filterEntry("paused"), filterEntry("completed"))))
        assertEquals(LibraryFilter.Paused, preferredFilter(listOf(filterEntry("paused"), filterEntry("completed"))))
        assertEquals(LibraryFilter.Finished, preferredFilter(listOf(filterEntry("completed"))))
        assertEquals(LibraryFilter.All, preferredFilter(emptyList()))
    }

    @Test
    fun cancellingReloadClearsOnlyTheCurrentLoadingState() = runBlocking {
        val started = listOf(CountDownLatch(1), CountDownLatch(1))
        val release = CountDownLatch(1)
        val userBookReads = AtomicInteger()
        dispatch { request ->
            when (request.method to request.url.encodedPath) {
                "GET" to "/v1/user-books" -> {
                    val index = userBookReads.getAndIncrement()
                    started[index].countDown()
                    check(release.await(5, TimeUnit.SECONDS))
                    page(userBookJson())
                }
                "GET" to "/v1/reading-records" -> page()
                else -> error("Unexpected request ${request.method} ${request.url.encodedPath}")
            }
        }
        val scope = scope()
        val store = store(scope, listOf(LibraryBook(userBook(), record = null))).also { it.hasLoaded = true }
        try {
            val older = scope.async { store.reload() }
            await(started[0])
            val newer = scope.async { store.reload() }
            await(started[1])
            older.cancelAndJoin()
            assertTrue("An older cancellation must not clear the newer loading state", store.isLoading)
            newer.cancelAndJoin()
            assertFalse("A cancelled current reload must clear the loading state", store.isLoading)
        } finally {
            release.countDown()
            scope.cancel()
        }
    }

    @Test
    fun cancellingClubOnlyReloadClearsLoadingState() = runBlocking {
        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        dispatch { request ->
            assertEquals("/v1/clubs", request.url.encodedPath)
            started.countDown()
            check(release.await(5, TimeUnit.SECONDS))
            MockResponse.Builder().code(200).body("[]").build()
        }
        val scope = scope()
        val clubs = ClubService(ApiClient(server.url("/"), OkHttpClient(), credentials))
        val store = LibraryStore(clubService = clubs, scope = scope)
        try {
            val reload = scope.async { store.reloadClubs() }
            await(started)
            assertTrue(store.isLoading)
            reload.cancelAndJoin()
            assertFalse("A cancelled Club reload must clear the loading state", store.isLoading)
        } finally {
            release.countDown()
            scope.cancel()
        }
    }

    @Test
    fun acceptedPlannedYearMutationFencesAnOlderShelfReload() = runBlocking {
        val book = userBook(plannedYear = 2024)
        val listStarted = CountDownLatch(1)
        val releaseList = CountDownLatch(1)
        dispatch { request ->
            when (request.method to request.url.encodedPath) {
                "GET" to "/v1/user-books" -> {
                    listStarted.countDown()
                    check(releaseList.await(5, TimeUnit.SECONDS))
                    page(userBookJson(plannedYear = 2025))
                }
                "GET" to "/v1/reading-records" -> page()
                "PATCH" to "/v1/user-books/$UserBookID" -> ok(userBookJson(plannedYear = 2027))
                else -> error("Unexpected request ${request.method} ${request.url.encodedPath}")
            }
        }
        val scope = scope()
        val store = store(scope, listOf(LibraryBook(book, record = null))).also { it.hasLoaded = true }

        try {
            val oldReload = scope.async { store.reload() }
            await(listStarted)
            store.setPlannedYear(2027, forID = UserBookID)
            releaseList.countDown()

            assertFalse(oldReload.await())
            assertEquals(2027, store.book(UserBookID)?.userBook?.plannedYear)
            assertFalse(store.state.value.isLoading)
        } finally {
            releaseList.countDown()
            scope.cancel()
        }
    }

    @Test
    fun acceptedRemovalCannotBeReversedByAnOlderShelfReload() = runBlocking {
        val book = userBook()
        val listStarted = CountDownLatch(1)
        val releaseList = CountDownLatch(1)
        dispatch { request ->
            when (request.method to request.url.encodedPath) {
                "GET" to "/v1/user-books" -> {
                    listStarted.countDown()
                    check(releaseList.await(5, TimeUnit.SECONDS))
                    page(userBookJson())
                }
                "GET" to "/v1/reading-records" -> page()
                "DELETE" to "/v1/user-books/$UserBookID" -> empty(204)
                else -> error("Unexpected request ${request.method} ${request.url.encodedPath}")
            }
        }
        val scope = scope()
        val store = store(scope, listOf(LibraryBook(book, record = null))).also { it.hasLoaded = true }

        try {
            val oldReload = scope.async { store.reload() }
            await(listStarted)
            store.remove(forID = UserBookID)
            releaseList.countDown()

            assertFalse(oldReload.await())
            assertTrue(store.books.isEmpty())
            assertFalse(store.state.value.isLoading)
        } finally {
            releaseList.countDown()
            scope.cancel()
        }
    }

    @Test
    fun deletingCurrentReadingPromotesChronologicallyNewestRemainingPassAcrossTimeZones() = runBlocking {
        val book = userBook()
        val olderButLaterInUTC = readingRecord("older-utc-later", "2025-12-31T23:00:00Z", book.book)
        val newerLocalButEarlierInUTC = readingRecord("newer-local-earlier-utc", "2026-01-01T00:00:00+02:00", book.book)
        val current = readingRecord("current", "2026-02-01T00:00:00Z", book.book)
        dispatch { request ->
            assertEquals("DELETE", request.method)
            assertEquals("/v1/reading-records/current", request.url.encodedPath)
            empty(204)
        }
        val scope = scope()
        val store = store(
            scope,
            listOf(LibraryBook(book, current, listOf(current, newerLocalButEarlierInUTC, olderButLaterInUTC))),
        )

        try {
            store.deleteReadingRecord(current.id)
            assertEquals(olderButLaterInUTC.id, store.book(UserBookID)?.record?.id)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun failedInitialLoadLeavesTheRetryStateInsteadOfTheLoadingSkeleton() = runBlocking {
        dispatch { MockResponse.Builder().code(503).body(errorBody()).build() }
        val scope = scope()
        val store = LibraryStore(service = service(), scope = scope)

        try {
            assertFalse(store.reload())
            assertTrue(store.state.value.loadFailed)
            assertFalse(store.state.value.isLoading)
            assertFalse(store.state.value.isInitialLoad)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun oldAccountMutationResponseCannotRepublishIntoTheNextAccount() = runBlocking {
        val updateStarted = CountDownLatch(1)
        val releaseUpdate = CountDownLatch(1)
        dispatch { request ->
            assertEquals("PATCH", request.method)
            assertEquals("/v1/user-books/$UserBookID", request.url.encodedPath)
            updateStarted.countDown()
            check(releaseUpdate.await(5, TimeUnit.SECONDS))
            ok(userBookJson(plannedYear = 2027))
        }
        val scope = scope()
        val store = store(scope, listOf(LibraryBook(userBook(plannedYear = 2024), record = null)), accountID = "account-1")

        try {
            val mutation = scope.async { store.setPlannedYear(2027, forID = UserBookID) }
            await(updateStarted)
            store.bindPendingMutationAccount("account-2")
            releaseUpdate.countDown()

            assertNull(mutation.await())
            assertTrue(store.books.isEmpty())
        } finally {
            releaseUpdate.countDown()
            scope.cancel()
        }
    }

    @Test
    fun oldAccountFailureCannotSettleTheNewAccountsSamePlannedYearMutation() = runBlocking {
        val firstStarted = CountDownLatch(1)
        val secondStarted = CountDownLatch(1)
        val releaseFirst = CountDownLatch(1)
        val releaseSecond = CountDownLatch(1)
        val requestCount = AtomicInteger()
        val firstID = AtomicReference<String>()
        val secondID = AtomicReference<String>()
        val dataStore = MemoryPendingMutationJournalDataStore()
        val journal = AndroidPendingMutationJournal(dataStore = dataStore)
        val accountScope = PendingMutationAccountScope("account-1", journal)
        dispatch { request ->
            assertEquals("PATCH", request.method)
            val mutationID = requestBody(request).getValue("clientMutationId").jsonPrimitive.content
            when (requestCount.incrementAndGet()) {
                1 -> {
                    firstID.set(mutationID)
                    firstStarted.countDown()
                    check(releaseFirst.await(5, TimeUnit.SECONDS))
                    MockResponse.Builder().code(503).body(errorBody()).build()
                }
                2 -> {
                    secondID.set(mutationID)
                    secondStarted.countDown()
                    check(releaseSecond.await(5, TimeUnit.SECONDS))
                    ok(userBookJson(plannedYear = 2027))
                }
                else -> error("Unexpected planned-year request")
            }
        }
        val scope = scope()
        val store = LibraryStore(
            service = service(),
            pendingMutationJournal = journal,
            pendingMutationAccountScope = accountScope,
            scope = scope,
            books = listOf(LibraryBook(userBook(plannedYear = 2024), record = null)),
            accountID = "account-1",
        )
        val intent = PendingMutationIntentDescriptor.safe("user-book.planned-year", UserBookID, "2027")

        try {
            val firstMutation = scope.async {
                runCatching { store.setPlannedYear(2027, forID = UserBookID) }.exceptionOrNull()
            }
            await(firstStarted)
            store.bindPendingMutationAccount("account-2")
            val secondMutation = scope.async { store.setPlannedYear(2027, forID = UserBookID) }
            await(secondStarted)

            assertTrue(firstID.get() != secondID.get())
            releaseFirst.countDown()
            assertNotNull(firstMutation.await())
            val pending = AndroidPendingMutationJournal(dataStore = dataStore).latest(intent, "account-2")
            assertEquals(secondID.get(), pending?.mutationID)
            assertEquals(PendingMutationPhase.Pending, pending?.phase)

            releaseSecond.countDown()
            secondMutation.await()
            assertEquals(PendingMutationPhase.Completed, journal.latest(intent, "account-2")?.phase)
        } finally {
            releaseFirst.countDown()
            releaseSecond.countDown()
            scope.cancel()
        }
    }

    @Test
    fun expiredLibraryIntentGetsFreshIdentityOnlyAfterFullShelfReconciliation() = runBlocking {
        var now = Instant.parse("2026-10-26T12:00:00Z").toEpochMilli()
        val recordsReads = AtomicInteger()
        val startMutationIDs = CopyOnWriteArrayList<String>()
        val dataStore = MemoryPendingMutationJournalDataStore()
        val journal = AndroidPendingMutationJournal(dataStore = dataStore, nowEpochMillis = { now })
        val accountScope = PendingMutationAccountScope("account-a", journal)
        val intent = requireNotNull(PendingMutationIntentDescriptor.library("reading-start:$UserBookID:new"))
        journal.save("expired-id", intent, "account-a", Instant.ofEpochMilli(now))
        now += Duration.ofDays(4).toMillis()
        dispatch { request ->
            when (request.method to request.url.encodedPath) {
                "GET" to "/v1/user-books" -> page(userBookJson())
                "GET" to "/v1/reading-records" -> if (recordsReads.incrementAndGet() == 1) {
                    MockResponse.Builder().code(503).body(errorBody()).build()
                } else {
                    page()
                }
                "POST" to "/v1/user-books/$UserBookID/reading-records" -> {
                    startMutationIDs += requestBody(request).getValue("clientMutationId").jsonPrimitive.content
                    MockResponse.Builder().code(201).body(recordJson(ReadingStatus.reading, 0, "record-1")).build()
                }
                else -> error("Unexpected request ${request.method} ${request.url.encodedPath}")
            }
        }
        val scope = scope()
        val store = LibraryStore(
            service = service(),
            pendingMutationJournal = journal,
            pendingMutationAccountScope = accountScope,
            scope = scope,
            books = listOf(LibraryBook(userBook(), record = null)),
            accountID = "account-a",
        )

        try {
            assertTrue(runCatching { store.startReading(UserBookID) }.exceptionOrNull() is PendingMutationExpiredError)
            assertTrue(store.mutationReconciliationRequired)

            assertFalse(store.reconcileExpiredMutations())
            assertTrue(store.mutationReconciliationRequired)
            assertEquals(PendingMutationPhase.Pending, journal.latest(intent, "account-a")?.phase)

            assertTrue(store.reconcileExpiredMutations())
            assertFalse(store.mutationReconciliationRequired)
            assertEquals(PendingMutationPhase.Expired, journal.latest(intent, "account-a")?.phase)

            store.startReading(UserBookID)
            assertEquals(1, startMutationIDs.size)
            assertTrue(startMutationIDs.single() != "expired-id")
            assertEquals(PendingMutationPhase.Completed, journal.latest(intent, "account-a")?.phase)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun acceptedClubIsPublishedToTheLibraryStoreBeforeItsFeedbackIsConsumed() {
        val scope = scope()
        val store = LibraryStore(scope = scope)
        val club = APIClub(
            id = "club-1",
            name = "Reader circle",
            description = null,
            avatarPreset = null,
            state = ClubState.Open,
        )

        try {
            store.upsertAcceptedClub(club)
            val accepted = requireNotNull(store.state.value.clubJoinFeedback)
            assertEquals("club-1", accepted.clubID)
            assertEquals("club-1", store.state.value.clubs.single().id)
            store.consumeClubJoinFeedback(accepted)
            assertNull(store.state.value.clubJoinFeedback)
            store.removeClub("club-1")
            assertTrue(store.state.value.clubs.isEmpty())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun freshlyRestrictedClubCannotReuseAnUnrestrictedSummaryNameInAudienceOptions() = runBlocking {
        val restricted = java.util.concurrent.atomic.AtomicBoolean(true)
        val name = "Private Club Identity Sentinel"
        val membership = """{"id":"membership-1","role":"owner","state":"active","joinedAt":"2026-01-01T00:00:00Z","blockedAt":null,"createdAt":"2026-01-01T00:00:00Z","updatedAt":"2026-01-01T00:00:00Z","availableActions":[]}"""
        fun club(isRestricted: Boolean) = """{"id":"club-1","name":"$name","description":null,"avatarPreset":null,"state":"open","allowsReadingImport":true,"closedAt":null,"createdAt":"2026-01-01T00:00:00Z","updatedAt":"2026-01-01T00:00:00Z","viewerMembership":$membership,"availableActions":[],"isRestricted":$isRestricted}"""
        val oldSummary = club(false).dropLast(1) + """, "summary":{"memberCount":1,"bookCount":1,"bookConnections":[{"bookId":"$BookID","externalId":"isbn-1","hasViewerReading":true}],"viewerReading":null}}"""
        dispatch { request ->
            when (request.method to request.url.encodedPath) {
                "GET" to "/v1/clubs" -> ok("[$oldSummary]")
                "GET" to "/v1/clubs/club-1" -> ok(club(restricted.get()))
                "GET" to "/v1/clubs/club-1/memberships" -> ok("""{"memberships":[$membership],"policy":{"maxMembershipsPerClub":5,"totalMemberships":1}}""")
                "GET" to "/v1/clubs/club-1/club-books" -> ok("""{"clubBooks":[{"id":"club-book-1","clubId":"club-1","state":"available","book":{"id":"$BookID","source":"google_books","externalId":"isbn-1","title":"Test book"}}],"policy":{"maxAvailableClubBooks":5,"availableClubBooks":1},"page":1,"limit":100,"hasNextPage":false}""")
                "GET" to "/v1/clubs/club-1/readings" -> ok("""{"readings":[]}""")
                else -> error("Unexpected request ${request.method} ${request.url.encodedPath}")
            }
        }
        credentials.write(CredentialKey.SessionToken, "test-session")
        val clubService = com.bookclub.app.feature.clubs.services.ClubService(ApiClient(server.url("/"), OkHttpClient(), credentials))
        val scope = scope()
        val store = LibraryStore(clubService = clubService, scope = scope, accountID = "reader-1")
        val book = userBook().book
        try {
            assertTrue(store.reloadClubs())
            assertFalse(store.clubs.single().isRestricted)
            assertEquals(name, store.clubs.single().name)
            val loaders: List<suspend () -> List<com.bookclub.app.feature.clubs.models.ClubBookAudienceOption>> = listOf(
                { store.annotationAudienceOptions(book) },
                { store.pageReactionAudienceOptions(book) },
            )
            for (load in loaders) {
                assertTrue("A newer restricted detail must override the stale unrestricted list identity", load().isEmpty())
            }
            restricted.set(false)
            for (load in loaders) {
                val option = load().single()
                assertEquals("club-book-1", option.clubBookID)
                assertEquals(name, option.clubName)
            }
            assertEquals("The read-only restriction must not rewrite the cached source name", name, store.clubs.single().name)
        } finally {
            scope.cancel()
        }
    }

    private fun service(): UserBookService {
        credentials.write(CredentialKey.SessionToken, "test-session")
        return UserBookService(ApiClient(server.url("/"), OkHttpClient(), credentials))
    }

    private fun store(
        scope: CoroutineScope,
        books: List<LibraryBook>,
        accountID: String? = null,
    ) = LibraryStore(service = service(), scope = scope, books = books, accountID = accountID)

    private fun preferredFilter(books: List<LibraryBook>): LibraryFilter {
        val scope = scope()
        return try {
            LibraryStore(scope = scope, books = books).preferredLibraryFilter
        } finally {
            scope.cancel()
        }
    }

    private fun filterEntry(status: String): LibraryBook {
        val book = APIBook(id = "catalog-$status", title = status, pageCount = 100)
        val record = when (status) {
            "want" -> null
            else -> APIReadingRecord(
                id = "record-$status",
                userBookId = status,
                status = ReadingStatus.fromWire(status),
                totalPagesSnapshot = 100,
                book = book,
            )
        }
        return LibraryBook(APIUserBook(id = status, book = book), record, emptyList())
    }

    private fun scope() = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun dispatch(block: (RecordedRequest) -> MockResponse) {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = block(request)
        }
    }

    private fun page(vararg items: String) = MockResponse.Builder().code(200).body(
        """{"page":1,"limit":100,"hasNextPage":false,"items":[${items.joinToString(",")}] }""",
    ).build()

    private fun userBook(id: String = UserBookID, plannedYear: Int? = null) = APIUserBook(
        id = id,
        plannedYear = plannedYear,
        book = APIBook(id = BookID, source = "google_books", externalId = "isbn-1", title = "Test book"),
    )

    private fun userBookJson(id: String = UserBookID, plannedYear: Int? = null) =
        """{"id":"$id","plannedYear":${plannedYear?.toString() ?: "null"},"book":{"id":"$BookID","source":"google_books","externalId":"isbn-1","title":"Test book"}}"""

    private fun readingRecord(id: String, updatedAt: String, book: APIBook) = APIReadingRecord(
        id = id,
        userBookId = UserBookID,
        status = ReadingStatus.completed,
        currentPage = 100,
        totalPagesSnapshot = 100,
        updatedAt = updatedAt,
        book = book,
    )

    private fun recordJson(status: ReadingStatus, page: Long, id: String) =
        """{"id":"$id","userBookId":"$UserBookID","status":"${status.wireValue}","currentPage":$page,"totalPagesSnapshot":100,"updatedAt":"2026-10-26T12:00:00Z","book":{"id":"$BookID","source":"google_books","externalId":"isbn-1","title":"Test book","pageCount":100}}"""

    private fun requestBody(request: RecordedRequest) = Json.parseToJsonElement(request.body!!.utf8()).jsonObject

    private fun ok(body: String) = MockResponse.Builder().code(200).body(body).build()
    private fun empty(code: Int) = MockResponse.Builder().code(code).build()
    private fun errorBody() = """{"code":"SERVICE_UNAVAILABLE","message":"Unavailable"}"""

    private suspend fun await(latch: CountDownLatch) = withContext(Dispatchers.IO) {
        assertTrue(latch.await(5, TimeUnit.SECONDS))
    }

    private class MemoryPendingMutationJournalDataStore : PendingMutationJournalDataStore {
        private var contents: ByteArray? = null
        override fun read(): ByteArray? = contents?.copyOf()
        override fun write(data: ByteArray) { contents = data.copyOf() }
        override fun delete() { contents = null }
    }

    companion object {
        private const val UserBookID = "user-book-1"
        private const val BookID = "book-1"
    }
}
