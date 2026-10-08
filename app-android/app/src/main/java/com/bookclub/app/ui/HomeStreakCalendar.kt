package com.bookclub.app.ui

import android.graphics.BlurMaskFilter
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.offset
import com.bookclub.app.app.StreakUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.FlameTier
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubFlameTierColor
import com.bookclub.app.ui.theme.BookclubFlameTierStyle
import com.bookclub.app.ui.theme.BookclubFlameTiers
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.WeekFields
import java.util.Locale

private fun streakLocale(language: ProductLanguage): Locale =
    if (language == ProductLanguage.PortugueseBR) Locale.forLanguageTag("pt-BR") else Locale.US

/**
 * Single-line text that shrinks toward `minScale` of its size before it would overflow, like
 * SwiftUI's minimumScaleFactor (`components.streakCalendar.calendarCell.labelMinScale`).
 */
@Composable
internal fun ScaleToFitText(
    text: String,
    style: TextStyle,
    color: Color,
    minScale: Float,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
) {
    var scale by remember(text, style) { mutableFloatStateOf(1f) }
    Text(
        text,
        modifier = modifier,
        style = style.copy(fontSize = style.fontSize * scale),
        color = color,
        maxLines = 1,
        softWrap = false,
        textAlign = textAlign,
        onTextLayout = { layout ->
            if (layout.didOverflowWidth && scale > minScale) {
                scale = (scale * SHRINK_STEP).coerceAtLeast(minScale)
            }
        },
    )
}

private const val SHRINK_STEP = 0.9f

/** Flame plus current streak beside the reading header; hidden at 0. */
@Composable
internal fun HomeStreakFlame(days: Int, copy: ProductCopy, language: ProductLanguage, tier: FlameTier = FlameTier.None) {
    if (days <= 0) return
    // Mirrors iOS StreakFlameBadge: the tier colour, ember while the tier is still none.
    val style = BookclubFlameTiers.style(
        if (tier == FlameTier.None) FlameTier.Ember else tier,
        BookclubThemeValues.isDarkTheme,
    )
    val tint = style.color ?: BookclubThemeValues.colors.secondary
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
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
    ) {
        Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = tint, modifier = Modifier.size(BookclubIconSize.medium))
        Text(days.toString(), style = BookclubThemeValues.type.labelBold, color = BookclubThemeValues.colors.onSurface)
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
    if (!streak.showsCalendar) return
    val month = streak.visibleMonth ?: return
    val locale = streakLocale(language)
    val today = streak.today
    val tier = streak.stats?.flameTier ?: FlameTier.None
    val style = BookclubFlameTiers.style(tier, BookclubThemeValues.isDarkTheme)
    val tierColor = style.color ?: BookclubThemeValues.colors.outlineVariant
    val shape = RoundedCornerShape(BookclubRadius.card)
    val canGoForward = month.isBefore(today.withDayOfMonth(1))
    val monthTitle = streakMonthTitle(month, locale)
    val firstDay = WeekFields.of(locale).firstDayOfWeek

    Column(
        modifier = Modifier
            .testTag("home.streak.calendar")
            .fillMaxWidth()
            // The glow sits outside the card (like the iOS shadow), so it is drawn before the clip.
            .drawBehind { drawTierGlow(style, tierColor, BookclubRadius.card.toPx()) }
            .clip(shape)
            .background(BookclubThemeValues.colors.surfaceContainerLowest, shape)
            .drawBehind { drawTierBorder(style, tierColor, BookclubRadius.card.toPx()) }
            .semantics { contentDescription = copy.text("streakCalendarTitle", language) }
            .padding(BookclubSpace.s2),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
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
        Row(Modifier.fillMaxWidth().clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
            for (i in 0 until DAYS_IN_WEEK) {
                ScaleToFitText(
                    firstDay.plus(i.toLong()).getDisplayName(java.time.format.TextStyle.NARROW, locale),
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                    minScale = BookclubFlameTierColor.calendarLabelMinScale,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                )
            }
        }
        val blanks = streakLeadingBlanks(month, firstDay)
        val length = YearMonth.from(month).lengthOfMonth()
        val rows = (blanks + length + DAYS_IN_WEEK - 1) / DAYS_IN_WEEK
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
            for (row in 0 until rows) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                    for (col in 0 until DAYS_IN_WEEK) {
                        val day = row * DAYS_IN_WEEK + col - blanks + 1
                        Box(Modifier.weight(1f).height(BookclubSpace.minimumTouchTarget), contentAlignment = Alignment.Center) {
                            if (day in 1..length) {
                                StreakDayCell(month.withDayOfMonth(day), today, streak, copy, language, locale)
                            }
                        }
                    }
                }
            }
        }
        if (streak.monthFailed) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
                Text(
                    copy.text("streakCalendarUnavailable", language),
                    modifier = Modifier.weight(1f).testTag("home.streak.unavailable"),
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                Box(
                    Modifier
                        .defaultMinSize(BookclubSpace.minimumTouchTarget, BookclubSpace.minimumTouchTarget)
                        .testTag("home.streak.retry")
                        .semantics { role = Role.Button }
                        .clickable { actions.showStreakMonth(0) },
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
    }
}

