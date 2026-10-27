package com.bookclub.app.ui

import com.bookclub.app.feature.streak.models.CalendarMonth
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The month grid is a fixed height: no month, first weekday or loading state may change its row count. */
class HomeStreakCalendarStableLayoutTest {
    @Test
    fun gridRowsCoverTheLongestMonthForEveryFirstWeekday() {
        var maxNeeded = 0
        for (firstDay in DayOfWeek.entries) {
            for (offset in 0 until 12 * 20) {
                val month = LocalDate.of(2020, 1, 1).plusMonths(offset.toLong())
                val blanks = CalendarMonth(month.year, month.monthValue).leadingBlanks(firstDay.value % 7 + 1)
                val needed = (blanks + YearMonth.from(month).lengthOfMonth() + 6) / 7
                maxNeeded = maxOf(maxNeeded, needed)
            }
        }
        assertEquals(6, maxNeeded)
        assertTrue("grid must always lay out the maximum row count", CalendarMonth.gridWeekRows >= maxNeeded)
        assertEquals(6, CalendarMonth.gridWeekRows)
    }
}
