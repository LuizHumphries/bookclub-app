package com.bookclub.app.feature.sharedreading.state

import com.bookclub.app.feature.clubs.services.contract.APISharedReadingRound
import com.bookclub.app.feature.sharedreading.models.*
import com.bookclub.app.feature.userbook.models.APIReadingRecord
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

internal fun SharedReadingModel.eligibleImportRecords(round: APISharedReadingRound, deadlinePassed: Boolean): List<APIReadingRecord> =
    sharedReadingEligibleImportRecords(round, displayedBooks.firstOrNull { it.id == round.clubBookId }, club, store, deadlinePassed)
internal fun SharedReadingModel.preferredImportRecordID(round: APISharedReadingRound): String? =
    sharedReadingPreferredImportRecordID(displayedBooks.firstOrNull { it.id == round.clubBookId }, store)
internal fun SharedReadingModel.hasDeadlinePassed(round: APISharedReadingRound) = sharedReadingDeadlinePassed(round)
internal fun SharedReadingModel.formattedDate(value: String): String = runCatching {
    DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale)
        .format(Instant.parse(value).atZone(ZoneId.systemDefault()))
}.getOrDefault(value)
