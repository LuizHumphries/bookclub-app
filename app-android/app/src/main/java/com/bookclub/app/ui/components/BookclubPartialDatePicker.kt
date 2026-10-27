package com.bookclub.app.ui.components

import android.content.res.Configuration
import android.os.LocaleList
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.semantics.stateDescription
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.DatePrecision
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.core.product.PartialDateSelection
import com.bookclub.app.core.product.locale
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubPartialDatePickerMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.ZoneOffset
import java.time.format.TextStyle
import java.util.Locale

/**
 * One control for every date a reader may know only roughly: a Day/Month/Year selector and the
 * control that fits the precision, always visible and starting on [value] (callers pass today for
 * a new date). A separate, labelled "unknown" choice emits no date, and an info button opens a
 * sheet explaining what is saved for unknown, day, month and year. It emits calendar
 * components, never an instant, and accepts no typed date.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookclubPartialDatePicker(
    title: String,
    unknownLabel: String,
    copy: ProductCopy,
    language: ProductLanguage,
    identifier: String,
    value: PartialDate?,
    onValueChange: (PartialDate?) -> Unit,
    modifier: Modifier = Modifier,
    unknownIdentifier: String = "$identifier.unknown",
    enabled: Boolean = true,
) {
    val today = remember { PartialDate.todayLocal() }
    var selection by remember { mutableStateOf(PartialDateSelection.from(value, today)) }
    var dayDialogOpen by remember { mutableStateOf(false) }
    var infoOpen by remember { mutableStateOf(false) }
    val unknown = !selection.isSet
    fun update(next: PartialDateSelection) {
        selection = next.clamped(today)
        onValueChange(selection.value)
    }
    /** Touching the picker is choosing a date, which leaves the unknown path. */
    fun pick(next: PartialDateSelection) = update(next.copy(isSet = true))

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = title },
        verticalArrangement = Arrangement.spacedBy(BookclubPartialDatePickerMetric.gap),
    ) {
        // The section header separates the date from the quick-adjust row above it; the info
        // button belongs to this header.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BookclubPartialDatePickerMetric.gap),
        ) {
            Text(
                copy.text("partialDateSectionTitle", language),
                style = BookclubThemeValues.type.labelBold,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            val infoLabel = copy.text("partialDateInfoLabel", language)
            IconButton(
                onClick = { infoOpen = true },
                modifier = Modifier
                    .size(BookclubPartialDatePickerMetric.minimumTarget)
                    .testTag("$identifier.info"),
            ) {
                Icon(Icons.Outlined.Info, contentDescription = infoLabel, tint = BookclubThemeValues.colors.onSurfaceVariant)
            }
        }
        // While the date is unknown the date controls are disabled (each dims itself with the
        // disabled alpha token and reports the disabled state); picking a date or
        // precision again re-enables them.
        val controlsEnabled = enabled && !unknown
        Column(
            verticalArrangement = Arrangement.spacedBy(BookclubPartialDatePickerMetric.gap),
        ) {
        val precisionLabel = copy.text("partialDatePrecisionLabel", language)
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("$identifier.precision")
                .semantics { contentDescription = precisionLabel },
        ) {
            DatePrecision.entries.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = option == selection.precision,
                    onClick = { pick(selection.copy(precision = option)) },
                    shape = SegmentedButtonDefaults.itemShape(index, DatePrecision.entries.size),
                    enabled = controlsEnabled,
                    modifier = Modifier
                        .heightIn(min = BookclubPartialDatePickerMetric.minimumTarget)
                        .testTag("$identifier.precision.${option.wireValue}"),
                ) {
                    Text(copy.text("partialDatePrecision", language, variant = index + 1))
                }
            }
        }
        if (selection.precision != DatePrecision.Day) Text(title, style = BookclubThemeValues.type.bodyMedium)
        when (selection.precision) {
            DatePrecision.Day -> {
                val current = PartialDate.of(selection.year, selection.month, selection.day)!!
                // The title sits above the button so a long label wraps as text instead of
                // being clipped by the button's pill shape at large font scales.
                Text(title, style = BookclubThemeValues.type.bodyMedium)
                BookclubButton(
                    label = current.displayText(language),
                    onClick = { dayDialogOpen = true },
                    modifier = Modifier.testTag(identifier),
                    variant = BookclubButtonVariant.Tonal,
                    enabled = controlsEnabled,
                )
                if (dayDialogOpen) {
                    PastDatePickerDialog(
                        initial = current.date,
                        copy = copy,
                        language = language,
                        onDismiss = { dayDialogOpen = false },
                        onConfirm = {
                            dayDialogOpen = false
                            pick(selection.copy(year = it.year, month = it.monthValue, day = it.dayOfMonth))
                        },
                    )
                }
            }
            DatePrecision.Month -> Row(horizontalArrangement = Arrangement.spacedBy(BookclubPartialDatePickerMetric.gap)) {
                val monthLimit = if (selection.year == today.year) today.monthValue else 12
                PartialDateDropdown(
                    label = copy.text("partialDateMonthLabel", language),
                    selectedText = monthName(selection.month, language),
                    options = (1..monthLimit).map { it to monthName(it, language) },
                    onSelect = { pick(selection.copy(month = it)) },
                    enabled = controlsEnabled,
                    modifier = Modifier.weight(1f).testTag("$identifier.month"),
                )
                YearDropdown(copy, language, selection, today, controlsEnabled, identifier, Modifier.weight(1f)) {
                    pick(selection.copy(year = it))
                }
            }
            DatePrecision.Year -> YearDropdown(copy, language, selection, today, controlsEnabled, identifier, Modifier) {
                pick(selection.copy(year = it))
            }
        }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BookclubPartialDatePickerMetric.gap),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = BookclubPartialDatePickerMetric.minimumTarget)
                    .testTag(unknownIdentifier)
                    .toggleable(
                        value = unknown,
                        enabled = enabled,
                        role = Role.Checkbox,
                        onValueChange = { nowUnknown -> update(selection.copy(isSet = !nowUnknown)) },
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
                Icon(
                    imageVector = if (unknown) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = null,
                    modifier = Modifier.size(BookclubIconSize.extraLarge),
                    tint = if (unknown) BookclubThemeValues.colors.primary else BookclubThemeValues.colors.onSurfaceVariant,
                )
                Text(unknownLabel, style = BookclubThemeValues.type.bodyMedium)
            }
        }
    }
    if (infoOpen) {
        PartialDateInfoSheet(copy, language, identifier) { infoOpen = false }
    }
}

