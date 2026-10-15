package com.bookclub.app.feature.sharedreading.models

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubBook
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.sharedreading.SharedReadingRound
import com.bookclub.app.core.product.userbook.ReadingRecord
import com.bookclub.app.core.product.userbook.ReadingStatus
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

internal fun sharedReadingRoundNeedsParticipantSelection(
    round: SharedReadingRound,
    viewerMembershipId: String?,
): Boolean {
    if (round.state != "active" || viewerMembershipId == null) return false
    return round.readings.any {
        it.clubMembershipId == viewerMembershipId &&
            it.lifecycle == "pending" &&
            it.outcome == null
    }
}

internal fun sharedReadingDidFinalize(previousState: String?, currentState: String): Boolean =
    currentState == "finalized" && previousState != "finalized"

internal fun eligibleImportRecords(
    round: SharedReadingRound,
    books: List<ClubBook>,
    library: List<LibraryEntry>,
    deadlinePassed: Boolean,
    allowsReadingImport: Boolean,
): List<ReadingRecord> {
    if (!allowsReadingImport) return emptyList()
    val targetBookId = books.firstOrNull { it.id == round.clubBookId }?.book?.id ?: return emptyList()
    return library
        .filter { it.book.id == targetBookId }
        .flatMap { entry -> listOfNotNull(entry.currentRecord) + entry.history }
        .distinctBy(ReadingRecord::id)
        .filter {
            it.readingStatus in setOf(
                ReadingStatus.Reading,
                ReadingStatus.Paused,
                ReadingStatus.Completed,
            )
        }
        .filter { !deadlinePassed || it.readingStatus == ReadingStatus.Completed }
        .sortedByDescending { parseInstant(it.updatedAt) ?: Instant.MIN }
}

internal fun readingStatusLabel(
    status: ReadingStatus,
    copy: ProductCopy,
    language: ProductLanguage,
): String = when (status) {
    ReadingStatus.Reading -> copy.text("bookStatusReading", language)
    ReadingStatus.Paused -> copy.text("bookStatusPaused", language)
    ReadingStatus.Completed -> copy.text("clubReadingFinished", language)
    ReadingStatus.Abandoned, ReadingStatus.Unknown -> copy.text("clubReadingUnavailable", language)
}

internal fun parseInstant(value: String): Instant? = runCatching { Instant.parse(value) }.getOrNull()

internal fun canStartSharedReadingRound(round: SharedReadingRound): Boolean =
    round.state == "scheduled"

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
                    val earliest = ZonedDateTime.now().plusMinutes(1)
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
