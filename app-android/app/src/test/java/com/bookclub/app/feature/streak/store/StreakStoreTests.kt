package com.bookclub.app.feature.streak.store

import com.bookclub.app.feature.streak.models.*
import com.bookclub.app.feature.streak.services.StreakFetching
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class StreakStoreTests {
    private val fixedNow = Instant.parse("2026-10-31T23:30:00Z")
    private fun stats(date: String, streak: Int) = ReadingStreakStats("Pacific/Auckland", date, streak, flameTier = FlameTier.Blaze)
    private fun calendar(date: String, pages: Long) = ReadingCalendarResponse(listOf(ReadingCalendarDay(date, emptyList(), 0, pages)))

    @Test fun requiredNewRefreshSupersedesHeldOldReadBeforeItCanStartCalendar(): Unit = runBlocking {
        val oldRead = CompletableDeferred<ReadingStreakStats>()
        var reads = 0; val calendars = mutableListOf<Pair<String, String>>()
        val service = object : StreakFetching {
            override suspend fun getStats() = if (++reads == 1) oldRead.await() else stats("2026-11-01", 4)
            override suspend fun getCalendar(from: CalendarDay, to: CalendarDay): ReadingCalendarResponse {
                calendars += from.iso to to.iso; return calendar("2026-11-01", 0)
            }
        }
        val store = StreakStore(service, now = { fixedNow }, scope = this)
        val old = launch(start = CoroutineStart.UNDISPATCHED) { store.refresh() }
        store.refresh()
        oldRead.complete(stats("2026-10-31", 1)); old.join()
        assertEquals(2, reads); assertEquals(4, store.currentStreak)
        assertEquals(CalendarMonth(2026, 11), store.visibleMonth)
        assertEquals(listOf("2026-11-01" to "2026-11-30"), calendars)
        assertTrue(store.isVisibleMonthLoaded); assertEquals(0 to 0L, store.monthSummary)
    }

    @Test fun pagingImmediatelyClearsMarksAndFailedHistoryDoesNotClaimAStaleTier(): Unit = runBlocking {
        val held = CompletableDeferred<ReadingCalendarResponse>()
        var calendars = 0
        val service = object : StreakFetching {
            override suspend fun getStats() = stats("2026-11-01", 4)
            override suspend fun getCalendar(from: CalendarDay, to: CalendarDay): ReadingCalendarResponse = when (++calendars) {
                1 -> calendar("2026-11-01", 21)
                2 -> held.await()
                else -> calendar("2026-10-31", 7)
            }
        }
        val store = StreakStore(service, now = { fixedNow }, scope = this)
        store.refresh(); assertEquals(1 to 21L, store.monthSummary)
        store.showPreviousMonth(); yield()
        assertEquals(CalendarMonth(2026, 10), store.visibleMonth)
        assertTrue(store.daysByDate.isEmpty()); assertFalse(store.isVisibleMonthLoaded)
        held.completeExceptionally(IOException("synthetic failure")); yield()
        assertTrue(store.hasLoadFailure); assertEquals(FlameTier.None, store.displayedTier)
        assertEquals(4, store.currentStreak)
        store.refresh()
        assertEquals(CalendarMonth(2026, 10), store.visibleMonth)
        assertEquals(1 to 7L, store.monthSummary); assertFalse(store.hasLoadFailure)
    }

    @Test fun sessionLossFencesTheHeldCalendarAndRetiresPrivateHistory(): Unit = runBlocking {
        val held = CompletableDeferred<ReadingCalendarResponse>()
        val entered = CompletableDeferred<Unit>()
        val service = object : StreakFetching {
            override suspend fun getStats() = stats("2026-11-01", 4)
            override suspend fun getCalendar(from: CalendarDay, to: CalendarDay): ReadingCalendarResponse { entered.complete(Unit); return held.await() }
        }
        val store = StreakStore(service, now = { fixedNow }, scope = this)
        val refresh = launch(start = CoroutineStart.UNDISPATCHED) { store.refresh() }
        entered.await(); store.clearForSessionLoss()
        held.complete(calendar("2026-11-01", 18)); refresh.join()
        assertNull(store.stats); assertTrue(store.daysByDate.isEmpty())
        assertFalse(store.isVisibleMonthLoaded); assertFalse(store.isLoadingMonth)
    }
    @Test fun refreshFollowsTheProfileMonthUntilTheReaderPages(): Unit = runBlocking {
        var date = "2026-10-31"
        val requests = mutableListOf<String>()
        val service = object : StreakFetching {
            override suspend fun getStats() = stats(date, 4)
            override suspend fun getCalendar(from: CalendarDay, to: CalendarDay): ReadingCalendarResponse {
                requests += from.iso; return ReadingCalendarResponse(emptyList())
            }
        }
        val store = StreakStore(service, now = { fixedNow }, scope = this)
        store.refresh()
        date = "2026-11-01"; store.refresh()
        assertEquals(CalendarMonth(2026, 11), store.visibleMonth)
        store.showPreviousMonth(); yield()
        date = "2026-12-01"; store.refresh()
        assertEquals(CalendarMonth(2026, 10), store.visibleMonth)
        assertEquals(listOf("2026-10-01", "2026-11-01", "2026-10-01", "2026-10-01"), requests)
        assertTrue(store.canShowNextMonth)
    }

    @Test fun statsFailureRetainsTheLastSnapshotButNeverClaimsItsTierIsCurrent(): Unit = runBlocking {
        var fail = true
        val service = object : StreakFetching {
            override suspend fun getStats(): ReadingStreakStats {
                if (fail) throw IOException("synthetic failure")
                return stats("2026-11-01", 4)
            }
            override suspend fun getCalendar(from: CalendarDay, to: CalendarDay) = calendar(from.iso, 5)
        }
        val store = StreakStore(service, now = { fixedNow }, scope = this)
        store.refresh()
        assertNull(store.stats); assertTrue(store.statsFailed); assertTrue(store.isVisibleMonthLoaded)
        fail = false; store.refresh()
        assertEquals(4, store.currentStreak); assertFalse(store.hasLoadFailure)
        fail = true; store.refresh()
        assertEquals(4, store.currentStreak); assertTrue(store.hasLoadFailure)
        assertEquals(FlameTier.None, store.displayedTier)
        store.showPreviousMonth(); yield()
        assertTrue(store.statsFailed)
    }

}