/** Explains what is stored for each choice; copy is shared with iOS through the catalog. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PartialDateInfoSheet(
    copy: ProductCopy,
    language: ProductLanguage,
    identifier: String,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("$identifier.info.sheet"),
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
                copy.text("partialDateInfoTitle", language),
                style = BookclubThemeValues.type.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            val boldPhrases = copy.text("partialDateInfoBoldWords", language).split(",").map { it.trim() }
            val strong = BookclubThemeValues.type.bodyMediumStrong
            listOf("partialDateInfoUnknown", "partialDateInfoDay", "partialDateInfoMonth", "partialDateInfoYear").forEach {
                // One AnnotatedString in one Text, so TalkBack reads the sentence naturally.
                Text(
                    emphasised(copy.text(it, language), boldPhrases, SpanStyle(fontWeight = strong.fontWeight, fontFamily = strong.fontFamily)),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
            BookclubButton(
                copy.text("doneAction", language),
                onClick = onDismiss,
                modifier = Modifier.testTag("$identifier.info.done"),
            )
        }
    }
}

@Composable
private fun YearDropdown(
    copy: ProductCopy,
    language: ProductLanguage,
    selection: PartialDateSelection,
    today: LocalDate,
    enabled: Boolean,
    identifier: String,
    modifier: Modifier,
    onSelect: (Int) -> Unit,
) {
    PartialDateDropdown(
        label = copy.text("partialDateYearLabel", language),
        selectedText = selection.year.toString(),
        options = (today.year downTo PartialDate.EarliestYear).map { it to it.toString() },
        onSelect = onSelect,
        enabled = enabled,
        modifier = modifier.testTag("$identifier.year"),
    )
}

@Composable
private fun PartialDateDropdown(
    label: String,
    selectedText: String,
    options: List<Pair<Int, String>>,
    onSelect: (Int) -> Unit,
    enabled: Boolean,
    modifier: Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier) {
        BookclubButton(
            label = "$label: $selectedText",
            onClick = { expanded = true },
            variant = BookclubButtonVariant.Tonal,
            enabled = enabled,
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (value, text) ->
                DropdownMenuItem(
                    text = { Text(text) },
                    onClick = {
                        expanded = false
                        onSelect(value)
                    },
                    modifier = Modifier
                        .heightIn(min = BookclubPartialDatePickerMetric.minimumTarget)
                        .semantics { if (text == selectedText) stateDescription = text },
                )
            }
        }
    }
}

private fun monthName(month: Int, language: ProductLanguage): String =
    Month.of(month).getDisplayName(TextStyle.FULL_STANDALONE, language.locale)
        .replaceFirstChar { it.titlecase(language.locale) }

/** Unknown, day, month and year phrases in the strong body weight from the type tokens. */
private fun emphasised(line: String, phrases: List<String>, strong: SpanStyle): AnnotatedString = buildAnnotatedString {
    var i = 0
    var last = 0
    while (i < line.length) {
        val phrase = phrases.filter { line.startsWith(it, i) }.maxByOrNull { it.length }
        if (phrase == null) {
            i++
        } else {
            append(line.substring(last, i))
            withStyle(strong) { append(phrase) }
            i += phrase.length
            last = i
        }
    }
    append(line.substring(last))
}

