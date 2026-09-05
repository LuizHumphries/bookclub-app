package com.bookclub.app.core.auth

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.security.InMemoryCredentialStore
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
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
}
