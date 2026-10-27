package com.bookclub.app.feature.library.store

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.ProductRepositoryTestBase
import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.feature.clubs.services.ClubService
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.userbook.models.APIBook
import com.bookclub.app.feature.userbook.models.APIUserBook
import com.bookclub.app.feature.userbook.models.APIUserBookAnnotation
import com.bookclub.app.feature.userbook.services.UserBookService
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockResponse
import okhttp3.OkHttpClient
import org.junit.Assert.*
import org.junit.Test

class LibraryStoreNotesTests : ProductRepositoryTestBase() {
    @Test fun lostReviewAcknowledgementRetainsItsRetryIDWithoutAliasingADifferentDraft() = runBlocking {
        // These two real drafts collide in Java's String hash but must remain distinct intents.
        assertEquals("Aa".hashCode(), "BB".hashCode())
        credentials.write(CredentialKey.SessionToken, "synthetic-session")
        val dropFirstAcknowledgement = AtomicBoolean(true)
        val http = OkHttpClient.Builder().retryOnConnectionFailure(false).addNetworkInterceptor { chain ->
            val response = chain.proceed(chain.request())
            if (dropFirstAcknowledgement.compareAndSet(true, false)) {
                response.close()
                throw IOException("Synthetic response lost after the server accepted this draft")
            }
            response
        }.build()
        val client = ApiClient(server.url("/"), http, credentials)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val store = LibraryStore(service = UserBookService(client), scope = scope, accountID = "reader",
            books = listOf(book()))
        listOf("Aa", "BB", "Aa").forEach { draft ->
            server.enqueue(MockResponse.Builder().code(200).body(annotation(draft)).build())
        }
        try {
            val lost = runCatching { store.updateReview("Aa", false, "annotation", "user-book") }.exceptionOrNull()
            assertTrue(lost is ApiCallException && lost.failure is ApiFailure.Transport)
            assertEquals("old", store.book("user-book")?.reviewAnnotation?.text)
            store.updateReview("BB", false, "annotation", "user-book")
            assertEquals("BB", store.book("user-book")?.reviewAnnotation?.text)
            store.updateReview("Aa", false, "annotation", "user-book")
            assertEquals("Aa", store.book("user-book")?.reviewAnnotation?.text)
            val bodies = (1..3).map {
                val request = server.takeRequest()
                assertEquals("PATCH", request.method)
                assertEquals("/v1/user-books/user-book/annotations/annotation", request.url.encodedPath)
                Json.parseToJsonElement(requireNotNull(request.body).utf8()).jsonObject
            }
            assertEquals(listOf("Aa", "BB", "Aa"), bodies.map { it.getValue("text").jsonPrimitive.content })
            val mutationIDs = bodies.map { it.getValue("clientMutationId").jsonPrimitive.content }
            assertNotEquals(mutationIDs[0], mutationIDs[1])
            assertEquals(mutationIDs[0], mutationIDs[2])
        } finally {
            scope.cancel()
            http.dispatcher.executorService.shutdown()
            http.connectionPool.evictAll()
        }
    }

    @Test fun acceptedPlannedYearInstallsTheBookWithoutRequestingUnrelatedClubProjections() = runBlocking {
        credentials.write(CredentialKey.SessionToken, "synthetic-session")
        val client = ApiClient(server.url("/"), OkHttpClient(), credentials)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val store = LibraryStore(service = UserBookService(client), clubService = ClubService(client),
            scope = scope, accountID = "reader", books = listOf(book()))
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"id":"user-book","plannedYear":2027,"annotations":[],"book":{"id":"book","title":"A book"}}"""
        ).build())
        // A pre-fix extra GET finishes promptly and remains visible in the request-count assertion.
        server.enqueue(MockResponse.Builder().code(503).body("""{"code":"SERVICE_UNAVAILABLE","message":"Unexpected Club read"}""").build())
        try {
            val updated = store.setPlannedYear(2027, "user-book")
            assertEquals(2027, updated?.userBook?.plannedYear)
            assertEquals(2027, store.book("user-book")?.userBook?.plannedYear)
            val request = server.takeRequest()
            assertEquals("PATCH", request.method)
            assertEquals("/v1/user-books/user-book", request.url.encodedPath)
            assertEquals(1, server.requestCount)
        } finally { scope.cancel() }
    }

    private fun book() = LibraryBook(APIUserBook(id = "user-book", book = APIBook(id = "book", title = "A book"),
        annotations = listOf(APIUserBookAnnotation("annotation", "user-book", text = "old"))), record = null)
    private fun annotation(text: String) =
        """{"annotationId":"annotation","ownerUserBookId":"user-book","text":"$text","kind":"review","visibility":"all_clubs"}"""
}
