package com.bookclub.app.feature.sharedreading.state

import com.bookclub.app.testsupport.MainDispatcherRule
import org.junit.Rule
import com.bookclub.app.feature.clubs.services.ClubReadingSelection

import com.bookclub.app.core.copy.*
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.security.InMemoryCredentialStore
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.ClubService
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.feature.library.store.LibraryStore
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.*
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class SharedReadingModelTests {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()
    private lateinit var server: MockWebServer
    private lateinit var service: ClubService
    private lateinit var scope: CoroutineScope
    @Before fun setup() {
        server = MockWebServer(); server.start()
        service = ClubService(ApiClient(server.url("/"), OkHttpClient(), InMemoryCredentialStore()))
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    }
    @After fun teardown() { scope.cancel(); server.close() }

    @Test fun olderHeldRoundGetCannotOverwriteNewerAuthoritativeLoad() = runBlocking {
        val entered = CountDownLatch(1); val release = CountDownLatch(1); val requests = AtomicInteger()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                if (requests.incrementAndGet() == 1) {
                    entered.countDown(); check(release.await(5, TimeUnit.SECONDS))
                    return response(page("older", "active"))
                }
                return response(page("newer", "scheduled"))
            }
        }
        val model = model()
        val old = launch(Dispatchers.Default) { model.load() }
        try {
            assertTrue(entered.await(5, TimeUnit.SECONDS))
            model.load()
            assertEquals("newer", model.rounds.single().id)
            assertTrue(model.hasLoaded)
        } finally { release.countDown() }
        withTimeout(5_000) { old.join() }
        assertEquals("newer", model.rounds.single().id)
        assertEquals(SharedReadingRoundState.Scheduled, model.rounds.single().state)
        assertFalse(model.isLoading)
    }

    @Test fun sessionLossFencesAHeldRoundResponseAndCannotObserveItAsLoaded() = runBlocking {
        val entered = CountDownLatch(1); val release = CountDownLatch(1)
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                entered.countDown(); check(release.await(5, TimeUnit.SECONDS))
                return response(page("former-account", "active"))
            }
        }
        val model = model()
        val old = launch(Dispatchers.Default) { model.load() }
        try {
            assertTrue(entered.await(5, TimeUnit.SECONDS))
            service.clearForSessionLoss()
        } finally { release.countDown() }
        withTimeout(5_000) { old.join() }
        assertTrue(model.rounds.isEmpty())
        assertFalse(model.hasLoaded)
        assertFalse(model.hasObservedRoundResponse)
        assertNull(model.errorMessage)
    }

    @Test fun ambiguousParticipantSelectionExplicitlyRetriesTheSameWireIntent() = runBlocking {
        repeat(2) { server.enqueue(MockResponse.Builder().code(503).body("""{"code":"SERVICE_UNAVAILABLE","message":"fixture unavailable"}""").build()) }
        val model = model()
        val pending = APIClubReading("reading", "viewer", "book", null, null, null, null, "round", "pending")
        model.rounds = listOf(APISharedReadingRound("round", "club", "book", SharedReadingRoundState.Active,
            "2026-10-01T00:00:00Z", "2099-10-01T00:00:00Z", 30, null, null, null, listOf(pending)))
        assertFalse(model.select(pending, ClubReadingSelection.StartNew))
        val first = requireNotNull(server.takeRequest(5, TimeUnit.SECONDS))
        assertEquals("/v1/clubs/club/readings/reading/select", first.url.encodedPath)
        val firstBody = Json.parseToJsonElement(requireNotNull(first.body).utf8()).jsonObject
        assertFalse(model.select(pending, ClubReadingSelection.StartNew))
        val second = requireNotNull(server.takeRequest(5, TimeUnit.SECONDS))
        val secondBody = Json.parseToJsonElement(requireNotNull(second.body).utf8()).jsonObject
        assertEquals("start_new", firstBody.getValue("selection").jsonPrimitive.content)
        assertTrue(firstBody.getValue("clientMutationId").jsonPrimitive.content.isNotBlank())
        assertEquals(firstBody.getValue("clientMutationId"), secondBody.getValue("clientMutationId"))
        assertEquals("pending", model.rounds.single().readings.single().lifecycle)
        assertEquals(1, model.pendingSelectionMutationIDs.size)
        assertFalse(model.isSubmitting)
    }

    private fun model(): SharedReadingModel {
        val viewer = APIClubMembership("viewer", "member", "active", null, null, "created", "updated", null, emptyList())
        return SharedReadingModel("club", LibraryStore(scope = scope), service).also {
            val copy = ProductCopy.forTesting(mapOf("sharedReadingLoadFailed" to ("Load failed" to "Load failed"),
                "sharedReadingUpdateFailed" to ("Update failed" to "Update failed"), "apiErrorUnknown" to ("Unknown error" to "Unknown error"),
                "apiErrorBadGateway" to ("Service unavailable" to "Service unavailable")))
            it.bind(APIClub("club", "Readers", null, null, ClubState.Open, viewerMembership = viewer), emptyList(), copy.bookclubCopy(ProductLanguage.EnglishUS), Locale.US)
        }
    }
    private fun response(body: String) = MockResponse.Builder().code(200).addHeader("Content-Type", "application/json").body(body).build()
    private fun page(id: String, state: String) = """{"page":1,"limit":100,"hasNextPage":false,"rounds":[{"id":"$id","clubId":"club","clubBookId":"book","state":"$state","startsAt":"2026-10-01T00:00:00Z","deadlineAt":"2099-10-01T00:00:00Z","durationDays":30,"readings":[]}]}"""
}
