package com.bookclub.app.app

import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.product.streak.ReadingCalendarDay
import com.bookclub.app.core.product.streak.ReadingStats
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StreakRefreshTest {
    private val july = LocalDate.of(2026, 7, 1)
    private val august = LocalDate.of(2026, 8, 1)
    private val june = LocalDate.of(2026, 6, 1)

    @Test
    fun everyReadingAdvancingMutationRefreshesTheStreak() {
        listOf(
            OperationId.CREATE_READING_RECORD,
            OperationId.RECORD_READING_PROGRESS,
            OperationId.COMPLETE_READING_RECORD,
            OperationId.DELETE_READING_RECORD,
            OperationId.CONFIRM_IMPORTED_READING_RECORD,
            OperationId.ABANDON_READING_RECORD,
        ).forEach { assertTrue("${it.wireName} must refresh the streak", it.affectsStreak) }
        assertTrue(OperationId.CREATE_PAST_READ_CLUB_BOOK.affectsStreak)
        assertTrue(OperationId.RESOLVE_PAST_READ_REVIEW.affectsStreak)
        assertFalse(OperationId.CREATE_CLUB_BOOK.affectsStreak)
        assertFalse(OperationId.GET_READING_STATS.affectsStreak)
        assertFalse(OperationId.GET_READING_CALENDAR.affectsStreak)
    }

    @Test
    fun firstLoadAlignsToTheProfileMonth() {
        assertEquals(july to false, resolveStreakMonth(null, StreakUiState(), july))
    }

    @Test
    fun unpagedCalendarFollowsTheProfileMonthAcrossABoundary() {
        val previous = StreakUiState(visibleMonth = july, paged = false)
        assertEquals(august to false, resolveStreakMonth(null, previous, august))
    }

    @Test
    fun deliberatelyPagedMonthIsNeverSnapped() {
        val previous = StreakUiState(visibleMonth = june, paged = true)
        assertEquals(june to true, resolveStreakMonth(null, previous, july))
    }

    @Test
    fun pagingRecomputesPagedAsVisibleDiffersFromCurrent() {
        val previous = StreakUiState(visibleMonth = july, paged = false)
        assertEquals(june to true, resolveStreakMonth(june, previous, july))
        assertEquals(july to false, resolveStreakMonth(july, StreakUiState(visibleMonth = june, paged = true), july))
    }

    @Test
    fun failedCalendarFetchFlagsTheMonthAndNeverShowsAnotherMonthsMarks() {
        val marks = mapOf("2026-07-05" to com.bookclub.app.core.product.streak.ReadingCalendarDay("2026-07-05", moreCount = 1, pagesAdvanced = 1))
        val loaded = StreakUiState(visibleMonth = july, days = marks)
        val sameMonth = loaded.withCalendarResult(null, july, july, false, null)
        assertTrue(sameMonth.monthFailed)
        assertEquals(marks, sameMonth.days)
        val paged = loaded.withCalendarResult(null, july, june, true, null)
        assertTrue(paged.monthFailed)
        assertTrue(paged.days.isEmpty())
        val retried = paged.withCalendarResult(null, june, june, true, emptyMap())
        assertFalse(retried.monthFailed)
        assertFalse(retried.isLoadingCalendar)
    }

    @Test
    fun statsFailureWithASuccessfulCalendarIsAnUnavailableState() {
        val stats = com.bookclub.app.core.product.streak.ReadingStats(asOfDate = "2026-07-10", currentStreak = 7)
        // First load: stats fail, calendar succeeds. The section must still show (as unavailable).
        val first = StreakUiState().withCalendarResult(null, null, july, false, emptyMap())
        assertFalse(first.monthFailed)
        assertTrue(first.statsFailed)
        assertTrue(first.hasLoadFailure)
        assertTrue(first.showsCalendar)
        // After a prior success, a stats failure keeps stale stats but flags failure; recovery clears it.
        val loaded = StreakUiState().withCalendarResult(stats, null, july, false, emptyMap())
        assertFalse(loaded.hasLoadFailure)
        val stale = loaded.withCalendarResult(null, july, july, false, emptyMap())
        assertEquals(stats, stale.stats)
        assertTrue(stale.hasLoadFailure)
        assertFalse(stale.withCalendarResult(stats, july, july, false, emptyMap()).hasLoadFailure)
    }

    @Test
    fun pagingWithoutAStatsFetchNeverFlagsStatsFailure() {
        val stats = com.bookclub.app.core.product.streak.ReadingStats(asOfDate = "2026-07-10", currentStreak = 7)
        val loaded = StreakUiState().withCalendarResult(stats, null, july, false, emptyMap())
        val paged = loaded.withCalendarResult(null, july, june, true, emptyMap(), statsFetched = false)
        assertFalse(paged.statsFailed)
        assertFalse(paged.hasLoadFailure)
        assertEquals(stats, paged.stats)
        // A pre-existing stats failure is preserved, not cleared, by a calendar-only page.
        val failed = StreakUiState().withCalendarResult(null, null, july, false, emptyMap())
        assertTrue(failed.withCalendarResult(null, july, june, true, emptyMap(), statsFetched = false).statsFailed)
    }

    @Test
    fun calendarNeedsStatsEvenWhenTheCalendarLoaded() {
        assertFalse(StreakUiState(visibleMonth = july).showsCalendar)
        val stats = com.bookclub.app.core.product.streak.ReadingStats(asOfDate = "2026-07-10")
        assertTrue(StreakUiState(stats = stats, visibleMonth = july).showsCalendar)
    }

    @Test
    fun entryRefreshSkipsWhileLoadingOrSignedOut() {
        assertTrue(shouldRefreshStreakOnEntry(authenticated = true, loadInFlight = false))
        assertFalse(shouldRefreshStreakOnEntry(authenticated = true, loadInFlight = true))
        assertFalse(shouldRefreshStreakOnEntry(authenticated = false, loadInFlight = false))
    }

    @Test
    fun activityDayWithNoBooksStillCountsAsOne() {
        val empty = com.bookclub.app.core.product.streak.ReadingCalendarDay("2026-07-05", pagesAdvanced = 0)
        assertEquals(1, empty.bookCount)
        assertEquals(1, com.bookclub.app.core.product.streak.ReadingCalendarDay("2026-07-05", moreCount = 0, pagesAdvanced = 1).bookCount)
        assertEquals(2, com.bookclub.app.core.product.streak.ReadingCalendarDay("2026-07-05", moreCount = 2, pagesAdvanced = 1).bookCount)
    }

    @org.junit.Test
    fun monthTitleFollowsLocale() {
        val m = java.time.LocalDate.of(2026, 10, 1)
        org.junit.Assert.assertEquals("October 2026", com.bookclub.app.feature.streak.streakMonthTitle(m, java.util.Locale.US))
        org.junit.Assert.assertEquals("Outubro de 2026", com.bookclub.app.feature.streak.streakMonthTitle(m, java.util.Locale.forLanguageTag("pt-BR")))
    }

    @Test
    fun statsOnlyResultKeepsTheMonthAndMarksPagedAgainstTheNewCurrentMonth() {
        val onJune = StreakUiState(
            stats = com.bookclub.app.core.product.streak.ReadingStats(asOfDate = "2026-07-10"),
            visibleMonth = june,
            days = mapOf("2026-06-03" to com.bookclub.app.core.product.streak.ReadingCalendarDay(date = "2026-06-03", pagesAdvanced = 4)),
        )
        val fresh = com.bookclub.app.core.product.streak.ReadingStats(asOfDate = "2026-07-11", currentStreak = 9)
        val applied = onJune.withStatsOnlyResult(fresh, statsFetched = true)
        assertEquals(june, applied.visibleMonth)
        assertEquals(onJune.days, applied.days)
        assertEquals(9, applied.stats?.currentStreak)
        assertTrue(applied.paged)
        assertFalse(applied.isLoadingCalendar)
        assertFalse(applied.statsFailed)
    }
}
