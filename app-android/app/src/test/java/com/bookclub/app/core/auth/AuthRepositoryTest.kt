package com.bookclub.app.core.auth

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.ApiResult
import com.bookclub.app.core.security.InMemoryCredentialStore
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AuthRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: AuthRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val credentials = InMemoryCredentialStore()
        repository = AuthRepository(
            ApiClient(server.url("/"), OkHttpClient(), credentials),
            credentials,
        )
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun refusesAVisuallySuccessfulSignInWithoutASessionHeader() = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body("{\"user\":{\"id\":\"reader\",\"futureField\":true}}")
                .build()
        )

        assertEquals(
            AuthResult.Failure(AuthFailure.MissingSessionToken),
            repository.signIn("reader@example.com", "secret123"),
        )
    }

    @Test
    fun treatsAcceptedSignupAsSignedOutUntilPasswordSetupAndSignin() = runBlocking {
        server.enqueue(MockResponse.Builder().code(202).build())

        assertEquals(
            AuthResult.SignupAccepted,
            repository.signUp("Reader", "reader@example.com", "secret123", "secret123"),
        )
    }

    @Test
    fun resendsVerificationEmailWithoutBearerAndWithTheExplicitAddress() = runBlocking {
        server.enqueue(MockResponse.Builder().code(202).build())

        val result = repository.resendEmailVerification("reader@example.com")
        assertTrue(result is ApiResult.Success)

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/v1/auth/email-verification/resend", request.url.encodedPath)
        assertEquals(null, request.headers["Authorization"])
        val body = Json.parseToJsonElement(requireNotNull(request.body).utf8()).jsonObject
        assertEquals("reader@example.com", body["email"]?.toString()?.trim('"'))
    }
}
