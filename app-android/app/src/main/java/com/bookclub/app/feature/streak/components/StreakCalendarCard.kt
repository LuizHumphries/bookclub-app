package com.bookclub.app.feature.streak.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

import com.bookclub.app.feature.streak.store.StreakStore
import com.bookclub.app.feature.streak.models.*
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.streak.*
import com.bookclub.app.ui.components.ScaleToFitText
import com.bookclub.app.ui.theme.BookclubFlameTierColor
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubReadingVolumeMarker
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubStreakFrame
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.WeekFields

@Composable
internal fun StreakCalendarCard(
    store: StreakStore,
    copy: BookclubCopy,
    language: ProductLanguage,
    onSelectDay: ((CalendarDay) -> Unit)? = null,
) {
    val month = store.visibleMonth
    val locale = streakLocale(language)
    val today = store.today
    val failed = store.hasLoadFailure
    val colors = BookclubThemeValues.colors
    val canGoForward = store.canShowNextMonth
    val monthTitle = month.title(locale)
    val firstDay = java.time.DayOfWeek.SUNDAY
    val textMeasurer = rememberTextMeasurer()
    val labelPixels = textMeasurer.measure(
        text = month.dayCount().toString(),
        style = BookclubThemeValues.type.labelSmall,
        maxLines = 1,
        softWrap = false,
    ).size.height
    // Native font metrics can make a real label + marker taller than the source minimum.
    // Reserve that measured stack for every slot, including blank and loading cells.
    val cellMinimum = with(LocalDensity.current) {
        maxOf(
            BookclubSpace.tapTarget.roundToPx(),
            labelPixels + BookclubReadingVolumeMarker.SIZE_DP.dp.roundToPx(),
        ).toDp()
    }
    
    // One fixed-size frame for every tier: the stroke is drawn inside the same box, and the accents
    // are overlays, so moving between tiers never shifts the layout.
    StreakFrame(
        tier = store.displayedTier,
        modifier = Modifier
            .testTag("home.streak.calendar")
            .fillMaxWidth()
            .semantics { contentDescription = copy.text("streakCalendarTitle") },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(BookclubSpace.s2),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            // The month's reading days and pages sit above the month selector as two big numerals.
            // While the month loads each numeral becomes a spinner of the same size (a pending month
            // never reads as zero); a month with no reading shows one friendly line in the same slot,
            // so the block never changes height. Only when history is unavailable is it invisible.
            val summaryLoading = !failed && !store.isVisibleMonthLoaded
            val (readingDays, pages) = if (failed || summaryLoading) 0 to 0L else store.monthSummary
            StreakMonthSummaryBlock(
                streakDays = store.currentStreak,
                tier = store.flameTier,
                readingDays = readingDays,
                pages = pages,
                isLoading = summaryLoading,
                isHidden = failed,
                copy = copy,
            )
            // Same treatment as iOS: with the summary invisible (history unavailable) the divider keeps its space but hides.
            StreakDivider(
                Modifier
                    .then(if (failed) Modifier.alpha(0f).clearAndSetSemantics { } else Modifier)
                    .testTag(if (failed) "home.streak.summary.divider.placeholder" else "home.streak.summary.divider"),
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                MonthButton(
                    forward = false,
                    enabled = true,
                    label = copy.text("streakCalendarPreviousMonth"),
                    tag = "home.streak.previous-month",
                ) { store.showPreviousMonth() }
                Text(
                    monthTitle,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                        .testTag("home.streak.month"),
                    style = BookclubThemeValues.type.labelBold,
                    color = colors.onSurface,
                    textAlign = TextAlign.Center,
                )
                MonthButton(
                    forward = true,
                    enabled = canGoForward,
                    label = copy.text("streakCalendarNextMonth"),
                    tag = "home.streak.next-month",
                ) { store.showNextMonth() }
            }
            Row(Modifier.fillMaxWidth().clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                for (i in 0 until DAYS_IN_WEEK) {
                    ScaleToFitText(
                        firstDay.plus(i.toLong()).getDisplayName(java.time.format.TextStyle.NARROW, locale),
                        style = BookclubThemeValues.type.labelSmall,
                        color = colors.onSurfaceVariant,
                        minScale = BookclubFlameTierColor.calendarLabelMinScale,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
            val blanks = month.leadingBlanks(firstWeekday = 1)
            val length = month.dayCount()
            // Always six week rows: months span four to six, and a varying row count would resize the
            // card (and everything below it) on every month change.
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                for (row in 0 until STREAK_GRID_ROWS) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                        for (col in 0 until DAYS_IN_WEEK) {
                            val day = row * DAYS_IN_WEEK + col - blanks + 1
                            Box(Modifier.weight(1f).heightIn(min = cellMinimum), contentAlignment = Alignment.Center) {
                                if (day in 1..length) {
                                    StreakDayCell(CalendarDay(month.year, month.month, day), if (failed) null else store.day(CalendarDay(month.year, month.month, day)), CalendarDay(month.year, month.month, day) == today, CalendarDay(month.year, month.month, day) > today, copy, locale, onSelectDay)
                                }
                            }
                        }
                    }
                }
            }
            if (failed) {
                StreakDivider()
                StreakHistoryUnavailable(copy, store::retry)
            }
        }
    }
}

@Composable
private fun MonthButton(forward: Boolean, enabled: Boolean, label: String, tag: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(BookclubSpace.tapTarget)
            .testTag(tag)
            .semantics {
                contentDescription = label
                role = Role.Button
                if (!enabled) disabled()
            }
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (forward) Icons.AutoMirrored.Outlined.KeyboardArrowRight else Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
            contentDescription = null,
            tint = BookclubThemeValues.colors.onSurface,
            modifier = Modifier.alpha(if (enabled) BookclubLayout.fullAlpha else BookclubLayout.disabledAlpha),
        )
    }
}

@Composable
private fun StreakDivider(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(BookclubRadius.ghostBorder)
            .background(BookclubThemeValues.colors.outlineVariant),
    )
}

@Composable
private fun StreakHistoryUnavailable(copy: BookclubCopy, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
    ) {
        Text(
            copy.text("streakHistoryUnavailableTitle"),
            modifier = Modifier.testTag("home.streak.unavailable"),
            style = BookclubThemeValues.type.labelBold,
            color = BookclubThemeValues.colors.onSurface,
            textAlign = TextAlign.Start,
        )
        Text(
            copy.text("streakHistoryUnavailableBody"),
            style = BookclubThemeValues.type.labelSmall,
            color = BookclubThemeValues.colors.onSurfaceVariant,
            textAlign = TextAlign.Start,
        )
        Box(
            Modifier
                .heightIn(min = BookclubSpace.tapTarget)
                .testTag("home.streak.retry")
                .semantics { role = Role.Button }
                .clickable { onRetry() },
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                copy.text("streakCalendarRetry"),
                style = BookclubThemeValues.type.labelBold,
                color = BookclubThemeValues.colors.primary,
            )
        }
    }
}
