package com.bookclub.app.app

import com.bookclub.app.core.network.OperationId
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
}