private const val DAYS_IN_WEEK = 7

/** Mirrors iOS `streakDayAccessibility`: date, optional "today", then the read count (catalog copy). */
internal fun streakDayDescription(
    dateLabel: String,
    isToday: Boolean,
    books: Int,
    copy: ProductCopy,
    language: ProductLanguage,
): String {
    val parts = mutableListOf(dateLabel)
    if (isToday) parts += copy.text("streakToday", language)
    if (books > 0) {
        parts += copy.text(
            "parts",
            language,
            variant = if (books == 1) 1 else 2,
            parameters = mapOf("books" to books.toString()),
        )
    }
    return parts.joinToString(", ")
}

/**
 * Static tier border from `components.streakCalendar.tier` + `borderGeometry`: weight and colour,
 * dashes for ember, a soft glow from blaze, and a second inner ring for inferno and legend.
 */
private fun DrawScope.drawTierGlow(style: BookclubFlameTierStyle, color: Color, radius: Float) {
    val width = style.borderWidth.toPx()
    val inset = width / 2f
    val size = Size(this.size.width - width, this.size.height - width)
    if (style.glowOpacity > 0f) {
        drawIntoCanvas { canvas ->
            val paint = androidx.compose.ui.graphics.Paint().asFrameworkPaint().apply {
                isAntiAlias = true
                this.style = android.graphics.Paint.Style.STROKE
                strokeWidth = width
                this.color = color.copy(alpha = style.glowOpacity).toArgb()
                maskFilter = BlurMaskFilter(BookclubFlameTierColor.glowRadiusDp.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
            }
            canvas.nativeCanvas.drawRoundRect(inset, inset, inset + size.width, inset + size.height, radius, radius, paint)
        }
    }
}

private fun DrawScope.drawTierBorder(style: BookclubFlameTierStyle, color: Color, radius: Float) {
    val width = style.borderWidth.toPx()
    val inset = width / 2f
    val size = Size(this.size.width - width, this.size.height - width)
    val corner = CornerRadius(radius)
    val effect = if (style.dashed) {
        PathEffect.dashPathEffect(
            floatArrayOf(BookclubFlameTierColor.dashedPatternOnDp.dp.toPx(), BookclubFlameTierColor.dashedPatternOffDp.dp.toPx()),
        )
    } else null
    drawRoundRect(color, Offset(inset, inset), size, corner, style = Stroke(width, pathEffect = effect))
    if (style.innerRing) {
        val gap = BookclubFlameTierColor.innerRingInsetDp.dp.toPx() + width
        val ringWidth = BookclubFlameTierColor.innerRingWidthDp.dp.toPx()
        val ringInset = gap + ringWidth / 2f
        drawRoundRect(
            color.copy(alpha = BookclubFlameTierColor.innerRingOpacity),
            Offset(ringInset, ringInset),
            Size(this.size.width - ringInset * 2, this.size.height - ringInset * 2),
            CornerRadius((radius - BookclubFlameTierColor.innerRingInsetDp.dp.toPx()).coerceAtLeast(0f)),
            style = Stroke(ringWidth),
        )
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
private fun StreakDayCell(
    date: LocalDate,
    today: LocalDate,
    streak: StreakUiState,
    copy: ProductCopy,
    language: ProductLanguage,
    locale: Locale,
) {
    val isFuture = date.isAfter(today)
    val isToday = date == today
    val entry = if (isFuture) null else streak.days[date.toString()]
    val count = entry?.bookCount ?: 0
    val dateLabel = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(date)
    val description = streakDayDescription(dateLabel, isToday, count, copy, language)
    val cellShape = RoundedCornerShape(BookclubRadius.small)
    Box(Modifier.fillMaxWidth().height(BookclubSpace.minimumTouchTarget)) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home.streak.day.$date")
            .then(
                if (isToday) Modifier.border(BookclubRadius.ghostBorder, BookclubThemeValues.colors.primary, cellShape)
                else Modifier,
            )
            .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        if (count > 0 && entry != null) {
            StreakDayMark(entry.books, count)
        } else {
            ScaleToFitText(
                date.dayOfMonth.toString(),
                style = BookclubThemeValues.type.labelSmall,
                color = if (isFuture) {
                    BookclubThemeValues.colors.onSurfaceVariant.copy(alpha = BookclubLayout.disabledAlpha)
                } else {
                    BookclubThemeValues.colors.onSurface
                },
                minScale = BookclubFlameTierColor.calendarLabelMinScale,
            )
        }
    }
    if (count > 0) {
        // Marker sibling (the cell clears its own semantics) so flows, like iOS, can tell read
        // days from blank ones by `home.streak.day-mark.YYYY-MM-DD`; it spans the cell so the
        // accessibility tree keeps it.
        Box(
            Modifier
                .fillMaxSize()
                .testTag("home.streak.day-mark.$date")
                // Test-only marker: the cell already announces the day, so TalkBack skips this node.
                .clearAndSetSemantics { },
        )
    }
    }
}

/** One cover for one book; a second, dimmer cover behind it and a count badge for several. */
@Composable
private fun StreakDayMark(books: List<com.bookclub.app.core.product.ReadingCalendarBook>, count: Int) {
    Box(Modifier.fillMaxHeight().padding(BookclubSpace.micro), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxHeight().aspectRatio(BookclubCoverMetric.widthToHeightRatio)) {
            if (count > 1) {
                books.getOrNull(1)?.let { second ->
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .aspectRatio(BookclubCoverMetric.widthToHeightRatio)
                            .offset(BookclubSpace.micro, -BookclubSpace.micro)
                            .alpha(BookclubFlameTierColor.stackedCoverOpacity),
                    ) { StreakCoverThumbnail(second) }
                }
            }
            StreakCoverThumbnail(books.firstOrNull())
        }
        if (count > 1) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .background(BookclubThemeValues.colors.primary, RoundedCornerShape(BookclubRadius.pill))
                    .padding(horizontal = BookclubSpace.micro),
            ) {
                Text(
                    count.toString(),
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onPrimary,
                    maxLines = 1,
                )
            }
        }
    }
}

