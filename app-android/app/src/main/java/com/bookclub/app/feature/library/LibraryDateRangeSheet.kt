package com.bookclub.app.feature.library

import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DateRangePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.library.LibraryDateFilter
import com.bookclub.app.feature.library.models.LibraryQuery
import com.bookclub.app.core.product.locale
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryDateRangeSheet(
    query: LibraryQuery,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismiss: () -> Unit,
    onApply: (com.bookclub.app.core.product.library.LibraryDateFilter.Custom) -> Unit,
) {
    val existingRange = query.date as? com.bookclub.app.core.product.library.LibraryDateFilter.Custom
    val locale = if (language == ProductLanguage.PortugueseBR) Locale.forLanguageTag("pt-BR") else Locale.US
    val initialStart = existingRange?.start?.toUtcDayMillis()
    val initialEnd = existingRange?.end?.toUtcDayMillis()
    val pickerState = remember(locale, initialStart, initialEnd) {
        DateRangePickerState(
            locale = locale,
            initialSelectedStartDateMillis = initialStart,
            initialSelectedEndDateMillis = initialEnd,
        )
    }
    val start = pickerState.selectedStartDateMillis?.toLocalUtcDate()
    val end = pickerState.selectedEndDateMillis?.toLocalUtcDate()

    LocalizedPickerContext(language, locale) {
        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(
                    enabled = start != null && end != null,
                    onClick = {
                        val selectedStart = start ?: return@TextButton
                        val selectedEnd = end ?: return@TextButton
                        onApply(
                            com.bookclub.app.core.product.library.LibraryDateFilter.Custom(selectedStart, selectedEnd),
                        )
                    },
                ) {
                    Text(copy.text("libraryDateApply", language))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(copy.text("libraryCancel", language))
                }
            },
        ) {
            DateRangePicker(
                state = pickerState,
                title = { Text(copy.text("libraryDateCustom", language)) },
            )
        }
    }
}
