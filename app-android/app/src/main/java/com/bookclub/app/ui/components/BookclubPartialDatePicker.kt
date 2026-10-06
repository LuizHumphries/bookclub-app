package com.bookclub.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.DatePrecision
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.core.product.PartialDateSelection
import com.bookclub.app.core.product.locale
import com.bookclub.app.ui.PastDatePickerDialog
import com.bookclub.app.ui.theme.BookclubPartialDatePickerMetric
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle

/**
 * One control for every date a reader may know only roughly: a not-set switch, a
 * Day/Month/Year selector, then the control that fits the precision. It emits calendar
 * components, never an instant, and accepts no typed date.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookclubPartialDatePicker(
    title: String,
    notSetLabel: String,
    copy: ProductCopy,
    language: ProductLanguage,
    identifier: String,
    value: PartialDate?,
    onValueChange: (PartialDate?) -> Unit,
    modifier: Modifier = Modifier,
    notSetIdentifier: String = "$identifier.not-set",
    enabled: Boolean = true,
) {
    val today = remember { PartialDate.todayLocal() }
    var selection by remember { mutableStateOf(PartialDateSelection.from(value, today)) }
    var dayDialogOpen by remember { mutableStateOf(false) }
    fun update(next: PartialDateSelection) {
        selection = next.clamped(today)
        onValueChange(selection.value)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = title },
        verticalArrangement = Arrangement.spacedBy(BookclubPartialDatePickerMetric.gap),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = BookclubPartialDatePickerMetric.minimumTarget)
                .testTag(notSetIdentifier)
                .toggleable(
                    value = !selection.isSet,
                    enabled = enabled,
                    role = Role.Switch,
                    onValueChange = { notSet -> update(selection.copy(isSet = !notSet)) },
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BookclubPartialDatePickerMetric.gap),
        ) {
            Text(notSetLabel, modifier = Modifier.weight(1f), style = BookclubThemeValues.type.bodyMedium)
            Switch(checked = !selection.isSet, onCheckedChange = null, enabled = enabled)
        }
        if (selection.isSet) {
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
                        onClick = { update(selection.copy(precision = option)) },
                        shape = SegmentedButtonDefaults.itemShape(index, DatePrecision.entries.size),
                        enabled = enabled,
                        modifier = Modifier
                            .heightIn(min = BookclubPartialDatePickerMetric.minimumTarget)
                            .testTag("$identifier.precision.${option.wireValue}"),
                    ) {
                        Text(copy.text("partialDatePrecision", language, variant = index + 1))
                    }
                }
            }
            when (selection.precision) {
                DatePrecision.Day -> {
                    val current = PartialDate.of(selection.year, selection.month, selection.day)!!
                    BookclubButton(
                        label = "$title: ${current.displayText(language)}",
                        onClick = { dayDialogOpen = true },
                        modifier = Modifier.testTag(identifier),
                        variant = BookclubButtonVariant.Tonal,
                        enabled = enabled,
                    )
                    if (dayDialogOpen) {
                        PastDatePickerDialog(
                            initial = current.date,
                            copy = copy,
                            language = language,
                            onDismiss = { dayDialogOpen = false },
                            onConfirm = {
                                dayDialogOpen = false
                                update(selection.copy(year = it.year, month = it.monthValue, day = it.dayOfMonth))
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
                        onSelect = { update(selection.copy(month = it)) },
                        enabled = enabled,
                        modifier = Modifier.weight(1f).testTag("$identifier.month"),
                    )
                    YearDropdown(copy, language, selection, today, enabled, identifier, Modifier.weight(1f)) {
                        update(selection.copy(year = it))
                    }
                }
                DatePrecision.Year -> YearDropdown(copy, language, selection, today, enabled, identifier, Modifier) {
                    update(selection.copy(year = it))
                }
            }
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
