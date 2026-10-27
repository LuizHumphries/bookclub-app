package com.bookclub.app.feature.userbook.services

import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.core.settings.ProgressHistorySort
import com.bookclub.app.feature.userbook.models.APIProgressHistory
import com.bookclub.app.feature.userbook.models.APIReadingRecord
import com.bookclub.app.feature.userbook.models.APIUserBook
import com.bookclub.app.feature.userbook.models.ReadingTransition

internal suspend fun UserBookService.listUserBooks(pageLimit: Int = 1_000): List<APIUserBook> =
    libraryRequests.listUserBooks(pageLimit)

internal suspend fun UserBookService.listReadingRecords(pageLimit: Int = 1_000): List<APIReadingRecord> =
    libraryRequests.listReadingRecords(pageLimit)

internal suspend fun UserBookService.userBook(id: String): APIUserBook =
    libraryRequests.getUserBook(id)

internal suspend fun UserBookService.updateRating(userBookId: String, rating: Double?, mutationID: String): APIUserBook =
    libraryRequests.updateUserBook(
        id = userBookId,
        rating = rating,
        includeRating = true,
        mutationId = mutationID,
    )

internal suspend fun UserBookService.updatePlannedYear(userBookId: String, year: Int?, mutationID: String): APIUserBook =
    libraryRequests.updateUserBook(
        id = userBookId,
        plannedYear = year,
        includePlannedYear = true,
        mutationId = mutationID,
    )

internal suspend fun UserBookService.removeFromLibrary(userBookId: String, mutationID: String) =
    libraryRequests.deleteUserBook(userBookId, mutationID)

internal suspend fun UserBookService.progressHistory(
    recordID: String,
    order: ProgressHistorySort,
    page: Int,
    limit: Int = 20,
): APIProgressHistory = libraryRequests.progressHistory(recordID, order, page, limit)

internal suspend fun UserBookService.startReading(userBookId: String, mutationID: String): APIReadingRecord =
    libraryRequests.createReadingRecord(userBookId, mutationID)

internal suspend fun UserBookService.setPage(
    recordID: String,
    page: Long,
    readAt: PartialDate? = null,
    mutationID: String,
): APIReadingRecord = libraryRequests.recordProgress(recordID, page, mutationID, readAt)

internal suspend fun UserBookService.transition(
    recordID: String,
    to: ReadingTransition,
    mutationID: String,
): APIReadingRecord = libraryRequests.transitionReading(recordID, to, mutationID)

internal suspend fun UserBookService.deleteReadingRecord(recordID: String, mutationID: String) =
    libraryRequests.deleteReadingRecord(recordID, mutationID)

internal suspend fun UserBookService.confirmImportedReadingRecord(recordID: String, mutationID: String): APIReadingRecord =
    libraryRequests.confirmImportedReadingRecord(recordID, mutationID)
