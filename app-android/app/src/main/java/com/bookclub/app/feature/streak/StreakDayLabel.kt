package com.bookclub.app.feature.streak

import com.bookclub.app.core.copy.ProductLanguage
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** "October 5" / "5 de outubro". */
internal fun streakDayLabel(day: LocalDate, language: ProductLanguage): String {
    val locale = if (language == ProductLanguage.PortugueseBR) Locale.forLanguageTag("pt-BR") else Locale.US
    val pattern = if (language == ProductLanguage.PortugueseBR) "d 'de' MMMM" else "MMMM d"
    return DateTimeFormatter.ofPattern(pattern, locale).format(day)
}
