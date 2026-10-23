package com.bookclub.app.core.settings

import com.bookclub.app.core.product.ProductRepositoryTestBase
import com.bookclub.app.core.security.CredentialKey
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.RecordedRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class ReadingTimeZoneSynchronizerTest : ProductRepositoryTestBase() {
    @Test
    fun offsetOnlyDeviceZoneKeepsTheStoredZoneWithoutPatchOrPreferenceWrite() = runBlocking {
        credentials.write(CredentialKey.SessionToken, "test-session")
        server.enqueue(MockResponse.Builder().code(200).body(settings("America/Sao_Paulo")).build())
        server.enqueue(MockResponse.Builder().code(200).body(settings("America/Sao_Paulo")).build())
        server.enqueue(MockResponse.Builder().code(200).body(settings("Asia/Kolkata")).build())
        var deviceZone = "GMT+05:30"
        val savedZones = mutableMapOf<String, String>()
        val synchronizer = synchronizer(
            zone = { deviceZone },
            lastReported = savedZones::get,
            saveReported = { accountID, zone -> savedZones[accountID] = zone },
        )

        val result = synchronizer.synchronize("account-a", 1L, isCurrent = { true })

        assertEquals("America/Sao_Paulo", result.timeZone)
        assertEquals(1, server.requestCount)
        assertEquals("GET", requireNotNull(server.takeRequest(5, TimeUnit.SECONDS)).method)
        assertNull(savedZones["account-a"])

        deviceZone = "Asia/Kolkata"
        val reported = synchronizer.synchronize("account-a", 1L, isCurrent = { true })

        assertEquals("Asia/Kolkata", reported.timeZone)
        assertEquals("Asia/Kolkata", savedZones["account-a"])
        assertEquals("GET", requireNotNull(server.takeRequest(5, TimeUnit.SECONDS)).method)
        val patch = requireNotNull(server.takeRequest(5, TimeUnit.SECONDS))
        assertEquals("PATCH", patch.method)
        assertEquals(true, patch.body!!.utf8().contains("\"timeZone\":\"Asia/Kolkata\""))
        assertEquals(3, server.requestCount)
    }

    @Test
    fun firstAuthenticatedSyncReportsDeviceZoneWithoutNotificationPermission() = runBlocking {
        credentials.write(CredentialKey.SessionToken, "test-session")
        server.enqueue(MockResponse.Builder().code(200).body(settings("UTC")).build())
        server.enqueue(MockResponse.Builder().code(200).body(settings("Pacific/Kiritimati")).build())
        val savedZones = mutableMapOf<String, String>()
        val synchronizer = synchronizer(
            zone = { "Pacific/Kiritimati" },
            lastReported = savedZones::get,
            saveReported = { accountID, zone -> savedZones[accountID] = zone },
        )

        val result = synchronizer.synchronize("account-a", 1L, isCurrent = { true })

        assertEquals("Pacific/Kiritimati", result.timeZone)
        assertEquals("Pacific/Kiritimati", savedZones["account-a"])
        val get = requireNotNull(server.takeRequest(5, TimeUnit.SECONDS))
        val patch = requireNotNull(server.takeRequest(5, TimeUnit.SECONDS))
        assertEquals("GET", get.method)
        assertEquals("/v1/engagement-settings", get.url.encodedPath)
        assertEquals("PATCH", patch.method)
        assertEquals("/v1/engagement-settings", patch.url.encodedPath)
        assertEquals(true, patch.body!!.utf8().contains("\"timeZone\":\"Pacific/Kiritimati\""))
        assertEquals("Bearer test-session", patch.headers["Authorization"])
    }

    @Test
    fun unchangedDeviceDoesNotOverwriteTimezoneChangedOnAnotherDevice() = runBlocking {
        credentials.write(CredentialKey.SessionToken, "test-session")
        server.enqueue(MockResponse.Builder().code(200).body(settings("Europe/London")).build())
        val savedZones = mutableMapOf("account-a" to "Pacific/Kiritimati")
        val synchronizer = synchronizer(
            zone = { "Pacific/Kiritimati" },
            lastReported = savedZones::get,
            saveReported = { accountID, zone -> savedZones[accountID] = zone },
        )

        val result = synchronizer.synchronize("account-a", 1L, forceRefresh = true, isCurrent = { true })

        assertEquals("Europe/London", result.timeZone)
        assertEquals(1, server.requestCount)
        assertEquals("GET", requireNotNull(server.takeRequest(5, TimeUnit.SECONDS)).method)
        assertEquals("Pacific/Kiritimati", savedZones["account-a"])
    }

    @Test
    fun accountSwitchAfterSettingsReadPreventsTimezonePatchAndPreferenceWrite() = runBlocking {
        credentials.write(CredentialKey.SessionToken, "test-session")
        val requestSeen = CompletableDeferred<Unit>()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                requestSeen.complete(Unit)
                return MockResponse.Builder().code(200).body(settings("UTC")).build()
            }
        }
        val isCurrent = AtomicBoolean(true)
        val savedZones = mutableMapOf<String, String>()
        val synchronizer = synchronizer(
            zone = { "Asia/Tokyo" },
            lastReported = savedZones::get,
            saveReported = { accountID, zone -> savedZones[accountID] = zone },
        )

        val request = async {
            synchronizer.synchronize("account-a", 1L, isCurrent = isCurrent::get)
        }
        requestSeen.await()
        isCurrent.set(false)

        assertThrows(CancellationException::class.java) { runBlocking { request.await() } }
        assertEquals(1, server.requestCount)
        assertNull(savedZones["account-a"])
    }

    private fun synchronizer(
        zone: () -> String,
        lastReported: (String) -> String?,
        saveReported: (String, String) -> Unit,
    ) = ReadingTimeZoneSynchronizer(
        productRepository = repository,
        lastReportedTimeZone = lastReported,
        saveReportedTimeZone = saveReported,
        currentTimeZone = zone,
    )

    private fun settings(zone: String) =
        """{"timeZone":"$zone","streakReminderEnabled":true,"streakReminderLocalHour":20,"newClubBookNotificationsEnabled":true,"milestoneNotificationEnabled":true,"lastPresentedChangelogSequence":0}"""
}
