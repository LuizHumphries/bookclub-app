package com.bookclub.app.feature.streak

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import com.bookclub.app.R
import com.bookclub.app.app.StreakUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.streak.FlameTier
import com.bookclub.app.core.product.streak.ReadingCalendarDay
import com.bookclub.app.ui.theme.BookclubReadingVolumeMarker
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

internal fun streakLocale(language: ProductLanguage): Locale =
    if (language == ProductLanguage.PortugueseBR) Locale.forLanguageTag("pt-BR") else Locale.US

/** Tier label next to the streak count ("Blaze"); the none tier reads "None"/"Nenhuma", like iOS. */
internal fun streakTierName(tier: FlameTier, copy: ProductCopy, language: ProductLanguage): String = when (tier) {
    FlameTier.None -> copy.text("flameTierName", language, variant = 1)
    FlameTier.Ember -> copy.text("flameTierName", language, variant = 2)
    FlameTier.Flame -> copy.text("flameTierName", language, variant = 3)
    FlameTier.Blaze -> copy.text("flameTierName", language, variant = 4)
    FlameTier.Inferno -> copy.text("flameTierName", language, variant = 5)
    FlameTier.Legend -> copy.text("flameTierName", language, variant = 6)
}

internal fun streakCountText(days: Int, copy: ProductCopy, language: ProductLanguage): String = copy.text(
    "streakAccessibility",
    language,
    variant = if (days == 1) 1 else 2,
    parameters = mapOf("days" to days.toString()),
)

/** TalkBack label for the section header: the day count, then the tier ("7 day streak, Blaze"). */
internal fun streakHeaderLabel(days: Int, tier: FlameTier, copy: ProductCopy, language: ProductLanguage): String =
    streakCountText(days, copy, language)

/** Reading days (pages > 0) and total pages for the visible month, from the calendar's days[]. */
internal fun streakMonthTotals(
    days: Map<String, com.bookclub.app.core.product.streak.ReadingCalendarDay>,
    month: LocalDate,
): Pair<Int, Int> {
    val target = YearMonth.from(month)
    val inMonth = days.values.filter {
        runCatching { YearMonth.from(LocalDate.parse(it.date)) }.getOrNull() == target && it.pagesAdvanced > 0
    }
    return inMonth.size to inMonth.sumOf { it.pagesAdvanced }
}

/** Summary line above the month selector, "7 reading days · 126 pages" with singular/plural variants (EN + PT-BR). */
internal fun streakSummaryText(readingDays: Int, pages: Int, copy: ProductCopy, language: ProductLanguage): String {
    val dayText = copy.text(
        "streakMonthSummary", language,
        variant = if (readingDays == 1) 1 else 2,
        parameters = mapOf("readingDays" to readingDays.toString()),
    )
    val pageText = copy.text(
        "streakMonthSummary", language,
        variant = if (pages == 1) 3 else 4,
        parameters = mapOf("pages" to pages.toString()),
    )
    return "$dayText · $pageText"
}

/** The frame tier: the API tier, or the neutral frame whenever the history is unavailable. */
internal fun streakFrameTier(streak: StreakUiState): FlameTier =
    if (streak.hasLoadFailure) FlameTier.None else streak.stats?.flameTier ?: FlameTier.None

/** First column of the grid for a month, given the locale's first weekday. */
internal fun streakLeadingBlanks(month: LocalDate, firstDay: java.time.DayOfWeek): Int =
    ((month.dayOfWeek.value - firstDay.value) + 7) % 7

/** Visible page range for one marker ("1–20 pages"), from the token thresholds and the copy catalog. */
internal fun streakVolumeDetail(marker: BookclubReadingVolumeMarker, copy: ProductCopy, language: ProductLanguage): String =
    copy.text(
        "readingVolumeDetail",
        language,
        variant = marker.ordinal + 1,
        parameters = mapOf("lower" to marker.minPages.toString(), "upper" to (marker.maxPages ?: marker.minPages).toString()),
    )

internal fun streakLegendSpoken(marker: BookclubReadingVolumeMarker, copy: ProductCopy, language: ProductLanguage): String {
    val variant = marker.ordinal + 1
    val range = copy.text(
        "readingVolumeAccessibility",
        language,
        variant = variant,
        parameters = mapOf("lower" to marker.minPages.toString(), "upper" to (marker.maxPages ?: marker.minPages).toString()),
    )
    return "${copy.text("readingVolumeLabel", language, variant = variant)}, $range"
}

internal const val DAYS_IN_WEEK = 7

/** Week rows always laid out in the month grid (the most any month needs). */
internal const val STREAK_GRID_ROWS = 6

/** Day label for TalkBack: date, optional "today", then the exact pages read (catalog copy, singular/plural). */
internal fun streakDayDescription(
    dateLabel: String,
    isToday: Boolean,
    pages: Int,
    copy: ProductCopy,
    language: ProductLanguage,
): String {
    val parts = mutableListOf(dateLabel)
    if (isToday) parts += copy.text("streakToday", language)
    if (pages > 0) {
        parts += copy.text(
            "streakDayPagesAccessibility",
            language,
            variant = if (pages == 1) 1 else 2,
            parameters = mapOf("pages" to pages.toString()),
        )
    }
    return parts.joinToString(", ")
}

/** Drawable for a reading-volume marker: the `-dark` artwork on dark surfaces (converted from assets/illustration/reading-markers). */
@DrawableRes
internal fun streakMarkerDrawable(marker: BookclubReadingVolumeMarker, darkTheme: Boolean): Int = when (marker) {
    BookclubReadingVolumeMarker.Some -> if (darkTheme) R.drawable.ic_reading_book_some_dark else R.drawable.ic_reading_book_some
    BookclubReadingVolumeMarker.Few -> if (darkTheme) R.drawable.ic_reading_book_few_dark else R.drawable.ic_reading_book_few
    BookclubReadingVolumeMarker.Lots -> if (darkTheme) R.drawable.ic_reading_book_lots_dark else R.drawable.ic_reading_book_lots
}

/** Locale-derived month header ("October 2026", "outubro de 2026"). */
internal fun streakMonthTitle(month: LocalDate, locale: Locale): String {
    val pattern = if (locale.language == "pt") "LLLL 'de' yyyy" else "LLLL yyyy"
    return DateTimeFormatter.ofPattern(pattern, locale).format(month).replaceFirstChar { it.titlecase(locale) }
}
