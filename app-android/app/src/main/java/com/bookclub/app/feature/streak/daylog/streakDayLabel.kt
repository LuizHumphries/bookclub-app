package com.bookclub.app.feature.streak.daylog

import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.streak.models.CalendarDay
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

fun streakDayLabel(day: CalendarDay, language: ProductLanguage): String = runCatching {
    val date = LocalDate.of(day.year, 1, 1).plusMonths(day.month - 1L).plusDays(day.day - 1L)
    DateTimeFormatter.ofPattern(if (language == ProductLanguage.PortugueseBR) "d 'de' MMMM" else "MMMM d", Locale.forLanguageTag(language.tag)).format(date)
}.getOrDefault(day.iso)
