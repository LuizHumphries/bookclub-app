package com.bookclub.app.feature.streak

import com.bookclub.app.app.SessionState
import com.bookclub.app.app.SessionStore
import com.bookclub.app.app.StreakMonthCache
import com.bookclub.app.app.resolveStreakMonth
import com.bookclub.app.app.sessionRunCatching
import com.bookclub.app.app.shouldRefreshStreakOnEntry
import com.bookclub.app.app.streakMonthStart
import com.bookclub.app.app.withCalendarResult
import com.bookclub.app.app.withStatsOnlyResult
import com.bookclub.app.core.product.ProductRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class StreakController(
    private val store: SessionStore,
    private val productRepository: ProductRepository,
) {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope
    private var sessionGeneration: Long by store::sessionGeneration

    var streakLoadJob: Job? = null
    private var streakLoadGeneration = 0L
    val streakMonthCache = StreakMonthCache()
    /** The in-flight streak load also refreshes stats, so a cached month page must not cancel it. */
    private var streakJobRefreshesStats = false

    /**
     * Loads reading stats (streak, tier, the reader's "today") and the visible month's calendar.
     * Both are best effort: a failure keeps what Home already shows and never surfaces an error.
     */
    fun loadStreak(month: java.time.LocalDate? = null, forceTimeZoneRefresh: Boolean = false) {
        val accountID = (mutableState.value.session as? SessionState.Authenticated)?.user?.id ?: return
        val capturedSessionGeneration = sessionGeneration
        val cacheEpoch = streakMonthCache.epoch
        // Paging to a month already fetched is a pure state change: no request, no loading flag,
        // and stats (the frame tier, the streak) are untouched.
        val cached = month?.let { streakMonthCache[it] }
        if (month != null && cached != null) {
            if (!(streakJobRefreshesStats && streakLoadJob?.isActive == true)) {
                streakLoadGeneration++
                streakLoadJob?.cancel()
            }
            mutableState.update { current ->
                val streak = current.product.streak
                current.copy(product = current.product.copy(streak = streak.copy(
                    visibleMonth = month,
                    paged = month != streakMonthStart(streak.stats?.asOfDate),
                    days = cached,
                    monthFailed = false,
                    isLoadingCalendar = false,
                )))
            }
            return
        }
        val generation = ++streakLoadGeneration
        streakLoadJob?.cancel()
        streakJobRefreshesStats = month == null
        streakLoadJob = viewModelScope.launch {
            val previous = mutableState.value.product.streak
            val previousCurrentMonth = streakMonthStart(previous.stats?.asOfDate)
            if (month != null) {
                mutableState.update { current ->
                    current.copy(product = current.product.copy(streak = current.product.streak.copy(
                        isLoadingCalendar = true,
                        visibleMonth = month,
                        paged = month != previousCurrentMonth,
                        monthFailed = if (month != current.product.streak.visibleMonth) false else current.product.streak.monthFailed,
                    )))
                }
            } else if (previous.visibleMonth == null || previous.hasLoadFailure) {
                // A revalidation of a month already on screen stays silent (stale-while-revalidate);
                // only a first load or a retry shows the pending state.
                mutableState.update { current ->
                    current.copy(product = current.product.copy(streak = current.product.streak.copy(isLoadingCalendar = true)))
                }
            }
            // Explicit month paging fetches only the calendar (like iOS loadMonth), so a stats-only
            // failure cannot mark a successfully loaded month unavailable.
            val statsFetched = month == null
            val timeZoneReady = sessionRunCatching {
                store.synchronizeReadingTimeZone(
                    accountID = accountID,
                    generation = capturedSessionGeneration,
                    forceRefresh = forceTimeZoneRefresh,
                )
            }.isSuccess
            if (generation != streakLoadGeneration || capturedSessionGeneration != sessionGeneration) return@launch
            val stats = if (statsFetched && timeZoneReady) {
                sessionRunCatching { productRepository.getReadingStats() }.getOrNull()
            } else null
            val currentMonth = streakMonthStart(stats?.asOfDate ?: previous.stats?.asOfDate)
            // Resolve against the latest state: the reader may have paged (to a cached month) while stats loaded.
            val monthWhenResolved = mutableState.value.product.streak.visibleMonth
            val (visibleMonth, paged) = resolveStreakMonth(month, mutableState.value.product.streak, currentMonth)
            val calendar = if (timeZoneReady) {
                sessionRunCatching {
                    productRepository.getReadingCalendar(
                        from = visibleMonth,
                        to = visibleMonth.plusMonths(1).minusDays(1),
                    )
                }.getOrNull()
            } else null
            if (generation != streakLoadGeneration || capturedSessionGeneration != sessionGeneration) return@launch
            val days = calendar?.days?.associateBy { it.date }
            if (days != null) streakMonthCache.put(visibleMonth, days, cacheEpoch)
            mutableState.update { current ->
                // The reader paged (to a cached month) while this refresh awaited its calendar:
                // keep their month; only the stats half of the refresh applies (like iOS loadMonth).
                if (month == null && current.product.streak.visibleMonth != monthWhenResolved) {
                    return@update current.copy(product = current.product.copy(
                        streak = current.product.streak.withStatsOnlyResult(stats, statsFetched),
                    ))
                }
                current.copy(product = current.product.copy(streak = current.product.streak.withCalendarResult(
                    stats = stats,
                    previousMonth = mutableState.value.product.streak.visibleMonth,
                    visibleMonth = visibleMonth,
                    paged = paged,
                    calendar = days,
                    statsFetched = statsFetched,
                )))
            }
        }
    }

    /** Retry after a failed load: an unpinned reload, like iOS retry(), so the profile month still wins. */
    fun retryStreak() = loadStreak()

    fun showStreakMonth(offset: Int) {
        val streak = mutableState.value.product.streak
        val current = streak.visibleMonth ?: return
        val target = current.plusMonths(offset.toLong())
        // Paging forward past the reader's current month has nothing to show.
        if (target.isAfter(streakMonthStart(streak.stats?.asOfDate))) return
        loadStreak(target)
    }

    /** Foreground / Home re-entry refresh (iOS Home `.task`); skipped while a load is in flight. */
    internal fun refreshStreakIfIdle(forceTimeZoneRefresh: Boolean = false) {
        val authenticated = mutableState.value.session is SessionState.Authenticated
        // Foreground boundary: every cached month may be stale after time away, even when a request is
        // already active (its epoch predates this, so its result is not stored as fresh). The visible
        // month stays on screen (state.days) and re-enters the cache only when a successful response
        // refreshes that same month, so a failure or a month rollover never leaves stale entries.
        if (authenticated) streakMonthCache.invalidate()
        if (forceTimeZoneRefresh && authenticated) {
            // A request that began before resume may still be reconciling the prior device zone.
            // loadStreak advances the job generation and cancels it before starting a fresh sync.
            loadStreak(forceTimeZoneRefresh = true)
        } else if (shouldRefreshStreakOnEntry(authenticated, streakLoadJob?.isActive == true)) {
            loadStreak(forceTimeZoneRefresh = forceTimeZoneRefresh)
        }
    }

    internal suspend fun refreshStreakIfIdleAndAwait(forceTimeZoneRefresh: Boolean = false) {
        refreshStreakIfIdle(forceTimeZoneRefresh)
        awaitLatestStreakLoad()
    }

    /** A device-zone broadcast invalidates any in-flight date read before loading the new day. */
    internal fun refreshForTimeZoneChange() {
        if (mutableState.value.session !is SessionState.Authenticated) return
        streakMonthCache.invalidate()
        streakLoadGeneration++
        streakLoadJob?.cancel()
        streakLoadJob = null
        streakJobRefreshesStats = false
        loadStreak(forceTimeZoneRefresh = true)
    }

    internal suspend fun refreshForTimeZoneChangeAndAwait() {
        refreshForTimeZoneChange()
        awaitLatestStreakLoad()
    }

    private suspend fun awaitLatestStreakLoad() {
        while (true) {
            val load = streakLoadJob ?: return
            load.join()
            if (streakLoadJob === load) return
        }
    }
}
