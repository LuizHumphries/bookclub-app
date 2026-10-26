package com.bookclub.app.feature.userbook.state

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.product.ProductRepositoryTestBase
import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.feature.library.store.setPage
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.feature.userbook.models.APIBook
import com.bookclub.app.feature.userbook.models.APIReadingRecord
import com.bookclub.app.feature.userbook.models.APIUserBook
import com.bookclub.app.feature.userbook.models.ReadingStatus
import com.bookclub.app.feature.userbook.services.UserBookService
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Exercises cancellation cleanup through UserBookModel -> LibraryStore -> UserBookService -> HTTP. */
class UserBookModelCancellationTests : ProductRepositoryTestBase() {
    @Test
    fun cancelledProgressRequestReleasesTheSameRouteBusyState() = runBlocking {
        val requestStarted = CountDownLatch(1)
        val releaseResponse = CountDownLatch(1)
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                requestStarted.countDown()
                check(releaseResponse.await(5, TimeUnit.SECONDS))
                return MockResponse.Builder().code(200).body(
                    """{"id":"record-1","userBookId":"book-1","status":"reading","currentPage":30,"totalPagesSnapshot":100,"book":{"id":"catalog-book","source":"google_books","externalId":"isbn-1","title":"Book","pageCount":100}}""",
                ).build()
            }
        }
        credentials.write(CredentialKey.SessionToken, "test-session")
        val service = UserBookService(ApiClient(server.url("/"), OkHttpClient(), credentials))
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val book = APIBook(
            id = "catalog-book",
            source = "google_books",
            externalId = "isbn-1",
            title = "Book",
            pageCount = 100,
        )
        val record = APIReadingRecord(
            id = "record-1",
            userBookId = "book-1",
            status = ReadingStatus.reading,
            currentPage = 25,
            totalPagesSnapshot = 100,
            book = book,
        )
        val store = LibraryStore(
            service = service,
            scope = scope,
            books = listOf(LibraryBook(APIUserBook(id = "book-1", annotations = emptyList(), book = book), record, listOf(record))),
            accountID = "account-1",
        )
        val model = UserBookModel("book-1", store)

        try {
            val mutation = scope.async {
                model.run { store.setPage(30, PartialDate.of(2026, 10, 26), forID = "book-1") }
            }
            await(requestStarted)
            assertTrue(model.isWorking)

            mutation.cancel()
            releaseResponse.countDown()
            joinAll(mutation)

            assertTrue(mutation.isCancelled)
            assertFalse(model.isWorking)
        } finally {
            releaseResponse.countDown()
            scope.cancel()
        }
    }

    private suspend fun await(latch: CountDownLatch) = withContext(Dispatchers.IO) {
        assertTrue(latch.await(5, TimeUnit.SECONDS))
    }
}