/** iOS `thumbnail(nil)`: a missing book or cover shows the filled book glyph on primaryFixed. */
internal fun streakThumbnailUsesFallback(book: com.bookclub.app.core.product.ReadingCalendarBook?): Boolean =
    book?.normalizedCoverUrl == null

@Composable
private fun StreakCoverThumbnail(book: com.bookclub.app.core.product.ReadingCalendarBook?) {
    Box(
        Modifier
            .fillMaxHeight()
            .aspectRatio(BookclubCoverMetric.widthToHeightRatio)
            .clip(RoundedCornerShape(BookclubRadius.cover))
            .background(BookclubThemeValues.colors.primaryFixed),
        contentAlignment = Alignment.Center,
    ) {
        if (book == null || streakThumbnailUsesFallback(book)) {
            Icon(
                Icons.Filled.Book,
                contentDescription = null,
                tint = BookclubThemeValues.colors.primary,
                modifier = Modifier.size(BookclubIconSize.extraSmall),
            )
        } else {
            BookclubCover(
                title = book.title,
                imageReference = book.normalizedCoverUrl,
                fillsWidth = true,
                showsChrome = false,
            )
        }
    }
}

/**
 * Vector medallion for streak badges (no raster art), from `components.streakCalendar.badgeMedallion`:
 * a tier-coloured ring, a flame that grows with the milestone, and the day count.
 */
@Composable
internal fun StreakMedallionArt(days: Int, size: Dp, alpha: Float) {
    val c = BookclubFlameTierColor
    val tint = BookclubFlameTiers.style(BookclubFlameTiers.tierForMilestone(days), BookclubThemeValues.isDarkTheme).color
        ?: BookclubThemeValues.colors.primary
    val ringWidth = maxOf(size * c.medallionBorderWidthRatio, c.medallionMinBorderWidthDp.dp)
    val numberSize = with(LocalDensity.current) { (size * c.medallionNumberSizeRatio).toSp() }
    Box(
        Modifier
            .size(size)
            .border(ringWidth, tint.copy(alpha = alpha), androidx.compose.foundation.shape.CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(size * c.medallionSpacingRatio)) {
            Icon(
                Icons.Outlined.LocalFireDepartment,
                contentDescription = null,
                tint = tint.copy(alpha = alpha),
                modifier = Modifier.size(size * c.medallionFlameSizeRatio),
            )
            ScaleToFitText(
                days.toString(),
                style = BookclubThemeValues.type.labelBold.copy(fontSize = numberSize, fontWeight = FontWeight.Bold),
                color = BookclubThemeValues.colors.onSurface.copy(alpha = alpha),
                minScale = c.medallionNumberMinScale,
            )
        }
    }
}

/** Locale-derived month header ("October 2026", "outubro de 2026"). */
internal fun streakMonthTitle(month: LocalDate, locale: Locale): String {
    val pattern = if (locale.language == "pt") "LLLL 'de' yyyy" else "LLLL yyyy"
    return DateTimeFormatter.ofPattern(pattern, locale).format(month).replaceFirstChar { it.titlecase(locale) }
}
