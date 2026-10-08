package com.bookclub.app.app

import com.bookclub.app.core.product.ReadingCalendarDay
import java.time.LocalDate

/**
 * In-memory calendar months already fetched, keyed by first-of-month. Paging back to a loaded
 * month reads from here instead of calling the API. A reading mutation or a session change
 * [invalidate]s everything; [epoch] lets an in-flight fetch notice it was invalidated and skip
 * storing its (possibly stale) result.
 */
internal class StreakMonthCache {
    private val months = HashMap<LocalDate, Map<String, ReadingCalendarDay>>()

    var epoch: Long = 0L
        private set

    operator fun get(month: LocalDate): Map<String, ReadingCalendarDay>? = months[month]

    fun put(month: LocalDate, days: Map<String, ReadingCalendarDay>, fetchedAtEpoch: Long) {
        if (fetchedAtEpoch == epoch) months[month] = days
    }

    /** Drops every month but [keep] (the one on screen, which revalidates silently). Keeps the epoch. */
    fun retainOnly(keep: LocalDate?) {
        months.keys.retainAll { it == keep }
    }

    fun invalidate() {
        months.clear()
        epoch += 1
    }
}
