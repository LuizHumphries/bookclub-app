package com.bookclub.app.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.LibraryUiState
import com.bookclub.app.app.ProductUiState
import com.bookclub.app.app.StreakUiState
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.streak.ReadingStats
import com.bookclub.app.feature.home.HomeScreen
import com.bookclub.app.feature.streak.StreakCalendarCard
import com.bookclub.app.ui.theme.BookclubTheme
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Measures (not assumes) what re-executes when the Home streak calendar pages a month. Each probed
 * composable counts its own body executions; the expectation is that only the streak calendar
 * (and header, which reads the same slice) run again.
 */
@RunWith(AndroidJUnit4::class)
class HomeStreakPagingRecompositionTest {
    @get:Rule val rule = createComposeRule()

    private val copy = ProductCopy.load(InstrumentationRegistry.getInstrumentation().targetContext)
    private val user = AuthUser("reader-1", "Reader", "reader@example.test", true, null)
    private val july = LocalDate.of(2026, 7, 1)
    private val stats = ReadingStats(asOfDate = "2026-07-10", currentStreak = 7)
    private val counts = HashMap<String, Int>()

    private fun baseState() = BookclubUiState(
        product = ProductUiState(
            library = LibraryUiState(isInitialLoad = false),
            streak = StreakUiState(stats = stats, visibleMonth = july),
        ),
    )

    private fun streakOf(state: BookclubUiState, block: (StreakUiState) -> StreakUiState) =
        state.copy(product = state.product.copy(streak = block(state.product.streak)))

    private fun measure(freshActionsPerState: Boolean): Map<String, Int> {
        counts.clear()
        var state by mutableStateOf(baseState())
        val stableActions = BookclubActions()
        rule.setContent {
            CompositionLocalProvider(LocalRecompositionProbe provides { name -> counts.merge(name, 1, Int::plus) }) {
                BookclubTheme(darkTheme = false) {
                    counts.merge("testHost", 1, Int::plus)
                    HomeScreen(state, user, copy, if (freshActionsPerState) BookclubActions() else stableActions)
                }
            }
        }
        rule.waitForIdle()
        assertTrue("first composition renders the calendar", (counts["StreakCalendarCard"] ?: 0) >= 1)
        println("RECOMPOSITION initial: $counts")
        counts.clear()
        // Page back one month exactly as the ViewModel does for a cache miss: loading on, then result.
        val june = july.minusMonths(1)
        rule.runOnIdle { state = streakOf(state) { it.copy(visibleMonth = june, paged = true, isLoadingCalendar = true) } }
        rule.waitForIdle()
        rule.runOnIdle { state = streakOf(state) { it.copy(days = emptyMap(), isLoadingCalendar = false) } }
        rule.waitForIdle()
        // And back to a cached month: a single state change, no loading flag.
        rule.runOnIdle { state = streakOf(state) { it.copy(visibleMonth = july, paged = false) } }
        rule.waitForIdle()
        return HashMap(counts)
    }

    @Test
    fun pagingTheMonthReExecutesOnlyTheStreakCalendar() {
        val result = measure(freshActionsPerState = false)
        println("RECOMPOSITION stable-actions: $result")
        val outsideStreak = listOf(
            "BookclubPage", "BookclubPageBackdrop", "ReadingStats", "HomeReadingCarousel",
            "HomeClubCarousel", "BadgesHomePreview",
        )
        outsideStreak.forEach { assertEquals("$it must not recompose on month paging", 0, result[it] ?: 0) }
        assertTrue("the calendar itself updates", (result["StreakCalendarCard"] ?: 0) >= 3)
    }

    @Test
    fun documentsCostWhenActionsAreRebuiltPerStateChange() {
        // The pre-fix MainActivity rebuilt BookclubActions on every state emission.
        val result = measure(freshActionsPerState = true)
        println("RECOMPOSITION fresh-actions (old MainActivity behaviour): $result")
    }
}
