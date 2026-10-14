package com.bookclub.app.app

import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.streak.ReadingCalendarDay
import com.bookclub.app.core.product.streak.ReadingStats

/** Applies a calendar fetch: a failure keeps same-month marks, empties a new month, and flags it. */
internal fun StreakUiState.withCalendarResult(
    stats: com.bookclub.app.core.product.streak.ReadingStats?,
    previousMonth: java.time.LocalDate?,
    visibleMonth: java.time.LocalDate,
    paged: Boolean,
    calendar: Map<String, com.bookclub.app.core.product.streak.ReadingCalendarDay>?,
    statsFetched: Boolean = true,
): StreakUiState = copy(
    stats = stats ?: this.stats,
    visibleMonth = visibleMonth,
    paged = paged,
    days = calendar ?: if (visibleMonth != previousMonth) emptyMap() else days,
    monthFailed = calendar == null,
    statsFailed = if (statsFetched) stats == null else statsFailed,
    isLoadingCalendar = false,
)


/** Applies only the stats half of a refresh whose calendar no longer matches the month on screen. */
internal fun StreakUiState.withStatsOnlyResult(
    stats: com.bookclub.app.core.product.streak.ReadingStats?,
    statsFetched: Boolean,
): StreakUiState {
    val newStats = stats ?: this.stats
    return copy(
        stats = newStats,
        paged = visibleMonth != streakMonthStart(newStats?.asOfDate),
        statsFailed = if (statsFetched) stats == null else statsFailed,
        isLoadingCalendar = false,
    )
}

/**
 * Mirrors iOS StreakStore: an unpaged calendar follows the profile month (so it crosses a month
 * boundary and aligns on first load); a deliberately paged month is never snapped back.
 * Returns the month to show and whether the reader is paged away from the current month.
 */
internal fun resolveStreakMonth(
    explicit: java.time.LocalDate?,
    previous: StreakUiState,
    currentMonth: java.time.LocalDate,
): Pair<java.time.LocalDate, Boolean> {
    val kept = previous.visibleMonth
    return when {
        explicit != null -> explicit to (explicit != currentMonth)
        kept == null || !previous.paged -> currentMonth to false
        else -> kept to (kept != currentMonth)
    }
}

internal fun shouldRefreshStreakOnEntry(authenticated: Boolean, loadInFlight: Boolean): Boolean =
    authenticated && !loadInFlight

internal val OperationId.affectsStreak: Boolean
    get() = method != com.bookclub.app.core.network.HttpMethod.GET &&
        (pathTemplate.startsWith("/v1/user-books") || pathTemplate.startsWith("/v1/reading-records") ||
            // Club past reads (and their review resolution) create completed personal records.
            (pathTemplate.startsWith("/v1/clubs/") &&
                (pathTemplate.endsWith("/past-reads") || pathTemplate.contains("/past-read-reviews"))))

internal fun streakMonthStart(asOfDate: String?): java.time.LocalDate =
    (asOfDate?.let { runCatching { java.time.LocalDate.parse(it) }.getOrNull() } ?: java.time.LocalDate.now())
        .withDayOfMonth(1)

internal val OperationId.affectsBadges: Boolean
    get() = method != com.bookclub.app.core.network.HttpMethod.GET &&
        (pathTemplate.startsWith("/v1/user-books") ||
            pathTemplate.startsWith("/v1/reading-records") ||
            pathTemplate.startsWith("/v1/clubs") ||
            pathTemplate.startsWith("/v1/club-invitations"))
