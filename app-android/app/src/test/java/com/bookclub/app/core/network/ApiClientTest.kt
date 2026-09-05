package com.bookclub.app.core.network

import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.security.InMemoryCredentialStore
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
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
}
