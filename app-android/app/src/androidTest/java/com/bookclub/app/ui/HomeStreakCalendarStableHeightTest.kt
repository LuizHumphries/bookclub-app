package com.bookclub.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.StreakUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.streak.ReadingCalendarDay
import com.bookclub.app.core.product.streak.ReadingStats
import com.bookclub.app.feature.streak.StreakCalendarCard
import com.bookclub.app.ui.theme.BookclubTheme
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Paging the Home streak calendar back a month (loading, then data) must not change the card's
 * height: the grid is always six rows, the summary slot is always laid out, and day cells reserve
 * their marker slot.
 */
@RunWith(AndroidJUnit4::class)
class HomeStreakCalendarStableHeightTest {
    @get:Rule val rule = createComposeRule()

    private val copy = ProductCopy.load(InstrumentationRegistry.getInstrumentation().targetContext)
    private val stats = ReadingStats(asOfDate = "2026-07-10", currentStreak = 7)
    private val july = LocalDate.of(2026, 7, 1)
    // February 2026 starts on Sunday and has 28 days (four rows with a Monday-first week); June 2026 needs five.
    private val feb = LocalDate.of(2026, 2, 1)

    private fun calendarHeight() = rule.onNodeWithTag("home.streak.calendar").fetchSemanticsNode().size.height

    @Test
    fun heightIsIdenticalAcrossMonthsAndLoadingStates() {
        var streak by mutableStateOf(StreakUiState(stats = stats, visibleMonth = july))
        rule.setContent {
            BookclubTheme(darkTheme = false) {
                StreakCalendarCard(streak, copy, ProductLanguage.EnglishUS, BookclubActions())
            }
        }
        rule.waitForIdle()
        val baseline = calendarHeight()

        for (month in listOf(july.minusMonths(1), feb, july.minusMonths(5))) {
            rule.runOnIdle { streak = streak.copy(visibleMonth = month, paged = true, isLoadingCalendar = true) }
            rule.waitForIdle()
            assertEquals("loading $month", baseline, calendarHeight())
            val day = month.withDayOfMonth(3).toString()
            rule.runOnIdle {
                streak = streak.copy(
                    isLoadingCalendar = false,
                    days = mapOf(day to ReadingCalendarDay(date = day, pagesAdvanced = 60)),
                )
            }
            rule.waitForIdle()
            assertEquals("loaded $month", baseline, calendarHeight())
        }
    }
}
