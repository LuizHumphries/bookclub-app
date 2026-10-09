package com.bookclub.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.ui.unit.dp
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import kotlin.math.roundToInt
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.ActivityDayReason
import com.bookclub.app.core.product.LibraryEntry
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubNoticeTone
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * What tapping a calendar day means. The window mirrors the API: a claimed day counts only
 * within 7 days before the reader's today (and only if it touches an existing run).
 */
internal enum class StreakDayKind {
    Future,
    Today,

    /** Within the 7-day window: may count toward the streak when adjacent to a run. */
    CatchUp,

    /** Older than the window: pages are saved, but the day cannot count toward the streak. */
    TooOld;

    val isLoggable: Boolean get() = this != Future

    companion object {
        const val WINDOW_DAYS = 7L

        fun classify(day: LocalDate, today: LocalDate): StreakDayKind = when {
            day.isAfter(today) -> Future
            day == today -> Today
            ChronoUnit.DAYS.between(day, today) <= WINDOW_DAYS -> CatchUp
            else -> TooOld
        }
    }
}

internal enum class StreakDayLogMode { NewPage, PagesRead }

internal sealed interface StreakDayLogValidation {
    data object Empty : StreakDayLogValidation
    data object Invalid : StreakDayLogValidation
    data class NotHigher(val current: Int) : StreakDayLogValidation
    data class TooHigh(val total: Int) : StreakDayLogValidation
    data class Valid(val page: Int) : StreakDayLogValidation

    companion object {
        /**
         * The API takes an absolute page that must exceed the record's current page, and the page
         * cannot pass the total when it is known (`total <= 0` means unknown).
         */
        fun validate(input: String, mode: StreakDayLogMode, current: Int, total: Int): StreakDayLogValidation {
            val trimmed = input.trim()
            if (trimmed.isEmpty()) return Empty
            if (!trimmed.all { it in '0'..'9' }) return Invalid
            val number = trimmed.toIntOrNull()?.takeIf { it > 0 } ?: return Invalid // also caps at Int.MAX (< transport max 2^53-1)
            val target = if (mode == StreakDayLogMode.PagesRead) {
                // Int addition wraps silently; treat an overflowing sum as out of range.
                if (number > Int.MAX_VALUE - current) {
                    return if (total > 0) TooHigh(total) else Invalid
                }
                current + number
            } else {
                number
            }
            if (target <= current) return NotHigher(current)
            if (total > 0 && target > total) return TooHigh(total)
            return Valid(target)
        }
    }
}

/**
 * The reader's "today" at submission: the current instant read in the profile time zone
 * (`reading-stats.timeZone`), never earlier than the profile today seen at open. Falls back to
 * the device zone when the profile zone is missing or unknown.
 */
internal fun streakTodayAtSubmit(openToday: LocalDate, profileZone: ZoneId?, now: Instant): LocalDate =
    maxOf(openToday, LocalDate.ofInstant(now, profileZone ?: ZoneId.systemDefault()))

internal fun streakProfileZone(id: String?): ZoneId? = id?.let { runCatching { ZoneId.of(it) }.getOrNull() }

/** The day sent as `readAt`: absent for today, a day-precision local date for the past. */
internal fun streakDayReadAt(day: LocalDate, today: LocalDate): PartialDate? =
    if (day == today) null else PartialDate.of(day.year, day.monthValue, day.dayOfMonth)

/** Only records the reader is actively reading can take a page (iOS parity). */
internal fun streakDayLogBooks(entries: List<LibraryEntry>): List<LibraryEntry> =
    entries.filter { it.status == com.bookclub.app.core.product.ReadingStatus.Reading }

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

