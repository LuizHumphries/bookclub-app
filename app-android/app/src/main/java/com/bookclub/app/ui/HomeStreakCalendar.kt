package com.bookclub.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import com.bookclub.app.app.StreakUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.theme.BookclubFlameTierColor
import com.bookclub.app.ui.theme.BookclubFlameTierStyle
import com.bookclub.app.ui.theme.BookclubFlameTiers
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.WeekFields
import java.util.Locale

private fun streakLocale(language: ProductLanguage): Locale =
    if (language == ProductLanguage.PortugueseBR) Locale.forLanguageTag("pt-BR") else Locale.US

/** Flame plus current streak beside the reading header; hidden at 0. */
@Composable
internal fun HomeStreakFlame(days: Int, copy: ProductCopy, language: ProductLanguage) {
    if (days <= 0) return
    val tint = BookclubThemeValues.colors.secondary
    Row(
        modifier = Modifier
            .testTag("home.streak.flame")
            .clearAndSetSemantics {
                contentDescription = copy.text(
                    "streakAccessibility",
                    language,
                    variant = if (days == 1) 1 else 2,
                    parameters = mapOf("days" to days.toString()),
                )
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(days.toString(), style = BookclubThemeValues.type.labelBold, color = tint)
    }
}

/** First column of the grid for a month, given the locale's first weekday. */
internal fun streakLeadingBlanks(month: LocalDate, firstDay: java.time.DayOfWeek): Int =
    ((month.dayOfWeek.value - firstDay.value) + 7) % 7

@Composable
internal fun HomeStreakCalendar(
    streak: StreakUiState,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    val month = streak.visibleMonth ?: return
    val locale = streakLocale(language)
    val today = streak.today
    val tier = streak.stats?.flameTier ?: com.bookclub.app.core.product.FlameTier.None
    val style = BookclubFlameTiers.style(tier, BookclubThemeValues.isDarkTheme)
    val tierColor = style.color ?: BookclubThemeValues.colors.outlineVariant
    val shape = RoundedCornerShape(16.dp)
    val canGoForward = month.isBefore(today.withDayOfMonth(1))
    val monthTitle = DateTimeFormatter.ofPattern("LLLL yyyy", locale).format(month)
        .replaceFirstChar { it.titlecase(locale) }
    val weekFields = WeekFields.of(locale)
    val firstDay = weekFields.firstDayOfWeek

    Column(
        modifier = Modifier
            .testTag("home.streak.calendar")
            .fillMaxWidth()
            .drawBehind { drawTierBorder(style, tierColor, 16.dp.toPx()) }
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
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
                style = BookclubThemeValues.type.headlineSmall,
                color = BookclubThemeValues.colors.onSurface,
                textAlign = TextAlign.Center,
            )
            MonthButton(
                forward = true,
                enabled = canGoForward,
                label = copy.text("streakCalendarNextMonth", language),
                tag = "home.streak.next-month",
            ) { actions.showStreakMonth(1) }
        }
        Row(Modifier.fillMaxWidth()) {
            for (i in 0 until 7) {
                val d = firstDay.plus(i.toLong())
                Text(
                    d.getDisplayName(java.time.format.TextStyle.NARROW, locale),
                    modifier = Modifier.weight(1f).clearAndSetSemantics { },
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        val blanks = streakLeadingBlanks(month, firstDay)
        val length = YearMonth.from(month).lengthOfMonth()
        val rows = (blanks + length + 6) / 7
        for (row in 0 until rows) {
            Row(Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val day = row * 7 + col - blanks + 1
                    Box(Modifier.weight(1f).aspectRatio(1f).heightIn(min = 40.dp), contentAlignment = Alignment.Center) {
                        if (day in 1..length) {
                            val date = month.withDayOfMonth(day)
                            StreakDayCell(date, today, streak, copy, language, locale, tierColor)
                        }
                    }
                }
            }
        }
    }
}

/** Mirrors iOS `streakDayAccessibility`: date, optional "today", then the read count. */
internal fun streakDayDescription(dateLabel: String, books: Int, language: ProductLanguage): String {
    val pt = language == ProductLanguage.PortugueseBR
    return when {
        books <= 0 -> dateLabel
        books == 1 -> "$dateLabel, " + if (pt) "leu 1 livro" else "read 1 book"
        else -> "$dateLabel, " + if (pt) "leu $books livros" else "read $books books"
    }
}

private fun DrawScope.drawTierBorder(style: BookclubFlameTierStyle, color: Color, radius: Float) {
    val width = style.borderWidth.toPx()
    val inset = width / 2f
    val size = Size(this.size.width - width, this.size.height - width)
    val corner = CornerRadius(radius)
    if (style.glowOpacity > 0f) {
        drawRoundRect(color.copy(alpha = style.glowOpacity), Offset.Zero, this.size, corner, style = Stroke(width * 3f))
    }
    val effect = if (style.dashed) PathEffect.dashPathEffect(floatArrayOf(width * 4f, width * 3f)) else null
    drawRoundRect(color, Offset(inset, inset), size, corner, style = Stroke(width, pathEffect = effect))
    if (style.innerRing) {
        val gap = width * 2.5f
        drawRoundRect(
            color.copy(alpha = BookclubFlameTierColor.innerRingOpacity),
            Offset(inset + gap, inset + gap),
            Size(size.width - gap * 2, size.height - gap * 2),
            CornerRadius((radius - gap).coerceAtLeast(2f)),
            style = Stroke(1.dp.toPx()),
        )
    }
}

@Composable
private fun MonthButton(forward: Boolean, enabled: Boolean, label: String, tag: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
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
            tint = BookclubThemeValues.colors.onSurface.copy(alpha = if (enabled) 1f else 0.38f),
        )
    }
}

@Composable
private fun StreakDayCell(
    date: LocalDate,
    today: LocalDate,
    streak: StreakUiState,
    copy: ProductCopy,
    language: ProductLanguage,
    locale: Locale,
    tierColor: androidx.compose.ui.graphics.Color,
) {
    val isFuture = date.isAfter(today)
    val isToday = date == today
    val entry = if (isFuture) null else streak.days[date.toString()]
    val count = entry?.bookCount ?: 0
    val dateLabel = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(date) +
        if (isToday) ", " + copy.text("streakToday", language) else ""
    val description = streakDayDescription(dateLabel, count, language)
    val textColor = BookclubThemeValues.colors.onSurface.copy(alpha = if (isFuture) 0.38f else 1f)
    Box(
        modifier = Modifier
            .size(40.dp)
            .testTag("home.streak.day.$date")
            .then(if (isToday) Modifier.border(BorderStroke(2.dp, tierColor), RoundedCornerShape(10.dp)) else Modifier)
            .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        val firstBook = entry?.books?.firstOrNull()
        if (firstBook != null) {
            BookclubCover(
                title = firstBook.title,
                imageReference = firstBook.normalizedCoverUrl,
                width = 26.dp,
                showsChrome = true,
            )
            if (count > 1) {
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .background(BookclubThemeValues.colors.primary, RoundedCornerShape(8.dp))
                        .padding(horizontal = 4.dp),
                ) {
                    Text(
                        count.toString(),
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onPrimary,
                        maxLines = 1,
                    )
                }
            }
        } else {
            Text(
                date.dayOfMonth.toString(),
                style = BookclubThemeValues.type.labelSmall,
                color = textColor,
            )
        }
    }
}
