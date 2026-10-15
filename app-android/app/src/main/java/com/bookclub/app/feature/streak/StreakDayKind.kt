package com.bookclub.app.feature.streak

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * What tapping a calendar day means. The window mirrors the API: a claimed day counts only
 * within 7 days before the reader's today (and only if it touches an existing run).
 */
internal enum class StreakDayKind {
    Future,
    Today,

    /** Within the 7-day window: may count toward the streak when adjacent to a run. */
    CatchUp,

    /** Older than the window: pages are saved, but the day cannot count toward the streak. */
    TooOld;

    val isLoggable: Boolean get() = this != Future

    companion object {
        const val WINDOW_DAYS = 7L

        fun classify(day: LocalDate, today: LocalDate): StreakDayKind = when {
            day.isAfter(today) -> Future
            day == today -> Today
            ChronoUnit.DAYS.between(day, today) <= WINDOW_DAYS -> CatchUp
            else -> TooOld
        }
    }
}
