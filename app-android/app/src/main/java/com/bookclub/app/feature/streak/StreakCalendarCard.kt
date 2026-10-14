package com.bookclub.app.feature.streak

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.StreakUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.RecompositionProbe
import com.bookclub.app.ui.components.ScaleToFitText
import com.bookclub.app.ui.theme.BookclubFlameTierColor
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubStreakFrame
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.WeekFields

@Composable
internal fun StreakCalendarCard(
    streak: StreakUiState,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    onSelectDay: ((LocalDate) -> Unit)? = null,
) {
    RecompositionProbe("StreakCalendarCard")
    if (!streak.showsCalendar) return
    val month = streak.visibleMonth ?: return
    val locale = streakLocale(language)
    val today = streak.today
    val failed = streak.hasLoadFailure
    val colors = BookclubThemeValues.colors
    val canGoForward = month.isBefore(today.withDayOfMonth(1))
    val monthTitle = streakMonthTitle(month, locale)
    val firstDay = WeekFields.of(locale).firstDayOfWeek
    
    // One fixed-size frame for every tier: the stroke is drawn inside the same box, and the accents
    // are overlays, so moving between tiers never shifts the layout.
    StreakFrame(
        tier = streakFrameTier(streak),
        modifier = Modifier
            .testTag("home.streak.calendar")
            .fillMaxWidth()
            .semantics { contentDescription = copy.text("streakCalendarTitle", language) },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(BookclubSpace.s2),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            // The month's reading days and pages sit above the month selector as two big numerals.
            // While the month loads each numeral becomes a spinner of the same size (a pending month
            // never reads as zero); a month with no reading shows one friendly line in the same slot,
            // so the block never changes height. Only when history is unavailable is it invisible.
            val summaryLoading = !failed && streak.isLoadingCalendar
            val (readingDays, pages) = if (failed || summaryLoading) 0 to 0 else streakMonthTotals(streak.days, month)
            StreakMonthSummaryBlock(
                streakDays = if (failed) 0 else streak.stats?.currentStreak ?: 0,
                tier = streakFrameTier(streak),
                readingDays = readingDays,
                pages = pages,
                isLoading = summaryLoading,
                isHidden = failed,
                copy = copy,
                language = language,
            )
            // Same treatment as iOS: with the summary invisible (history unavailable) the divider keeps its space but hides.
            StreakDivider(
                Modifier
                    .then(if (failed) Modifier.alpha(0f).clearAndSetSemantics { } else Modifier)
                    .testTag("home.streak.summary.divider"),
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                MonthButton(
                    forward = false,
                    enabled = true,
                    label = copy.text("streakCalendarPreviousMonth", language),
                    tag = "home.streak.previous-month",
                ) { actions.showStreakMonth(-1) }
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
                    label = copy.text("streakCalendarNextMonth", language),
                    tag = "home.streak.next-month",
                ) { actions.showStreakMonth(1) }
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
            val blanks = streakLeadingBlanks(month, firstDay)
            val length = YearMonth.from(month).lengthOfMonth()
            // Always six week rows: months span four to six, and a varying row count would resize the
            // card (and everything below it) on every month change.
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                for (row in 0 until STREAK_GRID_ROWS) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                        for (col in 0 until DAYS_IN_WEEK) {
                            val day = row * DAYS_IN_WEEK + col - blanks + 1
                            Box(Modifier.weight(1f).heightIn(min = BookclubSpace.minimumTouchTarget), contentAlignment = Alignment.Center) {
                                if (day in 1..length) {
                                    StreakDayCell(month.withDayOfMonth(day), today, streak, copy, language, locale, onSelectDay)
                                }
                            }
                        }
                    }
                }
            }
            if (failed) {
                StreakDivider()
                StreakHistoryUnavailable(copy, language, actions)
            }
        }
    }
}

@Composable
private fun MonthButton(forward: Boolean, enabled: Boolean, label: String, tag: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(BookclubSpace.minimumTouchTarget)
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
private fun StreakHistoryUnavailable(copy: ProductCopy, language: ProductLanguage, actions: BookclubActions) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
    ) {
        Text(
            copy.text("streakHistoryUnavailableTitle", language),
            modifier = Modifier.testTag("home.streak.unavailable"),
            style = BookclubThemeValues.type.labelBold,
            color = BookclubThemeValues.colors.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            copy.text("streakHistoryUnavailableBody", language),
            style = BookclubThemeValues.type.labelSmall,
            color = BookclubThemeValues.colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Box(
            Modifier
                .defaultMinSize(BookclubSpace.minimumTouchTarget, BookclubSpace.minimumTouchTarget)
                .testTag("home.streak.retry")
                .semantics { role = Role.Button }
                .clickable { actions.retryStreak() },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                copy.text("streakCalendarRetry", language),
                style = BookclubThemeValues.type.labelBold,
                color = BookclubThemeValues.colors.primary,
            )
        }
    }
}
