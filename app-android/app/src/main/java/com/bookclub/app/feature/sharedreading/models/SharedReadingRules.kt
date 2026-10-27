package com.bookclub.app.feature.sharedreading.models

import com.bookclub.app.feature.clubs.services.ClubReadingSelection

import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.localizedAPIErrorMessage
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.feature.userbook.models.APIReadingRecord
import com.bookclub.app.feature.userbook.models.ReadingStatus
import java.time.Instant

fun sharedReadingRoundCanStart(round: APISharedReadingRound) = round.state == SharedReadingRoundState.Scheduled
fun sharedReadingDidFinalize(previousState: SharedReadingRoundState?, currentState: SharedReadingRoundState) = currentState == SharedReadingRoundState.Finalized && previousState != SharedReadingRoundState.Finalized
fun sharedReadingRoundNeedsParticipantSelection(round: APISharedReadingRound, viewerMembershipID: String?): Boolean = round.state == SharedReadingRoundState.Active && viewerMembershipID != null && round.readings.any { it.clubMembershipId == viewerMembershipID && it.lifecycle == "pending" && it.outcome == null }
fun sharedReadingSelectionMutationKey(readingID: String, selection: ClubReadingSelection, recordID: String?) = "$readingID:${selection.rawValue}:${recordID.orEmpty()}"
fun sharedReadingDeadlinePassed(round: APISharedReadingRound) = runCatching { Instant.now().isAfter(Instant.parse(round.deadlineAt)) }.getOrDefault(false)
fun sharedReadingEligibleImportRecords(round: APISharedReadingRound, clubBook: APIClubBook?, club: APIClub?, store: LibraryStore, deadlinePassed: Boolean): List<APIReadingRecord> {
    if (club?.allowsReadingImport == false || clubBook == null) return emptyList()
    return store.books.filter { it.book.id == clubBook.book.id }
        .flatMap { it.sharedReadingImportRecords }
        .filter { !deadlinePassed || it.status == ReadingStatus.completed }
}
fun sharedReadingPreferredImportRecordID(clubBook: APIClubBook?, store: LibraryStore): String? = clubBook?.let { target ->
    store.books.firstOrNull { (it.book.source == target.book.source && it.book.id == target.book.id) || (it.book.source == target.book.source && it.book.externalId != null && it.book.externalId == target.book.externalId) }?.record?.id
}

internal fun sharedReadingUpdateErrorMessage(error: Throwable, copy: BookclubCopy, fallback: String): String = localizedAPIErrorMessage(error, copy, fallback)