private fun streakDayErrorText(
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

private fun streakDayLabel(day: LocalDate, language: ProductLanguage): String {
    val locale = if (language == ProductLanguage.PortugueseBR) Locale.forLanguageTag("pt-BR") else Locale.US
    val pattern = if (language == ProductLanguage.PortugueseBR) "d 'de' MMMM" else "MMMM d"
    return DateTimeFormatter.ofPattern(pattern, locale).format(day)
}

private enum class DayLogPhase { Editing, Saving, Failed, Done }

/** Bottom sheet opened by tapping a day of the Home streak calendar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StreakDayLogSheet(
    day: LocalDate,
    today: LocalDate,
    entries: List<LibraryEntry>,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    profileZone: ZoneId? = null,
    onDismiss: () -> Unit,
) {
    val colors = BookclubThemeValues.colors
    val kind = StreakDayKind.classify(day, today)
    val books = streakDayLogBooks(entries)
    var selectedId by remember { mutableStateOf(books.singleOrNull()?.id) }
    var input by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(StreakDayLogMode.NewPage) }
    var phase by remember { mutableStateOf(DayLogPhase.Editing) }
    var verdict by remember { mutableStateOf<ActivityDayReason?>(null) }
    val selected = books.firstOrNull { it.id == selectedId }
    val validation = if (selected == null) {
        StreakDayLogValidation.Empty
    } else {
        StreakDayLogValidation.validate(input, mode, selected.currentPage, selected.pageCount)
    }
    val canConfirm = kind.isLoggable && validation is StreakDayLogValidation.Valid && phase != DayLogPhase.Saving

    // A save in flight keeps the sheet open so a second sheet cannot race it for the same book.
    ModalBottomSheet(
        onDismissRequest = { if (phase != DayLogPhase.Saving) onDismiss() },
        sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = { phase != DayLogPhase.Saving },
        ),
        modifier = Modifier.testTag("home.streak.daylog.sheet"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = BookclubSpace.containerMargin),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
        ) {
            Text(
                copy.text("streakDayLogTitle", language, parameters = mapOf("date" to streakDayLabel(day, language))),
                style = BookclubThemeValues.type.headlineSmall,
                color = colors.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            when {
                books.isEmpty() -> Text(
                    copy.text("streakDayLogNoBooks", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.testTag("home.streak.daylog.empty"),
                )
                phase == DayLogPhase.Done -> {
                    BookclubNotice(
                        text = streakDayResultText(verdict, copy, language),
                        tone = if (verdict == ActivityDayReason.NoAdvancement) BookclubNoticeTone.Info else BookclubNoticeTone.Success,
                        modifier = Modifier.testTag("home.streak.daylog.result"),
                    )
                }
                else -> {
                    val note = when (kind) {
                        StreakDayKind.CatchUp -> "streakDayLogCatchUpNote"
                        StreakDayKind.TooOld -> "streakDayLogTooOldNote"
                        else -> null
                    }
                    note?.let {
                        Text(
                            copy.text(it, language),
                            style = BookclubThemeValues.type.bodyMedium,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.testTag("home.streak.daylog.note"),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                        Text(
                            copy.text("streakDayLogBookLabel", language),
                            style = BookclubThemeValues.type.labelBold,
                            color = colors.onSurfaceVariant,
                        )
                        books.forEach { entry ->
                            val isSelected = entry.id == selectedId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = BookclubSpace.minimumTouchTarget)
                                    .testTag("home.streak.daylog.book.${entry.id}")
                                    .semantics(mergeDescendants = true) {
                                        role = Role.RadioButton
                                        this.selected = isSelected
                                        contentDescription = entry.book.title
                                    }
                                    .clickable(enabled = phase != DayLogPhase.Saving) {
                                        selectedId = entry.id
                                        input = ""
                                        phase = DayLogPhase.Editing
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                            ) {
                                Icon(
                                    if (isSelected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (isSelected) colors.primary else colors.onSurfaceVariant,
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        entry.book.title,
                                        style = BookclubThemeValues.type.labelBold,
                                        color = colors.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        entry.book.authors.joinToString(", "),
                                        style = BookclubThemeValues.type.labelSmall,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                    if (selected != null) {
                        Text(
                            if (selected.pageCount > 0) {
                                copy.text(
                                    "streakDayLogCurrent", language, variant = 1,
                                    parameters = mapOf("page" to selected.currentPage.toString(), "total" to selected.pageCount.toString()),
                                )
                            } else {
                                copy.text(
                                    "streakDayLogCurrent", language, variant = 2,
                                    parameters = mapOf("page" to selected.currentPage.toString()),
                                )
                            },
                            style = BookclubThemeValues.type.labelSmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.testTag("home.streak.daylog.current"),
                        )
                        val modeLabel = copy.text("streakDayLogModeLabel", language)
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home.streak.daylog.mode")
                                .semantics { contentDescription = modeLabel },
                        ) {
                            val options = listOf(
                                StreakDayLogMode.NewPage to "streakDayLogModePage",
                                StreakDayLogMode.PagesRead to "streakDayLogModePagesRead",
                            )
                            options.forEachIndexed { index, (option, key) ->
                                SegmentedButton(
                                    selected = option == mode,
                                    onClick = { if (phase != DayLogPhase.Saving && option != mode) { mode = option; input = "" } },
                                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                                    modifier = Modifier.heightIn(min = BookclubSpace.minimumTouchTarget),
                                ) { Text(copy.text(key, language)) }
                            }
                        }
                        if (mode == StreakDayLogMode.NewPage) {
                            BookclubField(
                                label = copy.text("streakDayLogModePage", language),
                                value = input,
                                onValueChange = { if (phase != DayLogPhase.Saving) input = it },
                                modifier = Modifier.testTag("home.streak.daylog.page.input"),
                                placeholder = copy.text("streakDayLogPagePlaceholder", language),
                                errorMessage = streakDayErrorText(validation, selected.currentPage, copy, language),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            )
                        } else {
                            val maximum = if (selected.pageCount > 0) (selected.pageCount - selected.currentPage).coerceAtLeast(1) else 200
                            val pages = (input.toIntOrNull() ?: 0).coerceIn(0, maximum)
                            val setPages = { value: Int -> input = if (value >= 1) value.toString() else "" }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home.streak.daylog.pages.value"),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                            ) {
                                Text(pages.toString(), style = BookclubThemeValues.type.displayLarge, color = colors.onSurface)
                                Text(
                                    copy.text("streakDayLogModePagesRead", language),
                                    style = BookclubThemeValues.type.bodyMedium,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                            Slider(
                                value = pages.toFloat(),
                                onValueChange = { setPages(it.roundToInt()) },
                                valueRange = 0f..maximum.toFloat(),
                                enabled = phase != DayLogPhase.Saving,
                                modifier = Modifier.testTag("home.streak.daylog.pages.slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = colors.tertiary,
                                    activeTrackColor = colors.tertiary,
                                    inactiveTrackColor = colors.tertiaryTint16,
                                ),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.pageJumpGap),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                bookPageJumpOffsets.forEach { jump ->
                                    BookclubButton(
                                        label = if (jump > 0) "+$jump" else jump.toString(),
                                        onClick = { setPages(pageAfterJump(pages, jump, maximum)) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = BookclubSpace.minimumTouchTarget),
                                        variant = BookclubButtonVariant.Ghost,
                                        size = BookclubButtonSize.Small,
                                        fullWidth = true,
                                        enabled = phase != DayLogPhase.Saving,
                                        accent = if (jump > 0) colors.tertiary else colors.error,
                                    )
                                }
                            }
                            streakDayErrorText(validation, selected.currentPage, copy, language)?.let {
                                BookclubNotice(text = it, tone = BookclubNoticeTone.Error)
                            }
                        }
                        (validation as? StreakDayLogValidation.Valid)?.let {
                            val previewText = copy.text(
                                "streakDayLogPreview", language,
                                parameters = mapOf("from" to selected.currentPage.toString(), "to" to it.page.toString()),
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(colors.tertiary.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                                    .padding(BookclubSpace.containerMargin)
                                    .testTag("home.streak.daylog.preview")
                                    .semantics(mergeDescendants = true) { contentDescription = previewText },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
                            ) {
                                listOf(
                                    Triple("streakDayLogPreviewNow", selected.currentPage, false),
                                    Triple("streakDayLogModePage", it.page, true),
                                ).forEachIndexed { index, (key, value, emphasized) ->
                                    if (index == 1) {
                                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = colors.tertiary)
                                    }
                                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(copy.text(key, language), style = BookclubThemeValues.type.labelSmall, color = colors.onSurfaceVariant)
                                        Text(
                                            value.toString(),
                                            style = BookclubThemeValues.type.headlineSmall,
                                            color = if (emphasized) colors.tertiary else colors.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (phase == DayLogPhase.Failed) {
                        BookclubNotice(
                            text = copy.text("bookUpdateFailed", language),
                            tone = BookclubNoticeTone.Error,
                            modifier = Modifier.testTag("home.streak.daylog.error"),
                        )
                    }
                }
            }
        }
        // The primary action stays pinned below the scrolling form so a long book list
        // or the number keyboard never pushes it off screen (mirrors iOS).
        if (books.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = BookclubSpace.containerMargin, vertical = BookclubSpace.stackMd),
            ) {
                if (phase == DayLogPhase.Done) {
                    BookclubButton(
                        copy.text("doneAction", language),
                        onClick = onDismiss,
                        modifier = Modifier.testTag("home.streak.daylog.done"),
                    )
                } else {
                    BookclubButton(
                        copy.text("streakDayLogConfirm", language),
                        onClick = {
                            val id = selectedId
                            val page = (validation as? StreakDayLogValidation.Valid)?.page
                            if (id != null && page != null) {
                                phase = DayLogPhase.Saving
                                actions.logStreakDay(id, page, streakDayReadAt(day, streakTodayAtSubmit(today, profileZone, Instant.now()))) { result ->
                                    result.fold(
                                        onSuccess = { verdict = it; phase = DayLogPhase.Done },
                                        onFailure = { phase = DayLogPhase.Failed },
                                    )
                                }
                            }
                        },
                        enabled = canConfirm,
                        isLoading = phase == DayLogPhase.Saving,
                        modifier = Modifier.testTag("home.streak.daylog.confirm"),
                    )
                }
            }
        }
        }
    }
}
