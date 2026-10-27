package com.bookclub.app.feature.streak.store

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.bookclub.app.feature.streak.models.*
import com.bookclub.app.feature.streak.services.StreakFetching
import java.time.Instant
import java.util.Calendar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Session-owned calendar; every refresh supersedes earlier reads rather than coalescing it away. */
@Stable
class StreakStore(
    private val service: StreakFetching,
    private val calendar: Calendar = Calendar.getInstance(),
    private val now: () -> Instant = Instant::now,
    private val prepareReadingTimeZone: suspend () -> Unit = {},
    private val scope: CoroutineScope,
) {
    var stats: ReadingStreakStats? by mutableStateOf(null); private set
    var visibleMonth by mutableStateOf(CalendarMonth(CalendarDay(now(), calendar))); private set
    var daysByDate: Map<String, ReadingCalendarDay> by mutableStateOf(emptyMap()); private set
    var isLoadingMonth by mutableStateOf(false); private set
    var monthFailed by mutableStateOf(false); private set
    var statsFailed by mutableStateOf(false); private set
    private var loadedMonth: CalendarMonth? by mutableStateOf(null)
    private var generation = 0L
    private var readerPaged = false

    val today: CalendarDay get() = stats?.asOfDate?.let(CalendarDay::fromISO) ?: CalendarDay(now(), calendar)
    val currentMonth get() = CalendarMonth(today)
    val canShowNextMonth get() = visibleMonth < currentMonth
    val currentStreak get() = stats?.currentStreak ?: 0
    val flameTier get() = stats?.flameTier ?: FlameTier.None
    val hasLoadFailure get() = statsFailed || monthFailed
    val displayedTier get() = if (hasLoadFailure) FlameTier.None else flameTier
    val isVisibleMonthLoaded get() = loadedMonth == visibleMonth && !isLoadingMonth
    val monthSummary: Pair<Int, Long> get() = daysByDate.values.filter { it.pagesAdvanced > 0 }.let { it.size to it.sumOf(ReadingCalendarDay::pagesAdvanced) }

    suspend fun loadIfNeeded() { if (stats == null) refresh() }
    suspend fun refresh() {
        val token = ++generation
        try { prepareReadingTimeZone() }
        catch (_: CancellationException) { return }
        catch (_: Throwable) {
            if (token == generation) { statsFailed = true; monthFailed = true }
            return
        }
        if (token != generation) return
        val fresh = try { service.getStats() } catch (_: CancellationException) { return } catch (_: Throwable) { null }
        if (token == generation) {
            statsFailed = fresh == null
            if (fresh != null) {
                val firstLoad = stats == null
                stats = fresh
                if (firstLoad || !readerPaged) visibleMonth = currentMonth
            }
        }
        if (token != generation) return
        loadMonth(visibleMonth, token)
    }

    fun showPreviousMonth() {
        readerPaged = true
        visibleMonth = visibleMonth.adding(-1)
        readerPaged = visibleMonth != currentMonth
        clearMarksForPaging(); reloadVisibleMonth()
    }
    fun showNextMonth() {
        if (!canShowNextMonth) return
        readerPaged = true
        visibleMonth = visibleMonth.adding(1)
        readerPaged = visibleMonth != currentMonth
        clearMarksForPaging(); reloadVisibleMonth()
    }
    fun day(day: CalendarDay): ReadingCalendarDay? = daysByDate[day.iso]
    private fun clearMarksForPaging() { daysByDate = emptyMap(); loadedMonth = null; monthFailed = false }
    fun retry() { scope.launch { refresh() } }
    private fun reloadVisibleMonth() {
        val token = ++generation
        val month = visibleMonth
        scope.launch { loadMonth(month, token) }
    }
    private suspend fun loadMonth(month: CalendarMonth, token: Long) {
        isLoadingMonth = true
        try {
            prepareReadingTimeZone()
            val response = service.getCalendar(month.firstDay, month.lastDay)
            if (token != generation || month != visibleMonth) return
            daysByDate = response.days.associateBy { it.date }
            loadedMonth = month; monthFailed = false
        } catch (_: CancellationException) { return }
        catch (_: Throwable) {
            if (token != generation || month != visibleMonth) return
            if (loadedMonth != month) daysByDate = emptyMap()
            monthFailed = true
        } finally { if (token == generation) isLoadingMonth = false }
    }

    /** Native retained-session owner invalidation; the shell remains the auth authority. */
    fun clearForSessionLoss() {
        generation++; stats = null; daysByDate = emptyMap(); loadedMonth = null
        isLoadingMonth = false; monthFailed = false; statsFailed = false; readerPaged = false
        visibleMonth = CalendarMonth(CalendarDay(now(), calendar))
    }
}
