package com.bookclub.app.feature.library.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubActionGroup
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.LocalizedPickerContext
import com.bookclub.app.ui.components.toLocalUtcDate
import com.bookclub.app.ui.components.toUtcDayMillis
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Two bound dates and the same apply/cancel actions as iOS, using native date dialogs. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryDateRangeSheet(
    copy: ProductCopy,
    language: ProductLanguage,
    start: MutableState<LocalDate>,
    end: MutableState<LocalDate>,
    onApply: (LocalDate, LocalDate) -> Unit,
    onCancel: () -> Unit,
) {
    var editingStart by remember { mutableStateOf<Boolean?>(null) }
    val isValid = start.value <= end.value
    val locale = if (language == ProductLanguage.PortugueseBR) Locale.forLanguageTag("pt-BR") else Locale.US
    val formatter = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    ModalBottomSheet(onDismissRequest = onCancel,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = BookclubThemeValues.colors.surface) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

        Column(Modifier.fillMaxWidth().testTag("library.date.range")
            .padding(horizontal = BookclubSpace.pageHorizontalInset)
            .padding(top = BookclubSpace.stackLg, bottom = BookclubSpace.stackMd),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
            Text(copy.text("libraryDateCustom", language), style = BookclubThemeValues.type.headlineSmall)
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                listOf(true, false).forEach { isStart ->
                    Surface(shape = RoundedCornerShape(BookclubRadius.small),
                        color = BookclubThemeValues.colors.surfaceContainerLowest,
                        border = BorderStroke(BookclubRadius.hairline, BookclubThemeValues.colors.outlineVariant)) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = BookclubSpace.stackSm)
                            .heightIn(min = BookclubSpace.minimumTouchTarget), verticalAlignment = Alignment.CenterVertically) {
                            Text(copy.text(if (isStart) "libraryDateStart" else "libraryDateEnd", language),
                                modifier = Modifier.weight(1f), style = BookclubThemeValues.type.labelBold,
                                color = BookclubThemeValues.colors.onSurfaceVariant)
                            TextButton(onClick = { editingStart = isStart },
                                modifier = Modifier.testTag(if (isStart) "library.date.start" else "library.date.end")) {
                                Text(formatter.format(if (isStart) start.value else end.value))
                            }
                        }
                    }
                }
                if (!isValid) Text(copy.text("libraryDateInvalid", language),
                    style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.error)
            }
            BookclubActionGroup {
                BookclubButton(copy.text("libraryDateApply", language), { if (isValid) onApply(start.value, end.value) },
                    size = BookclubButtonSize.Medium, enabled = isValid)
                BookclubButton(copy.text("libraryCancel", language), onCancel,
                    variant = BookclubButtonVariant.Text, size = BookclubButtonSize.Medium)
            }
        }
    }
    editingStart?.let { isStart ->
        val selected = if (isStart) start else end
        val picker = remember(isStart, locale) {
            DatePickerState(locale = locale, initialSelectedDateMillis = selected.value.toUtcDayMillis())
        }
        LocalizedPickerContext(language, locale) {
            DatePickerDialog(onDismissRequest = { editingStart = null },
                confirmButton = { TextButton(onClick = {
                    picker.selectedDateMillis?.toLocalUtcDate()?.let { selected.value = it }
                    editingStart = null
                }) { Text(copy.text("doneAction", language)) } },
                dismissButton = { TextButton(onClick = { editingStart = null }) { Text(copy.text("libraryCancel", language)) } }) {
                DatePicker(state = picker)
            }
        }
    }
}