/** Calendar components cross Material's UTC-millisecond API without becoming local instants. */
internal fun LocalDate.toUtcDayMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

internal fun Long.toLocalUtcDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

/** Runs Android's native calendar widgets in the selected product language. */
@Composable
internal fun LocalizedPickerContext(language: ProductLanguage, locale: Locale, content: @Composable () -> Unit) {
    val baseConfiguration = LocalConfiguration.current
    val baseContext = LocalContext.current
    val localizedConfiguration = remember(language, baseConfiguration) {
        Configuration(baseConfiguration).apply { setLocales(LocaleList(locale)) }
    }
    val localizedContext = baseContext.createConfigurationContext(localizedConfiguration)
    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedConfiguration,
        content = content,
    )
}

/** Android's native single-day calendar adapter for the paired partial-date control. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PastDatePickerDialog(
    initial: LocalDate,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit,
) {
    val locale = if (language == ProductLanguage.PortugueseBR) Locale.forLanguageTag("pt-BR") else Locale.US
    val todayMillis = LocalDate.now().toUtcDayMillis()
    val pickerState = remember(locale, initial) {
        DatePickerState(
            locale = locale,
            initialSelectedDateMillis = initial.toUtcDayMillis(),
            yearRange = 1900..LocalDate.now().year,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= todayMillis
                override fun isSelectableYear(year: Int) = year <= LocalDate.now().year
            },
        )
    }
    val selected = pickerState.selectedDateMillis?.toLocalUtcDate()
    LocalizedPickerContext(language, locale) {
        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(enabled = selected != null, onClick = { selected?.let(onConfirm) }) {
                    Text(copy.text("libraryDateApply", language))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text(copy.text("libraryCancel", language)) }
            },
        ) {
            DatePicker(state = pickerState, showModeToggle = false)
        }
    }
}
