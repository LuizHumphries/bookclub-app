package com.bookclub.app.feature.streak.daylog

import com.bookclub.app.feature.streak.models.CalendarDay
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class StreakDayKind {
    Future, Today, CatchUp, TooOld;
    val isLoggable get() = this != Future
    companion object {
        const val windowDays = 7
        fun classify(day: CalendarDay, today: CalendarDay): StreakDayKind = when {
            day > today -> Future
            day == today -> Today
            daysBetween(day, today) <= windowDays -> CatchUp
            else -> TooOld
        }
        fun daysBetween(earlier: CalendarDay, later: CalendarDay): Int =
            ChronoUnit.DAYS.between(date(earlier), date(later)).toInt()
        private fun date(day: CalendarDay): LocalDate = runCatching {
            LocalDate.of(day.year, 1, 1).plusMonths(day.month - 1L).plusDays(day.day - 1L)
        }.getOrDefault(LocalDate.ofEpochDay(0))
    }
}
