package com.bookclub.app.feature.streak.models

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar
import java.util.Locale

/** Date components never round-trip through UTC. */
data class CalendarDay(val year: Int, val month: Int, val day: Int) : Comparable<CalendarDay> {
    constructor(date: Instant, calendar: Calendar = Calendar.getInstance()) : this(date.atZone(calendar.timeZone.toZoneId()).toLocalDate())
    constructor(date: LocalDate) : this(date.year, date.monthValue, date.dayOfMonth)
    val iso get() = String.format(Locale.ROOT, "%04d-%02d-%02d", year, month, day)
    fun localDate(): LocalDate = LocalDate.of(year, month, day)
    override fun compareTo(other: CalendarDay): Int = compareValuesBy(this, other, CalendarDay::year, CalendarDay::month, CalendarDay::day)
    companion object {
        fun fromISO(iso: String): CalendarDay? {
            if (!Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(iso)) return null
            val pieces = iso.split('-').map { it.toIntOrNull() ?: return null }
            return if (pieces[1] in 1..12 && pieces[2] in 1..31) CalendarDay(pieces[0], pieces[1], pieces[2]) else null
        }
    }
}
