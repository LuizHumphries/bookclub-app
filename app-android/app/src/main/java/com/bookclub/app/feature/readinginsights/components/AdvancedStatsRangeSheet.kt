package com.bookclub.app.feature.readinginsights.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.advancedStatsRangeApply
import com.bookclub.app.core.copy.advancedStatsRangeEnd
import com.bookclub.app.core.copy.advancedStatsRangeStart
import com.bookclub.app.core.copy.advancedStatsRangeTitle
import com.bookclub.app.ui.components.LocalizedPickerContext
import com.bookclub.app.ui.components.toLocalUtcDate
import com.bookclub.app.ui.components.toUtcDayMillis
import com.bookclub.app.feature.readinginsights.models.ReadingInsightsRange
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AdvancedStatsRangeSheet(
    range: ReadingInsightsRange,
    copy: BookclubCopy,
    onApply: (ReadingInsightsRange) -> Unit,
    onCancel: () -> Unit,
) {
    var from by remember { mutableStateOf(parseDate(range.from)) }
    var to by remember { mutableStateOf(parseDate(range.to)) }
    var pickingStart by remember { mutableStateOf<Boolean?>(null) }
    val valid = from <= to
    val locale = if (copy.language.tag == "pt-BR") Locale.forLanguageTag("pt-BR") else Locale.US
    val displayFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }

    ModalBottomSheet(
        onDismissRequest = onCancel,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = Modifier.semantics { testTagsAsResourceId = true },
    ) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = BookclubSpace.s2, vertical = BookclubSpace.stackSm),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            Text(
                copy.advancedStatsRangeTitle,
                style = BookclubThemeValues.type.labelBold,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            DatePickerRow(
                label = copy.advancedStatsRangeStart,
                date = from,
                displayFormat = displayFormat,
                tag = "advanced-stats.range.start",
                onClick = { pickingStart = true },
            )
            DatePickerRow(
                label = copy.advancedStatsRangeEnd,
                date = to,
                displayFormat = displayFormat,
                tag = "advanced-stats.range.end",
                onClick = { pickingStart = false },
            )
            TextButton(
                onClick = { onApply(ReadingInsightsRange(from.toString(), to.toString())) },
                enabled = valid,
                modifier = Modifier.fillMaxWidth().testTag("advanced-stats.range.apply"),
            ) { Text(copy.advancedStatsRangeApply) }
            TextButton(
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth().testTag("advanced-stats.range.cancel"),
            ) { Text(copy.cancelAction) }
        }
    }

    pickingStart?.let { isStart ->
        val initial = if (isStart) from else to
        val pickerState = remember(isStart, initial, locale) {
            DatePickerState(locale = locale, initialSelectedDateMillis = initial.toUtcDayMillis())
        }
        val selected = pickerState.selectedDateMillis?.toLocalUtcDate()
        LocalizedPickerContext(copy.language, locale) {
            DatePickerDialog(
                onDismissRequest = { pickingStart = null },
                confirmButton = {
                    TextButton(
                        enabled = selected != null,
                        onClick = {
                            selected?.let { if (isStart) from = it else to = it }
                            pickingStart = null
                        },
                    ) { Text(copy.text("libraryDateApply")) }
                },
                dismissButton = {
                    TextButton(onClick = { pickingStart = null }) { Text(copy.text("libraryCancel")) }
                },
            ) {
                DatePicker(state = pickerState, showModeToggle = false)
            }
        }
    }
}

@Composable
private fun DatePickerRow(label: String, date: LocalDate, displayFormat: DateTimeFormatter, tag: String, onClick: () -> Unit) {
    val displayDate = date.format(displayFormat)
    Row(
        modifier = Modifier.fillMaxWidth()
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { stateDescription = displayDate }
            .testTag(tag)
            .padding(horizontal = BookclubSpace.s2),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = BookclubThemeValues.type.bodyMedium)
        Text(displayDate, style = BookclubThemeValues.type.labelBold, color = BookclubThemeValues.colors.primary)
    }
}

private fun parseDate(value: String): LocalDate =
    runCatching { LocalDate.parse(value) }.getOrElse { LocalDate.now() }
