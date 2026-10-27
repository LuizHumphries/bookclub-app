package com.bookclub.app.core.network

import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.security.InMemoryCredentialStore
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import okhttp3.Interceptor
import okio.ForwardingSource
import okio.Buffer
import okio.buffer
import com.bookclub.app.feature.badges.models.BadgesResponse
import kotlinx.coroutines.newSingleThreadContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.DelicateCoroutinesApi
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ApiClientTest {
    private lateinit var server: MockWebServer
    private lateinit var credentials: InMemoryCredentialStore
    private lateinit var client: ApiClient

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        credentials = InMemoryCredentialStore()
        client = ApiClient(server.url("/"), OkHttpClient(), credentials)
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun capturesRotatedSessionHeaderCaseInsensitively() = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .addHeader("Set-Auth-Token", "rotated-session")
                .body("{\"user\":{\"id\":\"reader\"}}")
                .build()
        )

        val result = client.execute(
            OperationId.SIGN_IN,
            jsonBody = "{\"email\":\"reader@example.com\",\"password\":\"secret123\"}",
            authenticated = false,
        )

        assertTrue(result is ApiResult.Success)
        assertEquals("rotated-session", credentials.read(CredentialKey.SessionToken))
    }

    @Test
    fun preservesUnknownErrorCodesAndServerWording() = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(418)
                .body("{\"code\":\"FUTURE_RULE\",\"message\":\"Try the other edition.\"}")
                .build()
        )

        val result = client.execute(OperationId.GET_HEALTH, authenticated = false)
        val failure = (result as ApiResult.Failure).failure as ApiFailure.UnexpectedStatus
        assertEquals("FUTURE_RULE", failure.code?.rawValue)
        assertFalse(requireNotNull(failure.code).isKnown)
        assertEquals("Try the other edition.", failure.serverMessage)
    }

    @Test
    fun preservesRetryAfterForRateLimitedResponses() = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(429)
                .addHeader("Retry-After", "17")
                .body("{\"code\":\"TOO_MANY_REQUESTS\",\"message\":\"Try later.\"}")
                .build()
        )

        val failure = (client.execute(OperationId.GET_HEALTH, authenticated = false) as ApiResult.Failure)
            .failure as ApiFailure.UnexpectedStatus
        assertEquals(17L, failure.retryAfterSeconds)
        assertTrue(requireNotNull(failure.code).isKnown)
    }

    @Test
    fun enforcesExactSuccessStatusesAndEmptyBodies() = runBlocking {
        server.enqueue(MockResponse.Builder().code(201).body("{}").build())
        assertTrue(
            (client.execute(OperationId.SIGN_IN, jsonBody = "{}", authenticated = false)
                as ApiResult.Failure).failure is ApiFailure.UnexpectedStatus
        )

        server.enqueue(MockResponse.Builder().code(202).body("unexpected").build())
        assertTrue(
            (client.execute(
                OperationId.REQUEST_PASSWORD_RESET,
                jsonBody = "{}",
                authenticated = false,
            ) as ApiResult.Failure).failure is ApiFailure.UnexpectedBody
        )
    }

    @Test
    fun encodesPathSegmentsAndKeepsJsonDeleteBodies() = runBlocking {
        server.enqueue(MockResponse.Builder().code(204).build())
        val deleteResult = client.execute(
            OperationId.DELETE_ACCOUNT,
            jsonBody = "{\"reason\":\"cleanup\"}",
        )

        assertTrue(deleteResult is ApiResult.Success)
        val deleteRequest = server.takeRequest()
        assertEquals("DELETE", deleteRequest.method)
        assertEquals("{\"reason\":\"cleanup\"}", deleteRequest.body?.utf8())

        server.enqueue(MockResponse.Builder().code(200).body("{}").build())
        val getResult = client.execute(
            OperationId.GET_BOOK,
            pathParameters = mapOf("id" to "edition/with space"),
        )
        assertTrue(getResult is ApiResult.Success)
        assertEquals(
            "/v1/books/edition%2Fwith%20space",
            server.takeRequest().url.encodedPath,
        )
    }

    @Test
    fun notifiesSessionOwnerOnlyForCurrentAuthenticatedBearer() = runBlocking {
        credentials.write(CredentialKey.SessionToken, "current-session")
        var invalidatedToken: String? = null
        client.onSessionInvalidated = { invalidatedToken = it }
        server.enqueue(MockResponse.Builder().code(401).body("{}").build())

        val result = client.execute(OperationId.GET_SESSION)

        assertTrue(result is ApiResult.Failure)
        assertEquals("current-session", invalidatedToken)

        credentials.write(CredentialKey.SessionToken, "new-session")
        server.enqueue(MockResponse.Builder().code(401).body("{}").build())
        client.execute(OperationId.GET_SESSION)
        assertEquals("new-session", invalidatedToken)
    }

    @Test
    fun doesNotNotifyForUnauthenticatedUnauthorizedResponse() = runBlocking {
        var invalidated = false
        client.onSessionInvalidated = { invalidated = true }
        server.enqueue(MockResponse.Builder().code(401).body("{}").build())

        client.execute(OperationId.SIGN_IN, jsonBody = "{}", authenticated = false)

        assertFalse(invalidated)
    }

    @Test
    fun discardsLateUnauthorizedResponseAfterSessionReplacement() = runBlocking {
        credentials.write(CredentialKey.SessionToken, "old-session")
        var invalidated = false
        client.onSessionInvalidated = { invalidated = true }
        val responseGate = CountDownLatch(1)
        server.dispatcher = gatedDispatcher(responseGate, 401)

        val pending = async(Dispatchers.IO) { client.execute(OperationId.GET_SESSION) }
        server.takeRequest()
        credentials.write(CredentialKey.SessionToken, "new-session")
        responseGate.countDown()

        var cancelled = false
        try {
            pending.await()
        } catch (_: CancellationException) {
            cancelled = true
        }
        assertTrue(cancelled)
        assertFalse(invalidated)
    }

    @Test
    fun discardsLateSuccessResponseAfterSessionReplacement() = runBlocking {
        credentials.write(CredentialKey.SessionToken, "old-session")
        val responseGate = CountDownLatch(1)
        server.dispatcher = gatedDispatcher(responseGate, 200)

        val pending = async(Dispatchers.IO) { client.execute(OperationId.GET_SESSION) }
        server.takeRequest()
        credentials.write(CredentialKey.SessionToken, "new-session")
        responseGate.countDown()

        var cancelled = false
        try {
            pending.await()
        } catch (_: CancellationException) {
            cancelled = true
        }
        assertTrue(cancelled)
    }

    private fun gatedDispatcher(gate: CountDownLatch, status: Int): Dispatcher =
        object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                check(gate.await(1, TimeUnit.SECONDS)) { "test response gate timed out" }
                return MockResponse.Builder()
                    .code(status)
                    .body(if (status == 200) "{\"user\":{\"id\":\"old\"}}" else "{}")
                    .build()
            }
        }

    /**
     * Regression: a body that is still streaming when OkHttp resumes the caller was read on the
     * caller's thread (Main in the app), which throws NetworkOnMainThreadException. The live
     * GET /v1/badges payload (~10 KB) exposed it. The body source records the reading thread.
     */
    @OptIn(DelicateCoroutinesApi::class, ExperimentalCoroutinesApi::class)
    @Test
    fun readsResponseBodiesOffTheCallerThreadAndDecodesLiveBadges() {
        val readThreads = mutableSetOf<String>()
        val recordingClient = OkHttpClient.Builder().addInterceptor(Interceptor { chain ->
            val response = chain.proceed(chain.request())
            val source = object : ForwardingSource(response.body.source()) {
                override fun read(sink: Buffer, byteCount: Long): Long {
                    synchronized(readThreads) { readThreads += Thread.currentThread().name }
                    return super.read(sink, byteCount)
                }
            }.buffer()
            response.newBuilder().body(
                okhttp3.ResponseBody.create(response.body.contentType(), response.body.contentLength(), source)
            ).build()
        }).build()
        val apiClient = ApiClient(server.url("/"), recordingClient, credentials)
        val payload = requireNotNull(javaClass.classLoader.getResourceAsStream("product/badges-live-response.json"))
            .readBytes().toString(Charsets.UTF_8)
        server.enqueue(MockResponse.Builder().code(200).body(payload).build())
        val callerThread = newSingleThreadContext("simulated-main")
        try {
            val response = runBlocking(callerThread) {
                apiClient.executeDecoded<BadgesResponse>(OperationId.GET_BADGES)
            }
            assertEquals(6, response.families.size)
            val alpha = response.items.single { it.id == "alpha_tester" }
            assertTrue(alpha.earnedAt != null && alpha.seenAt == null)
            assertFalse(readThreads.any { it.startsWith("simulated-main") })
        } finally {
            callerThread.close()
        }
    }

    @Test
    fun discardsAuthenticatedResponseWhenSessionChangesDuringBodyRead() {
        credentials.write(CredentialKey.SessionToken, "old-session")
        val swappingClient = OkHttpClient.Builder().addInterceptor(Interceptor { chain ->
            val response = chain.proceed(chain.request())
            val source = object : ForwardingSource(response.body.source()) {
                override fun read(sink: Buffer, byteCount: Long): Long {
                    credentials.write(CredentialKey.SessionToken, "new-session")
                    return super.read(sink, byteCount)
                }
            }.buffer()
            response.newBuilder().body(
                okhttp3.ResponseBody.create(response.body.contentType(), response.body.contentLength(), source)
            ).build()
        }).build()
        val apiClient = ApiClient(server.url("/"), swappingClient, credentials)
        var mutationFired = false
        apiClient.onMutationSucceeded = { mutationFired = true }
        server.enqueue(MockResponse.Builder().code(200).body("{\"items\":[],\"families\":[]}").build())

        val cancelled = try {
            runBlocking { apiClient.execute(OperationId.GET_BADGES) }
            false
        } catch (_: CancellationException) {
            true
        }

        assertTrue(cancelled)
        assertFalse(mutationFired)
        assertEquals("new-session", credentials.read(CredentialKey.SessionToken))
    }
}
