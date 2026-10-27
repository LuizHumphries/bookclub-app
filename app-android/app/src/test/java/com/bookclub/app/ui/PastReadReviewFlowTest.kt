package com.bookclub.app.ui

import com.bookclub.app.testsupport.MainDispatcherRule
import org.junit.Rule
import com.bookclub.app.core.auth.*
import com.bookclub.app.core.copy.*
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.security.InMemoryCredentialStore
import com.bookclub.app.feature.clubs.detail.*
import com.bookclub.app.feature.clubs.services.ClubService
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.feature.search.services.BookSearchService
import com.bookclub.app.ui.theme.AccessibilityAnnouncing
import com.bookclub.app.ui.theme.BookclubToastCenter
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.*
import kotlinx.serialization.json.*
import mockwebserver3.*
import okhttp3.OkHttpClient
import org.junit.Assert.*
import org.junit.Test

/** The real Detail review owner, not the removed global loading/pending predicates. */
class PastReadReviewFlowTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()
    @Test fun pendingNoticeAndLoadingFollowTheRealRequestAndAcceptedDecision(): Unit = runBlocking {
        val initialStarted = CountDownLatch(1)
        val releaseInitial = CountDownLatch(1)
        val refreshStarted = CountDownLatch(1)
        val releaseRefresh = CountDownLatch(1)
        val reads = AtomicInteger()
        MockWebServer().use { server ->
            server.dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse = when (request.method) {
                    "POST" -> MockResponse.Builder().code(200).body(review(false)).build()
                    else -> when (reads.incrementAndGet()) {
                        1 -> { initialStarted.countDown(); check(releaseInitial.await(10, TimeUnit.SECONDS)); page(true) }
                        2 -> MockResponse.Builder().code(503).body("""{"code":"DATABASE_BAD_CONNECTION"}""").build()
                        else -> { refreshStarted.countDown(); check(releaseRefresh.await(10, TimeUnit.SECONDS)); page(false) }
                    }
                }
            }
            server.start()
            val credentials = InMemoryCredentialStore().also { it.write(CredentialKey.SessionToken, "synthetic-session") }
            val client = ApiClient(server.url("/"), OkHttpClient(), credentials)
            val auth = AuthService(AuthRepository(client, credentials),
                session = { AuthSessionSnapshot(AuthUser("reader", "Reader"), 1L) }, onUserUpdated = {}, onSignedOut = {})
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
            try {
                val copy = ProductCopy.forTesting(mapOf(
                    "clubPastReadReviewError" to ("refresh failed" to "refresh failed"),
                    "clubPastReadReviewResolved" to ("decision saved" to "decision saved"),
                    "apiErrorDatabase" to ("unavailable" to "unavailable"),
                )).bookclubCopy(ProductLanguage.EnglishUS)
                val view = ClubDetailViewState("club", LibraryStore(scope = scope), ClubService(client), BookSearchService(client),
                    onOpenClubBook = {}, onOpenMembers = {}, onDeparted = {}, copy = copy, authService = auth,
                    toasts = BookclubToastCenter(AccessibilityAnnouncing {}, scope), dismiss = {}, scope = scope)
                val initial = launch(start = CoroutineStart.UNDISPATCHED) { view.loadPastReadReviews() }
                assertTrue(withContext(Dispatchers.IO) { initialStarted.await(5, TimeUnit.SECONDS) })
                assertTrue(view.isLoadingPastReadReviews)
                assertTrue(view.pastReadReviews.isEmpty())
                releaseInitial.countDown(); initial.join()
                assertFalse(view.isLoadingPastReadReviews)
                assertEquals(listOf("club-book:member"), view.pendingPastReadReviews.map { it.id })
                val firstRequest = server.takeRequest()
                assertEquals("/v1/clubs/club/past-read-reviews", firstRequest.url.encodedPath)

                view.resolvePastReadReview(view.pendingPastReadReviews.single(), "not_read")
                val decision = server.takeRequest()
                assertEquals("POST", decision.method)
                assertEquals("/v1/clubs/club/past-read-reviews/club-book", decision.url.encodedPath)
                val sent = Json.parseToJsonElement(requireNotNull(decision.body).utf8()).jsonObject
                assertEquals("not_read", sent.getValue("outcome").jsonPrimitive.content)
                assertTrue(sent.getValue("clientMutationId").jsonPrimitive.content.isNotEmpty())
                server.takeRequest() // The accepted response survives this failed refresh.
                assertTrue(view.pendingPastReadReviews.isEmpty())
                assertEquals("not_read", view.pastReadReviews.single().outcome)
                assertNotNull(view.pastReadReviewErrorMessage)
                assertFalse(view.isLoadingPastReadReviews)

                val refreshed = launch(start = CoroutineStart.UNDISPATCHED) { view.loadPastReadReviews() }
                assertTrue(withContext(Dispatchers.IO) { refreshStarted.await(5, TimeUnit.SECONDS) })
                assertTrue(view.isLoadingPastReadReviews)
                assertEquals("not_read", view.pastReadReviews.single().outcome)
                releaseRefresh.countDown(); refreshed.join()
                assertFalse(view.isLoadingPastReadReviews)
                assertTrue(view.pendingPastReadReviews.isEmpty())
                assertNull(view.pastReadReviewErrorMessage)
                assertNull(view.resolvingPastReadReviewID)
                assertEquals(4, server.requestCount) // GET, one decision POST, failed GET, manual GET.
            } finally { releaseInitial.countDown(); releaseRefresh.countDown(); scope.cancel() }
        }
    }
    private fun review(pending: Boolean) = """{"clubBookId":"club-book","membershipId":"member","outcome":"${if (pending) "read" else "not_read"}","pendingReview":$pending,"readingRecordId":null,"readOn":null,"pastReadAt":"2026-08-16T00:00:00Z","book":{"id":"book","title":"A book"}}"""
    private fun page(pending: Boolean) = MockResponse.Builder().code(200).body("""{"page":1,"limit":100,"hasNextPage":false,"reviews":[${review(pending)}]}""").build()
}
