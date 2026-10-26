package com.bookclub.app.feature.readinginsights

import com.bookclub.app.core.entitlements.models.EntitlementPerk
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiErrorCode
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.product.ProductRepositoryTestBase
import com.bookclub.app.feature.readinginsights.models.AdvancedStatsSnapshot
import com.bookclub.app.feature.readinginsights.models.ReadingInsightsRange
import com.bookclub.app.feature.readinginsights.models.RetrospectivaSnapshot
import com.bookclub.app.feature.readinginsights.models.RetrospectivaTotals
import com.bookclub.app.feature.readinginsights.models.UnlockedRetrospectivaYears
import com.bookclub.app.feature.readinginsights.services.ReadingInsightsFetching
import com.bookclub.app.feature.readinginsights.services.ReadingInsightsService
import com.bookclub.app.feature.readinginsights.store.ReadingInsightsStore
import java.time.LocalDate
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import mockwebserver3.MockResponse
import okhttp3.OkHttpClient

class ReadingInsightsStoreTests : ProductRepositoryTestBase() {
    @Test
    fun serviceUsesOnlyTheDeclaredInsightOperationsAndQueryValues() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(statsBody).build())
        server.enqueue(MockResponse.Builder().code(200).body(statsBody).build())
        server.enqueue(MockResponse.Builder().code(200).body(storyBody).build())
        server.enqueue(MockResponse.Builder().code(200).body("""{"years":[2025,2024]}""").build())
        val service = ReadingInsightsService(ApiClient(server.url("/"), OkHttpClient(), credentials))

        assertEquals("2025-01-01", service.getAdvancedStats(null).from)
        assertEquals("2025-12-31", service.getAdvancedStats(ReadingInsightsRange("2025-01-01", "2025-12-31")).to)
        assertEquals(2024, service.getRetrospectiva(2024).year)
        assertEquals(listOf(2025, 2024), service.getUnlockedYears().years)

        val defaultRange = server.takeRequest()
        assertEquals("GET", defaultRange.method)
        assertEquals("/v1/advanced-stats", defaultRange.url.encodedPath)
        assertNull(defaultRange.url.query)
        assertEquals("from=2025-01-01&to=2025-12-31", server.takeRequest().url.query)
        assertEquals("year=2024", server.takeRequest().url.query)
        val years = server.takeRequest()
        assertEquals("GET", years.method)
        assertEquals("/v1/retrospectiva/years", years.url.encodedPath)
        assertNull(years.url.query)
    }

    @Test
    fun lapsedAccountKeepsServerUnlockedYearsAndOpensOnlyOneSelectedYear() = runBlocking {
        val requested = CopyOnWriteArrayList<Int>()
        val service = object : ReadingInsightsFetching by EmptyInsightsService() {
            override suspend fun getUnlockedYears() = UnlockedRetrospectivaYears(listOf(2025, 2023))
            override suspend fun getRetrospectiva(year: Int): RetrospectivaSnapshot {
                requested += year
                return story(year)
            }
        }
        val store = createStore(service, canOpen = false)

        store.refreshUnlockedYears()
        assertEquals(listOf(2025, 2023), store.years)
        assertTrue(store.canOpenRetrospectiva)

        store.openRetrospectiva()

        assertEquals(listOf(2025), requested)
        assertEquals(2025, store.uiState.selectedYear)
        assertEquals(2025, store.uiState.retrospectiva?.year)
    }

    @Test
    fun enabledPerkOffersCurrentYearsButKeepsServerUnlockedYears() = runBlocking {
        var requestedYear: Int? = null
        val service = object : ReadingInsightsFetching by EmptyInsightsService() {
            override suspend fun getUnlockedYears() = UnlockedRetrospectivaYears(listOf(2024, 2022))
            override suspend fun getRetrospectiva(year: Int): RetrospectivaSnapshot {
                requestedYear = year
                return story(year)
            }
        }
        val store = createStore(service, canOpen = true, today = LocalDate.parse("2027-06-01"))
        store.refreshUnlockedYears()

        assertEquals(2027, store.years.first())
        assertTrue(2024 in store.years)
        assertEquals(listOf(2027, 2026, 2025, 2024), store.years.take(4))
        store.openRetrospectiva()
        assertEquals(2024, requestedYear)
    }

    @Test
    fun statsWaitForTimezonePreparationAndKeepRequestedRangeForRefresh() = runBlocking {
        var prepared = false
        val requested = CopyOnWriteArrayList<ReadingInsightsRange?>()
        val service = object : ReadingInsightsFetching by EmptyInsightsService() {
            override suspend fun getAdvancedStats(range: ReadingInsightsRange?): AdvancedStatsSnapshot {
                assertTrue("time zone must be synchronized before the Stats request", prepared)
                requested += range
                return stats(range)
            }
        }
        val store = createStore(service, prepareTimeZone = { prepared = true })
        val selectedRange = ReadingInsightsRange("2025-01-01", "2025-12-31")

        store.loadStats(selectedRange)
        prepared = false
        store.refreshStats()

        assertEquals(listOf(selectedRange, selectedRange), requested)
        assertEquals(selectedRange, store.uiState.stats?.range)
        assertFalse(store.uiState.isLoadingStats)
    }

    @Test
    fun perkRejectionDoesNotDeleteSeparatelyUnlockedRetrospectivaYears() = runBlocking {
        var canOpenNewYears = true
        val rejected = CopyOnWriteArrayList<EntitlementPerk>()
        val service = object : ReadingInsightsFetching by EmptyInsightsService() {
            override suspend fun getUnlockedYears() = UnlockedRetrospectivaYears(listOf(2024))
            override suspend fun getRetrospectiva(year: Int): RetrospectivaSnapshot =
                throw ApiCallException(ApiFailure.UnexpectedStatus(403, ApiErrorCode("PERK_REQUIRED"), null))
        }
        val store = createStore(
            service = service,
            canOpen = { canOpenNewYears },
            onPerkRejected = { perk -> rejected += perk; canOpenNewYears = false },
        )
        store.refreshUnlockedYears()

        store.openRetrospectiva(2024)

        assertEquals(listOf(EntitlementPerk.Retrospectiva), rejected)
        assertEquals("PERK_REQUIRED", store.uiState.retrospectivaErrorCode)
        assertEquals(listOf(2024), store.years)
        assertTrue(store.canOpenRetrospectiva)
    }

    @Test
    fun oldStatsResponseCannotPublishAfterSessionLoss() = runBlocking {
        var session = "first"
        val started = CompletableDeferred<Unit>()
        val result = CompletableDeferred<AdvancedStatsSnapshot>()
        val service = object : ReadingInsightsFetching by EmptyInsightsService() {
            override suspend fun getAdvancedStats(range: ReadingInsightsRange?): AdvancedStatsSnapshot {
                started.complete(Unit)
                return result.await()
            }
        }
        val store = createStore(service, session = { session })
        val first = async { store.loadStats() }
        withTimeout(2_000) { started.await() }

        session = "second"
        store.clearForSessionLoss()
        result.complete(stats(null))
        first.await()

        assertEquals(null, store.uiState.stats)
        assertFalse(store.uiState.isLoadingStats)
    }

    private fun createStore(
        service: ReadingInsightsFetching,
        canOpen: Boolean = false,
        today: LocalDate = LocalDate.parse("2027-06-01"),
        prepareTimeZone: suspend () -> Unit = {},
        onPerkRejected: suspend (EntitlementPerk) -> Unit = {},
        session: () -> String? = { "reader" },
    ) = ReadingInsightsStore(
        service = service,
        session = session,
        today = { today },
        canOpenNewYears = { canOpen },
        prepareReadingTimeZone = prepareTimeZone,
        onPerkRejected = onPerkRejected,
    )

    private fun createStore(
        service: ReadingInsightsFetching,
        canOpen: () -> Boolean,
        today: LocalDate = LocalDate.parse("2027-06-01"),
        prepareTimeZone: suspend () -> Unit = {},
        onPerkRejected: suspend (EntitlementPerk) -> Unit = {},
        session: () -> String? = { "reader" },
    ) = ReadingInsightsStore(
        service = service,
        session = session,
        today = { today },
        canOpenNewYears = canOpen,
        prepareReadingTimeZone = prepareTimeZone,
        onPerkRejected = onPerkRejected,
    )

    private class EmptyInsightsService : ReadingInsightsFetching {
        override suspend fun getAdvancedStats(range: ReadingInsightsRange?) = stats(range)
        override suspend fun getRetrospectiva(year: Int) = story(year)
        override suspend fun getUnlockedYears() = UnlockedRetrospectivaYears(emptyList())
    }

    companion object {
        private const val statsBody = """{"timeZone":"UTC","from":"2025-01-01","to":"2025-12-31","booksFinished":4,"pagesFinished":900,"dnfCount":0,"genres":[],"authors":[],"ratingDistribution":[],"monthly":[],"goalHistory":[]}"""
        private const val storyBody = """{"year":2024,"timeZone":"UTC","totals":{"booksFinished":4,"pagesFinished":900,"dnfCount":0},"topGenres":[],"topAuthors":[],"streakRecord":4,"heatmap":[],"clubsReadWith":[]}"""
        private fun stats(range: ReadingInsightsRange?) = AdvancedStatsSnapshot(
            timeZone = "UTC",
            from = range?.from ?: "2025-01-01",
            to = range?.to ?: "2025-12-31",
            booksFinished = 4,
            pagesFinished = 900,
            dnfCount = 0,
            genres = emptyList(),
            authors = emptyList(),
            ratingDistribution = emptyList(),
            monthly = emptyList(),
            goalHistory = emptyList(),
        )

        private fun story(year: Int) = RetrospectivaSnapshot(
            year = year,
            timeZone = "UTC",
            totals = RetrospectivaTotals(booksFinished = 4, pagesFinished = 900, dnfCount = 0),
            topGenres = emptyList(),
            topAuthors = emptyList(),
            streakRecord = 4,
            heatmap = emptyList(),
            clubsReadWith = emptyList(),
        )
    }
}
