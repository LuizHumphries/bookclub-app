package com.bookclub.app.feature.streak.models

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Fixed42-cell Gregorian month independent of device-timezone conversion. */
data class CalendarMonth(val year: Int, val month: Int) : Comparable<CalendarMonth> {
    constructor(containing: CalendarDay) : this(containing.year, containing.month)
    override fun compareTo(other: CalendarMonth): Int = compareValuesBy(this, other, CalendarMonth::year, CalendarMonth::month)
    fun adding(months: Int): CalendarMonth {
        val index = year * 12L + month - 1 + months
        return CalendarMonth(Math.floorDiv(index, 12L).toInt(), Math.floorMod(index, 12L).toInt() + 1)
    }
    val firstDay get() = CalendarDay(year, month, 1)
    val lastDay get() = CalendarDay(year, month, dayCount())
    fun dayCount(): Int = YearMonth.of(year, month).lengthOfMonth()
    /** Foundation weekday1 is Sunday, whereas java.time weekday1 is Monday. */
    fun leadingBlanks(firstWeekday: Int): Int = ((LocalDate.of(year, month, 1).dayOfWeek.value % 7 + 1) - firstWeekday + 7) % 7
    fun trailingBlanks(firstWeekday: Int): Int = (gridCellCount - leadingBlanks(firstWeekday) - dayCount()).coerceAtLeast(0)
    fun title(locale: Locale): String = DateTimeFormatter.ofPattern(if (locale.language == "pt") "LLLL 'de' yyyy" else "LLLL yyyy", locale).format(LocalDate.of(year, month, 1))
    companion object { const val gridWeekRows = 6; const val gridCellCount = gridWeekRows * 7 }
}
