package com.bookclub.app.feature.streak

import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.streak.ActivityDayReason
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.PartialDate
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.bookclub.app.core.product.userbook.ReadingStatus

/**
 * The reader's "today" at submission: the current instant read in the profile time zone
 * (`reading-stats.timeZone`), never earlier than the profile today seen at open. Falls back to
 * the device zone when the profile zone is missing or unknown.
 */
internal fun streakTodayAtSubmit(openToday: LocalDate, profileZone: ZoneId?, now: Instant): LocalDate =
    maxOf(openToday, now.atZone(profileZone ?: ZoneId.systemDefault()).toLocalDate())

internal fun streakProfileZone(id: String?): ZoneId? = id?.let { runCatching { ZoneId.of(it) }.getOrNull() }

/** The day sent as `readAt`: absent for today, a day-precision local date for the past. */
internal fun streakDayReadAt(day: LocalDate, today: LocalDate): PartialDate? =
    if (day == today) null else PartialDate.of(day.year, day.monthValue, day.dayOfMonth)

/** Only records the reader is actively reading can take a page (iOS parity). */
internal fun streakDayLogBooks(entries: List<LibraryEntry>): List<LibraryEntry> =
    entries.filter { it.status == com.bookclub.app.core.product.userbook.ReadingStatus.Reading }

internal fun streakDayResultText(reason: ActivityDayReason?, copy: ProductCopy, language: ProductLanguage): String {
    val variant = when (reason) {
        ActivityDayReason.Counted -> 1
        ActivityDayReason.NotAdjacent -> 2
        ActivityDayReason.OutsideWindow -> 3
        ActivityDayReason.NoAdvancement -> 4
        ActivityDayReason.PartialDate -> 5
        ActivityDayReason.Unknown, null -> 6
    }
    return copy.text("streakDayLogResult", language, variant = variant)
}

internal fun streakDayErrorText(
    validation: StreakDayLogValidation,
    current: Int,
    copy: ProductCopy,
    language: ProductLanguage,
): String? = when (validation) {
    is StreakDayLogValidation.NotHigher ->
        copy.text("streakDayLogErrorNotHigher", language, parameters = mapOf("current" to validation.current.toString()))
    is StreakDayLogValidation.TooHigh ->
        copy.text("streakDayLogErrorTooHigh", language, parameters = mapOf("total" to validation.total.toString()))
    StreakDayLogValidation.Invalid ->
        copy.text("streakDayLogErrorNotHigher", language, parameters = mapOf("current" to current.toString()))
    else -> null
}

internal fun streakDayLabel(day: LocalDate, language: ProductLanguage): String {
    val locale = if (language == ProductLanguage.PortugueseBR) Locale.forLanguageTag("pt-BR") else Locale.US
    val pattern = if (language == ProductLanguage.PortugueseBR) "d 'de' MMMM" else "MMMM d"
    return DateTimeFormatter.ofPattern(pattern, locale).format(day)
}
