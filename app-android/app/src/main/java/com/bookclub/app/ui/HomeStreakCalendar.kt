package com.bookclub.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bookclub.app.app.StreakUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.FlameTier
import com.bookclub.app.R
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.theme.BookclubReadingVolumeMarker
import com.bookclub.app.ui.theme.BookclubStreakAccent
import com.bookclub.app.ui.theme.BookclubStreakFrame
import com.bookclub.app.ui.theme.BookclubFlameTierColor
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
    days: Map<String, com.bookclub.app.core.product.ReadingCalendarDay>,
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

/** The month's reading days and pages as two big numerals on a soft reading-progress wash. */
@Composable
internal fun StreakMonthSummaryBlock(
    readingDays: Int,
    pages: Int,
    isLoading: Boolean,
    isHidden: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
) {
    val colors = BookclubThemeValues.colors
    val isEmpty = !isLoading && !isHidden && readingDays == 0
    val dayLabel = copy.text("streakMonthStatLabels", language, variant = if (!isLoading && readingDays == 1) 1 else 2)
    val pageLabel = copy.text("streakMonthStatLabels", language, variant = if (!isLoading && pages == 1) 3 else 4)
    val spoken = if (isLoading) "$dayLabel, $pageLabel" else streakSummaryText(readingDays, pages, copy, language)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(if (isHidden) Modifier.alpha(0f).clearAndSetSemantics { } else Modifier)
            .background(colors.tertiaryTint10, RoundedCornerShape(BookclubRadius.reactionMessage)),
        contentAlignment = Alignment.Center,
    ) {
        if (isEmpty) {
            Text(
                copy.text("streakMonthEmpty", language),
                modifier = Modifier.padding(horizontal = BookclubSpace.stackSm).testTag("home.streak.summary"),
                style = BookclubThemeValues.type.labelSmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clearAndSetSemantics { contentDescription = spoken }
                    .testTag(if (isLoading) "home.streak.summary.loading" else if (isHidden) "home.streak.summary.placeholder" else "home.streak.summary"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StreakSummaryStat(readingDays, dayLabel, isLoading, Modifier.weight(1f))
                Box(Modifier.size(width = 1.dp, height = 28.dp).background(colors.tertiary.copy(alpha = 0.24f)))
                StreakSummaryStat(pages, pageLabel, isLoading, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StreakSummaryStat(value: Int, label: String, isLoading: Boolean, modifier: Modifier) {
    val colors = BookclubThemeValues.colors
    Column(
        modifier = modifier.padding(vertical = BookclubSpace.micro),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.Primitive.tightGap),
    ) {
        val numeral = BookclubThemeValues.type.headlineMedium
        Box(contentAlignment = Alignment.Center) {
            Text(
                value.toString(),
                modifier = Modifier.alpha(if (isLoading) 0f else 1f),
                style = numeral,
                color = colors.tertiary,
                maxLines = 1,
            )
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = colors.tertiary,
                )
            }
        }
        Text(label, style = BookclubThemeValues.type.labelSmall, color = colors.onSurfaceVariant)
    }
}

/** The frame tier: the API tier, or the neutral frame whenever the history is unavailable. */
internal fun streakFrameTier(streak: StreakUiState): FlameTier =
    if (streak.hasLoadFailure) FlameTier.None else streak.stats?.flameTier ?: FlameTier.None

/** Home's own streak section: the flame header, then the calendar in its tier frame. */
@Composable
internal fun HomeStreakSection(
    streak: StreakUiState,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    entries: List<com.bookclub.app.core.product.LibraryEntry> = emptyList(),
) {
    if (!streak.showsCalendar) return
    var infoOpen by remember { mutableStateOf(false) }
    // The day the reader tapped; the drawer logs reading for it (never a future day).
    var dayLog by remember { mutableStateOf<LocalDate?>(null) }
    Column(
        modifier = Modifier.fillMaxWidth().testTag("home.streak.section"),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
        ) {
            Text(
                copy.text("streakCalendarTitle", language),
                modifier = Modifier.weight(1f).semantics { heading() }.testTag("home.streak.title"),
                style = BookclubThemeValues.type.headlineLarge,
                color = BookclubThemeValues.colors.onSurface,
            )
            // The reading-volume key lives behind this button instead of under the grid.
            IconButton(
                onClick = { infoOpen = true },
                modifier = Modifier.size(BookclubSpace.minimumTouchTarget).testTag("home.streak.info"),
            ) {
                Icon(
                    Icons.Outlined.Info,
                    contentDescription = copy.text("streakInfoLabel", language),
                    tint = BookclubThemeValues.colors.onSurfaceVariant,
                    modifier = Modifier.size(BookclubIconSize.medium),
                )
            }
        }
        HomeStreakHeader(streak, copy, language)
        HomeStreakCalendar(streak, copy, language, actions, onSelectDay = { dayLog = it })
    }
    dayLog?.let { day ->
        StreakDayLogSheet(
            day, streak.today, entries, copy, language, actions,
            profileZone = streakProfileZone(streak.stats?.timeZone),
        ) { dayLog = null }
    }
    if (infoOpen) {
        StreakInfoSheet(copy, language) { infoOpen = false }
    }
}

/** What the Some / More / Lots day markers mean: the marker art, its label and its page range. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StreakInfoSheet(copy: ProductCopy, language: ProductLanguage, onDismiss: () -> Unit) {
    val colors = BookclubThemeValues.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = Modifier.testTag("home.streak.info.sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = BookclubSpace.containerMargin)
                .padding(bottom = BookclubSpace.containerMargin),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
        ) {
            Text(
                copy.text("streakInfoTitle", language),
                style = BookclubThemeValues.type.headlineSmall,
                color = colors.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                copy.text("streakInfoIntro", language),
                style = BookclubThemeValues.type.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s2)) {
                BookclubReadingVolumeMarker.entries.forEach { marker ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clearAndSetSemantics { contentDescription = streakLegendSpoken(marker, copy, language) }
                            .testTag("home.streak.info.${marker.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                    ) {
                        Image(
                            painter = painterResource(streakMarkerDrawable(marker, BookclubThemeValues.isDarkTheme)),
                            contentDescription = null,
                            modifier = Modifier.size(BookclubReadingVolumeMarker.SIZE_DP.dp),
                        )
                        Column {
                            Text(
                                copy.text("readingVolumeLabel", language, variant = marker.ordinal + 1),
                                style = BookclubThemeValues.type.labelBold,
                                color = colors.onSurface,
                            )
                            Text(
                                streakVolumeDetail(marker, copy, language),
                                style = BookclubThemeValues.type.bodyMedium,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            BookclubButton(
                copy.text("doneAction", language),
                onClick = onDismiss,
                modifier = Modifier.testTag("home.streak.info.done"),
            )
        }
    }
}

/**
 * "7 day streak" with the tier-coloured flame; "Streak unavailable" when the history could
 * not load (never a zero); nothing at a 0 streak.
 */
@Composable
internal fun HomeStreakHeader(streak: StreakUiState, copy: ProductCopy, language: ProductLanguage) {
    RecompositionProbe("HomeStreakHeader")
    val colors = BookclubThemeValues.colors
    if (streak.hasLoadFailure) {
        Text(
            copy.text("streakUnavailable", language),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home.streak.header-unavailable"),
            style = BookclubThemeValues.type.labelBold,
            color = colors.onSurfaceVariant,
        )
        return
    }
    val stats = streak.stats ?: return
    val days = stats.currentStreak
    if (days <= 0) return
    val tier = stats.flameTier
    // Mirrors iOS StreakFlameBadge: the tier colour, ember while the tier is still none.
    val style = BookclubFlameTiers.style(
        if (tier == FlameTier.None) FlameTier.Ember else tier,
        BookclubThemeValues.isDarkTheme,
    )
    val tint = style.color ?: colors.secondary
    val label = streakHeaderLabel(days, tier, copy, language)
    val text = buildAnnotatedString {
        withStyle(SpanStyle(color = tint, fontWeight = FontWeight.Bold)) { append(streakCountText(days, copy, language)) }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home.streak.flame")
            .clearAndSetSemantics {
                contentDescription = label
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
    ) {
        Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = tint, modifier = Modifier.size(BookclubIconSize.medium))
        Text(text, style = BookclubThemeValues.type.labelBold, color = colors.onSurface)
    }
}

/** First column of the grid for a month, given the locale's first weekday. */
internal fun streakLeadingBlanks(month: LocalDate, firstDay: java.time.DayOfWeek): Int =
    ((month.dayOfWeek.value - firstDay.value) + 7) % 7

@DrawableRes
internal fun streakAccentDrawable(accent: BookclubStreakAccent): Int = when (accent) {
    BookclubStreakAccent.Drop -> R.drawable.streak_frame_drop
    BookclubStreakAccent.Flame -> R.drawable.streak_frame_flame
    BookclubStreakAccent.FlameLarge -> R.drawable.streak_frame_flame_large
    BookclubStreakAccent.Curl -> R.drawable.streak_frame_curl
    BookclubStreakAccent.Cluster -> R.drawable.streak_frame_cluster
    BookclubStreakAccent.LaurelFlame -> R.drawable.streak_frame_laurel_flame
    BookclubStreakAccent.CornerBracket -> R.drawable.streak_frame_corner_bracket
}

/** Decorative artwork: never announced and never given layout space (the frame keeps one size). */
@Composable
private fun StreakAccentImage(accent: BookclubStreakAccent, size: Dp, modifier: Modifier) {
    Image(
        painter = painterResource(streakAccentDrawable(accent)),
        contentDescription = null,
        modifier = modifier.size(size).clearAndSetSemantics { },
    )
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
internal fun HomeStreakCalendar(
    streak: StreakUiState,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    onSelectDay: ((LocalDate) -> Unit)? = null,
) {
    RecompositionProbe("HomeStreakCalendar")
    if (!streak.showsCalendar) return
    val month = streak.visibleMonth ?: return
    val locale = streakLocale(language)
    val today = streak.today
    val failed = streak.hasLoadFailure
    val frame = BookclubStreakFrame.style(streakFrameTier(streak), BookclubThemeValues.isDarkTheme)
    val shape = RoundedCornerShape(BookclubRadius.card)
    val colors = BookclubThemeValues.colors
    val borderBrush: Brush = if (frame.gradientStart != null && frame.gradientEnd != null) {
        Brush.linearGradient(listOf(frame.gradientStart, frame.gradientEnd), start = Offset.Zero, end = Offset.Infinite)
    } else {
        SolidColor(colors.outlineVariant)
    }
    val canGoForward = month.isBefore(today.withDayOfMonth(1))
    val monthTitle = streakMonthTitle(month, locale)
    val firstDay = WeekFields.of(locale).firstDayOfWeek
    
    // One fixed-size frame for every tier: the stroke is drawn inside the same box, and the accents
    // are overlays, so moving between tiers never shifts the layout.
    Box(
        modifier = Modifier
            .testTag("home.streak.calendar")
            .fillMaxWidth()
            .background(colors.surfaceContainerLowest, shape)
            .border(BookclubStreakFrame.borderWidth, borderBrush, shape)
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
                readingDays = readingDays,
                pages = pages,
                isLoading = summaryLoading,
                isHidden = failed,
                copy = copy,
                language = language,
            )
            StreakDivider(Modifier.testTag("home.streak.summary.divider"))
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
        // Tier probe, like iOS `home.streak.frame.<tier>`: a sibling because the frame Box carries `home.streak.calendar`.
        Box(
            Modifier
                .matchParentSize()
                .testTag("home.streak.frame.${streakFrameTier(streak).name.lowercase()}")
                .clearAndSetSemantics { },
        )
    }
}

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

private const val DAYS_IN_WEEK = 7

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
    onSelectDay: ((LocalDate) -> Unit)? = null,
) {
    val isFuture = date.isAfter(today)
    // Future days are not tappable; failed history still lets the reader log a day.
    val select = onSelectDay.takeUnless { isFuture }
    val tappable = select != null
    val hint = copy.text("streakDayLogHint", language)
    val isToday = date == today
    val pages = if (isFuture || streak.hasLoadFailure) 0 else streak.days[date.toString()]?.pagesAdvanced ?: 0
    val marker = BookclubReadingVolumeMarker.forPages(pages)
    val dateLabel = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(date)
    val description = streakDayDescription(dateLabel, isToday, pages, copy, language)
    val cellShape = RoundedCornerShape(BookclubRadius.small)
    // Grows past the 48dp target when the date number scales up with the system font size.
    Box(Modifier.fillMaxWidth().heightIn(min = BookclubSpace.minimumTouchTarget)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = BookclubSpace.minimumTouchTarget)
                .testTag("home.streak.day.$date")
                .then(if (tappable) Modifier.clickable(onClickLabel = hint, role = Role.Button) { select?.invoke(date) } else Modifier)
                .then(
                    if (isToday) Modifier.border(BookclubRadius.ghostBorder, BookclubThemeValues.colors.primary, cellShape)
                    else Modifier,
                )
                .clearAndSetSemantics {
                    contentDescription = description
                    if (tappable) {
                        role = Role.Button
                        onClick(label = hint) { select?.invoke(date); true }
                    }
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // The date number stays visible and separate from the reading-volume marker below it.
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
            // The marker slot is always reserved so a day gaining its marker (data arriving) never
            // grows the cell or its row.
            if (marker != null) {
                Image(
                    painter = painterResource(streakMarkerDrawable(marker, BookclubThemeValues.isDarkTheme)),
                    contentDescription = null,
                    modifier = Modifier.size(BookclubReadingVolumeMarker.SIZE_DP.dp),
                )
            } else {
                Spacer(Modifier.size(BookclubReadingVolumeMarker.SIZE_DP.dp))
            }
        }
        if (marker != null) {
            // The volume level is addressable outside the Column (its clearAndSetSemantics would drop a
            // child's tag): `home.streak.marker.<level>.YYYY-MM-DD`, tagged on iOS the same way.
            Box(
                Modifier
                    .matchParentSize()
                    .testTag("home.streak.marker.${marker.name.lowercase()}.$date")
                    .clearAndSetSemantics { },
            )
            // Marker sibling (the cell clears its own semantics) so flows, like iOS, can tell read
            // days from blank ones by `home.streak.day-mark.YYYY-MM-DD`; it spans the cell so the
            // accessibility tree keeps it.
            Box(
                Modifier
                    .matchParentSize()
                    .testTag("home.streak.day-mark.$date")
                    // Test-only marker: the cell already announces the day, so TalkBack skips this node.
                    .clearAndSetSemantics { },
            )
        }
    }
}

/** Drawable for a reading-volume marker: the `-dark` artwork on dark surfaces (converted from assets/illustration/reading-markers). */
@DrawableRes
internal fun streakMarkerDrawable(marker: BookclubReadingVolumeMarker, darkTheme: Boolean): Int = when (marker) {
    BookclubReadingVolumeMarker.Some -> if (darkTheme) R.drawable.ic_reading_book_some_dark else R.drawable.ic_reading_book_some
    BookclubReadingVolumeMarker.Few -> if (darkTheme) R.drawable.ic_reading_book_few_dark else R.drawable.ic_reading_book_few
    BookclubReadingVolumeMarker.Lots -> if (darkTheme) R.drawable.ic_reading_book_lots_dark else R.drawable.ic_reading_book_lots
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
