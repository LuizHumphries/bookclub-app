package com.bookclub.app.feature.library.store

import com.bookclub.app.core.auth.pendingmutations.AndroidPendingMutationJournal
import com.bookclub.app.core.auth.pendingmutations.PendingMutationIntentDescriptor
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.product.DatePrecision
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.core.product.ProductRepositoryTestBase
import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.userbook.models.APIBook
import com.bookclub.app.feature.userbook.models.APIReadingRecord
import com.bookclub.app.feature.userbook.models.APIUserBook
import com.bookclub.app.feature.userbook.models.ReadingStatus
import com.bookclub.app.feature.userbook.models.ReadingTransition
import com.bookclub.app.feature.userbook.services.UserBookService
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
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

/** Exercises the actual LibraryStore -> UserBookService -> HTTP boundary. */
class LibraryStoreProgressTests : ProductRepositoryTestBase() {
    @Test
    fun progressRetryKeepsIdentityForTheSameDateAndChangesWithDatePrecision() = runBlocking {
        val firstRequestStarted = CountDownLatch(1)
        val releaseFirstRequest = CountDownLatch(1)
        val requestCount = AtomicInteger()
        val mutationIDs = CopyOnWriteArrayList<String>()
        dispatch { request ->
            val body = Json.parseToJsonElement(request.body!!.utf8()).jsonObject
            mutationIDs += body.getValue("clientMutationId").jsonPrimitive.content
            if (requestCount.incrementAndGet() == 1) {
                firstRequestStarted.countDown()
                check(releaseFirstRequest.await(5, TimeUnit.SECONDS))
            }
            ok(recordJson(ReadingStatus.reading, body.getValue("page").jsonPrimitive.content.toLong()))
        }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val journal = AndroidPendingMutationJournal()
        val store = store(scope, service(), entry(record = readingRecord(ReadingStatus.reading, 25)), journal)
        val month = requireNotNull(PartialDate.of(2026, 3, 19, DatePrecision.Month))
        val day = requireNotNull(PartialDate.of(2026, 3, 19, DatePrecision.Day))

        try {
            val interrupted = async { store.setPage(30, month, forID = UserBookID) }
            await(firstRequestStarted)
            interrupted.cancelAndJoin()
            releaseFirstRequest.countDown()

            assertEquals(30L, store.setPage(30, month, forID = UserBookID)?.currentPage)
            assertEquals(30L, store.setPage(30, day, forID = UserBookID)?.currentPage)

            assertEquals(3, mutationIDs.size)
            assertEquals(mutationIDs[0], mutationIDs[1])
            assertTrue(mutationIDs[1] != mutationIDs[2])
            val monthIntent = requireNotNull(
                PendingMutationIntentDescriptor.library(
                    "reading-progress:$RecordID:30:${month.wireValue}:${month.precision.wireValue}",
                ),
            )
            val dayIntent = requireNotNull(
                PendingMutationIntentDescriptor.library(
                    "reading-progress:$RecordID:30:${day.wireValue}:${day.precision.wireValue}",
                ),
            )
            assertEquals(mutationIDs[1], journal.latest(monthIntent, "account-a")?.mutationID)
            assertEquals(mutationIDs[2], journal.latest(dayIntent, "account-a")?.mutationID)
        } finally {
            releaseFirstRequest.countDown()
            scope.cancel()
        }
    }

    @Test
    fun positiveProgressWaitsForTimezonePreparationBeforePosting() = runBlocking {
        val preparationStarted = CountDownLatch(1)
        val releasePreparation = CountDownLatch(1)
        val requests = AtomicInteger()
        dispatch { request ->
            assertEquals("POST", request.method)
            assertEquals("/v1/reading-records/$RecordID/progress", request.url.encodedPath)
            requests.incrementAndGet()
            ok(recordJson(ReadingStatus.reading, 30))
        }
        val service = service {
            preparationStarted.countDown()
            withContext(Dispatchers.IO) {
                assertTrue(releasePreparation.await(5, TimeUnit.SECONDS))
            }
        }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val store = store(scope, service, entry(record = readingRecord(ReadingStatus.reading, 25)))

        try {
            val save = async { store.setPage(30, forID = UserBookID) }
            await(preparationStarted)
            assertNull(server.takeRequest(100, TimeUnit.MILLISECONDS))

            releasePreparation.countDown()
            assertEquals(30L, save.await()?.currentPage)

            val request = server.takeRequest(5, TimeUnit.SECONDS)
            assertNotNull(request)
            val body = Json.parseToJsonElement(requireNotNull(request).body!!.utf8()).jsonObject
            assertEquals("30", body.getValue("page").jsonPrimitive.content)
            assertTrue("readAt" !in body)
            assertTrue("readAtPrecision" !in body)
            assertEquals(1, requests.get())
        } finally {
            releasePreparation.countDown()
            scope.cancel()
        }
    }

