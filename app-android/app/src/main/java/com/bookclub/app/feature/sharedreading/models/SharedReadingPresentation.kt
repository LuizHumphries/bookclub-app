package com.bookclub.app.feature.sharedreading.models

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import com.bookclub.app.core.copy.ProductLanguage
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

internal fun parseInstant(value: String): Instant? = runCatching { Instant.parse(value) }.getOrNull()

internal fun formatSharedDate(value: String, language: ProductLanguage): String = runCatching {
    DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
        .withLocale(
            if (language == ProductLanguage.PortugueseBR) Locale.forLanguageTag("pt-BR") else Locale.US
        )
        .format(Instant.parse(value).atZone(ZoneId.systemDefault()))
}.getOrDefault(value)

internal fun showDateTimePicker(
    context: Context,
    initial: ZonedDateTime,
    onSelected: (ZonedDateTime) -> Unit,
) {
    val dateDialog = DatePickerDialog(
        context,
        { _, year, month, day ->
            TimePickerDialog(
                context,
                { _, hour, minute ->
                    val selected = ZonedDateTime.of(
                        year,
                        month + 1,
                        day,
                        hour,
                        minute,
                        0,
                        0,
                        ZoneId.systemDefault(),
                    )
                    val earliest = ZonedDateTime.now()
                    onSelected(if (selected.isAfter(earliest)) selected else earliest)
                },
                initial.hour,
                initial.minute,
                true,
            ).show()
        },
        initial.year,
        initial.monthValue - 1,
        initial.dayOfMonth,
    )
    dateDialog.datePicker.minDate = System.currentTimeMillis()
    dateDialog.show()
}
