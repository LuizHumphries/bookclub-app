package com.bookclub.app.feature.streak.daylog

import com.bookclub.app.feature.streak.models.CalendarDay
import java.time.Instant
import java.time.ZoneId

object StreakDayLogClock {
    fun todayAtSubmit(openToday: CalendarDay, profileTimeZone: String?, now: Instant): CalendarDay {
        val zone = profileTimeZone?.let { runCatching { ZoneId.of(it) }.getOrNull() } ?: ZoneId.systemDefault()
        return maxOf(openToday, CalendarDay(now.atZone(zone).toLocalDate()))
    }
}
