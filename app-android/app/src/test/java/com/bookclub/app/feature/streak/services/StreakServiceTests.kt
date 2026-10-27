package com.bookclub.app.feature.streak.services

import com.bookclub.app.core.network.*
import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.security.InMemoryCredentialStore
import com.bookclub.app.feature.streak.models.*
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.Assert.*
import org.junit.Test

class StreakServiceTests {
    @Test fun realClientPreservesRequiredStreakAndAdditiveTierContracts(): Unit = runBlocking {
        MockWebServer().use { server ->
            server.start()
            val credentials = InMemoryCredentialStore().also { it.write(CredentialKey.SessionToken, "synthetic-session") }
            val service = StreakService(ApiClient(server.url("/"), OkHttpClient(), credentials))
            for (tier in listOf("null", "\"future-tier\"", "123", "{}")) {
                server.enqueue(MockResponse.Builder().code(200).body("""{"currentStreak":0,"longestStreak":null,"flameTier":$tier}""").build())
                val stats = service.getStats()
                assertEquals(0, stats.currentStreak); assertEquals(0, stats.longestStreak); assertEquals(FlameTier.None, stats.flameTier)
                assertEquals("/v1/reading-stats", server.takeRequest().url.encodedPath)
            }
            server.enqueue(MockResponse.Builder().code(200).body("{}").build())
            val failure = runCatching { service.getStats() }.exceptionOrNull()
            assertTrue(failure is ApiCallException && failure.failure is ApiFailure.UnexpectedBody)
            server.takeRequest()
            server.enqueue(MockResponse.Builder().code(200).body("""{"days":[{"date":"2026-02-01","books":[],"moreCount":0,"pagesAdvanced":0}]}""").build())
            val response = service.getCalendar(CalendarDay(2026, 2, 1), CalendarDay(2026, 2, 28))
            assertEquals(0L, response.days.single().pagesAdvanced)
            val request = server.takeRequest()
            assertEquals("/v1/reading-calendar", request.url.encodedPath)
            assertEquals("2026-02-01", request.url.queryParameter("from")); assertEquals("2026-02-28", request.url.queryParameter("to"))
            server.enqueue(MockResponse.Builder().code(200).body("""{"days":[{"date":"2026-02-01","books":[],"moreCount":0,"pagesAdvanced":3000000000}]}""").build())
            assertEquals(3_000_000_000L, service.getCalendar(CalendarDay(2026, 2, 1), CalendarDay(2026, 2, 28)).days.single().pagesAdvanced)
            server.takeRequest()
        }
    }
}
