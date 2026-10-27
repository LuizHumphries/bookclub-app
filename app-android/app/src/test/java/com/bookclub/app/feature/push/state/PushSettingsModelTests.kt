package com.bookclub.app.feature.push.state

import com.bookclub.app.core.auth.AuthRepository
import com.bookclub.app.core.auth.AuthService
import com.bookclub.app.core.auth.AuthSessionSnapshot
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.security.InMemoryCredentialStore
import com.bookclub.app.core.settings.EngagementSettingsService
import com.bookclub.app.core.settings.ReadingTimeZoneSynchronizer
import com.bookclub.app.feature.push.services.NotificationPermissionRuntime
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class PushSettingsModelTests {
    private val server = MockWebServer()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private var session: AuthSessionSnapshot? = AuthSessionSnapshot(AuthUser(id = "reader"), 1L)
    private lateinit var model: PushSettingsModel
    private val runtime = PermissionRuntime()
    private val language = ProductLanguage.EnglishUS

    @Before fun setup() {
        server.start()
        val credentials = InMemoryCredentialStore().also { it.write(CredentialKey.SessionToken, "fixture-token") }
        val client = ApiClient(server.url("/"), OkHttpClient(), credentials)
        val auth = AuthService(AuthRepository(client, credentials), { session }, {}, {})
        val timeZone = ReadingTimeZoneSynchronizer(ProductRepository(client), { "UTC" }, { _, _ -> }, currentTimeZone = { "UTC" })
        val copy = ProductCopy.forTesting(listOf("notificationsLoadFailed", "notificationsUpdateFailed", "notificationsUnavailable", "notificationsRetry", "notificationsPermissionRequired", "changelogUpdateFailed").associateWith { it to it })
        model = PushSettingsModel(auth, null, EngagementSettingsService(client), timeZone, runtime, copy, scope)
    }
    @After fun teardown() { scope.cancel(); server.close() }

    @Test fun signOutFenceBlocksQueuedPreferenceAndRegistrationUntilAttemptFinishes(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(settings()).build())
        model.load(language)
        assertNotNull(model.engagementSettings)
        assertTrue(model.disableBeforeSignOut("reader", 1L))
        assertTrue(model.isSignOutInProgress)
        model.setNotificationsEnabled(true, language)
        model.setStreakReminder(false, language)
        model.synchronizeIfPossible()
        model.load(language)
        assertEquals(1, server.requestCount)
        model.finishSignOutAttempt()
        model.setNotificationsEnabled(true, language)
        assertTrue(model.notificationsEnabled)
        assertEquals("notificationsUnavailable", model.errorMessage)
        assertFalse(model.isUpdating)
    }

    @Test fun delayedPermissionReadCannotPublishIntoReplacementSession(): Unit = runBlocking {
        val gate = CompletableDeferred<Boolean>()
        runtime.status = { gate.await() }
        val loading = scope.launch { model.load(language) }
        session = AuthSessionSnapshot(AuthUser(id = "other"), 2L)
        model.clearForSessionLoss()
        gate.complete(true)
        loading.join()
        assertFalse(model.permissionGranted)
        assertFalse(model.isLoading)
        assertNull(model.engagementSettings)
        assertEquals(0, server.requestCount)
    }

    @Test fun categoryUpdateKeepsServerOwnedProtectionsAndUsesTypedPreferenceBody(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(settings()).build())
        model.load(language)
        model.setNotificationsEnabled(true, language)
        server.enqueue(MockResponse.Builder().code(200).body(settings(streak = false)).build())
        model.setStreakReminder(false, language)
        kotlinx.coroutines.withTimeout(5_000) { while (model.isUpdating) kotlinx.coroutines.delay(1) }
        assertFalse(model.engagementSettings!!.streakReminderEnabled)
        assertFalse(model.engagementSettings!!.leaderboardParticipationEnabled)
        server.takeRequest()
        val patch = server.takeRequest()
        assertEquals("PATCH", patch.method)
        val body = requireNotNull(patch.body).utf8()
        assertTrue(body.contains("\"streakReminderEnabled\":false"))
        assertFalse(body.contains("leaderboardParticipationEnabled"))
        assertFalse(body.contains("quietHoursEnabled"))
    }

    private fun settings(streak: Boolean = true) = """{"timeZone":"UTC","streakReminderEnabled":$streak,"streakReminderLocalHour":20,"newClubBookNotificationsEnabled":true,"milestoneNotificationEnabled":true,"lastPresentedChangelogSequence":999,"leaderboardParticipationEnabled":false,"quietHoursEnabled":true}"""
    private class PermissionRuntime : NotificationPermissionRuntime {
        var status: suspend () -> Boolean = { true }
        override suspend fun refreshAuthorizationStatus() = status()
        override suspend fun requestAuthorization() = true
    }
}