    @Test
    fun equalAndDownwardPageCorrectionsDoNotRequireTimezonePreparation() = runBlocking {
        val preparationAttempts = AtomicInteger()
        val pages = CopyOnWriteArrayList<Long>()
        dispatch { request ->
            assertEquals("POST", request.method)
            assertEquals("/v1/reading-records/$RecordID/progress", request.url.encodedPath)
            val page = Json.parseToJsonElement(request.body!!.utf8())
                .jsonObject.getValue("page").jsonPrimitive.content.toLong()
            pages += page
            ok(recordJson(ReadingStatus.reading, page))
        }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val service = service {
            preparationAttempts.incrementAndGet()
            throw IOException("timezone sync unavailable")
        }
        val store = store(scope, service, entry(record = readingRecord(ReadingStatus.reading, 12)))

        try {
            assertEquals(12L, store.setPage(12, forID = UserBookID)?.currentPage)
            assertEquals(5L, store.setPage(5, forID = UserBookID)?.currentPage)

            assertEquals(0, preparationAttempts.get())
            assertEquals(listOf(12L, 5L), pages)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun completingAtTheExistingLastPageStillRequiresTimezonePreparation() = runBlocking {
        val preparationAttempts = AtomicInteger()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val store = store(
            scope,
            service {
                preparationAttempts.incrementAndGet()
                throw IOException("timezone sync unavailable")
            },
            entry(record = readingRecord(ReadingStatus.reading, 100, pageCount = 100)),
        )

        try {
            val result = runCatching { store.transition(UserBookID, ReadingTransition.complete) }

            assertTrue(result.exceptionOrNull() is IOException)
            assertEquals(1, preparationAttempts.get())
            assertEquals(ReadingStatus.reading, store.book(UserBookID)?.status)
            assertNull(server.takeRequest(100, TimeUnit.MILLISECONDS))
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun abandonedPassStartsAgainBeforePositiveProgressCanRetryTimezoneSync() = runBlocking {
        val preparationAttempts = AtomicInteger()
        val seenRequests = CopyOnWriteArrayList<String>()
        dispatch { request ->
            seenRequests += "${request.method} ${request.url.encodedPath}"
            when (request.url.encodedPath) {
                "/v1/user-books/$UserBookID/reading-records" -> MockResponse.Builder()
                    .code(201)
                    .body(recordJson(ReadingStatus.reading, 0, NewRecordID))
                    .build()
                "/v1/reading-records/$NewRecordID/progress" -> ok(recordJson(ReadingStatus.reading, 12, NewRecordID))
                else -> error("Unexpected request ${request.method} ${request.url.encodedPath}")
            }
        }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val store = store(
            scope,
            service {
                if (preparationAttempts.incrementAndGet() == 1) throw IOException("timezone sync unavailable")
            },
            entry(record = readingRecord(ReadingStatus.abandoned, 25)),
        )

        try {
            val restarted = requireNotNull(store.startReading(UserBookID))
            assertEquals(NewRecordID, restarted.record?.id)
            assertEquals(0L, restarted.currentPage)

            assertTrue(runCatching { store.setPage(12, forID = UserBookID) }.exceptionOrNull() is IOException)
            assertEquals(0L, store.book(UserBookID)?.currentPage)
            assertEquals(1, seenRequests.size)

            assertEquals(12L, store.setPage(12, forID = UserBookID)?.currentPage)
            assertEquals(2, preparationAttempts.get())
            assertEquals(
                listOf(
                    "POST /v1/user-books/$UserBookID/reading-records",
                    "POST /v1/reading-records/$NewRecordID/progress",
                ),
                seenRequests,
            )
        } finally {
            scope.cancel()
        }
    }

    private fun dispatch(block: (RecordedRequest) -> MockResponse) {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = block(request)
        }
    }

    private fun service(prepare: suspend () -> Unit = {}): UserBookService {
        credentials.write(CredentialKey.SessionToken, "test-session")
        return UserBookService(
            ApiClient(server.url("/"), OkHttpClient(), credentials),
            prepareReadingTimeZone = prepare,
        )
    }

    private fun store(
        scope: CoroutineScope,
        service: UserBookService,
        entry: LibraryBook,
        journal: AndroidPendingMutationJournal? = null,
    ): LibraryStore = LibraryStore(
        service = service,
        pendingMutationJournal = journal,
        scope = scope,
        books = listOf(entry),
        accountID = "account-a",
    ).also { it.hasLoaded = true }

    private fun entry(record: APIReadingRecord): LibraryBook {
        val book = APIUserBook(
            id = UserBookID,
            book = record.book,
        )
        return LibraryBook(book, record, listOf(record))
    }

    private fun readingRecord(
        status: ReadingStatus,
        page: Long,
        id: String = RecordID,
        pageCount: Int = 100,
    ) = APIReadingRecord(
        id = id,
        userBookId = UserBookID,
        status = status,
        currentPage = page,
        totalPagesSnapshot = pageCount.toLong(),
        updatedAt = "2026-10-26T12:00:00Z",
        book = APIBook(id = BookID, source = "google_books", externalId = "isbn-1", title = "Test book", pageCount = pageCount),
    )

    private fun recordJson(status: ReadingStatus, page: Long, id: String = RecordID) =
        """{"id":"$id","userBookId":"$UserBookID","status":"${status.wireValue}","currentPage":$page,"totalPagesSnapshot":100,"updatedAt":"2026-10-26T12:00:00Z","book":{"id":"$BookID","source":"google_books","externalId":"isbn-1","title":"Test book","pageCount":100}}"""

    private fun ok(body: String) = MockResponse.Builder().code(200).body(body).build()

    private suspend fun await(latch: CountDownLatch) = withContext(Dispatchers.IO) {
        assertTrue(latch.await(5, TimeUnit.SECONDS))
    }

    companion object {
        private const val UserBookID = "user-book-1"
        private const val BookID = "book-1"
        private const val RecordID = "record-1"
        private const val NewRecordID = "record-new"
    }
}
