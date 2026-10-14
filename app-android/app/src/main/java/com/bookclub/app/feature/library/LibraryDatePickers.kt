package com.bookclub.app.feature.library

import android.content.res.Configuration
import android.os.LocaleList
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DateRangePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.library.LibraryDateFilter
import com.bookclub.app.core.product.library.LibraryQuery
import com.bookclub.app.core.product.locale
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryDateRangeDialog(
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

/** Runs the Material pickers in the product language rather than the device language. */
@Composable
internal fun LocalizedPickerContext(language: ProductLanguage, locale: Locale, content: @Composable () -> Unit) {
    val baseConfiguration = LocalConfiguration.current
    val baseContext = LocalContext.current
    val localizedConfiguration = remember(language, baseConfiguration) {
        Configuration(baseConfiguration).apply {
            setLocales(LocaleList(locale))
        }
    }
    val localizedContext = baseContext.createConfigurationContext(localizedConfiguration)
    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedConfiguration,
        content = content,
    )
}

/**
 * A picked day is calendar components. Material stores it as that day's UTC midnight, so it round-trips
 * through UTC only to carry the components; the user's timezone decides which day "today" is.
 */

internal fun LocalDate.toUtcDayMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

internal fun Long.toLocalUtcDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

/** Single-day picker whose selectable range ends today in the user's timezone. */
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
