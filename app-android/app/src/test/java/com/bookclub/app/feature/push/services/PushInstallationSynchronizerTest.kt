package com.bookclub.app.feature.push.services

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.security.InMemoryCredentialStore
import com.bookclub.app.feature.push.models.PushSessionBinding
import com.bookclub.app.feature.push.models.PushSyncResult
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test

class PushInstallationSynchronizerTest {
    private lateinit var server: MockWebServer
    private lateinit var credentials: InMemoryCredentialStore

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        credentials = InMemoryCredentialStore()
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun sameAccountNewSessionGenerationForcesFreshRegistration() = runBlocking {
        server.enqueue(MockResponse.Builder().code(204).build())
        server.enqueue(MockResponse.Builder().code(204).build())
        val synchronizer = synchronizer(FakePushInstallationIDProvider("fid-a"))
        val firstBinding = PushSessionBinding("account-a", 1L) { true }
        val secondBinding = PushSessionBinding("account-a", 2L) { true }

        assertEquals(
            PushSyncResult.Registered,
            synchronizer.enable("account-a", permissionGranted = true, sessionBinding = firstBinding),
        )
        assertEquals(
            PushSyncResult.Registered,
            synchronizer.synchronize("account-a", permissionGranted = true, sessionBinding = secondBinding),
        )
        assertEquals(2, server.requestCount)
        val firstRequest = requireNotNull(server.takeRequest(5, TimeUnit.SECONDS))
        val secondRequest = requireNotNull(server.takeRequest(5, TimeUnit.SECONDS))
        val firstBody = firstRequest.body?.utf8().orEmpty()
        val secondBody = secondRequest.body?.utf8().orEmpty()
        assertNotEquals(
            extractMutationId(firstBody),
            extractMutationId(secondBody),
        )
        assertEquals("fid-a", extractField(secondBody, "firebaseInstallationId"))
        assertEquals("Bearer test-session", firstRequest.headers["Authorization"])
        assertEquals("Bearer test-session", secondRequest.headers["Authorization"])
    }

    @Test
    fun accountSwitchDuringSuspendedFidLookupDoesNotSendOldRegistration() = runBlocking {
        val provider = FakePushInstallationIDProvider("fid-a")
        val gate = CompletableDeferred<Unit>()
        provider.gate = gate
        val synchronizer = synchronizer(provider)
        synchronizer.setConsent("account-a", enabled = true)
        var currentGeneration = 1L
        val binding = PushSessionBinding("account-a", 1L) {
            currentGeneration == 1L
        }

        val request = async {
            synchronizer.synchronize("account-a", permissionGranted = true, sessionBinding = binding)
        }
        yield()
        currentGeneration = 2L
        gate.complete(Unit)

        assertEquals(PushSyncResult.NothingToDo, request.await())
        assertEquals(0, server.requestCount)
    }

    @Test
    fun changedFidGetsNewMutationIdAfterRetry() = runBlocking {
        server.enqueue(MockResponse.Builder().code(500).body("failure").build())
        server.enqueue(MockResponse.Builder().code(204).build())
        val provider = FakePushInstallationIDProvider("fid-a")
        val synchronizer = synchronizer(provider)
        val binding = PushSessionBinding("account-a", 1L) { true }

        synchronizer.setConsent("account-a", enabled = true)
        assertEquals(
            PushSyncResult.RetryableFailure,
            synchronizer.synchronize("account-a", permissionGranted = true, sessionBinding = binding),
        )
        val firstMutationId = extractMutationId(takeBody())

        provider.current = "fid-b"
        assertEquals(
            PushSyncResult.Registered,
            synchronizer.synchronize("account-a", permissionGranted = true, sessionBinding = binding),
        )
        val secondBody = takeBody()
        assertNotEquals(firstMutationId, extractMutationId(secondBody))
        assertEquals("fid-b", extractField(secondBody, "firebaseInstallationId"))
    }

    @Test
    fun pendingMutationIdExpiresAfterThreeDays() = runBlocking {
        server.enqueue(MockResponse.Builder().code(500).body("failure").build())
        server.enqueue(MockResponse.Builder().code(204).build())
        val provider = FakePushInstallationIDProvider("fid-a")
        var now = 1_000L
        val synchronizer = synchronizer(provider) { now }
        val binding = PushSessionBinding("account-a", 1L) { true }

        synchronizer.setConsent("account-a", enabled = true)
        synchronizer.synchronize("account-a", permissionGranted = true, sessionBinding = binding)
        val firstMutationId = extractMutationId(takeBody())

        now += 3L * 24L * 60L * 60L * 1_000L + 1L
        synchronizer.synchronize("account-a", permissionGranted = true, sessionBinding = binding)
        val secondMutationId = extractMutationId(takeBody())
        assertNotEquals(firstMutationId, secondMutationId)
    }

    @Test
    fun cancellationFromFidProviderIsNotConvertedToRetryableFailure() {
        val synchronizer = synchronizer(
            object : PushInstallationIDProviding {
                override val isConfigured = true
                override suspend fun installationId(): String {
                    throw CancellationException("test cancellation")
                }
            }
        )
        assertThrowsCancellation {
            runBlocking {
                synchronizer.enable(
                    "account-a",
                    permissionGranted = true,
                    sessionBinding = PushSessionBinding("account-a", 1L) { true },
                )
            }
        }
    }

    private fun synchronizer(
        provider: PushInstallationIDProviding,
        nowMillis: () -> Long = { System.currentTimeMillis() },
    ): PushInstallationSynchronizer {
        credentials.write(CredentialKey.SessionToken, "test-session")
        return PushInstallationSynchronizer(
            credentials = credentials,
            client = ApiClient(server.url("/"), OkHttpClient(), credentials),
            installationIdProvider = provider,
            nowMillis = nowMillis,
        )
    }

    private fun takeBody(): String =
        requireNotNull(server.takeRequest(5, TimeUnit.SECONDS)).body?.utf8().orEmpty()

    private fun extractMutationId(body: String): String = extractField(body, "clientMutationId")

    private fun extractField(body: String, key: String): String =
        Regex("\\\"$key\\\":\\\"([^\\\"]+)\\\"").find(body)?.groupValues?.get(1)
            ?: error("Missing $key in $body")

    private fun assertThrowsCancellation(block: () -> Unit) {
        try {
            block()
        } catch (_: CancellationException) {
            return
        }
        error("Expected cancellation")
    }

    private class FakePushInstallationIDProvider(
        var current: String,
    ) : PushInstallationIDProviding {
        var gate: CompletableDeferred<Unit>? = null
        override val isConfigured: Boolean = true

        override suspend fun installationId(): String {
            gate?.await()
            return current
        }
    }
}
