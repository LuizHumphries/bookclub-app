package com.bookclub.app.core.product

import com.bookclub.app.core.copy.ProductLanguage
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.FormatStyle
import java.util.Locale

enum class DatePrecision(val wireValue: String) {
    Day("day"),
    Month("month"),
    Year("year");

    companion object {
        fun fromWire(value: String?): DatePrecision = entries.firstOrNull { it.wireValue == value } ?: Day
    }
}

/**
 * A calendar date known only to day, month or year precision. Always the proleptic
 * Gregorian (ISO) calendar, whatever the device calendar; month and year values are
 * stored as the first day of the period.
 */
data class PartialDate private constructor(val date: LocalDate, val precision: DatePrecision) {
    val year: Int get() = date.year
    val month: Int get() = date.monthValue
    val day: Int get() = date.dayOfMonth

    val wireValue: String get() = date.toString()

    fun isSelectable(today: LocalDate = todayLocal()): Boolean =
        !date.isAfter(today) && year >= EarliestYear

    fun displayText(language: ProductLanguage): String {
        val locale = language.locale
        return when (precision) {
            DatePrecision.Day -> DateTimeFormatter.ofPattern(dayPattern(locale), locale).format(date)
            DatePrecision.Month -> DateTimeFormatter.ofPattern(
                if (language == ProductLanguage.PortugueseBR) "LLLL 'de' yyyy" else "LLLL yyyy",
                locale,
            ).format(date)
            DatePrecision.Year -> "%04d".format(year)
        }
    }

    companion object {
        const val EarliestYear = 1900

        fun of(year: Int, month: Int = 1, day: Int = 1, precision: DatePrecision = DatePrecision.Day): PartialDate? {
            val normalized = when (precision) {
                DatePrecision.Day -> runCatching { LocalDate.of(year, month, day) }.getOrNull()
                DatePrecision.Month -> runCatching { LocalDate.of(year, month, 1) }.getOrNull()
                DatePrecision.Year -> runCatching { LocalDate.of(year, 1, 1) }.getOrNull()
            } ?: return null
            return PartialDate(normalized, precision)
        }

        fun of(date: LocalDate, precision: DatePrecision): PartialDate =
            of(date.year, date.monthValue, date.dayOfMonth, precision)!!

        fun parse(wire: String?, precision: String? = null): PartialDate? {
            val date = runCatching { LocalDate.parse(wire ?: return null) }.getOrNull() ?: return null
            return of(date, DatePrecision.fromWire(precision))
        }

        fun todayLocal(zone: ZoneId = ZoneId.systemDefault(), now: Instant = Instant.now()): LocalDate =
            now.atZone(zone).toLocalDate()

        fun today(
            precision: DatePrecision = DatePrecision.Day,
            zone: ZoneId = ZoneId.systemDefault(),
            now: Instant = Instant.now(),
        ): PartialDate = of(todayLocal(zone, now), precision)

        private fun dayPattern(locale: Locale): String =
            DateTimeFormatterBuilder.getLocalizedDateTimePattern(
                FormatStyle.SHORT,
                null,
                IsoChronology.INSTANCE,
                locale,
            ).replace(Regex("d+"), "dd").replace(Regex("[ML]+"), "MM").replace(Regex("y+"), "yyyy")
    }
}

val ProductLanguage.locale: Locale
    get() = when (this) {
        ProductLanguage.EnglishUS -> Locale.US
        ProductLanguage.PortugueseBR -> Locale.forLanguageTag("pt-BR")
    }

/** The picker's remembered fields. Switching precision or year can leave month or day out of range; [clamped] repairs that. */
data class PartialDateSelection(
    val isSet: Boolean,
    val precision: DatePrecision,
    val year: Int,
    val month: Int,
    val day: Int,
) {
    val value: PartialDate? get() = if (isSet) PartialDate.of(year, month, day, precision) else null

    fun clamped(today: LocalDate): PartialDateSelection {
        val boundedYear = year.coerceIn(PartialDate.EarliestYear, today.year)
        val boundedMonth = month.coerceIn(1, 12)
        var boundedDay = day.coerceIn(1, java.time.YearMonth.of(boundedYear, boundedMonth).lengthOfMonth())
        var resultMonth = boundedMonth
        if (boundedYear == today.year) {
            if (boundedMonth > today.monthValue) {
                resultMonth = today.monthValue
                boundedDay = 1
            } else if (boundedMonth == today.monthValue && boundedDay > today.dayOfMonth) {
                boundedDay = today.dayOfMonth
            }
        }
        return copy(year = boundedYear, month = resultMonth, day = boundedDay)
    }

    companion object {
        fun from(value: PartialDate?, today: LocalDate): PartialDateSelection {
            val seed = value?.date ?: today
            return PartialDateSelection(
                isSet = value != null,
                precision = value?.precision ?: DatePrecision.Day,
                year = seed.year,
                month = seed.monthValue,
                day = seed.dayOfMonth,
            )
        }
    }
}
