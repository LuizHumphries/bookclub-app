package com.bookclub.app.core.auth

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.security.InMemoryCredentialStore
import com.bookclub.app.core.settings.EngagementSettings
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

class AuthRepositoryAgeTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: AuthRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val credentials = InMemoryCredentialStore()
        repository = AuthRepository(ApiClient(server.url("/"), OkHttpClient(), credentials), credentials)
    }

    @After
    fun tearDown() = server.close()

    private val ageJson = "{\"age\":{\"ageStatus\":\"complete\",\"ageBand\":\"18_plus\"," +
        "\"ageAssurance\":\"self_declared\",\"canPurchase\":false}}"

    @Test
    fun setBirthMonthSendsThePairAndDecodesAge() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(ageJson).build())
        val result = repository.setBirthMonth(1990, 4)
        assertTrue(result is AgeResult.Updated)
        val request = server.takeRequest()
        assertEquals("PUT", request.method)
        assertEquals("/v1/auth/age", request.url.encodedPath)
        val body = request.body!!.utf8()
        assertTrue(body.contains("\"birthYear\":1990") && body.contains("\"birthMonth\":4"))
    }

    @Test
    fun recordAgeSignalSendsSourceAndResult() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(ageJson).build())
        assertTrue(repository.recordAgeSignal("google_play_age_signals", "adult") is AgeResult.Updated)
        val request = server.takeRequest()
        assertEquals("/v1/auth/age-signal", request.url.encodedPath)
        val body = request.body!!.utf8()
        assertTrue(body.contains("google_play_age_signals") && body.contains("\"adult\""))
    }

    @Test
    fun underMinimumSurfacesAsAFailure() = runBlocking {
        server.enqueue(
            MockResponse.Builder().code(403)
                .body("{\"error\":{\"code\":\"AGE_UNDER_MINIMUM\",\"message\":\"no\"}}").build(),
        )
        assertTrue(repository.setBirthMonth(2015, 1) is AgeResult.Failure)
    }

    @Test
    fun engagementDefaultsMatchTheServer() {
        val settings = EngagementSettings()
        assertTrue(settings.leaderboardParticipationEnabled)
        assertFalse(settings.quietHoursEnabled)
    }
}
