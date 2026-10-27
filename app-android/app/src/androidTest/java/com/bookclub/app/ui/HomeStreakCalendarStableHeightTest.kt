package com.bookclub.app.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.feature.streak.components.StreakCalendarCard
import com.bookclub.app.feature.streak.models.*
import com.bookclub.app.feature.streak.services.StreakFetching
import com.bookclub.app.feature.streak.store.StreakStore
import com.bookclub.app.ui.theme.BookclubTheme
import java.time.Instant
import kotlinx.coroutines.*
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Real owner transitions preserve the six-row calendar and the summary/marker slots. */
@RunWith(AndroidJUnit4::class)
class HomeStreakCalendarStableHeightTest {
    @get:Rule val rule = createComposeRule()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val copy = ProductCopy.load(InstrumentationRegistry.getInstrumentation().targetContext).bookclubCopy(ProductLanguage.EnglishUS)
    private var heldMonth: CalendarMonth? = null
    private var gate: CompletableDeferred<ReadingCalendarResponse>? = null
    private val service = object : StreakFetching {
        override suspend fun getStats() = ReadingStreakStats(asOfDate = "2026-07-10", currentStreak = 7)
        override suspend fun getCalendar(from: CalendarDay, to: CalendarDay): ReadingCalendarResponse =
            if (CalendarMonth(from) == heldMonth) requireNotNull(gate).await() else result(from)
    }
    private val store = StreakStore(service, now = { Instant.parse("2026-07-10T12:00:00Z") }, scope = scope)
    private fun result(day: CalendarDay) = ReadingCalendarResponse(listOf(ReadingCalendarDay(CalendarDay(day.year, day.month, 3).iso, emptyList(), 0, 60)))
    private fun calendarHeight() = rule.onNodeWithTag("home.streak.calendar").fetchSemanticsNode().size.height
    private fun cellHeights(month: CalendarMonth): String = listOf(3, month.dayCount()).joinToString { day ->
        val date = CalendarDay(month.year, month.month, day).iso
        val height = rule.onNodeWithTag("home.streak.day.$date").fetchSemanticsNode().size.height
        "$date=${height}px"
    }
    @After fun tearDown() { scope.cancel() }

    @Test fun heightIsIdenticalAcrossMonthsAndLoadingStates() {
        rule.setContent { BookclubTheme(darkTheme = false) { StreakCalendarCard(store, copy, ProductLanguage.EnglishUS) } }
        rule.runOnIdle { scope.launch { store.refresh() } }
        rule.waitUntil { store.isVisibleMonthLoaded }
        val baseline = calendarHeight()
        val baselineCells = cellHeights(store.visibleMonth)
        for (month in listOf(CalendarMonth(2026, 6), CalendarMonth(2026, 2), CalendarMonth(2026, 1))) {
            val pending = CompletableDeferred<ReadingCalendarResponse>()
            rule.runOnIdle {
                heldMonth = month; gate = pending
                while (store.visibleMonth > month) store.showPreviousMonth()
            }
            rule.waitForIdle()
            assertEquals("loading $month; baseline cells: $baselineCells; current cells: ${cellHeights(month)}", baseline, calendarHeight())
            rule.runOnIdle { pending.complete(result(month.firstDay)) }
            rule.waitUntil { store.isVisibleMonthLoaded }
            assertEquals("loaded $month; baseline cells: $baselineCells; current cells: ${cellHeights(month)}", baseline, calendarHeight())
        }
    }
}
